package com.accord.hhtransfer.client.data.usb.protocol

import com.accord.hhtransfer.client.domain.model.battery.BatteryReport
import com.accord.hhtransfer.client.domain.model.deviceinfo.BatteryHealth
import com.accord.hhtransfer.client.domain.model.deviceinfo.BatteryInfo
import com.accord.hhtransfer.client.domain.model.deviceinfo.BatteryStatus
import com.accord.hhtransfer.client.domain.model.deviceinfo.PowerSource
import java.nio.ByteBuffer
import kotlin.test.Test
import kotlin.test.assertEquals

class BatteryReportCommandCodecTest {

    private fun report(currentMa: Int?) = BatteryReport(
        summary = BatteryInfo(78, BatteryStatus.Charging, PowerSource.Usb, BatteryHealth.Good, 10_000),
        temperatureDeciC = 312, voltageMv = 4_105, currentMa = currentMa, averageCurrentMa = null,
        fullChargeMah = 9_400, remainingChargeMah = 7_300, secondsToFull = 3_600, secondsToEmpty = null,
        emptyVoltageMv = 3_300, processorTemperatureDeciC = 450,
        serviceStatus = "Charging", serviceHealth = null,
    )

    @Test
    fun everyFieldGoesInOrderWithUnknownsMarked() {
        val buffer = ByteBuffer.wrap(BatteryReportCommandCodec.encode(report(currentMa = -850)))
        assertEquals(BatteryReportCommandCodec.VERSION, buffer.get())
        assertEquals(78, buffer.int)
        assertEquals(BatteryStatus.Charging.ordinal, buffer.get().toInt())
        assertEquals(PowerSource.Usb.ordinal, buffer.get().toInt())
        assertEquals(BatteryHealth.Good.ordinal, buffer.get().toInt())
        assertEquals(10_000, buffer.int)
        assertEquals(
            listOf(312, 4_105, -850, Int.MIN_VALUE, 9_400, 7_300, 3_600, Int.MIN_VALUE, 3_300, 450),
            List(10) { buffer.int },
        )
        assertEquals("Charging", ByteArray(buffer.int).also { buffer.get(it) }.toString(Charsets.UTF_8))
        assertEquals(0, buffer.int, "no health word")
        assertEquals(0, buffer.remaining())
    }
}
