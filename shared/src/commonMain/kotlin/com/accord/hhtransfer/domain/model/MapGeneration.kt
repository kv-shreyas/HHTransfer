package com.accord.hhtransfer.domain.model

/**
 * A program that map generation runs. The app doesn't include them: each is downloaded once and found
 * on this computer. [title] names it in messages; what each is for and how to get it is the screen's.
 */
enum class MapTool(val title: String) {
    Java("Java 17 or later"),
    Osmosis("Osmosis"),
    MapWriter("Mapsforge map-writer plug-in"),
    PoiWriter("Mapsforge POI-writer plug-in"),
    Osmium("osmium-tool"),
    Gdal("GDAL"),
    GraphHopper("GraphHopper"),
}

/**
 * Whether [tool] is ready: where it was found or set ([path]), its [version] when it can be told, and
 * what is wrong ([problem]) if it can't be used yet.
 */
data class ToolStatus(val tool: MapTool, val path: String? = null, val version: String? = null, val problem: String? = null) {
    val isReady: Boolean get() = path != null && problem == null
}

/**
 * A vector map to build from OpenStreetMap data: two or more [sources] are merged first (vector +
 * vector), and [area] limits it to a rectangle. [withSearch] and [withRouting] make the rest of a full
 * SmartNav map set, beside the .map.
 */
data class VectorMapRequest(
    val name: String,
    /** `.osm.pbf` files. */
    val sources: List<String>,
    val area: GeoBounds? = null,
    /** Name languages to keep, like "en,hi"; empty for the map-writer's default. */
    val languages: String = "",
    val startPoint: GeoPoint? = null,
    val startZoom: Int? = null,
    val comment: String = "",
    /** The map-writer's tag mapping file, which decides which OpenStreetMap tags go in; null for its own. */
    val tagMapping: String? = null,
    /** A theme `.xml` to put beside the map as `<name>.xml`. */
    val theme: String? = null,
    /** Work on disk rather than in memory: needed for a country, slower for a city. */
    val onDisk: Boolean = true,
    val withSearch: Boolean = false,
    val withRouting: Boolean = false,
    /**
     * Leave out, before writing, the data the map doesn't show (house numbers, history, tags the tag
     * mapping doesn't list), and give routing just the roads. The map comes out the same, faster.
     * Done with osmium when it is set up; without it, everything is written as before.
     */
    val leaveOutUnused: Boolean = true,
) {
    val requiredTools: Set<MapTool>
        get() = buildSet {
            add(MapTool.Java)
            add(MapTool.Osmosis)
            add(MapTool.MapWriter)
            if (sources.size > 1 || area != null) add(MapTool.Osmium)
            if (withSearch) add(MapTool.PoiWriter)
            if (withRouting) add(MapTool.GraphHopper)
        }

    /** Why it can't be built, or null when it can. */
    fun problem(): String? = when {
        name.isBlank() -> "Give the map a name."
        ThemeNames.problem(name) != null -> ThemeNames.problem(name)
        sources.isEmpty() -> "Add at least one .osm.pbf file."
        sources.any { !it.endsWith(".osm.pbf", ignoreCase = true) && !it.endsWith(".pbf", ignoreCase = true) } ->
            "Sources must be OpenStreetMap .osm.pbf files."
        area != null && (area.south >= area.north || area.west >= area.east) -> "The area's south must be below its north, and its west left of its east."
        area != null && (area.south < -85.06 || area.north > 85.06 || area.west < -180 || area.east > 180) -> "The area must be within latitude ±85 and longitude ±180."
        startZoom != null && startZoom !in 0..21 -> "The start zoom must be from 0 to 21."
        else -> null
    }
}

enum class RasterTileFormat(val title: String, val gdalName: String) {
    Png("PNG: maps, text and lines; keeps see-through parts", "PNG"),
    Jpeg("JPEG: photos and imagery; much smaller files", "JPEG"),
}

/**
 * A raster map to make from images that know where they are on Earth (GeoTIFF and others GDAL reads).
 * Two or more [sources] are joined into one (raster + raster); where they overlap, the one earlier in
 * the list is shown. [maxZoom] null keeps the images' own detail.
 */
data class RasterMapRequest(
    val name: String,
    val sources: List<String>,
    val minZoom: Int = 8,
    val maxZoom: Int? = null,
    val format: RasterTileFormat = RasterTileFormat.Png,
    /** JPEG quality, 1 to 100. */
    val quality: Int = 85,
) {
    val requiredTools: Set<MapTool> get() = setOf(MapTool.Gdal)

    fun problem(): String? = when {
        name.isBlank() -> "Give the map a name."
        ThemeNames.problem(name) != null -> ThemeNames.problem(name)
        sources.isEmpty() -> "Add at least one image."
        minZoom !in 0..22 -> "The lowest zoom must be from 0 to 22."
        maxZoom != null && maxZoom !in 0..22 -> "The highest zoom must be from 0 to 22."
        maxZoom != null && maxZoom < minZoom -> "The highest zoom must not be below the lowest."
        quality !in 1..100 -> "JPEG quality must be from 1 to 100."
        else -> null
    }
}

enum class StepState { Waiting, Running, Done, Failed }

/** One stage of a job, like "Write the map"; [percent] when the tool says how far it has got. */
data class GenerationStep(val title: String, val state: StepState = StepState.Waiting, val percent: Int? = null)

/** What a running job reports, in order. A failure ends the flow with a [HostError] instead. */
sealed interface GenerationEvent {
    /** Where this job's log is: every command, what the tools printed, and how it ended. */
    data class LogFile(val path: String) : GenerationEvent

    /**
     * The steps it will take, before the first starts, with about how many seconds each should take on
     * this computer (null where it can't be told).
     */
    data class Planned(
        val steps: List<String>,
        val estimates: List<Long?> = steps.map { null },
        /** The steps (by place) that run side by side; the job takes as long as the slowest of them. */
        val together: List<Int> = emptyList(),
    ) : GenerationEvent

    /** Better estimates, once a step has made what the next ones work on. */
    data class Reestimated(val estimates: List<Long?>) : GenerationEvent
    data class StepStarted(val index: Int, val command: String) : GenerationEvent
    data class StepProgress(val index: Int, val percent: Int) : GenerationEvent
    data class StepFinished(val index: Int) : GenerationEvent
    /** A line the tool printed. */
    data class Log(val line: String) : GenerationEvent
    data class Finished(val map: GeneratedMap) : GenerationEvent
}

/**
 * What a job made, in [folder]: the map file first, then anything that goes beside it (the .json, the
 * search .sqlite, the -gh routing folder, the theme). All of it is staged together.
 */
data class GeneratedMap(val name: String, val kind: OfflineMapKind, val folder: String, val files: List<String>) {
    val mapFile: String get() = files.first()
}

/**
 * SmartNav's `.json` beside a raster map: the area, its centre, and the zoom levels it may be viewed
 * at, as the SmartNav files have them.
 */
object SmartNavRasterJson {
    fun of(bounds: GeoBounds?, minZoom: Int, maxZoom: Int): String {
        val fields = buildList {
            add("\"zoom_min\":$minZoom")
            add("\"zoom_max\":$maxZoom")
            bounds?.let {
                add("\"center_latitude\":${it.center.latitude}")
                add("\"center_longitude\":${it.center.longitude}")
                add("\"min_latitude\":${it.south}")
                add("\"min_longitude\":${it.west}")
                add("\"max_latitude\":${it.north}")
                add("\"max_longitude\":${it.east}")
            }
        }
        return fields.joinToString(",", "{", "}")
    }
}
