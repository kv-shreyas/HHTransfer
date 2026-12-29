package com.accord.hhtransfer.client.data.controls

import android.content.Context
import android.provider.Settings
import com.accord.hhtransfer.client.data.logging.UsbLogger
import com.accord.hhtransfer.client.domain.repo.UsbDebuggingSwitch
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * USB debugging, as the system's global adb setting. The transfer app runs as the system user, so it
 * may write it (WRITE_SECURE_SETTINGS). Turning it on turns developer options on too, as Settings does.
 * The transfer itself goes over the USB accessory link, not adb, so it carries on either way.
 */
@Singleton
class UsbDebuggingSetting @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val logger: UsbLogger,
) : UsbDebuggingSwitch {

    override fun isEnabled(): Boolean? = try {
        Settings.Global.getInt(context.contentResolver, Settings.Global.ADB_ENABLED, 0) == 1
    } catch (error: Exception) {
        logger.e(TAG, "USB debugging read failed", error)
        null
    }

    override fun setEnabled(enabled: Boolean): Boolean = try {
        val resolver = context.contentResolver
        if (enabled) Settings.Global.putInt(resolver, Settings.Global.DEVELOPMENT_SETTINGS_ENABLED, 1)
        Settings.Global.putInt(resolver, Settings.Global.ADB_ENABLED, if (enabled) 1 else 0).also {
            logger.i(TAG, "USB debugging ${if (enabled) "on" else "off"}: $it")
        }
    } catch (error: Exception) {
        logger.e(TAG, "Switching USB debugging ${if (enabled) "on" else "off"} failed", error)
        false
    }

    private companion object {
        const val TAG = "UsbDebuggingSetting"
    }
}
