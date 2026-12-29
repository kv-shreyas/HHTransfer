package com.accord.hhtransfer

import com.accord.hhtransfer.domain.model.TransferProgress
import com.accord.hhtransfer.domain.model.TransferRequest
import com.accord.hhtransfer.presentation.transfer.TransferItem
import com.accord.hhtransfer.presentation.transfer.TransferStatus
import com.accord.hhtransfer.presentation.transfer.byDevice
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DeviceTransferActivityTest {

    private fun item(
        id: Long,
        device: String,
        status: TransferStatus,
        queuedAt: Long,
        finishedAt: Long? = null,
    ) = TransferItem(
        id = id,
        deviceId = device,
        deviceName = "Device $device",
        request = TransferRequest.SendFile("/local/f$id", "/remote", "f$id"),
        status = status,
        finishedAtEpochMs = finishedAt,
        queuedAtEpochMs = queuedAt,
    )

    @Test
    fun groupsByDeviceIdInQueueOrder() {
        val groups = listOf(
            item(0, "B", TransferStatus.Queued, 1),
            item(1, "A", TransferStatus.Queued, 2),
            item(2, "B", TransferStatus.Queued, 3),
        ).byDevice()

        assertEquals(listOf("B", "A"), groups.map { it.deviceId })
        assertEquals(listOf(0L, 2L), groups.first().items.map { it.id })
        assertEquals("Device B", groups.first().deviceName)
    }

    @Test
    fun currentNameWinsOverTheCapturedOne() {
        val groups = listOf(item(0, "A", TransferStatus.Queued, 1)).byDevice { "Renamed" }
        assertEquals("Renamed", groups.single().deviceName)
    }

    @Test
    fun batchCountsWhatFinishedInTheSameGoAndTheRunningProgress() {
        val activity = listOf(
            // Finished before this batch was queued: not part of it.
            item(0, "A", TransferStatus.Completed(10), queuedAt = 1, finishedAt = 5),
            // Same go: finished after the oldest still-active item was queued.
            item(1, "A", TransferStatus.Completed(10), queuedAt = 10, finishedAt = 20),
            item(2, "A", TransferStatus.Running(TransferProgress(50, 100), 10), queuedAt = 10),
            item(3, "A", TransferStatus.Queued, queuedAt = 10),
        ).byDevice().single()

        assertEquals(listOf(1L, 2L, 3L), activity.batch.map { it.id })
        assertEquals(2 to 3, activity.batchPosition)
        assertEquals(0.5f, activity.runningFraction)
        assertEquals(0.5f, activity.batchFraction, 0.001f) // (1 done + 0.5) / 3
        assertEquals(1, activity.queued)
        assertTrue(activity.isActive)
    }

    @Test
    fun idleDeviceHasNoBatch() {
        val activity = listOf(item(0, "A", TransferStatus.Completed(10), queuedAt = 1, finishedAt = 5)).byDevice().single()

        assertTrue(activity.batch.isEmpty())
        assertEquals(0f, activity.batchFraction)
        assertNull(activity.batchPosition)
        assertNull(activity.running)
    }

    @Test
    fun unknownSizeLeavesTheRunningFractionOut() {
        val activity = listOf(item(0, "A", TransferStatus.Running(TransferProgress(50, 0), 10), queuedAt = 1)).byDevice().single()

        assertNull(activity.runningFraction)
        assertEquals(0f, activity.batchFraction)
    }
}
