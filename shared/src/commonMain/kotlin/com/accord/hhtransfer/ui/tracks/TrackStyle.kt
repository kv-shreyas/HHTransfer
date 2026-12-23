package com.accord.hhtransfer.ui.tracks

import androidx.compose.ui.graphics.Color

/** How a stretch of track is drawn: Google Maps' style, a solid core in a darker casing. */
internal class TrackLineStyle(val color: Color, val casing: Color, val coreDp: Float, val arrows: Boolean)

internal object TrackColors {
    /** SmartNav's default track colour (orange_1), cased a shade darker. */
    val Viewed = TrackLineStyle(Color(0xFFE58A4E), Color(0xFFB0602C), coreDp = 5f, arrows = true)

    /** The replay as Google Maps shows travelled and remaining route: blue behind, grey ahead. */
    val Travelled = TrackLineStyle(Color(0xFF1A73E8), Color(0xFF0B57D0), coreDp = 6f, arrows = true)
    val Remaining = TrackLineStyle(Color(0xFFBDC1C6), Color(0xFF9AA0A6), coreDp = 5f, arrows = false)

    val Position = Color(0xFF1A73E8)
}
