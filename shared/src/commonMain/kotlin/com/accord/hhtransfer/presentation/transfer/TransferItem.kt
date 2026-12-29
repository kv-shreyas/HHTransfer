package com.accord.hhtransfer.presentation.transfer

import com.accord.hhtransfer.domain.model.TransferProgress
import com.accord.hhtransfer.domain.model.TransferRequest
import com.accord.hhtransfer.presentation.common.UiText

sealed interface TransferStatus {
    data object Queued : TransferStatus
    data class Running(val progress: TransferProgress, val elapsedMs: Long) : TransferStatus
    data class Completed(val elapsedMs: Long) : TransferStatus
    data class Failed(val reason: UiText) : TransferStatus
    data object Cancelled : TransferStatus

    val isFinished: Boolean get() = this is Completed || this is Failed || this is Cancelled
}

/**
 * [deviceName] is captured when queued, so the row still makes sense after that device is unplugged.
 * [queuedAtEpochMs] is when it was queued; [finishedAtEpochMs] is set once the transfer completes,
 * fails or is cancelled. Together they tell which transfers ran in the same go (see [DeviceTransferActivity.batch]).
 */
data class TransferItem(
    val id: Long,
    val deviceId: String,
    val deviceName: String,
    val request: TransferRequest,
    val status: TransferStatus = TransferStatus.Queued,
    val finishedAtEpochMs: Long? = null,
    val queuedAtEpochMs: Long = 0L,
)
