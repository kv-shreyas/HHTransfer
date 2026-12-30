package com.accord.hhtransfer.data.repository

import com.accord.hhtransfer.domain.logging.AppLogger
import com.accord.hhtransfer.domain.logging.NoOpLogger
import com.accord.hhtransfer.domain.model.BatteryHealth
import com.accord.hhtransfer.domain.model.BatteryInfo
import com.accord.hhtransfer.domain.model.BatteryStatus
import com.accord.hhtransfer.domain.model.DeviceInfo
import com.accord.hhtransfer.domain.model.StorageSpace
import com.accord.hhtransfer.domain.model.ValidationProblem
import com.accord.hhtransfer.domain.repository.DeviceInfoRepository
import java.nio.ByteBuffer

/**
 * The HHTransfer app's `0x1A` device info command (its AppCommandIds and DeviceInfoCommandCodec):
 * no request payload; reply `[4: len][smartNavVersion][4: len][osVersion][4: len][firmwareVersion]`
 * `[4: len][serialNumber][4: batteryPercent][1: status][1: unused][1: health][4: capacityMah]`
 * `[8: freeBytes][8: totalBytes]`, where an empty string or -1 is a value the device couldn't read.
 * An older transfer app stops after the battery, so the storage is read only when it is there.
 */
class SdkDeviceInfoRepository(
    private val logger: AppLogger = NoOpLogger,
    private val client: ClientProvider,
    private val links: DeviceLinks = DeviceLinks(client, logger),
) : DeviceInfoRepository {

    override suspend fun deviceInfo(deviceId: String): Result<DeviceInfo> = sdkResult {
        links.appCommand(
            client, logger, TAG, deviceId, CMD_GET_DEVICE_INFO, "0x1A GET_DEVICE_INFO", TIMEOUT_MS,
            ValidationProblem.DeviceAppTooOldForDeviceInfo, decode = { decode(ByteBuffer.wrap(it)) },
        )
    }

    private fun decode(buffer: ByteBuffer): DeviceInfo {
        val smartNav = buffer.readString()
        val os = buffer.readString()
        val firmware = buffer.readString()
        val serial = buffer.readString()
        val percent = buffer.int
        val statusOrdinal = buffer.get().toInt()
        buffer.get() // Unused: was the power source.
        val healthOrdinal = buffer.get().toInt()
        val battery = BatteryInfo(
            levelPercent = percent.takeIf { it in 0..100 },
            status = BatteryStatus.entries.getOrElse(statusOrdinal) { BatteryStatus.Unknown },
            health = BatteryHealth.entries.getOrElse(healthOrdinal) { BatteryHealth.Unknown },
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
