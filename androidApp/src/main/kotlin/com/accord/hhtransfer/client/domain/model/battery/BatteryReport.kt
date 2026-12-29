package com.accord.hhtransfer.client.domain.model.battery

import com.accord.hhtransfer.client.domain.model.deviceinfo.BatteryInfo

/**
 * Everything SmartNav_V3's Battery test shows, for the host's Battery report. Each reading the
 * device couldn't make is null. Units: millivolts, milliamps (negative
 * while discharging), milliamp-hours, tenths of a degree Celsius and seconds.
 */
data class BatteryReport(
    val summary: BatteryInfo,
    val temperatureDeciC: Int?,
    val voltageMv: Int?,
    val currentMa: Int?,
    val averageCurrentMa: Int?,
    val fullChargeMah: Int?,
    val remainingChargeMah: Int?,
    val secondsToFull: Int?,
    val secondsToEmpty: Int?,
    val emptyVoltageMv: Int?,
    val processorTemperatureDeciC: Int?,
    /** The ROM battery service's own words for the status and health, as SmartNav shows them. */
    val serviceStatus: String?,
    val serviceHealth: String?,
)
