package com.accord.hhtransfer.domain.model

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
}

fun GeoBounds.intersects(other: GeoBounds): Boolean =
    south <= other.north && north >= other.south && west <= other.east && east >= other.west

/** Whether the map described by this info is drawn in [view]. */
fun OfflineMapInfo.visibilityIn(view: MapView): LayerVisibility = when {
    bounds?.intersects(view.area) == false -> LayerVisibility.OutOfView
    view.tileZoom < minZoom -> LayerVisibility.ZoomInToSee
    view.tileZoom > maxZoom -> LayerVisibility.ZoomOutToSee
    else -> LayerVisibility.Showing
}
