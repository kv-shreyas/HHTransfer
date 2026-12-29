package com.accord.hhtransfer.ui.smartnav.overview

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

/**
 * The Overview design's own icons, drawn from its SVG on a 24 × 24 grid, outlined at 1.8 with round
 * ends and joins, so they match the design rather than Material's. The tint comes from the Icon that
 * shows them, so they follow the theme; their size comes from it too, so they scale with the window.
 */
internal object OverviewIcons {

    /** Maps: a folded map. */
    val Maps: ImageVector by lazy { outlined("Maps", "M9 4 3 6v14l6-2 6 2 6-2V4l-6 2z", "M9 4v14M15 6v14") }

    /** Credentials: a key, a ring and a toothed bar. */
    val Credentials: ImageVector by lazy { outlined("Credentials", circle(8f, 12f, 4f), "M12 12h9M18 12v3M21 12v2") }

    /** App & firmware: a download into a tray. */
    val AppFirmware: ImageVector by lazy {
        outlined("AppFirmware", "M12 15V3", "m7 10 5 5 5-5", "M4 17v2a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2v-2")
    }

    /** Waypoints: a pin with a ring. */
    val Waypoints: ImageVector by lazy {
        outlined("Waypoints", "M12 21s-7-6.2-7-11.5A7 7 0 0 1 19 9.5C19 14.8 12 21 12 21z", circle(12f, 9.5f, 2.5f))
    }

    /** Routes: an S-shaped route between two stops. */
    val Routes: ImageVector by lazy {
        outlined("Routes", circle(6f, 19f, 2f), circle(18f, 5f, 2f), "M8 19h8a3 3 0 0 0 0-6H8a3 3 0 0 1 0-6h8")
    }

    /** Device: a device with three lines on its screen (the design's `rect 6,2.5 12×19 r2.5` and `M9 8h6 M9 12h6 M9 16h3`). */
    val Device: ImageVector by lazy {
        outlined(
            "Device",
            "M8.5 2.5h7a2.5 2.5 0 0 1 2.5 2.5v14a2.5 2.5 0 0 1 -2.5 2.5h-7a2.5 2.5 0 0 1 -2.5 -2.5v-14a2.5 2.5 0 0 1 2.5 -2.5z",
            "M9 8h6M9 12h6M9 16h3",
        )
    }

    /** Transfers: an arrow up and an arrow down, side by side. */
    val Transfers: ImageVector by lazy { outlined("Transfers", "M7 4v16", "m3 8 4-4 4 4", "M17 20V4", "m21 16-4 4-4-4") }

    /** Recent activity: a clock with an arrow turning back. */
    val History: ImageVector by lazy { outlined("History", "M3 12a9 9 0 1 0 3-6.7L3 8", "M3 3v5h5", "M12 7v5l3 2") }

    /** The staging folder in the hero. */
    val Folder: ImageVector by lazy {
        outlined("Folder", "M3 7a2 2 0 0 1 2-2h4l2 2h8a2 2 0 0 1 2 2v8a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z")
    }

    /** The arrow at the end of each tile. */
    val Arrow: ImageVector by lazy { outlined("Arrow", "M5 12h14", "m13 6 6 6-6 6") }

    /** An SVG `<circle>` as path data: two half arcs. */
    internal fun circle(cx: Float, cy: Float, r: Float) =
        "M${cx - r} ${cy}a$r $r 0 1 0 ${2 * r} 0a$r $r 0 1 0 ${-2 * r} 0"

    /** An icon from the design's SVG paths: 24 × 24, outlined at 1.8 with round ends and joins. */
    internal fun outlined(name: String, vararg paths: String): ImageVector =
        ImageVector.Builder(name, defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f).apply {
            paths.forEach { d ->
                addPath(
                    pathData = PathParser().parsePathString(d).toNodes(),
                    fill = null,
                    stroke = SolidColor(Color.Black),
                    strokeLineWidth = 1.8f,
                    strokeLineCap = StrokeCap.Round,
                    strokeLineJoin = StrokeJoin.Round,
                )
            }
        }.build()
}
