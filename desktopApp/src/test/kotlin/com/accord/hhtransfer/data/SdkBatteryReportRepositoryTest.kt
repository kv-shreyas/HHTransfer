package com.accord.hhtransfer.data

import com.accord.hhtransfer.data.repository.SdkBatteryReportRepository
import com.accord.hhtransfer.domain.model.BatteryHealth
import com.accord.hhtransfer.domain.model.BatteryStatus
import com.accord.hhtransfer.domain.model.PowerSource
import java.nio.ByteBuffer
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class SdkBatteryReportRepositoryTest {

    /** As the device's BatteryReportCommandCodec writes it. */
    private fun reply(status: String, health: String): ByteArray {
        val words = listOf(status, health).map { it.toByteArray(Charsets.UTF_8) }
        val buffer = ByteBuffer.allocate(1 + 4 + 3 + 4 + 40 + words.sumOf { 4 + it.size })
        buffer.put(1).putInt(78).put(1).put(2).put(1).putInt(10_000)
        listOf(312, 4_105, -850, Int.MIN_VALUE, 9_400, 7_300, 3_600, Int.MIN_VALUE, 3_300, 450).forEach { buffer.putInt(it) }
        words.forEach { buffer.putInt(it.size).put(it) }
        return buffer.array()
    }

    @Test
    fun theDevicesReplyReadsBackWithUnknownsAsNull() {
        val report = SdkBatteryReportRepository(client = { null }).decode(reply("Charging", ""))

        assertEquals(78, report.summary.levelPercent)
        assertEquals(BatteryStatus.Charging, report.summary.status)
        assertEquals(PowerSource.Usb, report.summary.powerSource)
        assertEquals(BatteryHealth.Good, report.summary.health)
        assertEquals(10_000, report.summary.capacityMah)
        assertEquals(31.2, report.temperatureC)
        assertEquals(4_105, report.voltageMv)
        assertEquals(-850, report.currentMa)
        assertNull(report.averageCurrentMa)
        assertEquals(9_400, report.fullChargeMah)
        assertEquals(7_300, report.remainingChargeMah)
        assertEquals(3_600, report.secondsToFull)
        assertNull(report.secondsToEmpty)
        assertEquals(3_300, report.emptyVoltageMv)
        assertEquals(45.0, report.processorTemperatureC)
        assertEquals("Charging", report.serviceStatus)
        assertNull(report.serviceHealth)
    }
}
