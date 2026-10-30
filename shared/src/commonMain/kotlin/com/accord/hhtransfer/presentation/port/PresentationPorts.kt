package com.accord.hhtransfer.presentation.port

data class LocalPath(val path: String, val name: String)

interface LocalPathPicker {
    suspend fun pickFile(): LocalPath?
    suspend fun pickDirectory(): LocalPath?
    suspend fun pickSaveLocation(suggestedName: String): LocalPath?
}

interface DisplayFormatter {
    fun size(bytes: Long): String
    fun duration(millis: Long): String
    fun date(epochMs: Long): String
}
