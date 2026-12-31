package com.accord.hhtransfer.platform

import com.accord.hhtransfer.presentation.port.DisplayFormatter
import com.accord.hhtransfer.presentation.port.LocalFolderOpener
import com.accord.hhtransfer.presentation.port.LocalPath
import com.accord.hhtransfer.presentation.port.LocalPathPicker
import com.example.secureqt.sdk.util.FormatUtils
import java.awt.Desktop
import java.io.File
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import javax.swing.JFileChooser
import javax.swing.JOptionPane
import javax.swing.filechooser.FileNameExtensionFilter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.swing.Swing
import kotlinx.coroutines.withContext

class SwingLocalPathPicker : LocalPathPicker {

    override suspend fun pickFile() = choose { chooser ->
        chooser.fileSelectionMode = JFileChooser.FILES_ONLY
        chooser.showOpenDialog(null)
    }

    override suspend fun pickFile(title: String, extensions: Set<String>) = choose { chooser ->
        configureFileChooser(chooser, title, extensions)
        chooser.showOpenDialog(null)
    }

    override suspend fun pickFiles(title: String, extensions: Set<String>): List<LocalPath> =
        withContext(Dispatchers.Swing) {
            val chooser = JFileChooser()
            configureFileChooser(chooser, title, extensions)
            chooser.isMultiSelectionEnabled = true
            if (chooser.showOpenDialog(null) == JFileChooser.APPROVE_OPTION) {
                chooser.selectedFiles.map { LocalPath(it.absolutePath, it.name, if (it.isFile) it.length() else 0) }
            } else {
                emptyList()
            }
        }

    private fun configureFileChooser(chooser: JFileChooser, title: String, extensions: Set<String>) {
        chooser.fileSelectionMode = JFileChooser.FILES_ONLY
        chooser.dialogTitle = title
        if (extensions.isNotEmpty()) {
            val names = extensions.joinToString(", ") { "*.$it" }
            chooser.fileFilter = FileNameExtensionFilter("$title ($names)", *extensions.toTypedArray())
            chooser.isAcceptAllFileFilterUsed = false
        }
    }

    override suspend fun pickDirectory() = choose { chooser ->
        chooser.fileSelectionMode = JFileChooser.DIRECTORIES_ONLY
        chooser.showOpenDialog(null)
    }

    override suspend fun pickSaveLocation(suggestedName: String): LocalPath? {
        val selected = choose { chooser ->
            chooser.selectedFile = File(chooser.currentDirectory, suggestedName)
            chooser.showSaveDialog(null)
        } ?: return null
        return selected.takeIf { confirmOverwrite(File(it.path)) }
    }

    override suspend fun pickFileToAddTo(suggestedName: String): LocalPath? = choose { chooser ->
        chooser.selectedFile = File(chooser.currentDirectory, suggestedName)
        chooser.showSaveDialog(null)
    }

    private suspend fun confirmOverwrite(file: File): Boolean = withContext(Dispatchers.Swing) {
        !file.exists() || JOptionPane.showConfirmDialog(
            null,
            "${file.name} already exists. Replace it?",
            "Replace file",
            JOptionPane.YES_NO_OPTION,
        ) == JOptionPane.YES_OPTION
    }

    private suspend fun choose(show: (JFileChooser) -> Int): LocalPath? = withContext(Dispatchers.Swing) {
        val chooser = JFileChooser()
        if (show(chooser) == JFileChooser.APPROVE_OPTION) {
            chooser.selectedFile.let { LocalPath(it.absolutePath, it.name, if (it.isFile) it.length() else 0) }
        } else {
            null
        }
    }
}

class SdkDisplayFormatter : DisplayFormatter {
    private val dateFormat = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm").withZone(ZoneId.systemDefault())

    override fun size(bytes: Long): String = FormatUtils.formatSize(bytes)

    override fun duration(millis: Long): String = FormatUtils.formatTime(millis / 1_000)

    override fun date(epochMs: Long): String =
        if (epochMs <= 0L) "Unknown date" else dateFormat.format(Instant.ofEpochMilli(epochMs))
}

/**
 * Opens folders with java.awt.Desktop, or with the platform's own command where Desktop can't
 * (common on Linux desktops without GNOME libraries).
 */
class DesktopFolderOpener : LocalFolderOpener {
    override suspend fun open(path: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val folder = File(path)
            require(folder.isDirectory) { "The folder $path doesn't exist yet. Generate the base structure first." }
            val desktop = Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.OPEN)
            if (desktop) {
                Desktop.getDesktop().open(folder)
            } else {
                val os = System.getProperty("os.name").lowercase()
                val command = when {
                    "win" in os -> listOf("explorer", folder.absolutePath)
                    "mac" in os -> listOf("open", folder.absolutePath)
                    else -> listOf("xdg-open", folder.absolutePath)
                }
                ProcessBuilder(command).start()
            }
            Unit
        }
    }
}
