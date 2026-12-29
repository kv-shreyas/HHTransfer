package com.accord.hhtransfer.presentation.tools

import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.roundToLong

/** SmartNav_V3's BatteryTestViewModel formats. */
object BatteryInfoFormat {
    /** "%.2f V" of millivolts. */
    fun volts(milliVolts: Int): String = "${twoDecimals(milliVolts / 1000.0)} V"

    /** "%.2f A" of milliamps. */
    fun amps(milliAmps: Int): String = "${twoDecimals(milliAmps / 1000.0)} A"

    fun milliampHours(value: Int): String = "$value mAh"

    /** Seconds as minutes, as SmartNav writes them: "90.0 min", "12.5 min". */
    fun minutes(seconds: Int): String = "${(seconds / 60.0).toFloat()} min"

    /** Whole degrees as SmartNav shows the service's ("31 °C"); a tenth where Android's reading has one. */
    fun celsius(value: Double): String {
        val tenths = (value * 10).roundToInt()
        val text = if (tenths % 10 == 0) "${tenths / 10}" else "${tenths / 10.0}"
        return "$text °C"
    }

    private fun twoDecimals(value: Double): String {
        val hundredths = (abs(value) * 100).roundToLong()
        val sign = if (value < 0 && hundredths != 0L) "-" else ""
        return "$sign${hundredths / 100}.${(hundredths % 100).toString().padStart(2, '0')}"
    }
}
