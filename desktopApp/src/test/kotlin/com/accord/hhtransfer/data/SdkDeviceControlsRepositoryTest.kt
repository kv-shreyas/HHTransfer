package com.accord.hhtransfer.data

import com.accord.hhtransfer.data.repository.SdkDeviceControlsRepository
import com.accord.hhtransfer.domain.model.DeviceControl
import com.accord.hhtransfer.domain.model.DeviceControls
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class SdkDeviceControlsRepositoryTest {

    private val repository = SdkDeviceControlsRepository(client = { null })

    @Test
    fun theDevicesReplyReadsBackWithAnUnknownAsNull() {
        assertEquals(DeviceControls(kioskEnabled = true, usbDebuggingEnabled = false), repository.decode(byteArrayOf(1, 1, 0)))
        assertEquals(DeviceControls(kioskEnabled = null, usbDebuggingEnabled = true), repository.decode(byteArrayOf(1, 2, 1)))
        assertFailsWith<IllegalArgumentException> { repository.decode(byteArrayOf(1, 1)) }
    }

    @Test
    fun theAppScreenReplyIsWhetherItWasDone() {
        assertEquals(true, repository.decodeDone(byteArrayOf(1)))
        assertEquals(false, repository.decodeDone(byteArrayOf(0)))
        assertFailsWith<IllegalArgumentException> { repository.decodeDone(ByteArray(0)) }
    }

    @Test
    fun aChangeIsSentAsTheControlThenOnOrOff() {
        assertContentEquals(byteArrayOf(0, 1), repository.request(DeviceControl.Kiosk, enabled = true))
        assertContentEquals(byteArrayOf(1, 0), repository.request(DeviceControl.UsbDebugging, enabled = false))
    }
}
