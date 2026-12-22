package com.accord.hhtransfer.data.repository

import com.accord.hhtransfer.domain.model.ValidationProblem
import com.accord.hhtransfer.domain.model.HostError
import com.accord.hhtransfer.domain.model.LocalFile
import com.accord.hhtransfer.domain.model.LocalFolder
import com.accord.hhtransfer.domain.model.WorkspaceFile
import com.accord.hhtransfer.domain.repository.LocalWorkspaceRepository
import java.io.File
import java.nio.file.Files
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class FileLocalWorkspaceRepository : LocalWorkspaceRepository {

    override suspend fun listFolders(root: String): Result<List<LocalFolder>> = io {
        val directory = File(root)
        // A workspace that was never generated is simply empty.
        if (!directory.exists()) return@io emptyList()
        if (!directory.isDirectory) throw HostError.Invalid(ValidationProblem.NotAFolder(root))
        directory.listFiles().orEmpty().filter { it.isDirectory }.map(::describe)
    }

    override suspend fun readFolder(path: String): Result<LocalFolder> = io {
        val directory = File(path)
        if (!directory.isDirectory) throw HostError.Invalid(ValidationProblem.NotAFolder(path))
        describe(directory)
    }

    override suspend fun existing(root: String, files: List<WorkspaceFile>): List<String> = withContext(Dispatchers.IO) {
        files.map { it.relativePath }.filter { File(root, it).exists() }
    }

    override suspend fun write(root: String, files: List<WorkspaceFile>, overwrite: Boolean): Result<Unit> = io {
        files.forEach { file ->
            val target = File(root, file.relativePath)
            target.parentFile.mkdirs()
            if (overwrite || !target.exists()) target.writeText(file.contents)
        }
    }

    override suspend fun writeTemporary(fileName: String, contents: String): Result<String> = io {
        // A fresh folder per file, so the upload keeps the exact file name.
        val directory = Files.createTempDirectory("hhtransfer-smartnav").toFile().apply { deleteOnExit() }
        File(directory, fileName).apply {
            writeText(contents)
            deleteOnExit()
        }.absolutePath
    }

    override suspend fun copyInto(sourcePath: String, directory: String): Result<Unit> = io {
        val source = File(sourcePath)
        if (!source.exists()) throw HostError.Invalid(ValidationProblem.FileGone(sourcePath))
        val target = File(directory, source.name)
        if (target.canonicalPath.startsWith(source.canonicalPath + File.separator) || target.canonicalPath == source.canonicalPath) {
            throw HostError.Invalid(ValidationProblem.AlreadyInWorkspace(source.name))
        }
        File(directory).mkdirs()
        if (!source.copyRecursively(target, overwrite = true)) throw HostError.OperationFailed("copy ${source.name}")
    }

    private fun describe(directory: File): LocalFolder {
        val files = directory.walkTopDown().filter { it.isFile }.map { file ->
            val relative = file.parentFile.relativeTo(directory).invariantSeparatorsPath
            LocalFile(relativeDirectory = relative, name = file.name, path = file.absolutePath, sizeBytes = file.length())
        }.toList()
        return LocalFolder(directory.name, directory.absolutePath, files)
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
}
