package com.accord.hhtransfer.data.repository

import com.accord.hhtransfer.domain.logging.AppLogger
import com.accord.hhtransfer.domain.logging.NoOpLogger
import com.accord.hhtransfer.domain.model.BatteryHealth
import com.accord.hhtransfer.domain.model.BatteryInfo
import com.accord.hhtransfer.domain.model.BatteryStatus
import com.accord.hhtransfer.domain.model.DeviceInfo
import com.accord.hhtransfer.domain.model.HostError
import com.accord.hhtransfer.domain.model.PowerSource
import com.accord.hhtransfer.domain.model.StorageSpace
import com.accord.hhtransfer.domain.model.ValidationProblem
import com.accord.hhtransfer.domain.repository.DeviceInfoRepository
import java.nio.ByteBuffer
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.withTimeoutOrNull

/**
 * The HHTransfer app's `0x1A` device info command (its AppCommandIds and DeviceInfoCommandCodec):
 * no request payload; reply `[4: len][smartNavVersion][4: len][osVersion][4: len][firmwareVersion]`
 * `[4: len][serialNumber][4: batteryPercent][1: status][1: powerSource][1: health][4: capacityMah]`
 * `[8: freeBytes][8: totalBytes]`, where an empty string or -1 is a value the device couldn't read.
 * An older transfer app stops after the battery, so the storage is read only when it is there.
 */
class SdkDeviceInfoRepository(
    private val logger: AppLogger = NoOpLogger,
    private val client: ClientProvider,
    private val links: DeviceLinks = DeviceLinks(client, logger),
) : DeviceInfoRepository {

    override suspend fun deviceInfo(deviceId: String): Result<DeviceInfo> = sdkResult {
        logger.d(TAG, "[$deviceId] >>> 0x1A GET_DEVICE_INFO (timeout $TIMEOUT_MS ms)")
        val started = System.currentTimeMillis()
        val reply = links.exclusive(deviceId, "0x1A GET_DEVICE_INFO") {
            withTimeoutOrNull(TIMEOUT_MS.milliseconds) {
                val device = client(deviceId) ?: throw HostError.NotConnected()
                device.executeCustomCommand(CMD_GET_DEVICE_INFO, ByteArray(0))
            }
        } ?: run {
            logger.w(TAG, "[$deviceId] 0x1A GET_DEVICE_INFO: no answer in $TIMEOUT_MS ms; the transfer app is probably too old")
            throw HostError.Invalid(ValidationProblem.DeviceAppTooOldForDeviceInfo)
        }
        try {
            decode(ByteBuffer.wrap(reply)).also {
                logger.d(TAG, "[$deviceId] <<< 0x1A ${reply.size} bytes in ${System.currentTimeMillis() - started} ms: $it")
            }
        } catch (error: Exception) {
            logger.e(TAG, "[$deviceId] Malformed 0x1A reply (${reply.size} bytes)", error)
            throw error
        }
    }

    private fun decode(buffer: ByteBuffer): DeviceInfo {
        val smartNav = buffer.readString()
        val os = buffer.readString()
        val firmware = buffer.readString()
        val serial = buffer.readString()
        val battery = BatteryInfo(
            levelPercent = buffer.int.takeIf { it in 0..100 },
            status = BatteryStatus.entries.getOrElse(buffer.get().toInt()) { BatteryStatus.Unknown },
            powerSource = PowerSource.entries.getOrElse(buffer.get().toInt()) { PowerSource.None },
            health = BatteryHealth.entries.getOrElse(buffer.get().toInt()) { BatteryHealth.Unknown },
            capacityMah = buffer.int.takeIf { it > 0 },
        )
        val storage = if (buffer.remaining() >= 16) {
            val free = buffer.long
            val total = buffer.long
            StorageSpace(free, total).takeIf { free >= 0 && total > 0 }
        } else {
            null
        }
        return DeviceInfo(smartNav.ifBlank { null }, os.ifBlank { null }, firmware.ifBlank { null }, serial.ifBlank { null }, battery, storage)
    }

    private fun ByteBuffer.readString(): String {
        val length = int
        if (length <= 0) return ""
        return ByteArray(length).also { get(it) }.toString(Charsets.UTF_8)
    }

    private companion object {
        const val TAG = "SdkDeviceInfo"
        const val CMD_GET_DEVICE_INFO: Byte = 0x1A

        /** The device waits up to 2 s for the receiver; a transfer app that doesn't know the command never answers. */
        const val TIMEOUT_MS = 8_000L
    }
}
