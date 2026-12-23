package com.accord.hhtransfer.ui.smartnav.map

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import com.accord.hhtransfer.domain.model.GeoBounds
import com.accord.hhtransfer.domain.model.GeoPoint

/**
 * A point drawn on the map. With an [icon] it is a white disc ringed in [color] with the icon inside;
 * otherwise a coloured dot, with [badge] (such as a route point's number) inside.
 */
@Immutable
internal data class MapMarker(
    val id: String,
    val point: GeoPoint,
    val color: Color,
    val label: String? = null,
    val badge: String? = null,
    val icon: Painter? = null,
    val selected: Boolean = false,
    val draggable: Boolean = false,
)

/** A line through points, such as a route. A [dashed] line is drawn fainter, for something not shown. */
@Immutable
internal data class MapLine(val points: List<GeoPoint>, val color: Color, val selected: Boolean = false, val dashed: Boolean = false)

/** Asks the map to show a point (at least [minZoom]) or an area. A new instance moves the map again. */
internal class MapFocus(val point: GeoPoint? = null, val area: GeoBounds? = null, val minZoom: Double = 0.0)
