package com.accord.hhtransfer.client.data.usb.broadcast

import com.accord.hhtransfer.client.data.update.UpdateProgressReporter
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.hardware.usb.UsbManager
import android.util.Log
import androidx.core.content.ContextCompat
import com.accord.hhtransfer.client.MainActivity
import com.accord.hhtransfer.client.domain.model.UsbRole
import com.accord.hhtransfer.client.domain.usecase.RemoveInstalledSelfUpdatesUseCase
import com.accord.hhtransfer.client.data.preferences.UsbPreferencesManager
import com.accord.hhtransfer.client.data.usb.service.ClientServiceController
import com.accord.hhtransfer.client.data.usb.service.UsbClientForegroundService
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import com.accord.hhtransfer.client.R

/**
 * Reconnects to the desktop after this app has been updated, as "Update on the Go" from HHTransfer does.
 *
 * Android stops the app to replace it, and doesn't start it again by itself. The USB cable stays
 * plugged in and the device stays in accessory mode, so no ACTION_USB_ACCESSORY_ATTACHED arrives
 * either: without this, the device would sit unreachable until someone opened the app or replugged.
 * ACTION_MY_PACKAGE_REPLACED is sent to the newly installed version, so it is what this receiver in
 * the new APK hears. If the accessory is still attached, the client service is started just as an
 * attach would start it; the service finds the attached accessory itself and the desktop, which keeps
 * reconnecting on the same port, completes the handshake. Android allows a foreground service to be
 * started from this broadcast, even in the background.
 */
@AndroidEntryPoint
class AppUpdatedReceiver : BroadcastReceiver() {

    @Inject
    lateinit var preferencesManager: UsbPreferencesManager

    @Inject
    lateinit var updateProgress: UpdateProgressReporter

    @Inject
    lateinit var removeInstalledSelfUpdates: RemoveInstalledSelfUpdatesUseCase

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_MY_PACKAGE_REPLACED) return
        // The APK just installed is no longer needed, whichever way it came (Push package, Update on the Go).
        runCatching { removeInstalledSelfUpdates() }.onFailure { Log.w(TAG, "Couldn't remove the installed update APK", it) }
        // Android cleared the "Updating HHTransfer" notification when it stopped the old version.
        val version = runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull().orEmpty()
        val usbManager = context.getSystemService(Context.USB_SERVICE) as? UsbManager
        val accessory = usbManager?.accessoryList?.firstOrNull()
        if (accessory == null) {
            Log.i(TAG, "App updated; no USB host attached, so nothing to reconnect")
            updateProgress.finished(updateProgress.text(R.string.update_self_done), updateProgress.text(R.string.update_now_version, version.ifEmpty { "?" }))
            return
        }
        updateProgress.finished(updateProgress.text(R.string.update_self_done), updateProgress.text(R.string.update_now_version_reconnecting, version.ifEmpty { "?" }))
        Log.i(TAG, "App updated while attached to ${accessory.model}; restarting the USB client")
        preferencesManager.usbRole = UsbRole.Client(connectedHostName = accessory.model ?: "USB Host")
        val serviceIntent = Intent(context, UsbClientForegroundService::class.java).apply {
            action = ClientServiceController.ACTION_START_CLIENT
            putExtra(UsbManager.EXTRA_ACCESSORY, accessory)
        }
        try {
            ContextCompat.startForegroundService(context, serviceIntent)
        } catch (e: Exception) {
            Log.e(TAG, "Couldn't restart the USB client after the update; opening the app or replugging will", e)
        }
        // Bring the app's screen back too, as it was before the update. A platform-signed app holds
        // START_ACTIVITIES_FROM_BACKGROUND; without it Android quietly declines and the service alone
        // keeps the link up. The screen adopts the service's connection rather than reconnecting.
        val openApp = Intent(context, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            putExtra(EXTRA_OPENED_AFTER_UPDATE, true)
        }
        try {
            context.startActivity(openApp)
        } catch (e: Exception) {
            Log.w(TAG, "Couldn't open the app's screen after the update", e)
        }
    }

    companion object {
        private const val TAG = "AppUpdatedReceiver"

        /** Set on the screen opened after an update; it only shows the connection the service holds. */
        const val EXTRA_OPENED_AFTER_UPDATE = "opened_after_update"
    }
}
