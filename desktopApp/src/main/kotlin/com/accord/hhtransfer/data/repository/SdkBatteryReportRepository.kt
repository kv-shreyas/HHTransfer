package com.accord.hhtransfer.data.repository

import com.accord.hhtransfer.domain.logging.AppLogger
import com.accord.hhtransfer.domain.logging.NoOpLogger
import com.accord.hhtransfer.domain.model.BatteryHealth
import com.accord.hhtransfer.domain.model.BatteryInfo
import com.accord.hhtransfer.domain.model.BatteryReport
import com.accord.hhtransfer.domain.model.BatteryStatus
import com.accord.hhtransfer.domain.model.HostError
import com.accord.hhtransfer.domain.model.PowerSource
import com.accord.hhtransfer.domain.model.ValidationProblem
import com.accord.hhtransfer.domain.repository.BatteryReportRepository
import java.nio.ByteBuffer
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.withTimeoutOrNull

/**
 * The HHTransfer app's `0x1B` battery report command (its AppCommandIds and BatteryReportCommandCodec):
 * no request payload; reply `[1: version][4: batteryPercent][1: status][1: powerSource][1: health]`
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
        logger.d(TAG, "[$deviceId] >>> 0x1B GET_BATTERY_REPORT")
        val reply = links.exclusive(deviceId, "0x1B GET_BATTERY_REPORT") {
            withTimeoutOrNull(TIMEOUT_MS.milliseconds) {
                val device = client(deviceId) ?: throw HostError.NotConnected()
                device.executeCustomCommand(CMD_GET_BATTERY_REPORT, ByteArray(0))
            }
        } ?: run {
            logger.w(TAG, "[$deviceId] 0x1B GET_BATTERY_REPORT: no answer in $TIMEOUT_MS ms; the transfer app is probably too old")
            throw HostError.Invalid(ValidationProblem.DeviceAppTooOldForBatteryReport)
        }
        try {
            decode(reply).also { logger.d(TAG, "[$deviceId] <<< 0x1B ${reply.size} bytes: ${it.summary}") }
        } catch (error: Exception) {
            logger.e(TAG, "[$deviceId] Malformed 0x1B reply (${reply.size} bytes)", error)
            throw error
        }
    }

    internal fun decode(bytes: ByteArray): BatteryReport {
        val buffer = ByteBuffer.wrap(bytes)
        buffer.get() // The version: every version so far starts the same way.
        val summary = BatteryInfo(
            levelPercent = buffer.int.takeIf { it in 0..100 },
            status = BatteryStatus.entries.getOrElse(buffer.get().toInt()) { BatteryStatus.Unknown },
            powerSource = PowerSource.entries.getOrElse(buffer.get().toInt()) { PowerSource.None },
            health = BatteryHealth.entries.getOrElse(buffer.get().toInt()) { BatteryHealth.Unknown },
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
