package com.accord.hhtransfer.client.data.battery

import android.annotation.SuppressLint
import android.content.Context
import android.hardware.batterydata.BatteryDataManager
import com.accord.hhtransfer.client.data.logging.UsbLogger
import com.accord.hhtransfer.client.domain.model.battery.BatteryData
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import android.hardware.batterydata.BatteryData as AndroidBatteryData

/**
 * The handheld ROM's battery service, used as SmartNav_V3's BatteryDataHelper uses it: read once
 * ([getCurrentBatteryData]) or followed ([registerCallback], kept registered by [RegistrationRecovery]).
 * It knows more than Android's battery broadcast: full and remaining charge, time to empty, the
 * design's empty voltage and the processor's temperature. On a ROM without it every call is harmless:
 * reads give null and the callback keeps retrying quietly.
 */
@SuppressLint("WrongConstant")
@Singleton
class BatteryDataHelper @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val logger: UsbLogger,
) {

    @Volatile
    private var unavailableReported = false

    @get:SuppressLint("WrongConstant")
    private val batteryDataManager: BatteryDataManager?
        get() {
            val service = context.getSystemService(SERVICE) as? BatteryDataManager
            if (service == null && !unavailableReported) {
                logger.w(TAG, "BatteryDataManager unavailable", null)
            }
            unavailableReported = service == null
            return service
        }

    fun isServiceAvailable(): Boolean = try {
        batteryDataManager != null
    } catch (error: LinkageError) {
        logger.e(TAG, "BatteryDataManager classes missing", error)
        false
    } catch (error: Exception) {
        logger.e(TAG, "BatteryDataManager lookup failed", error)
        false
    }

    private val recovery = RegistrationRecovery(this)
    private var registeredManager: BatteryDataManager? = null

    @Volatile
    private var activeCallback: BatteryDataManager.BatteryDataCallback? = null

    fun getCurrentBatteryData(): BatteryData? {
        return try {
            batteryDataManager?.batteryData?.let(::toBatteryData)
        } catch (e: LinkageError) {
            logger.e(TAG, "Battery data read failed", e)
            null
        } catch (e: Exception) {
            logger.e(TAG, "Battery data read failed", e)
            null
        }
    }

    @Synchronized
    fun registerCallback(onBatteryDataChanged: (BatteryData) -> Unit) {
        recovery.start { connect(onBatteryDataChanged) }
    }

    private fun connect(listener: (BatteryData) -> Unit): Boolean {
        if (activeCallback != null) {
            logger.w(TAG, "No callback for 30 seconds, renewing subscription", null)
            disconnect()
        }
        try {
            val manager = batteryDataManager ?: return false
            val callback = object : BatteryDataManager.BatteryDataCallback() {
                override fun onBatteryDataChanged(data: AndroidBatteryData) {
                    if (activeCallback !== this) return
                    recovery.onData()
                    listener(toBatteryData(data))
                }
            }
            registeredManager = manager
            activeCallback = callback
            manager.registerCallback(callback)
            getCurrentBatteryData()?.let(listener)
            return true
        } catch (error: LinkageError) {
            logger.e(TAG, "Battery callback registration failed", error)
        } catch (error: Exception) {
            logger.e(TAG, "Battery callback registration failed", error)
        }
        disconnect()
        return false
    }

    private fun disconnect() {
        val callback = activeCallback ?: return
        activeCallback = null
        try {
            registeredManager?.unregisterCallback(callback)
        } catch (error: LinkageError) {
            logger.e(TAG, "Battery callback unregistration failed", error)
        } catch (error: Exception) {
            logger.e(TAG, "Battery callback unregistration failed", error)
        } finally {
            registeredManager = null
        }
    }

    private fun toBatteryData(data: AndroidBatteryData): BatteryData {
        return BatteryData(
            capacity = data.capacity,
            temperature = data.temperature,
            voltage = data.voltage,
            current = data.current,
            status = data.status.orEmpty(),
            health = data.health.orEmpty(),
            currentAvg = data.currentAvg,
            voltageMinDesign = data.voltageMinDesign,
            procTemp = data.procTemp,
            chargeFull = data.chargeFull,
            chargeNow = data.chargeNow,
            timeToEmpty = data.timeToEmpty,
            timeToFull = data.timeToFull,
        )
    }

    companion object {
        private const val TAG = "BatteryDataHelper"

        /** The ROM's battery service, by the name SmartNav_V3 asks for it. */
        private const val SERVICE = "batterydataservice"
    }
}
