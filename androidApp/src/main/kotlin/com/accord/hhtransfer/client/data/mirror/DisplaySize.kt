package com.accord.hhtransfer.client.data.mirror

import android.content.Context
import android.hardware.display.DisplayManager
import android.util.DisplayMetrics
import android.view.Display

/** The device's built-in screen as it is now (turned with the device): its size in pixels and its density. */
internal data class DisplaySize(val width: Int, val height: Int, val densityDpi: Int) {
    companion object {
        @Suppress("DEPRECATION") // The real size, including the system bars, as the whole screen is mirrored.
        fun of(context: Context): DisplaySize {
            val display = context.getSystemService(DisplayManager::class.java).getDisplay(Display.DEFAULT_DISPLAY)
            val metrics = DisplayMetrics().also(display::getRealMetrics)
            return DisplaySize(metrics.widthPixels, metrics.heightPixels, metrics.densityDpi)
        }
    }
}
