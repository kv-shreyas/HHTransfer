package com.accord.hhtransfer.client.data.standby

import android.annotation.SuppressLint
import android.content.Context
import android.hardware.standby.StandbyManager
import com.accord.hhtransfer.client.data.logging.UsbLogger
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * SmartNav_V3's StandbyHelper: the handheld ROM's standby service ("standby"), which SmartNav turns on
 * for its power-saving mode. Only reads: entering or leaving standby is SmartNav's, not the transfer app's.
 * libs/standby-stubs.jar only lets this compile: the device's framework provides the classes.
 */
@SuppressLint("WrongConstant")
@Singleton
class StandbyHelper @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val logger: UsbLogger,
) {

    @Volatile
    private var unavailableReported = false

    @get:SuppressLint("WrongConstant")
    private val standbyManager: StandbyManager?
        get() {
            val service = context.getSystemService(SERVICE) as? StandbyManager
            if (service == null && !unavailableReported) {
                logger.w(TAG, "StandbyManager unavailable", null)
            }
            unavailableReported = service == null
            return service
        }

    fun isServiceAvailable(): Boolean = attempt { standbyManager != null }

    /** Whether standby is on; false without the service, as SmartNav takes a device without standby. */
    fun isEnabled(): Boolean = attempt { standbyManager?.isStandbyEnabled ?: false }

    private inline fun attempt(block: () -> Boolean): Boolean = try {
        block()
    } catch (error: LinkageError) {
        logger.e(TAG, "Standby service classes missing", error)
        false
    } catch (error: Exception) {
        logger.e(TAG, "Standby service call failed", error)
        false
    }

    private companion object {
        const val TAG = "StandbyHelper"
        const val SERVICE = "standby"
    }
}
