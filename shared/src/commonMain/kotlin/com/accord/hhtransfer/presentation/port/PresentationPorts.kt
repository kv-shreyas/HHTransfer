package com.accord.hhtransfer.presentation.port

/** [sizeBytes] is 0 when the picker doesn't know it. */
data class LocalPath(val path: String, val name: String, val sizeBytes: Long = 0)

interface LocalPathPicker {
    suspend fun pickFile(): LocalPath?

    /** Picks a file of one of [extensions] (without the dot); pickers that can't filter show every file. */
    suspend fun pickFile(title: String, extensions: Set<String>): LocalPath? = pickFile()
    suspend fun pickDirectory(): LocalPath?
    suspend fun pickSaveLocation(suggestedName: String): LocalPath?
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
