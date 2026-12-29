package com.accord.hhtransfer.client.data.battery

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import com.accord.hhtransfer.client.data.logging.UsbLogger
import com.accord.hhtransfer.client.domain.model.deviceinfo.BatteryHealth
import com.accord.hhtransfer.client.domain.model.deviceinfo.BatteryInfo
import com.accord.hhtransfer.client.domain.model.deviceinfo.BatteryStatus
import com.accord.hhtransfer.client.domain.model.deviceinfo.PowerSource
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

private const val TAG = "BatteryReader"

/**
 * The battery as standard Android reports it: the sticky battery broadcast, [BatteryManager]'s
 * properties, and the rated capacity from the power profile. Every handheld has these; the ROM's own
 * battery service ([BatteryDataHelper]) adds to them where it is there.
 */
@Singleton
class AndroidBatteryReader @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val logger: UsbLogger,
) {

    private val manager: BatteryManager? get() = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager

    private fun broadcast(): Intent? = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))

    /** Charge, status, power source, health and rated capacity, as Device info shows them. */
    fun summary(): BatteryInfo = summary(broadcast())

    /** The charge in percent, or null. */
    fun percent(intent: Intent? = broadcast()): Int? {
        val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
        val percent = if (level >= 0 && scale > 0) level * 100 / scale else
            manager?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)?.takeIf { it in 0..100 }
        return percent?.coerceIn(0, 100)
    }

    fun summary(intent: Intent?): BatteryInfo = BatteryInfo(
        levelPercent = percent(intent),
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

    /** Temperature, voltage, current, remaining charge and time to full, where Android gives them. */
    fun readings(): StandardBatteryReadings {
        val intent = broadcast()
        val battery = manager
        return StandardBatteryReadings(
            summary = summary(intent),
            temperatureDeciC = intent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Int.MIN_VALUE)?.takeIf { it != Int.MIN_VALUE },
            voltageMv = intent?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, -1)?.takeIf { it > 0 },
            // Microamps and microamp-hours; Int.MIN_VALUE (or 0 for the charge) where the ROM doesn't say.
            currentMa = battery?.property(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW)?.let { it / 1000 },
            averageCurrentMa = battery?.property(BatteryManager.BATTERY_PROPERTY_CURRENT_AVERAGE)?.let { it / 1000 },
            remainingChargeMah = battery?.property(BatteryManager.BATTERY_PROPERTY_CHARGE_COUNTER)?.takeIf { it > 0 }?.let { it / 1000 },
            secondsToFull = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                battery?.computeChargeTimeRemaining()?.takeIf { it >= 0 }?.let { (it / 1000).toInt() }
            } else {
                null
            },
        )
    }

    private fun BatteryManager.property(id: Int): Int? = getIntProperty(id).takeIf { it != Int.MIN_VALUE }

    /** The rated capacity from the ROM's power profile (hidden API; the platform key lets it through). */
    @SuppressLint("PrivateApi")
    private fun ratedCapacityMah(): Int? = runCatching {
        val profile = Class.forName("com.android.internal.os.PowerProfile").getConstructor(Context::class.java).newInstance(context)
        (profile.javaClass.getMethod("getBatteryCapacity").invoke(profile) as Double).toInt()
    }.onFailure { logger.w(TAG, "Battery capacity unavailable: ${it.message}") }.getOrNull()?.takeIf { it > 0 }

    private companion object {
        /** BatteryManager.BATTERY_PLUGGED_DOCK, added in API 33. */
        const val BATTERY_PLUGGED_DOCK = 8
    }
}
