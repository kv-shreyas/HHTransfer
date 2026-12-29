package com.accord.hhtransfer.domain.model

/** How much room a device has where SmartNav keeps its files (its shared storage), in bytes. */
data class StorageSpace(val freeBytes: Long, val totalBytes: Long) {
    /** Whether [bytes] more would fit. */
    fun fits(bytes: Long): Boolean = bytes <= freeBytes
}
