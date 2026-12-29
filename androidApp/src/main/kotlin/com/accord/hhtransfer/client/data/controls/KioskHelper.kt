package com.accord.hhtransfer.client.data.controls

import android.annotation.SuppressLint
import android.content.Context
import android.hardware.kiosk.KioskManager
import com.accord.hhtransfer.client.data.logging.UsbLogger
import com.accord.hhtransfer.client.domain.constants.Constants
import com.accord.hhtransfer.client.domain.repo.KioskSwitch
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * The handheld ROM's kiosk service, used as SmartNav_V3's KioskHelper uses it: kiosk mode keeps the
 * device in SmartNav. On a ROM without the service it can't say, and can't change it.
 */
@Singleton
class KioskHelper @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val logger: UsbLogger,
) : KioskSwitch {

    @Volatile
    private var unavailableReported = false

    @get:SuppressLint("WrongConstant")
    private val kioskManager: KioskManager?
        get() {
            val service = context.getSystemService(SERVICE) as? KioskManager
            if (service == null && !unavailableReported) {
                logger.w(TAG, "KioskManager unavailable", null)
            }
            unavailableReported = service == null
            return service
        }

    override fun isEnabled(): Boolean? = call("Kiosk state read failed") { kioskManager?.isKioskEnabled }

    override fun setEnabled(enabled: Boolean): Boolean = call(if (enabled) "Entering kiosk failed" else "Exiting kiosk failed") {
        val manager = kioskManager ?: return@call false
        if (enabled) manager.enableKioskMode(Constants.SmartNav.PACKAGE) else manager.disableKioskMode()
        logger.i(TAG, if (enabled) "Kiosk mode on for ${Constants.SmartNav.PACKAGE}" else "Kiosk mode off")
        true
    } ?: false

    private inline fun <T> call(failure: String, block: () -> T?): T? = try {
        block()
    } catch (error: LinkageError) {
        logger.e(TAG, failure, error)
        null
    } catch (error: Exception) {
        logger.e(TAG, failure, error)
        null
    }

    private companion object {
        const val TAG = "KioskHelper"

        /** The ROM's kiosk service, by the name SmartNav_V3 asks for it. */
        const val SERVICE = "kiosk"
    }
}
