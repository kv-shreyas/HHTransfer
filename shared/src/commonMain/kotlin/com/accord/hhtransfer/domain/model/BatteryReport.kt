package com.accord.hhtransfer.domain.model

/**
 * A handheld's battery as SmartNav's Battery test shows it. Each reading the device couldn't make
 * is null. Current is negative while discharging.
 */
data class BatteryReport(
    val summary: BatteryInfo,
    val temperatureC: Double?,
    val voltageMv: Int?,
    val currentMa: Int?,
    val averageCurrentMa: Int?,
    val fullChargeMah: Int?,
    val remainingChargeMah: Int?,
    val secondsToFull: Int?,
    val secondsToEmpty: Int?,
    val emptyVoltageMv: Int?,
    val processorTemperatureC: Double?,
    /** The ROM battery service's own words for the status and health, where it has them. */
    val serviceStatus: String?,
    val serviceHealth: String?,
) {
    /** Too low to start an update or a long transfer on. */
    val isLow: Boolean get() = summary.levelPercent?.let { it < LOW_PERCENT } == true

    /** Android, or the ROM's battery service, says the battery isn't well. */
    val needsAttention: Boolean
        get() = summary.health !in setOf(BatteryHealth.Good, BatteryHealth.Unknown) ||
            serviceHealth?.let { !it.equals("Good", ignoreCase = true) && it.isNotBlank() } == true

    companion object {
        /** SmartNav's own floor for updates is 15%. */
        const val LOW_PERCENT = 15
    }
}
