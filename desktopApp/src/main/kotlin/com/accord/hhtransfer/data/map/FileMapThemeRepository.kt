package com.accord.hhtransfer.data.map

import com.accord.hhtransfer.domain.model.ValidationProblem
import com.accord.hhtransfer.domain.model.HostError
import com.accord.hhtransfer.domain.model.OfflineMapFile
import com.accord.hhtransfer.domain.model.OfflineMapKind
import com.accord.hhtransfer.domain.model.SavedTheme
import com.accord.hhtransfer.domain.model.ThemeEdit
import com.accord.hhtransfer.domain.model.ThemeNames
import com.accord.hhtransfer.domain.model.ThemeSource
import com.accord.hhtransfer.domain.model.themeMapName
import com.accord.hhtransfer.domain.repository.MapThemeRepository
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.accord.hhtransfer.domain.model.FileExtensions

/**
 * The theme library lives in the work directory, which never goes to the devices:
 * `map-themes/India_latest/Night.xml`. Only "Use on handhelds" writes into the staging folder.
 */
class FileMapThemeRepository : MapThemeRepository {

    override suspend fun read(path: String): Result<ThemeSource> = io {
        val file = File(path)
        if (!file.isFile) throw HostError.Invalid(ValidationProblem.FileGone(file.name))
        val xml = file.readBytes()
        ThemeSource(xml, ThemeXml.read(xml))
    }

    override suspend fun apply(xml: ByteArray, edits: List<ThemeEdit>): Result<ThemeSource> = io {
        val edited = ThemeXml.apply(xml, edits)
        ThemeSource(edited, ThemeXml.read(edited))
    }

    override suspend fun library(workDirectory: String, stagedMaps: List<OfflineMapFile>): Result<List<SavedTheme>> = io {
        val root = libraryRoot(workDirectory)
        val staged = stagedMaps.filter { it.kind == OfflineMapKind.Vector }.associateBy { it.themeMapName }
        root.listFiles { file -> file.isDirectory }.orEmpty().sortedBy { it.name.lowercase() }.flatMap { folder ->
            // What is staged for this map now, read once for all of its themes.
            val stagedTheme = staged[folder.name]?.let { stagedThemeFile(it) }?.takeIf { it.isFile }?.readBytes()
            themeFiles(folder).map { file ->
                SavedTheme(file.nameWithoutExtension, folder.name, file.path, onHandhelds = stagedTheme != null && file.readBytes().contentEquals(stagedTheme))
            }
        }
    }

    override suspend fun save(workDirectory: String, mapName: String, name: String, xml: ByteArray): Result<SavedTheme> = io {
        ThemeNames.problem(name)?.let { throw HostError.Invalid(it) }
        ThemeNames.problem(mapName)?.let { throw HostError.Invalid(ValidationProblem.ThemeFolderName(mapName, it)) }
        val file = File(File(libraryRoot(workDirectory), mapName), "${name.trim()}.xml")
        writeAtomically(file, xml)
        SavedTheme(file.nameWithoutExtension, mapName, file.path)
    }

    override suspend fun delete(theme: SavedTheme): Result<Unit> = io {
        val file = File(theme.path)
        if (file.exists() && !file.delete()) throw HostError.Invalid(ValidationProblem.CouldNotDelete(file.name))
        // An empty map folder would only clutter the work directory.
        file.parentFile?.takeIf { it.listFiles().isNullOrEmpty() }?.delete()
        Unit
    }

    override suspend fun useOnHandhelds(workDirectory: String, theme: SavedTheme, map: OfflineMapFile): Result<Unit> = io {
        val source = File(theme.path)
        if (!source.isFile) throw HostError.Invalid(ValidationProblem.FileGone(source.name))
        if (!File(map.path).isFile) throw HostError.Invalid(ValidationProblem.MapNotStaged(map.name))
        val target = stagedThemeFile(map)
        val xml = source.readBytes()

        // Keep what was staged before, unless the library already has it.
        if (target.isFile) {
            val current = target.readBytes()
            val folder = File(libraryRoot(workDirectory), map.themeMapName)
            if (themeFiles(folder).none { it.readBytes().contentEquals(current) }) {
                val name = generateSequence(1) { it + 1 }.map { if (it == 1) ORIGINAL else "$ORIGINAL $it" }
                    .first { !File(folder, "$it.xml").exists() }
                writeAtomically(File(folder, "$name.xml"), current)
            }
        }
        writeAtomically(target, xml)
    }

    private fun libraryRoot(workDirectory: String): File {
        if (workDirectory.isBlank()) throw HostError.Invalid(ValidationProblem.WorkDirectoryNotSet)
        return File(workDirectory, LIBRARY_DIR)
    }

    private fun themeFiles(folder: File): List<File> =
        folder.listFiles { file -> file.isFile && file.extension.equals(FileExtensions.XML, ignoreCase = true) }.orEmpty().sortedBy { it.name.lowercase() }

    /** Where SmartNav looks for [map]'s theme: the theme it has now, or `<map>.xml` beside it. */
    private fun stagedThemeFile(map: OfflineMapFile): File {
        val file = File(map.path)
        return MapsforgeMap.themeFileFor(file) ?: File(file.parentFile, "${map.themeMapName}.xml")
    }

    /** Written beside the target first, so a failed write never leaves half a theme behind. */
    private fun writeAtomically(file: File, bytes: ByteArray) {
        val parent = file.absoluteFile.parentFile
        if (!parent.isDirectory && !parent.mkdirs()) throw HostError.Invalid(ValidationProblem.CouldNotCreate(parent.path))
        val temp = File.createTempFile(".${file.nameWithoutExtension}", ".tmp", parent)
        try {
            temp.writeBytes(bytes)
            try {
                Files.move(temp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
            } catch (_: java.nio.file.AtomicMoveNotSupportedException) {
                Files.move(temp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING)
            }
        } finally {
            temp.delete()
        }
    }

    private suspend fun <T> io(block: () -> T): Result<T> = withContext(Dispatchers.IO) {
        try {
            Result.success(block())
        } catch (error: CancellationException) {
            throw error
        } catch (error: HostError) {
            Result.failure(error)
        } catch (error: Exception) {
            Result.failure(HostError.Unexpected(error))
        }
    }

    companion object {
        const val LIBRARY_DIR = "map-themes"
        const val ORIGINAL = "Original"
    }
}
