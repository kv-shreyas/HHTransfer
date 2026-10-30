package com.accord.hhtransfer.domain.model

enum class TransferDirection { Upload, Download }

sealed interface TransferRequest {
    val displayName: String
    val direction: TransferDirection

    data class SendFile(val localPath: String, val remoteDirectory: String, val fileName: String) : TransferRequest {
        override val displayName = fileName
        override val direction = TransferDirection.Upload
    }

    data class SendDirectory(val localPath: String, val remoteDirectory: String, val directoryName: String) : TransferRequest {
        override val displayName = directoryName
        override val direction = TransferDirection.Upload
    }

    data class FetchFile(val remotePath: String, val localPath: String, val fileName: String) : TransferRequest {
        override val displayName = fileName
        override val direction = TransferDirection.Download
    }

    data class FetchDirectory(val remotePath: String, val localDirectory: String, val directoryName: String) : TransferRequest {
        override val displayName = directoryName
        override val direction = TransferDirection.Download
    }
}

data class TransferProgress(val transferredBytes: Long, val totalBytes: Long) {
    val fraction: Float
        get() = if (totalBytes <= 0L) 0f else (transferredBytes.toFloat() / totalBytes).coerceIn(0f, 1f)
}
