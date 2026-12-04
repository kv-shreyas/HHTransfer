package com.accord.hhtransfer.mapgen

import com.accord.hhtransfer.domain.model.GeoBounds
import com.accord.hhtransfer.domain.model.RasterMapRequest
import com.accord.hhtransfer.domain.model.RasterTileFormat
import com.accord.hhtransfer.domain.model.VectorMapRequest

/**
 * The command lines for building a vector map. Each is a list, one argument per item, so paths and a
 * comment with spaces reach the tool whole.
 */
internal object VectorCommands {

    /** osmium merges sorted extracts (as Geofabrik's are), keeping one copy of anything in both. */
    fun merge(osmium: String, sources: List<String>, output: String): List<String> =
        listOf(osmium, "merge", "--progress", "--overwrite", "-o", output) + sources

    /** Keeps what is inside [area]; whole ways crossing its edge are kept, so roads don't stop short. */
    fun cut(osmium: String, input: String, area: GeoBounds, output: String): List<String> =
        listOf(osmium, "extract", "--progress", "--overwrite", "--set-bounds", "-b", "${area.west},${area.south},${area.east},${area.north}", "-o", output, input)

    /**
     * Keeps the objects matching [expressions] (like `nwr/highway`) and what they are made of (a
     * way's nodes, a relation's members), with all their tags; the rest is left out.
     */
    fun filter(osmium: String, input: String, expressions: List<String>, output: String): List<String> =
        listOf(osmium, "tags-filter", "--progress", "--overwrite", "-o", output, input) + expressions

    /** What routing reads: roads and ferries, turn restrictions, and barriers on the roads. */
    val ROADS = listOf("w/highway", "w/route=ferry", "r/type=restriction", "n/barrier")

    /** Osmosis with the Mapsforge map-writer plug-in. Options left empty are left to the writer. */
    fun writeMap(osmosis: String, input: String, output: String, request: VectorMapRequest, threads: Int): List<String> = buildList {
        addAll(listOf(osmosis, "--read-pbf", "file=$input", "--mapfile-writer", "file=$output", "type=${if (request.onDisk) "hd" else "ram"}", "threads=$threads"))
        // The map-writer's bounding box is south, west, north, east.
        request.area?.let { add("bbox=${it.south},${it.west},${it.north},${it.east}") }
        request.startPoint?.let { add("map-start-position=${it.latitude},${it.longitude}") }
        request.startZoom?.let { add("map-start-zoom=$it") }
        request.languages.trim().takeIf { it.isNotEmpty() }?.let { add("preferred-languages=${it.replace(" ", "")}") }
        request.comment.trim().takeIf { it.isNotEmpty() }?.let { add("comment=$it") }
        request.tagMapping?.let { add("tag-conf-file=$it") }
    }

    /** Osmosis with the Mapsforge POI-writer: the .sqlite SmartNav searches places in. */
    fun writeSearch(osmosis: String, input: String, output: String): List<String> =
        listOf(osmosis, "--read-pbf", "file=$input", "--poi-writer", "file=$output", "ways=true")

    /** GraphHopper's import: builds the routing graph into [graph], as its configuration says. */
    fun routing(java: String, jar: String, config: String, input: String, graph: String, memoryMb: Long): List<String> = listOf(
        java, "-Xmx${memoryMb}m", "-XX:+UseParallelGC",
        "-Ddw.graphhopper.datareader.file=$input", "-Ddw.graphhopper.graph.location=$graph",
        "-jar", jar, "import", config,
    )
}

/** The command lines for making a raster map with GDAL. */
internal object RasterCommands {

    /** One image of them all. gdalbuildvrt shows the last file where they overlap, so the list goes in reversed. */
    fun join(gdalbuildvrt: String, sources: List<String>, output: String): List<String> =
        listOf(gdalbuildvrt, "-overwrite", output) + sources.asReversed()

    /** In Web Mercator, at the detail of zoom [maxZoom]; outside the images stays see-through. */
    fun resample(gdalwarp: String, input: String, output: String, maxZoom: Int): List<String> {
        val resolution = metresPerPixel(maxZoom).toString()
        return listOf(
            gdalwarp, "-overwrite", "-t_srs", "EPSG:3857", "-tr", resolution, resolution,
            // Several threads: one for reading, the warping split across every core.
            "-multi", "-wo", "NUM_THREADS=ALL_CPUS",
            "-r", "bilinear", "-dstalpha", "-co", "TILED=YES", "-co", "COMPRESS=DEFLATE", "-co", "BIGTIFF=IF_SAFER",
            input, output,
        )
    }

    /** The MBTiles file, at the image's own detail (or what [resample] set). */
    fun tile(gdalTranslate: String, input: String, output: String, request: RasterMapRequest): List<String> = buildList {
        addAll(listOf(gdalTranslate, "-of", "MBTILES", "-co", "TILE_FORMAT=${request.format.gdalName}"))
        if (request.format == RasterTileFormat.Jpeg) addAll(listOf("-co", "QUALITY=${request.quality}"))
        addAll(listOf("-co", "RESAMPLING=BILINEAR", "-co", "NAME=${request.name}", input, output))
    }

    /** The zoom levels below the deepest, each half the detail of the one above. */
    fun lowerLevels(gdaladdo: String, file: String, factors: List<Int>): List<String> =
        listOf(gdaladdo, "-r", "average", file) + factors.map { it.toString() }
}

/**
 * Turns a tool's output, which arrives in pieces, into whole lines for the log. Progress lines end
 * with a carriage return rather than a newline, and each is a line of its own.
 */
internal class LineSplitter(private val onLine: (String) -> Unit) {
    private val pending = StringBuilder()

    fun add(text: String) {
        for (char in text) {
            if (char == '\n' || char == '\r') emit() else pending.append(char)
        }
    }

    fun flush() = emit()

    private fun emit() {
        val line = pending.toString().trim()
        pending.clear()
        if (line.isNotEmpty()) onLine(if (line.length > MAX_LINE) line.take(MAX_LINE) + "…" else line)
    }

    private companion object {
        const val MAX_LINE = 400
    }
}
