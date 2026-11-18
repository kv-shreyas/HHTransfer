package com.accord.hhtransfer.client.domain.model

data class RemoteFile(
    val name: String,
    val isDirectory: Boolean,
    val size: Long,
    val path: String
)
