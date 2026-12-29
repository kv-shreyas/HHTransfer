package com.accord.hhtransfer.domain.model

/**
 * Battery reports as CSV: a row per device with every reading, blank where a reading wasn't made.
 */
object BatteryReportCsv {

    fun write(reports: List<NamedBatteryReport>): String = buildString {
        appendLine(
            row(
                "Device", "Read at (epoch ms)", "Charge (%)", "Status", "Power source", "Health", "Rated capacity (mAh)",
                "Full charge (mAh)", "Remaining charge (mAh)", "Temperature (°C)", "Voltage (mV)", "Current (mA)",
                "Average current (mA)", "Time to full (s)", "Time to empty (s)", "Empty voltage (mV)", "Processor temperature (°C)",
                "Service status", "Service health",
            ),
        )
        reports.forEach { (name, readAt, report) ->
            with(report) {
                appendLine(
                    row(
                        name, readAt, summary.levelPercent, summary.status.name, summary.powerSource.name, summary.health.name, summary.capacityMah,
                        fullChargeMah, remainingChargeMah, temperatureC, voltageMv, currentMa,
                        averageCurrentMa, secondsToFull, secondsToEmpty, emptyVoltageMv, processorTemperatureC,
                        serviceStatus, serviceHealth,
                    ),
                )
            }
        }
    }

    /** Values joined by commas, quoted where they hold a comma, quote or line break. */
    private fun row(vararg values: Any?): String = values.joinToString(",") { value ->
        val text = value?.toString().orEmpty()
        if (text.any { it == ',' || it == '"' || it == '\n' || it == '\r' }) "\"" + text.replace("\"", "\"\"") + "\"" else text
    }
}
