package com.accord.hhtransfer.presentation.updates

/** How the HHTransfer APK goes on the devices. */
enum class UpdateMethod {
    /** Installed with no taps: the app replaces itself, restarts and reconnects. */
    OnTheGo,

    /** Only copied to the device, to be installed there with a tap later; the app keeps running. */
    Push,
}
