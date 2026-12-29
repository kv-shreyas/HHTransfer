package com.accord.hhtransfer

import com.accord.hhtransfer.domain.model.SmartNavLayout
import com.accord.hhtransfer.domain.model.TransferProgress
import com.accord.hhtransfer.domain.model.TransferRequest
import com.accord.hhtransfer.presentation.common.uiText
import com.accord.hhtransfer.presentation.transfer.TransferCounts
import com.accord.hhtransfer.presentation.transfer.TransferFilter
import com.accord.hhtransfer.presentation.transfer.TransferItem
import com.accord.hhtransfer.presentation.transfer.TransferQuery
import com.accord.hhtransfer.presentation.transfer.TransferStatus
import com.accord.hhtransfer.presentation.transfer.byDevice
import com.accord.hhtransfer.presentation.transfer.matching
import com.accord.hhtransfer.presentation.transfer.shownPath
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.transfer_failed_fallback
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class TransferQueryTest {

    private val root = SmartNavLayout.APP_ROOT

    private fun item(id: Long, device: String, status: TransferStatus, request: TransferRequest = TransferRequest.SendFile("/l/f$id", "$root/maps", "f$id")) =
        TransferItem(id, device, "Device $device", request, status)

    private val failed = TransferStatus.Failed(uiText(Res.string.transfer_failed_fallback))

    private val queue = listOf(
        item(0, "a", TransferStatus.Completed(1_000)),
        item(1, "a", TransferStatus.Running(TransferProgress(5, 10), 100)),
        item(2, "a", TransferStatus.Queued),
        item(3, "b", failed, TransferRequest.SendFile("/l/app.apk", "/sdcard/updateApp", "app.apk")),
        item(4, "a", TransferStatus.Completed(2_000)),
    )

    @Test
    fun eachDeviceListsWhatIsStillToRunFirstThenWhatFinishedNewestFirst() {
        val groups = queue.byDevice().matching(TransferQuery())
        assertEquals(listOf("a", "b"), groups.map { it.activity.deviceId })
        assertEquals(listOf(1L, 2L, 4L, 0L), groups.first().rows.map { it.id })
    }

    @Test
    fun theFilterDeviceAndSearchNarrowTheListAndDevicesWithNothingLeftDrop() {
        val activity = queue.byDevice()
        assertEquals(listOf(1L, 2L), activity.matching(TransferQuery(TransferFilter.Active)).single().rows.map { it.id })
        assertEquals(listOf(3L), activity.matching(TransferQuery(deviceId = "b")).single().rows.map { it.id })
        // Search looks at the path shown and at the device's name.
        assertEquals(listOf(3L), activity.matching(TransferQuery(text = " updateapp ")).single().rows.map { it.id })
        assertEquals(listOf("b"), activity.matching(TransferQuery(text = "device b")).map { it.activity.deviceId })
        assertTrue(activity.matching(TransferQuery(TransferFilter.Finished, deviceId = "b", text = "maps")).isEmpty())
    }

    @Test
    fun countsAreTakenByState() {
        assertEquals(TransferCounts(all = 5, active = 2, finished = 3, sending = 1, queued = 1, completed = 2, failed = 1), TransferCounts.of(queue))
        assertEquals(3, TransferCounts.of(queue).of(TransferFilter.Finished))
    }

    @Test
    fun pathsAreShownFromSmartNavsFolderOrTheSdCardAndWholeElsewhere() {
        assertEquals("maps/raster/Delhi.mbtiles", TransferRequest.SendFile("/l/x", "$root/maps/raster/", "Delhi.mbtiles").shownPath)
        assertEquals("updateApp/app.apk", TransferRequest.SendFile("/l/x", "/sdcard/updateApp", "app.apk").shownPath)
        assertEquals("tracks/t1.atf", TransferRequest.FetchFile("$root/tracks/t1.atf", "/l/t1.atf", "t1.atf").shownPath)
        assertEquals("password", TransferRequest.SendDirectory("/l/password", root, "password").shownPath)
        assertEquals("/storage/emulated/0/DCIM/a.jpg", TransferRequest.FetchFile("/storage/emulated/0/DCIM/a.jpg", "/l/a.jpg", "a.jpg").shownPath)
    }
}
