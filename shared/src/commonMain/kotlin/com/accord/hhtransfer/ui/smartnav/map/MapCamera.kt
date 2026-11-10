package com.accord.hhtransfer.ui.smartnav.map

import androidx.compose.runtime.Immutable
import com.accord.hhtransfer.domain.model.GeoBounds
import com.accord.hhtransfer.domain.model.GeoPoint
import com.accord.hhtransfer.domain.model.OfflineMapInfo
import kotlin.math.PI
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.log2
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sinh
import kotlin.math.tan

/** Web Mercator, with the world as a unit square: x grows east, y grows south. */
internal object Mercator {
    private const val MAX_LATITUDE = 85.05112878

    fun x(longitude: Double) = (longitude + 180.0) / 360.0

    fun y(latitude: Double): Double {
        val radians = latitude.coerceIn(-MAX_LATITUDE, MAX_LATITUDE) * PI / 180.0
        return (1.0 - ln(tan(radians) + 1.0 / cos(radians)) / PI) / 2.0
    }

    fun longitude(x: Double) = x * 360.0 - 180.0

    fun latitude(y: Double) = atan(sinh(PI * (1.0 - 2.0 * y))) * 180.0 / PI
}

internal data class TileKey(val zoom: Int, val x: Int, val y: Int)

/**
 * What the map view shows: the point at its centre ([x], [y] in [Mercator] units) and a fractional
 * [zoom]. [tilePx] is how many screen pixels a tile covers at a whole zoom level.
 */
@Immutable
internal data class MapCamera(val x: Double, val y: Double, val zoom: Double) {

    private fun worldPx(tilePx: Float) = tilePx * 2.0.pow(zoom)

    val center: GeoPoint get() = GeoPoint(Mercator.latitude(y), Mercator.longitude(x))

    /** Moves the map with the pointer: dragging right shows what is further west. */
    fun pan(dx: Float, dy: Float, tilePx: Float): MapCamera {
        val world = worldPx(tilePx)
        return copy(x = (x - dx / world).coerceIn(0.0, 1.0), y = (y - dy / world).coerceIn(0.0, 1.0))
    }

    /** Zooms while keeping the point at ([offsetX], [offsetY]) from the view's centre in place. */
    fun zoomAround(offsetX: Float, offsetY: Float, newZoom: Double, tilePx: Float): MapCamera {
        val before = worldPx(tilePx)
        val after = tilePx * 2.0.pow(newZoom)
        val anchorX = x + offsetX / before
        val anchorY = y + offsetY / before
        return MapCamera((anchorX - offsetX / after).coerceIn(0.0, 1.0), (anchorY - offsetY / after).coerceIn(0.0, 1.0), newZoom)
    }

    /** The point under a pixel at ([offsetX], [offsetY]) from the view's centre. */
    fun pointAt(offsetX: Float, offsetY: Float, tilePx: Float): GeoPoint {
        val world = worldPx(tilePx)
        return GeoPoint(Mercator.latitude(y + offsetY / world), Mercator.longitude(x + offsetX / world))
    }

    /** Where a Mercator point is on screen, relative to the view's centre. */
    fun offsetOf(mercatorX: Double, mercatorY: Double, tilePx: Float): Pair<Float, Float> {
        val world = worldPx(tilePx)
        return ((mercatorX - x) * world).toFloat() to ((mercatorY - y) * world).toFloat()
    }

    companion object {
        fun at(point: GeoPoint, zoom: Double) = MapCamera(Mercator.x(point.longitude), Mercator.y(point.latitude), zoom)

        /** The camera that shows all of [bounds] in a view of [width] by [height] pixels, with a margin. */
        fun fitting(bounds: GeoBounds, width: Float, height: Float, tilePx: Float, zoomRange: ClosedFloatingPointRange<Double>): MapCamera {
            val west = Mercator.x(bounds.west)
            val east = Mercator.x(bounds.east)
            val north = Mercator.y(bounds.north)
            val south = Mercator.y(bounds.south)
            val spanX = (east - west).coerceAtLeast(1e-9)
            val spanY = (south - north).coerceAtLeast(1e-9)
            val zoom = log2(min(width / (spanX * tilePx), height / (spanY * tilePx))) - FIT_MARGIN
            return MapCamera((west + east) / 2, (north + south) / 2, zoom.coerceIn(zoomRange))
        }

        private const val FIT_MARGIN = 0.15
    }
}

/**
 * How far the view may zoom: a little beyond the tiles the map has, scaling the nearest level, unless
 * the map sets its own limit. SmartNav stops at a raster map's `zoom_max`, so the preview does too.
 */
internal fun OfflineMapInfo.zoomRange(): ClosedFloatingPointRange<Double> {
    val min = (minZoom - 2).coerceAtLeast(0).toDouble()
    val max = (maxViewZoom ?: (maxZoom + 3)).coerceIn(minZoom, 22).toDouble()
    return min..max
}

/** The level whose tiles are drawn at a camera zoom: the nearest whole level the map has. */
internal fun OfflineMapInfo.tileZoomFor(zoom: Double): Int = zoom.roundToInt().coerceIn(minZoom, maxZoom)

/** The tiles a [width] by [height] view needs at [tileZoom], nearest the centre first. */
internal fun MapCamera.visibleTiles(width: Float, height: Float, tilePx: Float, tileZoom: Int): List<TileKey> {
    val count = 1 shl tileZoom
    val tileOnScreen = tilePx * 2.0.pow(zoom - tileZoom)
    val centerX = x * count
    val centerY = y * count
    val halfW = width / 2 / tileOnScreen
    val halfH = height / 2 / tileOnScreen
    val xs = floor(centerX - halfW).toInt().coerceAtLeast(0)..floor(centerX + halfW).toInt().coerceAtMost(count - 1)
    val ys = floor(centerY - halfH).toInt().coerceAtLeast(0)..floor(centerY + halfH).toInt().coerceAtMost(count - 1)
    return xs.flatMap { tx -> ys.map { ty -> TileKey(tileZoom, tx, ty) } }
        .sortedBy { (it.x + 0.5 - centerX).pow(2) + (it.y + 0.5 - centerY).pow(2) }
}
