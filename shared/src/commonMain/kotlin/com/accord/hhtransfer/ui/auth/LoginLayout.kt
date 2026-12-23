package com.accord.hhtransfer.ui.auth

import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** The design's typefaces: Space Grotesk for headings and the wordmark, Inter for everything else. */
internal class LoginFonts(val heading: FontFamily, val body: FontFamily)

/**
 * Sizes for the current window. The design's sizes are for a 1920×1080 window; they grow and shrink with
 * the window by [k] (between 0.8 and 1.25), so the page keeps its proportions from a laptop to a large
 * monitor. A [compact] (narrow) window centres the form and tightens the margins.
 */
internal class LoginSizes(val k: Float, val compact: Boolean) {
    fun dp(design: Float): Dp = (design * k).dp
    fun sp(design: Float): TextUnit = (design * k).sp

    /** The gap between the window's edge and the marks in its corners. */
    val edgeX: Dp get() = if (compact) 24.dp else dp(80f)
    val edgeY: Dp get() = if (compact) 24.dp else dp(64f)

    companion object {
        fun forWindow(width: Dp, height: Dp): LoginSizes {
            val k = minOf(width / 1920.dp, height / 1080.dp).coerceIn(0.8f, 1.25f)
            return LoginSizes(k, compact = width < 960.dp)
        }
    }
}
