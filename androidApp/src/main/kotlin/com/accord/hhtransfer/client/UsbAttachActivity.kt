package com.accord.hhtransfer.client

import android.content.Intent
import android.hardware.usb.UsbAccessory
import android.hardware.usb.UsbManager
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.core.content.ContextCompat
import androidx.core.content.IntentCompat
import com.accord.hhtransfer.client.domain.model.UsbRole
import com.accord.hhtransfer.client.data.preferences.UsbPreferencesManager
import com.accord.hhtransfer.client.data.usb.service.ClientServiceController
import com.accord.hhtransfer.client.data.usb.service.UsbClientForegroundService
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

/**
 * Entry point for USB_ACCESSORY_ATTACHED. Android resolves that action to an activity, so something with
 * an activity filter has to receive it. This one has no UI: it starts [UsbClientForegroundService] and
 * finishes at once, so the connection is made in the background and the app screen is not brought forward.
 * Debug builds also open [MainActivity], for testing.
 */
@AndroidEntryPoint
class UsbAttachActivity : ComponentActivity() {

    @Inject
    lateinit var preferencesManager: UsbPreferencesManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        try {
            handleAttach(intent)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to handle USB accessory attach", e)
        } finally {
            finish()
        }
    }

    private fun handleAttach(intent: Intent?) {
        if (intent?.action != UsbManager.ACTION_USB_ACCESSORY_ATTACHED) return
        val accessory = IntentCompat.getParcelableExtra(intent, UsbManager.EXTRA_ACCESSORY, UsbAccessory::class.java)
        Log.i(TAG, "USB accessory attached (${accessory?.model}). Starting service in the background.")

        preferencesManager.usbRole = UsbRole.Client(connectedHostName = accessory?.model ?: "USB Host")

        val serviceIntent = Intent(this, UsbClientForegroundService::class.java).apply {
            action = ClientServiceController.ACTION_START_CLIENT
            if (accessory != null) putExtra(UsbManager.EXTRA_ACCESSORY, accessory)
        }
        ContextCompat.startForegroundService(this, serviceIntent)

        // Debug builds also open the screen, which auto-connects through MainActivity.handleIntent.
        // Release builds stay in the background.
        if (BuildConfig.DEBUG) {
            val openApp = Intent(this, MainActivity::class.java).apply {
                action = UsbManager.ACTION_USB_ACCESSORY_ATTACHED
                if (accessory != null) putExtra(UsbManager.EXTRA_ACCESSORY, accessory)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            startActivity(openApp)
        }
    }

    private companion object {
        const val TAG = "UsbAttachActivity"
    }
}
