package com.accord.hhtransfer.client.domain.model.controls

/** Whether each [DeviceControl] is on: null where this device can't say (no kiosk service, say). */
data class DeviceControls(val kioskEnabled: Boolean?, val usbDebuggingEnabled: Boolean?)
