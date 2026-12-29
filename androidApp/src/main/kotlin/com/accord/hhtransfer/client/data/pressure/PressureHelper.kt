package com.accord.hhtransfer.client.data.pressure

import android.annotation.SuppressLint
import android.content.Context
import android.hardware.pressure.PressureManager
import com.accord.hhtransfer.client.data.logging.UsbLogger
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * The handheld ROM's pressure service ("pressure"), read as SmartNav_V3's PressureHelper reads it: the
 * LPS22 barometer's pressure. Only the one-off read the built-in self-test needs. libs/pressure-stubs.jar
 * only lets this compile: the device's framework provides the classes.
 */
@SuppressLint("WrongConstant")
@Singleton
class PressureHelper @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val logger: UsbLogger,
) {

    /** The pressure in hPa, or null without the service. */
    fun getCurrentPressureHpa(): Float? = try {
        val manager = context.getSystemService(SERVICE) as? PressureManager
        if (manager == null) logger.w(TAG, "PressureManager unavailable", null)
        manager?.pressure?.lps22PressureHpa
    } catch (error: LinkageError) {
        logger.e(TAG, "Pressure service classes missing", error)
        null
    } catch (error: Exception) {
        logger.e(TAG, "Pressure read failed", error)
        null
    }

    private companion object {
        const val TAG = "PressureHelper"
        const val SERVICE = "pressure"
    }
}
