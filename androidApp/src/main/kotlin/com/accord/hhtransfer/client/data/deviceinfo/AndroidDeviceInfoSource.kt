package com.accord.hhtransfer.client.data.deviceinfo

import com.accord.hhtransfer.client.data.battery.AndroidBatteryReader
import android.annotation.SuppressLint
import android.content.Context
import android.os.Build
import android.os.Environment
import android.os.StatFs
import com.accord.hhtransfer.client.data.logging.UsbLogger
import com.accord.hhtransfer.client.data.usb.install.SilentPackageInstaller
import com.accord.hhtransfer.client.data.usb.storage.SmartNavStorageResolver
import com.accord.hhtransfer.client.domain.constants.Constants
import com.accord.hhtransfer.client.domain.model.deviceinfo.DeviceInfo
import com.accord.hhtransfer.client.domain.model.deviceinfo.StorageSpace
import com.accord.hhtransfer.client.domain.repo.DeviceInfoSource
import com.accord.hhtransfer.client.firmware.receiver.ReceiverVersionReader
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val TAG = "DeviceInfo"

/**
 * Reads each value the way SmartNav_V3's About screen does, so the host shows the same:
 * - SmartNav's version: its installed package's version name.
 * - OS version: `Build.ID`, cut at `_1p` as SmartNav does.
 * - Serial: the first field of SmartNav's `IMEI/deviceID.txt`, else the hardware serial.
 * - Firmware: asked of the receiver ([ReceiverVersionReader]).
 * - Battery: Android's battery broadcast, and the rated capacity from the power profile ([AndroidBatteryReader]).
 * - Storage: free and total space on the shared storage SmartNav's files are on.
 * Each is read on its own; one that fails is left null.
 */
@Singleton
class AndroidDeviceInfoSource @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val installer: SilentPackageInstaller,
    private val receiver: ReceiverVersionReader,
    private val batteryReader: AndroidBatteryReader,
    private val logger: UsbLogger,
) : DeviceInfoSource {

    override suspend fun read(): DeviceInfo = withContext(Dispatchers.IO) {
        DeviceInfo(
            smartNavVersion = smartNavVersion(),
            osVersion = osVersion(),
            firmwareVersion = runCatching { receiver.read() }.onFailure { logger.w(TAG, "Firmware version read failed", it) }.getOrNull(),
            serialNumber = serialNumber(),
            battery = batteryReader.summary(),
            storage = storage(),
        ).also { logger.i(TAG, "Device info: $it") }
    }

    private fun smartNavVersion(): String? = runCatching {
        installer.packageInfo(Constants.SmartNav.PACKAGE).takeIf { it.installed }?.versionName?.takeIf { it.isNotBlank() }
    }.getOrNull()

    // SmartNav's folder and the update folders are all on the shared storage behind /sdcard.
    @Suppress("DEPRECATION")
    private fun storage(): StorageSpace? = runCatching {
        val stat = StatFs(Environment.getExternalStorageDirectory().path)
        StorageSpace(freeBytes = stat.availableBytes, totalBytes = stat.totalBytes)
    }.onFailure { logger.w(TAG, "Storage space read failed", it) }.getOrNull()

    private fun osVersion(): String? = Build.ID?.substringBefore("_1p")?.takeIf { it.isNotBlank() }

    private fun serialNumber(): String? = smartNavDeviceId() ?: hardwareSerial()

    /** SmartNav_V3 AboutViewModel.readDeviceSerialNumberFromFile. */
    private fun smartNavDeviceId(): String? {
        val text = runCatching {
            SmartNavStorageResolver.openInputStream(context, DEVICE_ID_PATH)?.use { it.readBytes().toString(Charsets.UTF_8) }
                ?: File(DEVICE_ID_PATH).takeIf { it.isFile }?.readText()
        }.onFailure { logger.w(TAG, "Couldn't read $DEVICE_ID_PATH", it) }.getOrNull()
        return text?.substringBefore(',')?.trim()?.takeIf { it.isNotBlank() }
    }

    /** SmartNav_V3 HardwareSerial: needs READ_PRIVILEGED_PHONE_STATE, which the platform key grants. */
    @SuppressLint("HardwareIds", "MissingPermission")
    private fun hardwareSerial(): String? = try {
        Build.getSerial()?.trim()?.takeIf { it.isNotBlank() && it != Build.UNKNOWN }
    } catch (error: SecurityException) {
        logger.w(TAG, "Hardware serial not readable: ${error.message}")
        null
    }

    private companion object {
        val DEVICE_ID_PATH = "${Constants.Storage.EXTERNAL_ROOT}/${Constants.SmartNav.APP_DATA_RELATIVE}/" +
            "${Constants.Storage.FILES_DIR}/${Constants.SmartNav.ROOT_DIR}/IMEI/deviceID.txt"
    }
}
