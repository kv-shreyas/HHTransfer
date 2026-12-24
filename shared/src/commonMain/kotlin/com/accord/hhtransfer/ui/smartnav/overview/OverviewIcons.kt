package com.accord.hhtransfer.ui.smartnav.overview

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

/**
 * The Overview design's own icons, where no Material icon matches: drawn from the design's SVG on a
 * 24 × 24 grid, outlined at 1.8 with round ends. The tint comes from the Icon that shows them.
 */
internal object OverviewIcons {

    /** Device: a phone with three lines on its screen (the design's `rect 6,2.5 12×19 r2.5` and `M9 8h6 M9 12h6 M9 16h3`). */
    val Device: ImageVector by lazy {
        outlined(
            "Device",
            // The phone's outline: the rounded rectangle, as a path.
            "M8.5 2.5h7a2.5 2.5 0 0 1 2.5 2.5v14a2.5 2.5 0 0 1 -2.5 2.5h-7a2.5 2.5 0 0 1 -2.5 -2.5v-14a2.5 2.5 0 0 1 2.5 -2.5z",
            "M9 8h6M9 12h6M9 16h3",
        )
    }

    private fun outlined(name: String, vararg paths: String): ImageVector =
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
