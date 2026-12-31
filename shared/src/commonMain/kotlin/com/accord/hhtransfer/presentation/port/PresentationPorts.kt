package com.accord.hhtransfer.presentation.port

/** [sizeBytes] is 0 when the picker doesn't know it. */
/** A file or folder on this computer. [isDirectory] is known for dropped items; picked ones are what was asked for. */
data class LocalPath(val path: String, val name: String, val sizeBytes: Long = 0, val isDirectory: Boolean = false)

interface LocalPathPicker {
    suspend fun pickFile(): LocalPath?

    /** Picks a file of one of [extensions] (without the dot); pickers that can't filter show every file. */
    suspend fun pickFile(title: String, extensions: Set<String>): LocalPath? = pickFile()

    /** Like [pickFile] but lets the person select several files; empty when cancelled. */
    suspend fun pickFiles(title: String, extensions: Set<String>): List<LocalPath> =
        listOfNotNull(pickFile(title, extensions))

    suspend fun pickDirectory(): LocalPath?
    suspend fun pickSaveLocation(suggestedName: String): LocalPath?

    /** Like [pickSaveLocation], for a file that is added to: choosing one that is already there needs no "replace it?". */
    suspend fun pickFileToAddTo(suggestedName: String): LocalPath? = pickSaveLocation(suggestedName)
}

/** Shows a local folder in the system's file manager. */
interface LocalFolderOpener {
    suspend fun open(path: String): Result<Unit>
}

interface DisplayFormatter {
    fun size(bytes: Long): String
    fun duration(millis: Long): String
    fun date(epochMs: Long): String
}

/**
 * Starts a separate desktop program that ships with the app, such as the Handheld OS Flash Station,
 * and hands back the running process to watch.
 */
/** Why an [ExternalToolLauncher]'s tool can't run on this computer. */
sealed interface ToolUnavailable {
    /** The tool is built for another system (it runs on Linux x86-64 only). */
    data object UnsupportedSystem : ToolUnavailable
    /** [executable] isn't next to the app. */
    data class NotInstalled(val executable: String) : ToolUnavailable
}

interface ExternalToolLauncher {
    /** Null when the tool can run here; otherwise why not. */
    fun unavailableReason(): ToolUnavailable?

    fun launch(): Result<ExternalToolProcess>
}

/** A running external tool. */
interface ExternalToolProcess {
    val isAlive: Boolean

    /** The exit code once it has stopped, else null. */
    val exitCode: Int?

    /** Raises the tool's window; false when the window manager couldn't be asked to. */
    suspend fun bringToFront(): Boolean
}
