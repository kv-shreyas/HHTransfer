package com.accord.hhtransfer.client.data.usb.protocol

import com.accord.hhtransfer.client.domain.model.deviceinfo.BatteryHealth
import com.accord.hhtransfer.client.domain.model.deviceinfo.BatteryInfo
import com.accord.hhtransfer.client.domain.model.deviceinfo.BatteryStatus
import com.accord.hhtransfer.client.domain.model.deviceinfo.DeviceInfo
import com.accord.hhtransfer.client.domain.model.deviceinfo.PowerSource
import com.accord.hhtransfer.client.domain.model.deviceinfo.StorageSpace
import java.nio.ByteBuffer
import kotlin.test.Test
import kotlin.test.assertEquals

class DeviceInfoCommandCodecTest {

    private val battery = BatteryInfo(82, BatteryStatus.Charging, PowerSource.Usb, BatteryHealth.Good, 10_000)

    /** Skips the four strings and the battery, which come first and are unchanged. */
    private fun ByteBuffer.skipToStorage(): ByteBuffer = apply {
        repeat(4) { position(position() + int) }
        position(position() + 4 + 3 + 4)
    }

    @Test
    fun theFreeAndTotalSpaceGoAtTheEndSoOlderHostsStillReadTheRest() {
        val bytes = DeviceInfoCommandCodec.encode(DeviceInfo("3.1.0", "SN", "4.0.7", "S1", battery, StorageSpace(12_000_000_000, 64_000_000_000)))
        val buffer = ByteBuffer.wrap(bytes).skipToStorage()
        assertEquals(12_000_000_000, buffer.long)
        assertEquals(64_000_000_000, buffer.long)
        assertEquals(0, buffer.remaining())
    }

    @Test
    fun storageThatCouldNotBeReadIsSentAsMinusOne() {
        val buffer = ByteBuffer.wrap(DeviceInfoCommandCodec.encode(DeviceInfo(null, null, null, null, battery))).skipToStorage()
        assertEquals(-1L, buffer.long)
        assertEquals(-1L, buffer.long)
    }
}
