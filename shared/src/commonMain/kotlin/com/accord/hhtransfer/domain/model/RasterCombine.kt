package com.accord.hhtransfer.domain.model

import kotlin.math.PI
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.sinh
import kotlin.math.tan

/**
 * One map in a combination, at [opacity] (0 to 1) where it lies over a map below it. A raster map, or
 * a vector map drawn in full, at 1 covers what is below, as a map does on its own. A vector map drawn
 * [labelsOnly] is just names and icons, so the maps below always show around them.
 */
data class CombineLayer(
    val file: OfflineMapFile,
    val opacity: Float = 1f,
    val labelsOnly: Boolean = false,
    /** The zoom levels it is used at in the combination; null for every level it has. */
    val zoomRange: IntRange? = null,
    /** For a vector map: whether it fills the levels of its [zoomRange] that no raster map has, and where. */
    val fill: VectorFill = VectorFill.None,
) {
    val isVector: Boolean get() = file.kind == OfflineMapKind.Vector
    val isSeeThrough: Boolean get() = opacity < 1f
    /** Whether its tile hides everything below it. */
    val covers: Boolean get() = opacity >= 1f && !(isVector && labelsOnly)

    /** Whether it is used at [zoom]. Outside its range it is left out, as if it had no tile there. */
    fun showsAt(zoom: Int): Boolean = zoomRange?.contains(zoom) ?: true

    /** Whether it draws tiles of its own where no raster map has any, rather than only into theirs. */
    val fills: Boolean get() = isVector && fill != VectorFill.None && zoomRange != null
}

/**
 * Where a vector map draws at levels the raster maps don't have. A combination normally has tiles
 * only where its raster maps do; a filling vector map adds its own, so it can show alone at, say,
 * levels 0 to 10, with a raster map taking over from 11.
 */
enum class VectorFill {
    None,
    RasterArea,
    VectorArea,
    ;

    companion object {
        /** The deepest level a vector map fills to. Each level is four times the tiles of the one above. */
        const val MAX_LEVEL = 20

        /** More tiles than this to fill is warned about, and saved only once agreed to: it takes days and tens of gigabytes. */
        const val MAX_TILES = 5_000_000L
    }
}

/**
 * This map's info within the zoom levels [range] chosen for it: its levels narrowed to the range, and
 * how far in it may be zoomed no further than the range. Null leaves it as it is. The levels can end
 * up empty (min above max) when the range misses every level the map has.
 */
fun OfflineMapInfo.limitedTo(range: IntRange?): OfflineMapInfo {
    if (range == null) return this
    val min = maxOf(minZoom, range.first)
    val max = minOf(maxZoom, range.last)
    return copy(minZoom = min, maxZoom = max, maxViewZoom = minOf(maxViewZoom ?: maxZoom, range.last).coerceAtLeast(max))
}

val OfflineMapInfo.hasLevels: Boolean get() = minZoom <= maxZoom

/**
 * How big each saved tile image is. Handhelds have dense screens and stretch a 256-pixel tile to fit,
 * which blurs text a vector map was drawn with; at [High] the vector map is drawn at twice the size,
 * so it stays sharp. Raster tiles have no more detail to give, so only a combination with a vector
 * map is saved at [High]; see [tileSizeFor].
 */
enum class TileResolution(val pixels: Int) {
    Standard(256),
    High(512),
    ;

    /** The tile size [layers] are saved at with this resolution. */
    fun tileSizeFor(layers: List<CombineLayer>): Int = if (layers.any { it.isVector }) pixels else Standard.pixels

    companion object {
        const val STANDARD_TILE = 256
    }
}

/**
 * What saving a combination with vector maps will take: [tiles] tile images to draw (the places the
 * raster maps have tiles, at their zoom levels), and roughly how long.
 */
data class CombineEstimate(
    val tiles: Long,
    val seconds: Long,
    /** Tiles filling vector maps make of their own. */
    val filledTiles: Long = 0,
) {
    /** Past [VectorFill.MAX_TILES]: saving is allowed, but only once agreed to. */
    val isOverLimit: Boolean get() = filledTiles > VectorFill.MAX_TILES

    /** Roughly how much space the drawn tiles take, in bytes: PNGs of a map, about 12 kB at 256 px. */
    fun approxBytes(tileSize: Int): Long = tiles * 12_000L * (tileSize.toLong() * tileSize) / (256L * 256)
}

object CombineRules {
    /** Why [layers] can't be combined, or null when they can. Vector maps go where raster maps are. */
    fun problem(layers: List<CombineLayer>): ValidationProblem? = when {
        layers.size < 2 -> ValidationProblem.CombineTooFewMaps
        layers.none { !it.isVector } -> ValidationProblem.CombineNoRaster
        else -> null
    }
}

/**
 * How far saving a combined raster map has got: copying the tiles of source [index] (from 1) of
 * [count], or, with [blending], mixing the tiles where the see-through map [sourceName] lies over others.
 */
data class CombineProgress(
    val index: Int,
    val count: Int,
    val sourceName: String,
    val blending: Blending? = null,
    /** While copying: tiles copied so far from all the raster maps, of all there are to copy. */
    val copying: Blending? = null,
) {
    data class Blending(val done: Int, val total: Int)
}

