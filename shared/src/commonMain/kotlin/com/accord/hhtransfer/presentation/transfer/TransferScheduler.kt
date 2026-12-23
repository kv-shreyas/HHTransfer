package com.accord.hhtransfer.presentation.transfer

import com.accord.hhtransfer.domain.model.TransferRequest
import kotlinx.coroutines.flow.StateFlow

/** Accepts transfers to run in the shared queue shown on the Transfers screen. */
interface TransferScheduler {
    /** Every transfer this session, oldest first. */
    val items: StateFlow<List<TransferItem>>

    /** Queues [request] on [deviceId] and returns the new item's [TransferItem.id]. */
    fun enqueue(deviceId: String, request: TransferRequest): Long
}
