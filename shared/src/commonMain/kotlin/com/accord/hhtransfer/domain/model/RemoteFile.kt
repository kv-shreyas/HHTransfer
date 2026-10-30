package com.accord.hhtransfer.domain.model

data class RemoteFile(
    val name: String,
    val path: String,
    val isDirectory: Boolean,
    val sizeBytes: Long,
    val lastModifiedEpochMs: Long,
)

object RemotePath {
    private const val SEPARATOR = "/"

    fun join(directory: String, name: String): String =
        directory.trimEnd('/') + SEPARATOR + name

    fun parent(path: String): String {
        val trimmed = path.trimEnd('/')
        val index = trimmed.lastIndexOf('/')
        return if (index <= 0) SEPARATOR else trimmed.substring(0, index)
    }

    fun isValidName(name: String): Boolean =
        name.isNotBlank() && name != "." && name != ".." && '/' !in name && '\\' !in name
}
