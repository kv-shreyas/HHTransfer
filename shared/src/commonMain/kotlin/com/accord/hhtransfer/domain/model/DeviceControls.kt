package com.accord.hhtransfer.domain.model

/** Whether each [DeviceControl] is on for a handheld: null where it can't say (a ROM with no kiosk service, say). */
data class DeviceControls(val kioskEnabled: Boolean?, val usbDebuggingEnabled: Boolean?) {
    fun isEnabled(control: DeviceControl): Boolean? = when (control) {
        DeviceControl.Kiosk -> kioskEnabled
        DeviceControl.UsbDebugging -> usbDebuggingEnabled
    }
}
