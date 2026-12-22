package com.accord.hhtransfer.domain.model

/**
 * A program that map generation runs. The app doesn't include them: each is downloaded once and found
 * on this computer. What each is called, is for and how to get it is the screen's.
 */
enum class MapTool { Java, Osmosis, MapWriter, PoiWriter, Osmium, Gdal, GraphHopper }

/**
 * Whether [tool] is ready: where it was found or set ([path]), its [version] when it can be told, and
 * what is wrong ([problem]) if it can't be used yet.
 */
data class ToolStatus(val tool: MapTool, val path: String? = null, val version: String? = null, val problem: ToolProblem? = null) {
    val isReady: Boolean get() = path != null && problem == null
}

/** Why a [MapTool] can't be used yet. The UI words each. */
sealed interface ToolProblem {
    data object NotFound : ToolProblem
    data object DidNotStart : ToolProblem
    data class JavaTooOld(val version: String) : ToolProblem
    data class FileGone(val name: String) : ToolProblem
    data object WindowsLauncher : ToolProblem
    data class NotExecutable(val path: String) : ToolProblem
    data object NotUnzippedOsmosis : ToolProblem
    data class PluginNotInstalled(val folder: String) : ToolProblem
    data class PluginDuplicates(val names: List<String>) : ToolProblem
    data object PluginPlainJar : ToolProblem
    data class GdalCompanionsMissing(val programs: List<String>) : ToolProblem
    data object ChooseGraphHopperJar : ToolProblem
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
    fun problem(): ValidationProblem? = when {
        name.isBlank() -> ValidationProblem.MapNameBlank
        ThemeNames.problem(name) != null -> ThemeNames.problem(name)
        sources.isEmpty() -> ValidationProblem.MapNoOsmSources
        sources.any { !it.endsWith(".osm.pbf", ignoreCase = true) && !it.endsWith(".pbf", ignoreCase = true) } ->
            ValidationProblem.MapSourcesNotOsm
        area != null && (area.south >= area.north || area.west >= area.east) -> ValidationProblem.MapAreaInverted
        area != null && (area.south < -85.06 || area.north > 85.06 || area.west < -180 || area.east > 180) -> ValidationProblem.MapAreaOutOfRange
        startZoom != null && startZoom !in 0..21 -> ValidationProblem.MapStartZoomOutOfRange
        else -> null
    }
}

enum class RasterTileFormat(val gdalName: String) {
    Png("PNG"),
    Jpeg("JPEG"),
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

    fun problem(): ValidationProblem? = when {
        name.isBlank() -> ValidationProblem.MapNameBlank
        ThemeNames.problem(name) != null -> ThemeNames.problem(name)
        sources.isEmpty() -> ValidationProblem.MapNoImages
        minZoom !in 0..22 -> ValidationProblem.MapMinZoomOutOfRange
        maxZoom != null && maxZoom !in 0..22 -> ValidationProblem.MapMaxZoomOutOfRange
        maxZoom != null && maxZoom < minZoom -> ValidationProblem.MapMaxZoomBelowMin
        quality !in 1..100 -> ValidationProblem.MapQualityOutOfRange
        else -> null
    }
}

enum class StepState { Waiting, Running, Done, Failed }

/** A stage of making a map. The UI words each. */
sealed interface MapStep {
    data object Join : MapStep
    data object Tiles : MapStep
    data object LowerLevels : MapStep
    data object WriteJson : MapStep
    data object Merge : MapStep
    data object Cut : MapStep
    data object LeaveOut : MapStep
    data object Roads : MapStep
    data object WriteMap : MapStep
    data object WriteSearch : MapStep
    data object BuildRouting : MapStep
    data object AddTheme : MapStep
    /** Resampling the images to the detail of [zoom]. */
    data class Resample(val zoom: Int) : MapStep
}

/** One stage of a job, like [MapStep.WriteMap]; [percent] when the tool says how far it has got. */
data class GenerationStep(val name: MapStep, val state: StepState = StepState.Waiting, val percent: Int? = null)

/** What a running job reports, in order. A failure ends the flow with a [HostError] instead. */
sealed interface GenerationEvent {
    /** Where this job's log is: every command, what the tools printed, and how it ended. */
    data class LogFile(val path: String) : GenerationEvent

    /**
     * The steps it will take, before the first starts, with about how many seconds each should take on
     * this computer (null where it can't be told).
     */
    data class Planned(
        val steps: List<MapStep>,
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