object CombinedMapNames {
    /** A starting name for maps combined from [sources]: their names joined, kept short. */
    fun suggest(sources: List<OfflineMapFile>): String =
        sources.joinToString("_") { it.name.substringBeforeLast('.') }.take(48).trimEnd('_', '-', '.', ' ').ifEmpty { "Combined" }

    /** Why [name] can't name a new map in [existing], or null when it can. */
    fun problem(name: String, existing: List<OfflineMapFile>): ValidationProblem? {
        ThemeNames.problem(name)?.let { return it }
        val file = "${name.trim()}${FileExtensions.RASTER_MAP_SUFFIX}"
        return if (existing.any { it.name.equals(file, ignoreCase = true) }) ValidationProblem.CombinedMapExists(file) else null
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

/**
 * How this map is used, in one line, given the zoom [levels] it is drawn at (null when none are left):
 * "vector, labels only, 50% opacity, levels 12–15". Shown before saving and kept in the saved map.
 */
fun CombineLayer.settingsText(levels: IntRange?): String = listOfNotNull(
    if (isVector) "vector" else "raster",
    if (isVector) (if (labelsOnly) "labels only" else "in full") else null,
    if (isSeeThrough) "${kotlin.math.round(opacity * 100).toInt()}% opacity" else null,
    levels?.takeIf { !it.isEmpty() }?.let { "levels ${it.first}–${it.last}" } ?: "no levels left",
    if (fills) {
        when (fill) {
            VectorFill.None -> "Only drawn into the raster maps' tiles"
            VectorFill.RasterArea -> "fills levels without raster tiles over the raster maps' area"
            VectorFill.VectorArea -> "fills levels without raster tiles over its own area"
        }
    } else null,
).joinToString(", ")

/** How many tiles cover [area] at each of [levels]: what filling it means. */
fun tilesToFill(area: GeoBounds, levels: IntRange): Long = levels.sumOf { zoom ->
    val (columns, rows) = TileGrid.tmsRange(area, zoom)
    (columns.last - columns.first + 1).toLong() * (rows.last - rows.first + 1)
}

/** Zoom levels as runs: 4, 7, 8, 9, 12 is "4, 7–9, 12". */
fun formatLevels(levels: List<Int>): String {
    val sorted = levels.distinct().sorted()
    if (sorted.isEmpty()) return ""
    val runs = mutableListOf<IntRange>()
    var start = sorted.first()
    var end = start
    for (level in sorted.drop(1)) {
        if (level == end + 1) end = level else { runs += start..end; start = level; end = level }
    }
    runs += start..end
    return runs.joinToString(", ") { if (it.first == it.last) "${it.first}" else "${it.first}–${it.last}" }
}

/**
 * The vector maps whose zoom range leaves them out of some of the raster maps' [rasterLevels], with
 * those levels. A vector map there is missing from part of the saved map, which is easy to set by
 * accident and hard to see, so it is warned of before saving.
 */
fun vectorGaps(layers: List<CombineLayer>, rasterLevels: IntRange?): List<Pair<CombineLayer, List<Int>>> {
    if (rasterLevels == null || rasterLevels.isEmpty()) return emptyList()
    return layers.filter { it.isVector }.mapNotNull { layer ->
        rasterLevels.filterNot { layer.showsAt(it) }.takeIf { it.isNotEmpty() }?.let { layer to it }
    }
}

/** The levels from the lowest to the highest of [ranges], or null when there are none. */
fun spanOf(ranges: List<IntRange>): IntRange? =
    ranges.filterNot { it.isEmpty() }.takeIf { it.isNotEmpty() }?.let { all -> all.minOf { it.first }..all.maxOf { it.last } }

/** The part of this area inside [other], or null when they don't meet. */
fun GeoBounds.intersect(other: GeoBounds): GeoBounds? {
    val result = GeoBounds(maxOf(south, other.south), maxOf(west, other.west), minOf(north, other.north), minOf(east, other.east))
    return result.takeIf { it.south < it.north && it.west < it.east }
}

/** About how wide and tall the area is on the ground, in kilometres (the width at its middle). */
fun GeoBounds.sizeKm(): Pair<Double, Double> {
    val kmPerDegree = 111.32
    val width = (east - west) * kmPerDegree * cos(center.latitude * PI / 180)
    return width to (north - south) * kmPerDegree
}

/**
 * The area to save typed as four numbers in degrees, or why it can't be: the order and the range
 * of each are checked, so a swapped north and south is caught before saving.
 */
fun cropFrom(north: String, south: String, west: String, east: String): Result<GeoBounds> {
    fun refuse(problem: ValidationProblem): Nothing = throw HostError.Invalid(problem)
    fun number(text: String, field: MapCoordinateField, limit: Int): Double {
        val value = text.trim().replace(',', '.').toDoubleOrNull() ?: refuse(ValidationProblem.MapDegreesNotNumber(field))
        if (value < -limit || value > limit) refuse(ValidationProblem.DegreesOutOfRange(field, limit))
        return value
    }
    return runCatching {
        val n = number(north, MapCoordinateField.North, 85)
        val s = number(south, MapCoordinateField.South, 85)
        val w = number(west, MapCoordinateField.West, 180)
        val e = number(east, MapCoordinateField.East, 180)
        if (n <= s) refuse(ValidationProblem.CropNorthBelowSouth)
        if (e <= w) refuse(ValidationProblem.CropEastBelowWest)
        GeoBounds(s, w, n, e)
    }
}
