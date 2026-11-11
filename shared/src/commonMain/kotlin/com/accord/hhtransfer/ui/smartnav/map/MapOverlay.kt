package com.accord.hhtransfer.ui.smartnav.map

import androidx.compose.ui.graphics.drawscope.DrawScope
import kotlin.math.pow

/**
 * Where map points land on screen for the frame being drawn. Points are in [Mercator] units, so a
 * feature projects its geometry once ([Mercator.x], [Mercator.y]) and each frame costs only a multiply
 * and an add per point.
 */
class MapProjection internal constructor(
    private val centerX: Double,
    private val centerY: Double,
    /** Screen pixels per Mercator unit at this zoom. */
    val worldPx: Double,
    private val halfWidth: Float,
    private val halfHeight: Float,
) {
    fun screenX(mercatorX: Double): Float = ((mercatorX - centerX) * worldPx).toFloat() + halfWidth

    fun screenY(mercatorY: Double): Float = ((mercatorY - centerY) * worldPx).toFloat() + halfHeight

    companion object {
        fun mercatorX(longitude: Double): Double = Mercator.x(longitude)
        fun mercatorY(latitude: Double): Double = Mercator.y(latitude)
    }
}

internal fun MapCamera.projection(tilePx: Float, width: Float, height: Float) =
    MapProjection(x, y, tilePx * 2.0.pow(zoom), width / 2, height / 2)

/**
 * Something drawn over the map, between its lines and its markers. Reading Compose state inside the
 * overlay redraws the map when that state changes, without recomposing it.
 */
typealias MapOverlay = DrawScope.(MapProjection) -> Unit
