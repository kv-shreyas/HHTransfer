package com.accord.hhtransfer.data.repository

import com.accord.hhtransfer.domain.logging.AppLogger
import com.accord.hhtransfer.domain.logging.NoOpLogger
import com.accord.hhtransfer.domain.model.HostError
import com.accord.hhtransfer.domain.model.OsUpdateCheck
import com.accord.hhtransfer.domain.model.OsUpdateOutcome
import com.accord.hhtransfer.domain.model.OsUpdateProgress
import com.accord.hhtransfer.domain.repository.OsUpdateRepository
import java.nio.ByteBuffer
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull

/**
 * The HHTransfer app's OS update commands (its AppCommandIds and OsUpdateCommandCodec):
 *
 * - `0x17` start: request `[4: len][directory]`, answered at once with `[1: start][4: len][message]`;
 *   start 0 started, 1 already running, 2 rejected.
 * - `0x18` status, polled: reply `[1: phase][1: result][1: engineAvailable][4: engineStatus]`
 *   `[4: percent][4: errorCode][4: len][step][4: len][message][4: len][osVersion]`;
 *   phase 0 idle, 1 running, 2 finished; result 0 applied, 1 failed, 2 none.
 * - `0x19` restart: reply `[1: accepted][4: len][message]`, then the phone restarts.
 *
 * A transfer app older than these never answers, which is reported as needing a newer HHTransfer.
 */
