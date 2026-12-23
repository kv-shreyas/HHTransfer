package com.accord.hhtransfer.ui.smartnav.theme

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import com.accord.hhtransfer.domain.model.ThemeColors
import kotlin.math.roundToLong

/** Hue (0–360), saturation and value (0–1), and alpha (0–1): the picker's own state. */
internal data class Hsva(val hue: Float, val saturation: Float, val value: Float, val alpha: Float) {
    val color: Color get() = Color.hsv(hue.coerceIn(0f, 360f), saturation.coerceIn(0f, 1f), value.coerceIn(0f, 1f), alpha.coerceIn(0f, 1f))

    fun argb(): String {
        val c = color
        fun channel(v: Float) = (v * 255).roundToLong().coerceIn(0, 255)
        return ThemeColors.format((channel(c.alpha) shl 24) or (channel(c.red) shl 16) or (channel(c.green) shl 8) or channel(c.blue))
    }

    companion object {
        fun of(argb: String): Hsva {
            val c = themeColor(argb)
            val max = maxOf(c.red, c.green, c.blue)
            val min = minOf(c.red, c.green, c.blue)
            val delta = max - min
            val hue = when {
                delta == 0f -> 0f
                max == c.red -> 60 * (((c.green - c.blue) / delta).mod(6f))
                max == c.green -> 60 * ((c.blue - c.red) / delta + 2)
                else -> 60 * ((c.red - c.green) / delta + 4)
            }
            return Hsva(hue, if (max == 0f) 0f else delta / max, max, c.alpha)
        }
    }
}
