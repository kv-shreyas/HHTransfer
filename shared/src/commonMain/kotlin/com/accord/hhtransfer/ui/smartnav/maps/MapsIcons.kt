package com.accord.hhtransfer.ui.smartnav.maps

import androidx.compose.ui.graphics.vector.ImageVector
import com.accord.hhtransfer.ui.smartnav.overview.OverviewIcons
import com.accord.hhtransfer.ui.smartnav.overview.OverviewIcons.circle
import com.accord.hhtransfer.ui.smartnav.overview.OverviewIcons.outlined

/** The Maps pages' icons, from the design's SVG, drawn like [OverviewIcons]. */
internal object MapsIcons {

    /** Map preview: an eye. */
    val Preview: ImageVector by lazy { outlined("Preview", "M2 12s3.5-7 10-7 10 7 10 7-3.5 7-10 7S2 12 2 12z", circle(12f, 12f, 3f)) }

    /** Combine maps: two stacked layers. */
    val Combine: ImageVector by lazy { outlined("Combine", "m12 3 9 5-9 5-9-5z", "m3 13 9 5 9-5") }

    /** Map generation: a wrench. */
    val Generate: ImageVector by lazy {
        outlined(
            "Generate",
            "M14.7 6.3a1 1 0 0 0 0 1.4l1.6 1.6a1 1 0 0 0 1.4 0l3.77-3.77a6 6 0 0 1-7.94 7.94l-6.91 6.91a2.12 2.12 0 0 1-3-3l6.91-6.91a6 6 0 0 1 7.94-7.94l-3.76 3.76z",
        )
    }

    /** The grip on a panel's dock bar: two columns of three dots. */
    val Grip: ImageVector by lazy {
        outlined("Grip", circle(9f, 6f, 1f), circle(15f, 6f, 1f), circle(9f, 12f, 1f), circle(15f, 12f, 1f), circle(9f, 18f, 1f), circle(15f, 18f, 1f))
    }

    /** Dock left: a window with its left column marked. */
    val DockLeft: ImageVector by lazy { outlined("DockLeft", "M5 4h14a2 2 0 0 1 2 2v12a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2z", "M9 4v16", "M5 8h2M5 11h2") }

    /** Dock right: a window with its right column marked. */
    val DockRight: ImageVector by lazy { outlined("DockRight", "M5 4h14a2 2 0 0 1 2 2v12a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2z", "M15 4v16", "M17 8h2M17 11h2") }

    /** Undock: a window lifted off another. */
    val Undock: ImageVector by lazy { outlined("Undock", "M5 7h10a2 2 0 0 1 2 2v9a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V9a2 2 0 0 1 2-2z", "M8 4h11a2 2 0 0 1 2 2v9") }

    val ChevronLeft: ImageVector by lazy { outlined("ChevronLeft", "m15 18-6-6 6-6") }

    val ChevronRight: ImageVector by lazy { outlined("ChevronRight", "m9 18 6-6-6-6") }
}
