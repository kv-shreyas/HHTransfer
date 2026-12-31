package com.accord.hhtransfer.domain.model

/** A file staged on this computer, of [group], with where it belongs on a device and its size here. */
data class StagedFile(
    val group: StagedGroup,
    val localPath: String,
    val remoteDirectory: String,
    val fileName: String,
    val sizeBytes: Long,
)
