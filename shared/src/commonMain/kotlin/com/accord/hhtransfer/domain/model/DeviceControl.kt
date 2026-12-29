package com.accord.hhtransfer.domain.model

/**
 * A device setting the Others tool switches. In the device's order (the command sends ordinals): only
 * ever add at the end.
 */
enum class DeviceControl {
    /** Kiosk mode: the handheld kept in SmartNav. */
    Kiosk,

    /** USB debugging (adb). */
    UsbDebugging,
}
