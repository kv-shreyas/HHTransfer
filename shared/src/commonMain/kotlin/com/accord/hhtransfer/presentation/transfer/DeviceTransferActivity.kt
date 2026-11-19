package com.accord.hhtransfer.presentation.transfer

/**
 * One device's share of the transfer queue, for the Transfers screen's device groups and the
 * sidebar's device cards. [items] keeps the queue's order (oldest first).
 */
data class DeviceTransferActivity(
    val deviceId: String,
    val deviceName: String,
    val items: List<TransferItem>,
) {
    /** The transfer running on this device now; a device runs one at a time. */
    val running: TransferItem? get() = items.firstOrNull { it.status is TransferStatus.Running }
    val queued: Int get() = items.count { it.status == TransferStatus.Queued }
    val completed: Int get() = items.count { it.status is TransferStatus.Completed }
    val failed: Int get() = items.count { it.status is TransferStatus.Failed }
    val active: Int get() = items.count { !it.status.isFinished }
    val isActive: Boolean get() = active > 0

    /**
     * How far the running transfer has got, 0..1, or null while its size isn't known (a folder is
     * streamed as a ZIP) or nothing is running.
     */
    val runningFraction: Float?
        get() = (running?.status as? TransferStatus.Running)?.progress?.takeIf { it.totalBytes > 0 }?.fraction

    /**
     * The device's current batch: everything still to run, plus what finished after the oldest of
     * those was queued (it ran in the same go). Empty while the device is idle.
     */
    val batch: List<TransferItem>
        get() {
            val since = items.filter { !it.status.isFinished }.minOfOrNull { it.queuedAtEpochMs } ?: return emptyList()
            return items.filter { !it.status.isFinished || (it.finishedAtEpochMs ?: Long.MIN_VALUE) >= since }
        }

    /** How far the current batch has got, 0..1, the running transfer counted by its own progress. */
    val batchFraction: Float
        get() {
            val batch = batch
            if (batch.isEmpty()) return 0f
            val done = batch.count { it.status.isFinished }
            return ((done + (runningFraction ?: 0f)) / batch.size).coerceIn(0f, 1f)
        }

    /** The running transfer's place in the batch, 1-based, and the batch's size; null for a batch of one. */
    val batchPosition: Pair<Int, Int>?
        get() {
            val batch = batch
            val index = batch.indexOfFirst { it.status is TransferStatus.Running }
            return if (index < 0 || batch.size < 2) null else (index + 1) to batch.size
        }
}

/**
 * The queue grouped by device ID, devices in the order their first transfer was queued.
 * [nameOf] names a device from its ID (its current name); the name captured when queued is the fallback.
 */
fun List<TransferItem>.byDevice(nameOf: (String) -> String? = { null }): List<DeviceTransferActivity> =
    groupBy { it.deviceId }.map { (id, items) ->
        DeviceTransferActivity(id, nameOf(id) ?: items.last().deviceName, items)
    }
