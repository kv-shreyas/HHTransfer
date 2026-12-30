package com.accord.hhtransfer.client.data.usb.protocol

import com.accord.hhtransfer.client.domain.model.battery.BatteryReport
import java.nio.ByteBuffer

/**
 * The reply to [AppCommandIds.CMD_GET_BATTERY_REPORT]:
 * `[1: version][4: batteryPercent][1: status][1: unused][1: health][4: capacityMah]`
 * `[4: temperatureDeciC][4: voltageMv][4: currentMa][4: averageCurrentMa][4: fullChargeMah]`
 * `[4: remainingChargeMah][4: secondsToFull][4: secondsToEmpty][4: emptyVoltageMv][4: processorTemperatureDeciC]`
 * `[4: len][serviceStatus][4: len][serviceHealth]`.
 * [UNKNOWN] is a reading the device couldn't make (current can be negative, so not -1); an empty
 * string is a word it hasn't. The summary's fields are as [DeviceInfoCommandCodec]'s. Fields are only
 * ever added at the end, behind a higher [VERSION].
 */
object BatteryReportCommandCodec {

    const val VERSION: Byte = 1
    const val UNKNOWN = Int.MIN_VALUE

    fun encode(report: BatteryReport): ByteArray {
        val words = listOf(report.serviceStatus, report.serviceHealth).map { it.orEmpty().toByteArray(Charsets.UTF_8) }
        val readings = with(report) {
            listOf(
                temperatureDeciC, voltageMv, currentMa, averageCurrentMa, fullChargeMah,
                remainingChargeMah, secondsToFull, secondsToEmpty, emptyVoltageMv, processorTemperatureDeciC,
            )
        }
        val size = 1 + 4 + 3 + 4 + readings.size * 4 + words.sumOf { 4 + it.size }
        val buffer = ByteBuffer.allocate(size)
        buffer.put(VERSION)
        with(report.summary) {
            buffer.putInt(levelPercent ?: -1)
            buffer.put(status.ordinal.toByte())
            buffer.put(DeviceInfoCommandCodec.NO_POWER_SOURCE) // Unused, as in DeviceInfoCommandCodec.
            buffer.put(health.ordinal.toByte())
            buffer.putInt(capacityMah ?: -1)
        }
        readings.forEach { buffer.putInt(it ?: UNKNOWN) }
        words.forEach { buffer.putInt(it.size).put(it) }
        return buffer.array()
    }
}
