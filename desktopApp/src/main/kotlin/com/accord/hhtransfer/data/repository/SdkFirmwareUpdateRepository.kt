package com.accord.hhtransfer.data.repository

import com.accord.hhtransfer.domain.logging.AppLogger
import com.accord.hhtransfer.domain.logging.NoOpLogger
import com.accord.hhtransfer.domain.model.FirmwareOutcome
import com.accord.hhtransfer.domain.model.FirmwareProgress
import com.accord.hhtransfer.domain.model.HostError
import com.accord.hhtransfer.domain.repository.FirmwareUpdateRepository
import java.nio.ByteBuffer
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull

/**
 * The HHTransfer app's firmware commands (its AppCommandIds and FirmwareCommandCodec).
 *
 * With progress (current transfer app):
 * - `0x15` start: request `[4: len][firmwarePath]`, answered at once with `[1: start][4: len][message]`;
 *   start 0 started, 1 already running, 2 rejected.
 * - `0x16` status, polled while it runs: reply
 *   `[1: phase][1: result][4: percent][4: len][step][4: len][message][4: len][version]`;
 *   phase 0 idle, 1 running, 2 finished; result as below.
 *
 * Without (older transfer app, which never answers 0x15):
 * - `0x14`: request `[4: len][firmwarePath]`, reply `[1: result][4: len][message][4: len][version]` once
 *   the update has finished.
 *
 * Result 0 updated, 1 rejected (not attempted), 2 failed.
 */
