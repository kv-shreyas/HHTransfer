package com.accord.hhtransfer.client.data.deviceinfo

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import com.accord.hhtransfer.client.data.logging.UsbLogger
import com.accord.hhtransfer.client.data.usb.install.SilentPackageInstaller
import com.accord.hhtransfer.client.data.usb.storage.SmartNavStorageResolver
import com.accord.hhtransfer.client.domain.constants.Constants
import com.accord.hhtransfer.client.domain.model.deviceinfo.BatteryHealth
import com.accord.hhtransfer.client.domain.model.deviceinfo.BatteryInfo
import com.accord.hhtransfer.client.domain.model.deviceinfo.BatteryStatus
import com.accord.hhtransfer.client.domain.model.deviceinfo.DeviceInfo
import com.accord.hhtransfer.client.domain.model.deviceinfo.PowerSource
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
 * - Battery: Android's battery broadcast, and the rated capacity from the power profile.
 * - Storage: free and total space on the shared storage SmartNav's files are on.
 * Each is read on its own; one that fails is left null.
 */
@Singleton
class AndroidDeviceInfoSource @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val installer: SilentPackageInstaller,
    private val receiver: ReceiverVersionReader,
    private val logger: UsbLogger,
) : DeviceInfoSource {

    override suspend fun read(): DeviceInfo = withContext(Dispatchers.IO) {
        DeviceInfo(
            smartNavVersion = smartNavVersion(),
            osVersion = osVersion(),
            firmwareVersion = runCatching { receiver.read() }.onFailure { logger.w(TAG, "Firmware version read failed", it) }.getOrNull(),
            serialNumber = serialNumber(),
            battery = battery(),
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

    private fun battery(): BatteryInfo {
        val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
        val percent = if (level >= 0 && scale > 0) level * 100 / scale else
            (context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager)
                ?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)?.takeIf { it in 0..100 }
        return BatteryInfo(
            levelPercent = percent?.coerceIn(0, 100),
            status = when (intent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1)) {
                BatteryManager.BATTERY_STATUS_CHARGING -> BatteryStatus.Charging
                BatteryManager.BATTERY_STATUS_DISCHARGING -> BatteryStatus.Discharging
                BatteryManager.BATTERY_STATUS_NOT_CHARGING -> BatteryStatus.NotCharging
                BatteryManager.BATTERY_STATUS_FULL -> BatteryStatus.Full
                else -> BatteryStatus.Unknown
            },
            powerSource = when (intent?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0)) {
                BatteryManager.BATTERY_PLUGGED_AC -> PowerSource.Ac
                BatteryManager.BATTERY_PLUGGED_USB -> PowerSource.Usb
                BatteryManager.BATTERY_PLUGGED_WIRELESS -> PowerSource.Wireless
                BATTERY_PLUGGED_DOCK -> PowerSource.Dock
                else -> PowerSource.None
            },
            health = when (intent?.getIntExtra(BatteryManager.EXTRA_HEALTH, -1)) {
                BatteryManager.BATTERY_HEALTH_GOOD -> BatteryHealth.Good
                BatteryManager.BATTERY_HEALTH_OVERHEAT -> BatteryHealth.Overheat
                BatteryManager.BATTERY_HEALTH_DEAD -> BatteryHealth.Dead
                BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE -> BatteryHealth.OverVoltage
                BatteryManager.BATTERY_HEALTH_UNSPECIFIED_FAILURE -> BatteryHealth.Failure
                BatteryManager.BATTERY_HEALTH_COLD -> BatteryHealth.Cold
                else -> BatteryHealth.Unknown
            },
            capacityMah = ratedCapacityMah(),
        )
    }

    /** The rated capacity from the ROM's power profile (hidden API; the platform key lets it through). */
    @SuppressLint("PrivateApi")
    private fun ratedCapacityMah(): Int? = runCatching {
        val profile = Class.forName("com.android.internal.os.PowerProfile").getConstructor(Context::class.java).newInstance(context)
        (profile.javaClass.getMethod("getBatteryCapacity").invoke(profile) as Double).toInt()
    }.onFailure { logger.w(TAG, "Battery capacity unavailable: ${it.message}") }.getOrNull()?.takeIf { it > 0 }

    private companion object {
        /** BatteryManager.BATTERY_PLUGGED_DOCK, added in API 33. */
        const val BATTERY_PLUGGED_DOCK = 8

        val DEVICE_ID_PATH = "${Constants.Storage.EXTERNAL_ROOT}/${Constants.SmartNav.APP_DATA_RELATIVE}/" +
            "${Constants.Storage.FILES_DIR}/${Constants.SmartNav.ROOT_DIR}/IMEI/deviceID.txt"
    }
}
