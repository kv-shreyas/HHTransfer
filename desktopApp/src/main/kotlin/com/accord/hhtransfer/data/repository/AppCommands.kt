package com.accord.hhtransfer.data.repository

import com.accord.hhtransfer.domain.logging.AppLogger
import com.accord.hhtransfer.domain.model.HostError
import com.accord.hhtransfer.domain.model.ValidationProblem
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Sends one of the HHTransfer app's own commands ([commandId], called [name] in the log) to [deviceId]
 * with [payload] (none by default), on the device's link alone, and [decode]s the reply. A device that doesn't answer
 * in [timeoutMs] has a transfer app too old for the command: [tooOld]. A reply that doesn't decode is
 * logged and thrown. A [quiet] command (asked many times a second) leaves its requests and replies out
 * of the log; its failures are still logged.
 */
internal suspend fun <T> DeviceLinks.appCommand(
    client: ClientProvider,
    logger: AppLogger,
    tag: String,
    deviceId: String,
    commandId: Byte,
    name: String,
    timeoutMs: Long,
    tooOld: ValidationProblem,
    decode: (ByteArray) -> T,
    payload: ByteArray = ByteArray(0),
    quiet: Boolean = false,
): T {
    if (!quiet) logger.d(tag, "[$deviceId] >>> $name")
    val reply = exclusive(deviceId, name, quiet) {
        withTimeoutOrNull(timeoutMs.milliseconds) {
            val device = client(deviceId) ?: throw HostError.NotConnected()
            device.executeCustomCommand(commandId, payload)
        }
    } ?: run {
        logger.w(tag, "[$deviceId] $name: no answer in $timeoutMs ms; the transfer app is probably too old")
        throw HostError.Invalid(tooOld)
    }
    return try {
        decode(reply).also { if (!quiet) logger.d(tag, "[$deviceId] <<< $name ${reply.size} bytes: $it") }
    } catch (error: Exception) {
        logger.e(tag, "[$deviceId] Malformed $name reply (${reply.size} bytes)", error)
        throw error
    }
}
