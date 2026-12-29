package com.accord.hhtransfer.client.domain.repo

/** A device setting that is on or off. */
interface DeviceSwitch {
    /** Whether it is on, or null when this device can't say. */
    fun isEnabled(): Boolean?

    /** Turns it on or off; false when the device refused. */
    fun setEnabled(enabled: Boolean): Boolean
}

/** Kiosk mode, which keeps the handheld in SmartNav. */
interface KioskSwitch : DeviceSwitch

/** USB debugging (adb). */
interface UsbDebuggingSwitch : DeviceSwitch
