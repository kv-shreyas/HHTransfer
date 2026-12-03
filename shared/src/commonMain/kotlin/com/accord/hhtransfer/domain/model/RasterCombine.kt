package com.accord.hhtransfer.domain.model

import kotlin.math.PI
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.sinh
import kotlin.math.tan

/**
 * One map in a combination, at [opacity] (0 to 1) where it lies over a map below it. At 1 it covers
 * what is below, as a map does on its own.
 */
data class CombineLayer(val file: OfflineMapFile, val opacity: Float = 1f) {
    val isSeeThrough: Boolean get() = opacity < 1f
}

/**
 * How far saving a combined raster map has got: copying the tiles of source [index] (from 1) of
 * [count], or, with [blending], mixing the tiles where the see-through map [sourceName] lies over others.
 */
data class CombineProgress(val index: Int, val count: Int, val sourceName: String, val blending: Blending? = null) {
    data class Blending(val done: Int, val total: Int)
}

object CombinedMapNames {
    /** A starting name for maps combined from [sources]: their names joined, kept short. */
    fun suggest(sources: List<OfflineMapFile>): String =
        sources.joinToString("_") { it.name.substringBeforeLast('.') }.take(48).trimEnd('_', '-', '.', ' ').ifEmpty { "Combined" }

    /** Why [name] can't name a new map in [existing], or null when it can. */
    fun problem(name: String, existing: List<OfflineMapFile>): String? {
        ThemeNames.problem(name)?.let { return it }
        val file = "${name.trim()}.mbtiles"
        return if (existing.any { it.name.equals(file, ignoreCase = true) }) "$file is already in the staging folder. Pick another name." else null
    }
}

/**
 * What the map viewer shows: the area on screen, and [tileZoom], the zoom level whose tiles are drawn
 * (the viewer draws the nearest level a map has and scales it, so this isn't always the zoom shown).
 */
data class MapView(val area: GeoBounds, val zoom: Double, val tileZoom: Int)

/** Whether one map of a combination shows in the view, and if not, why. */
enum class LayerVisibility {
    Showing,
    /** Its tiles start at a deeper zoom level. */
    ZoomInToSee,
    /** Its tiles stop before this zoom level. */
    ZoomOutToSee,
    /** It covers somewhere else. */
    OutOfView,
    /**
     * It has tiles at this zoom level, but none in the area on screen: a level that covers only part
     * of the map's area.
     */
    NoTilesHere,
}

fun GeoBounds.intersects(other: GeoBounds): Boolean =
    south <= other.north && north >= other.south && west <= other.east && east >= other.west

/**
 * Whether the map described by this info could be drawn in [view], from its overall area and zoom
 * levels alone. A level may cover only part of the area, so [LayerVisibility.Showing] here still needs
 * checking against the map's tiles (see [LayerVisibility.NoTilesHere]).
 */
fun OfflineMapInfo.visibilityIn(view: MapView): LayerVisibility = when {
    bounds?.intersects(view.area) == false -> LayerVisibility.OutOfView
    view.tileZoom < minZoom -> LayerVisibility.ZoomInToSee
    view.tileZoom > maxZoom -> LayerVisibility.ZoomOutToSee
    else -> LayerVisibility.Showing
}

/**
 * The Web Mercator tile grid every MBTiles file uses. Columns run west to east; rows here run north
 * to south (XYZ), as the viewer counts them. MBTiles files count rows from the south (TMS): see [tmsRow].
 */
object TileGrid {
    private const val MAX_LATITUDE = 85.05112878

    fun columnOf(longitude: Double, zoom: Int): Int {
        val n = 1 shl zoom
        return floor((longitude.coerceIn(-180.0, 180.0) + 180.0) / 360.0 * n).toInt().coerceIn(0, n - 1)
    }

    fun rowOf(latitude: Double, zoom: Int): Int {
        val n = 1 shl zoom
        val radians = latitude.coerceIn(-MAX_LATITUDE, MAX_LATITUDE) * PI / 180.0
        val y = (1.0 - ln(tan(radians) + 1.0 / cos(radians)) / PI) / 2.0
        return floor(y * n).toInt().coerceIn(0, n - 1)
    }

    fun tmsRow(row: Int, zoom: Int): Int = (1 shl zoom) - 1 - row

    /** The tiles covering [area] at [zoom]: columns, and rows counted from the south as MBTiles stores them. */
    fun tmsRange(area: GeoBounds, zoom: Int): Pair<IntRange, IntRange> {
        val columns = columnOf(area.west, zoom)..columnOf(area.east, zoom)
        val rows = tmsRow(rowOf(area.south, zoom), zoom)..tmsRow(rowOf(area.north, zoom), zoom)
        return columns to rows
    }

    /** The area covered by the tiles from [columns] and TMS [rows] at [zoom]. */
    fun area(zoom: Int, columns: IntRange, rows: IntRange): GeoBounds {
        val n = (1 shl zoom).toDouble()
        fun longitude(x: Int) = x / n * 360.0 - 180.0
        fun latitude(xyzRow: Int) = atan(sinh(PI * (1 - 2 * xyzRow / n))) * 180.0 / PI
        // The highest TMS row is the northern edge; the lowest row's southern edge is one row further.
        return GeoBounds(
            south = latitude(tmsRow(rows.first, zoom) + 1),
            west = longitude(columns.first),
            north = latitude(tmsRow(rows.last, zoom)),
            east = longitude(columns.last + 1),
        )
    }
}
