package com.accord.hhtransfer.client.domain.model

data class TransferProgress(
    val isVisible: Boolean = false,
    val filename: String = "",
    val total: String = "",
    val percentage: Int = 0,
    val speed: String = "",
    val transferred: String = "",
    val eta: String = "",
    val elapsed: String = "",
    val status: TransferStatus = TransferStatus.Idle,
    val batchElapsed: String = "",
    val totalFiles: Int = 1,
    val currentFileIndex: Int = 1,
    val isComplete: Boolean = false,
    val queue: List<String> = emptyList()
)

/** Which way a transfer goes, seen from this device. */
enum class TransferDirection { Receiving, Sending }

/** What a transfer is doing. Data only; the UI words it. */
sealed interface TransferStatus {
    data object Idle : TransferStatus
    data class InProgress(val direction: TransferDirection) : TransferStatus
    data class Completed(val direction: TransferDirection) : TransferStatus
    data object Cancelled : TransferStatus
    /** [detail] is the system's or the host's own message. */
    data class Failed(val detail: String) : TransferStatus
}
