package com.accord.hhtransfer.client.data.preferences

import android.content.Context
import android.content.SharedPreferences
import com.accord.hhtransfer.client.domain.model.UsbRole
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import com.accord.hhtransfer.client.domain.repo.SessionStore
import com.accord.hhtransfer.client.domain.constants.Constants

@Singleton
class UsbPreferencesManager @Inject constructor(
    @param:ApplicationContext private val context: Context
) : SessionStore {
    private val prefs: SharedPreferences = context.getSharedPreferences("usb_transfer_prefs", Context.MODE_PRIVATE)

    override var usbRole: UsbRole?
        get() = when (prefs.getString(KEY_ROLE, null)) {
            "CLIENT" -> UsbRole.Client(prefs.getString(KEY_ROLE_NAME, null) ?: Constants.Host.DEFAULT_NAME)
            else -> null
        }
        set(value) {
            val editor = prefs.edit()
            when (value) {
                is UsbRole.Client -> {
                    editor.putString(KEY_ROLE, "CLIENT")
                    editor.putString(KEY_ROLE_NAME, value.connectedHostName)
                }
                null -> {
                    editor.remove(KEY_ROLE)
                    editor.remove(KEY_ROLE_NAME)
                }
            }
            editor.apply()
        }

    override fun clear() {
        prefs.edit().clear().apply()
    }

    companion object {
        private const val KEY_ROLE = "saved_usb_role"
        private const val KEY_ROLE_NAME = "saved_usb_role_name"
    }
}
