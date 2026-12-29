package com.accord.hhtransfer.client.domain.model.deviceinfo

/** How much room this handheld's shared storage (where SmartNav keeps its files) has, in bytes. */
data class StorageSpace(val freeBytes: Long, val totalBytes: Long)