class SdkFirmwareUpdateRepository(
    private val logger: AppLogger = NoOpLogger,
    private val client: ClientProvider,
    private val timing: Timing = Timing(),
    private val links: DeviceLinks = DeviceLinks(client, logger),
) : FirmwareUpdateRepository {

    /** How long to wait for the device; tests shorten these. */
    data class Timing(
        /** A transfer app that knows a command answers at once; an older one never answers. */
        val commandTimeoutMs: Long = 8_000,
        val pollIntervalMs: Long = 1_000,
        /** SmartNav's protocol allows 3 minutes and the device gives up at 4; the file check and SmartNav restart come on top. */
        val overallTimeoutMs: Long = 7 * 60_000L,
        /** Polls in a row the device may miss before the update is given up on. */
        val missedPollsAllowed: Int = 5,
    )

    override suspend fun updateFirmware(deviceId: String, firmwarePath: String, onProgress: (FirmwareProgress) -> Unit): Result<FirmwareOutcome> = sdkResult {
        val request = string(firmwarePath)
        logger.i(TAG, "[$deviceId] >>> 0x15 START_FIRMWARE_UPDATE $firmwarePath")
        val start = command(deviceId, CMD_START_FIRMWARE_UPDATE, request, timing.commandTimeoutMs)
        if (start == null) {
            logger.w(TAG, "[$deviceId] 0x15 not answered in ${timing.commandTimeoutMs} ms: older transfer app, using 0x14 without progress")
            return@sdkResult updateWithoutProgress(deviceId, firmwarePath, request)
        }
        val buffer = ByteBuffer.wrap(start)
        val code = buffer.get().toInt()
        val message = buffer.readString()
        logger.i(TAG, "[$deviceId] <<< 0x15 start=$code: $message")
        when (code) {
            START_STARTED -> Unit
            // Already running (e.g. a second click after a reconnect): follow that one.
            START_BUSY -> logger.w(TAG, "[$deviceId] A firmware update is already running on the device; following it")
            else -> return@sdkResult FirmwareOutcome(updated = false, rejected = true, message = message, firmwareVersion = "")
        }
        follow(deviceId, onProgress)
    }

    /** Polls the device until the update finishes, passing each step and percentage on. */
    private suspend fun follow(deviceId: String, onProgress: (FirmwareProgress) -> Unit): FirmwareOutcome {
        val started = System.currentTimeMillis()
        var missed = 0
        var last: FirmwareProgress? = null
        while (System.currentTimeMillis() - started < timing.overallTimeoutMs) {
            delay(timing.pollIntervalMs)
            val reply = command(deviceId, CMD_GET_FIRMWARE_STATUS, ByteArray(0), timing.commandTimeoutMs)
            if (reply == null) {
                missed++
                logger.w(TAG, "[$deviceId] 0x16 status not answered ($missed/${timing.missedPollsAllowed})")
                if (missed >= timing.missedPollsAllowed) {
                    throw HostError.OperationFailed("follow the receiver firmware update (the device stopped answering)")
                }
                continue
            }
            missed = 0
            val status = decodeStatus(deviceId, reply)
            val progress = FirmwareProgress(status.step, status.percent.coerceIn(0, 100))
            if (progress != last) {
                if (progress.step != last?.step) logger.i(TAG, "[$deviceId] Firmware step ${status.step} ${progress.percent}%")
                last = progress
                onProgress(progress)
            }
            when (status.phase) {
                PHASE_FINISHED -> {
                    val outcome = FirmwareOutcome(status.result == 0, status.result == 1, status.message, status.version)
                    logger.i(
                        TAG,
                        "[$deviceId] <<< 0x16 finished result=${status.result} (${resultName(status.result)}) after " +
                            "${(System.currentTimeMillis() - started) / 1000.0} s, version '${status.version}': ${status.message}",
                    )
                    return outcome
                }
                PHASE_IDLE -> throw HostError.OperationFailed("follow the receiver firmware update (the device has no update running; did it restart?)")
            }
        }
        logger.e(TAG, "[$deviceId] Firmware update didn't finish in ${timing.overallTimeoutMs / 60_000} min (last ${last?.step} ${last?.percent}%)")
        throw HostError.OperationFailed("update the receiver firmware (it didn't finish in ${timing.overallTimeoutMs / 60_000} minutes)")
    }

    /** An older transfer app: one command that answers once the receiver is done. */
    private suspend fun updateWithoutProgress(deviceId: String, firmwarePath: String, request: ByteArray): FirmwareOutcome {
        logger.i(TAG, "[$deviceId] >>> 0x14 UPDATE_FIRMWARE $firmwarePath (timeout ${timing.overallTimeoutMs / 60_000} min)")
        val started = System.currentTimeMillis()
        val reply = command(deviceId, CMD_UPDATE_FIRMWARE, request, timing.overallTimeoutMs) ?: run {
            logger.e(TAG, "[$deviceId] 0x14 UPDATE_FIRMWARE: no answer from the device in ${timing.overallTimeoutMs / 60_000} min")
            throw HostError.OperationFailed("update the receiver firmware (no answer from the device)")
        }
        return decoded(deviceId, "0x14 reply", reply) {
            val buffer = ByteBuffer.wrap(reply)
            val result = buffer.get().toInt()
            FirmwareOutcome(updated = result == 0, rejected = result == 1, message = buffer.readString(), firmwareVersion = buffer.readString()).also {
                logger.i(
                    TAG,
                    "[$deviceId] <<< 0x14 result=$result (${resultName(result)}) in ${(System.currentTimeMillis() - started) / 1000.0} s, " +
                        "version '${it.firmwareVersion}': ${it.message}",
                )
            }
        }
    }

    /** Sends a command and waits up to [timeoutMs] for its answer; null when the device doesn't answer in time. */
    private suspend fun command(deviceId: String, id: Byte, payload: ByteArray, timeoutMs: Long): ByteArray? =
        links.exclusive(deviceId, "firmware command 0x%02x".format(id)) {
            withTimeoutOrNull(timeoutMs.milliseconds) {
                val connected = client(deviceId) ?: run {
                    logger.w(TAG, "[$deviceId] not connected")
                    throw HostError.NotConnected()
                }
                connected.executeCustomCommand(id, payload)
            }
        }

    private class Status(val phase: Int, val result: Int, val percent: Int, val step: String, val message: String, val version: String)

    private fun decodeStatus(deviceId: String, reply: ByteArray): Status = decoded(deviceId, "0x16 reply", reply) {
        val buffer = ByteBuffer.wrap(reply)
        val phase = buffer.get().toInt()
        val result = buffer.get().toInt()
        val percent = buffer.int
        Status(phase, result, percent, buffer.readString(), buffer.readString(), buffer.readString())
    }

    private inline fun <T> decoded(deviceId: String, what: String, reply: ByteArray, decode: () -> T): T = try {
        decode()
    } catch (error: Exception) {
        val hex = reply.take(64).joinToString(" ") { "%02x".format(it) }
        logger.e(TAG, "[$deviceId] Malformed $what (${reply.size} bytes): $hex", error)
        throw error
    }

    private fun string(value: String): ByteArray {
        val bytes = value.toByteArray(Charsets.UTF_8)
        return ByteBuffer.allocate(4 + bytes.size).putInt(bytes.size).put(bytes).array()
    }

    private fun ByteBuffer.readString(): String {
        val length = int
        if (length <= 0) return ""
        return ByteArray(length).also { get(it) }.toString(Charsets.UTF_8)
    }

    private fun resultName(result: Int) = when (result) { 0 -> "UPDATED"; 1 -> "REJECTED"; else -> "FAILED" }

    private companion object {
        const val TAG = "SdkFirmwareUpdate"
        const val CMD_UPDATE_FIRMWARE: Byte = 0x14
        const val CMD_START_FIRMWARE_UPDATE: Byte = 0x15
        const val CMD_GET_FIRMWARE_STATUS: Byte = 0x16
        const val START_STARTED = 0
        const val START_BUSY = 1
        const val PHASE_IDLE = 0
        const val PHASE_FINISHED = 2
    }
}
