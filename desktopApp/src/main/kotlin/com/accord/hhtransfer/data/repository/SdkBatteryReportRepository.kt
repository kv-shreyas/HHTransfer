package com.accord.hhtransfer.data.repository

import com.accord.hhtransfer.domain.logging.AppLogger
import com.accord.hhtransfer.domain.logging.NoOpLogger
import com.accord.hhtransfer.domain.model.BatteryHealth
import com.accord.hhtransfer.domain.model.BatteryInfo
import com.accord.hhtransfer.domain.model.BatteryReport
import com.accord.hhtransfer.domain.model.BatteryStatus
import com.accord.hhtransfer.domain.model.ValidationProblem
import com.accord.hhtransfer.domain.repository.BatteryReportRepository
import java.nio.ByteBuffer

/**
 * The HHTransfer app's `0x1B` battery report command (its AppCommandIds and BatteryReportCommandCodec):
 * no request payload; reply `[1: version][4: batteryPercent][1: status][1: unused][1: health]`
 * `[4: capacityMah]`, ten readings of 4 bytes (temperature in tenths of °C, voltage mV, current mA,
 * average current mA, full charge mAh, remaining charge mAh, seconds to full, seconds to empty, empty
 * voltage mV, processor temperature in tenths of °C; Int.MIN_VALUE where unknown), the battery
 * service's status and health words (`[4: len][utf-8]`).
 */
class SdkBatteryReportRepository(
    private val logger: AppLogger = NoOpLogger,
    private val client: ClientProvider,
    private val links: DeviceLinks = DeviceLinks(client, logger),
) : BatteryReportRepository {

    override suspend fun report(deviceId: String): Result<BatteryReport> = sdkResult {
        links.appCommand(
            client, logger, TAG, deviceId, CMD_GET_BATTERY_REPORT, "0x1B GET_BATTERY_REPORT", TIMEOUT_MS,
            ValidationProblem.DeviceAppTooOldForBatteryReport, ::decode,
        )
    }

    internal fun decode(bytes: ByteArray): BatteryReport {
        val buffer = ByteBuffer.wrap(bytes)
        buffer.get() // The version: every version so far starts the same way.
        val percent = buffer.int
        val statusOrdinal = buffer.get().toInt()
        buffer.get() // Unused: was the power source.
        val healthOrdinal = buffer.get().toInt()
        val summary = BatteryInfo(
            levelPercent = percent.takeIf { it in 0..100 },
            status = BatteryStatus.entries.getOrElse(statusOrdinal) { BatteryStatus.Unknown },
            health = BatteryHealth.entries.getOrElse(healthOrdinal) { BatteryHealth.Unknown },
            capacityMah = buffer.int.takeIf { it > 0 },
        )
        val readings = List(READINGS) { buffer.int.takeIf { it != UNKNOWN } }
        val status = buffer.readString()
        val health = buffer.readString()
        return BatteryReport(
            summary = summary,
            temperatureC = readings[0]?.div(10.0),
            voltageMv = readings[1],
            currentMa = readings[2],
            averageCurrentMa = readings[3],
            fullChargeMah = readings[4],
            remainingChargeMah = readings[5],
            secondsToFull = readings[6],
            secondsToEmpty = readings[7],
            emptyVoltageMv = readings[8],
            processorTemperatureC = readings[9]?.div(10.0),
            serviceStatus = status.ifBlank { null },
            serviceHealth = health.ifBlank { null },
        )
    }

    private fun ByteBuffer.readString(): String {
        val length = int
        if (length <= 0) return ""
        return ByteArray(length).also { get(it) }.toString(Charsets.UTF_8)
    }

    private companion object {
        const val TAG = "SdkBatteryReport"
        const val CMD_GET_BATTERY_REPORT: Byte = 0x1B
        const val READINGS = 10
        const val UNKNOWN = Int.MIN_VALUE

        /** Reading the battery is quick; a transfer app that doesn't know the command never answers. */
        const val TIMEOUT_MS = 8_000L
    }
}
