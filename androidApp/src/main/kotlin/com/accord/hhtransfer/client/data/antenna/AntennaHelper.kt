package com.accord.hhtransfer.client.data.antenna

import android.annotation.SuppressLint
import android.content.Context
import android.location.AntennaManager
import com.accord.hhtransfer.client.data.logging.UsbLogger
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * The handheld ROM's antenna service, read as SmartNav_V3's AntennaHelper reads it: the antenna in
 * use, and the monitor's short and detect flags. Only reads: switching antennas is SmartNav's, not
 * the transfer app's. On a ROM without the service every call is harmless: no state, no status.
 */
@SuppressLint("WrongConstant")
@Singleton
class AntennaHelper @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val logger: UsbLogger,
) {

    @Volatile
    private var unavailableReported = false

    @get:SuppressLint("WrongConstant")
    private val antennaManager: AntennaManager?
        get() {
            val service = context.getSystemService(SERVICE) as? AntennaManager
            if (service == null && !unavailableReported) {
                logger.w(TAG, "AntennaManager unavailable", null)
            }
            unavailableReported = service == null
            return service
        }

    /** "internal", "external", or null when the service can't say. */
    fun getAntennaState(): String? = read("Antenna state read failed") { antennaManager?.antennaState }

    /** The monitor's flags ([AntennaManager.FLAG_INTERNAL_SHORT] and the rest), or null without the service. */
    fun getMonitorStatus(): Int? = read("Antenna monitor read failed") { antennaManager?.monitorStatus }

    fun isInternalShorted(status: Int): Boolean = (status and AntennaManager.FLAG_INTERNAL_SHORT) != 0

    fun isExternalShorted(status: Int): Boolean = (status and AntennaManager.FLAG_EXTERNAL_SHORT) != 0

    // The detect bits are inverted, as SmartNav_V3's AntennaHelper reads them: 0 means the antenna is
    // connected, 1 that it isn't.
    fun isInternalDetected(status: Int): Boolean = (status and AntennaManager.FLAG_INTERNAL_DETECT) == 0

    fun isExternalDetected(status: Int): Boolean = (status and AntennaManager.FLAG_EXTERNAL_DETECT) == 0

    private inline fun <T> read(failure: String, block: () -> T?): T? = try {
        block()
    } catch (error: LinkageError) {
        logger.e(TAG, failure, error)
        null
    } catch (error: Exception) {
        logger.e(TAG, failure, error)
        null
    }

    private companion object {
        const val TAG = "AntennaHelper"

        /** The ROM's antenna service, by the name SmartNav_V3 asks for it. */
        const val SERVICE = "antenna"
    }
}
