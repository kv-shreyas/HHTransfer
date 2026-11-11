package com.accord.hhtransfer.data.repository

import com.accord.hhtransfer.domain.logging.AppLogger
import com.accord.hhtransfer.domain.logging.NoOpLogger
import com.accord.hhtransfer.domain.model.FirmwareOutcome
import com.accord.hhtransfer.domain.model.HostError
import com.accord.hhtransfer.domain.repository.FirmwareUpdateRepository
import java.nio.ByteBuffer
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.withTimeoutOrNull

/**
 * The SecureQT transfer app's firmware command (its AppCommandIds and FirmwareCommandCodec):
 * `0x14`, request `[4: len][firmwarePath]`, reply `[1: result][4: len][message][4: len][version]`
 * once the update has finished. Result 0 updated, 1 rejected (not attempted), 2 failed.
 */
class SdkFirmwareUpdateRepository(
    private val logger: AppLogger = NoOpLogger,
    private val client: ClientProvider,
) : FirmwareUpdateRepository {

    override suspend fun updateFirmware(deviceId: String, firmwarePath: String): Result<FirmwareOutcome> = sdkResult {
        val path = firmwarePath.toByteArray(Charsets.UTF_8)
        val request = ByteBuffer.allocate(4 + path.size).putInt(path.size).put(path).array()
        // The phone answers once the receiver is done: SmartNav's protocol allows 3 minutes and the
        // phone gives up at 4. Waiting longer means its answer is never left unread.
        logger.i(TAG, "[$deviceId] >>> 0x14 UPDATE_FIRMWARE $firmwarePath (timeout ${TIMEOUT_MS / 60_000} min)")
        val started = System.currentTimeMillis()
        val reply = withTimeoutOrNull(TIMEOUT_MS.milliseconds) {
            val connected = client(deviceId) ?: run {
                logger.w(TAG, "[$deviceId] not connected")
                throw HostError.NotConnected()
            }
            connected.executeCustomCommand(CMD_UPDATE_FIRMWARE, request)
        } ?: run {
            logger.e(TAG, "[$deviceId] 0x14 UPDATE_FIRMWARE: no answer from the phone in ${TIMEOUT_MS / 60_000} min")
            throw HostError.OperationFailed("update the receiver firmware (no answer from the phone)")
        }
        try {
            val buffer = ByteBuffer.wrap(reply)
            val result = buffer.get().toInt()
            FirmwareOutcome(updated = result == 0, rejected = result == 1, message = buffer.readString(), firmwareVersion = buffer.readString()).also {
                val name = when (result) { 0 -> "UPDATED"; 1 -> "REJECTED"; else -> "FAILED" }
                logger.i(
                    TAG,
                    "[$deviceId] <<< 0x14 result=$result ($name) in ${(System.currentTimeMillis() - started) / 1000.0} s, " +
                        "version '${it.firmwareVersion}': ${it.message}",
                )
            }
        } catch (error: Exception) {
            val hex = reply.take(64).joinToString(" ") { "%02x".format(it) }
            logger.e(TAG, "[$deviceId] Malformed 0x14 reply (${reply.size} bytes): $hex", error)
            throw error
        }
    }

    private fun ByteBuffer.readString(): String {
        val length = int
        if (length <= 0) return ""
        return ByteArray(length).also { get(it) }.toString(Charsets.UTF_8)
    }

    private companion object {
        const val TAG = "SdkFirmwareUpdate"
        const val CMD_UPDATE_FIRMWARE: Byte = 0x14
        const val TIMEOUT_MS = 7 * 60_000L
    }
}
