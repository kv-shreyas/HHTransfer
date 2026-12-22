package com.accord.hhtransfer.client.domain.model

import com.accord.hhtransfer.client.domain.constants.Constants

/**
 * The desktop host as it appears on the USB cable (an Android Open Accessory), without the Android
 * type: the presentation layer reasons about it, the data layer finds the real accessory again.
 */
data class HostAccessory(
    val manufacturer: String?,
    val model: String?,
    val description: String?,
) {
    /** The host's name: its description when it gives a real one, else its model. */
    val hostName: String
        get() = description?.takeIf { it.isNotBlank() && it != Constants.Host.LEGACY_DEMO_DESCRIPTION }
            ?: model
            ?: Constants.Host.DEFAULT_NAME
}
