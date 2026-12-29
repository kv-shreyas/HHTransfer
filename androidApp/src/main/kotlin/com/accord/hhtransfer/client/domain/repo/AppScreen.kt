package com.accord.hhtransfer.client.domain.repo

/** The transfer app's own screen on the handheld. Neither call touches the USB link, which the client service keeps. */
interface AppScreen {
    /** Brings the app's screen to the front; false when the device wouldn't show it. */
    fun bringToFront(): Boolean

    /** Closes the app's screen (as swiping it away in Recents would); false when it couldn't. */
    fun close(): Boolean
}
