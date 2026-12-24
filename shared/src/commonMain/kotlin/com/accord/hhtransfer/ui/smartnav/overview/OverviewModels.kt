package com.accord.hhtransfer.ui.smartnav.overview

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import com.accord.hhtransfer.ui.smartnav.navigation.icon

/** How a tile's status reads: a dot and a word, as in the design. */
internal enum class StatusKind { Idle, Attention, Good, Busy, Bad }

internal class StatusMark(val text: String, val kind: StatusKind)

/** One big tile: its icon and name, a status, a large number with a caption, progress, and its action. */
internal class PrepareTileData(
    val icon: ImageVector,
    val title: String,
    val status: StatusMark?,
    val number: String,
    val caption: String,
    /** 0–1, or null for "not started", drawn dashed. */
    val progress: Float?,
    val action: String,
    val onClick: () -> Unit,
)

/** How a tile stands out: it lifts and its border darkens on hover, and the border turns the accent on keyboard focus. */
internal class TileLook(val elevation: Dp, val border: BorderStroke, val active: Boolean)

internal enum class Illustration { Waypoints, Routes, Tracks, Device, Tools }

internal class NavTileData(val icon: ImageVector, val title: String, val subtitle: String, val art: Illustration, val onClick: () -> Unit)

/** The theme's colours for the tile pictures, so they follow light and dark themes. */
internal class Art(val ground: Color, val faint: Color, val line: Color, val ink: Color, val accent: Color, val onInk: Color)