class SdkOsUpdateRepository(
    private val logger: AppLogger = NoOpLogger,
    private val client: ClientProvider,
    private val timing: Timing = Timing(),
    private val links: DeviceLinks = DeviceLinks(client, logger),
) : OsUpdateRepository {

    data class Timing(
        val commandTimeoutMs: Long = 8_000,
        val pollIntervalMs: Long = 2_000,
        /** update_engine typically takes 10–20 minutes on a handheld; allow plenty more. */
        val overallTimeoutMs: Long = 60 * 60_000L,
        val missedPollsAllowed: Int = 10,
    )

    override suspend fun check(deviceId: String): Result<OsUpdateCheck> = sdkResult {
        val status = status(deviceId) ?: throw tooOld()
        OsUpdateCheck(
            reachable = status.engineAvailable,
            osVersion = status.osVersion,
            pendingRestart = status.phase == PHASE_FINISHED && status.result == RESULT_APPLIED,
            message = status.message,
        )
    }

    override suspend fun apply(deviceId: String, directory: String, onProgress: (OsUpdateProgress) -> Unit): Result<OsUpdateOutcome> = sdkResult {
        logger.i(TAG, "[$deviceId] >>> 0x17 START_OS_UPDATE $directory")
        val reply = command(deviceId, CMD_START_OS_UPDATE, string(directory), timing.commandTimeoutMs) ?: throw tooOld()
        val buffer = ByteBuffer.wrap(reply)
        val code = buffer.get().toInt()
        val message = buffer.readString()
        logger.i(TAG, "[$deviceId] <<< 0x17 start=$code: $message")
        when (code) {
            START_STARTED -> Unit
            START_BUSY -> logger.w(TAG, "[$deviceId] An OS update is already running on the phone; following it")
            else -> return@sdkResult OsUpdateOutcome(applied = false, rejected = true, message = message, osVersionBefore = "")
        }
        follow(deviceId, onProgress)
    }

    override suspend fun restart(deviceId: String): Result<Unit> = sdkResult {
        logger.i(TAG, "[$deviceId] >>> 0x19 REBOOT")
        val reply = command(deviceId, CMD_REBOOT, ByteArray(0), timing.commandTimeoutMs) ?: throw tooOld()
        val buffer = ByteBuffer.wrap(reply)
        val accepted = buffer.get() == 1.toByte()
        val message = buffer.readString()
        logger.i(TAG, "[$deviceId] <<< 0x19 accepted=$accepted: $message")
        if (!accepted) throw HostError.InvalidInput(message)
    }

    private suspend fun follow(deviceId: String, onProgress: (OsUpdateProgress) -> Unit): OsUpdateOutcome {
        val started = System.currentTimeMillis()
        var missed = 0
        var last: OsUpdateProgress? = null
        while (System.currentTimeMillis() - started < timing.overallTimeoutMs) {
            delay(timing.pollIntervalMs.milliseconds)
            val status = status(deviceId)
            if (status == null) {
                missed++
                logger.w(TAG, "[$deviceId] 0x18 status not answered ($missed/${timing.missedPollsAllowed})")
                if (missed >= timing.missedPollsAllowed) throw HostError.OperationFailed("follow the OS update (the phone stopped answering)")
                continue
            }
            missed = 0
            val progress = OsUpdateProgress(status.percent.coerceIn(0, 100), status.step)
            if (progress != last) {
                if (progress.label != last?.label) logger.i(TAG, "[$deviceId] OS update: ${progress.label} ${progress.percent}%")
                last = progress
                onProgress(progress)
            }
            when (status.phase) {
                PHASE_FINISHED -> {
                    logger.i(TAG, "[$deviceId] <<< 0x18 finished result=${status.result} code=${status.errorCode} after ${(System.currentTimeMillis() - started) / 1000} s: ${status.message}")
                    return OsUpdateOutcome(applied = status.result == RESULT_APPLIED, rejected = false, message = status.message, osVersionBefore = status.osVersion)
                }
                PHASE_IDLE -> throw HostError.OperationFailed("follow the OS update (the phone has no update running; did it restart?)")
            }
        }
        throw HostError.OperationFailed("apply the OS update (it didn't finish in ${timing.overallTimeoutMs / 60_000} minutes)")
    }

    private class Status(
        val phase: Int, val result: Int, val engineAvailable: Boolean, val engineStatus: Int, val percent: Int,
        val errorCode: Int, val step: String, val message: String, val osVersion: String,
    )

    private suspend fun status(deviceId: String): Status? {
        val reply = command(deviceId, CMD_GET_OS_UPDATE_STATUS, ByteArray(0), timing.commandTimeoutMs) ?: return null
        return try {
            val b = ByteBuffer.wrap(reply)
            Status(b.get().toInt(), b.get().toInt(), b.get() == 1.toByte(), b.int, b.int, b.int, b.readString(), b.readString(), b.readString())
        } catch (error: Exception) {
            logger.e(TAG, "[$deviceId] Malformed 0x18 reply (${reply.size} bytes): ${reply.take(64).joinToString(" ") { "%02x".format(it) }}", error)
            throw error
        }
    }

    /** One command at a time on the phone's link; [timeoutMs] counts from when it is this command's turn. */
    private suspend fun command(deviceId: String, id: Byte, payload: ByteArray, timeoutMs: Long): ByteArray? =
        links.exclusive(deviceId, "OS update command 0x%02x".format(id)) {
            withTimeoutOrNull(timeoutMs.milliseconds) {
                val connected = client(deviceId) ?: throw HostError.NotConnected()
                connected.executeCustomCommand(id, payload)
            }
        }

    private fun tooOld() = HostError.InvalidInput(
        "The HHTransfer app on this phone doesn't support OS Update on the Go. Update HHTransfer first (Settings → HHTransfer on the phones).",
    )

    private fun string(value: String): ByteArray {
        val bytes = value.toByteArray(Charsets.UTF_8)
        return ByteBuffer.allocate(4 + bytes.size).putInt(bytes.size).put(bytes).array()
    }

    private fun ByteBuffer.readString(): String {
        val length = int
        if (length <= 0) return ""
        return ByteArray(length).also { get(it) }.toString(Charsets.UTF_8)
    }

    private companion object {
        const val TAG = "SdkOsUpdate"
        const val CMD_START_OS_UPDATE: Byte = 0x17
        const val CMD_GET_OS_UPDATE_STATUS: Byte = 0x18
        const val CMD_REBOOT: Byte = 0x19
        const val START_STARTED = 0
        const val START_BUSY = 1
        const val PHASE_IDLE = 0
        const val PHASE_FINISHED = 2
        const val RESULT_APPLIED = 0
    }
}
