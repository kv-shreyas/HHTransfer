package com.accord.hhtransfer.domain.model

/** The two kinds of offline map SmartNav reads: Mapsforge vector files and MBTiles raster files. */
enum class OfflineMapKind(val title: String) {
    Vector("Vector"),
    Raster("Raster"),
    ;

    companion object {
        /** `.map` covers SmartNav's `.shp.map` and `.enc.map` files too, which are Mapsforge files as well. */
        fun of(fileName: String): OfflineMapKind? = when {
            fileName.endsWith(FileExtensions.VECTOR_MAP_SUFFIX, ignoreCase = true) -> Vector
            fileName.endsWith(FileExtensions.RASTER_MAP_SUFFIX, ignoreCase = true) -> Raster
            else -> null
        }
    }
}

/** A map file on this computer that can be previewed. [location] is the folder it is in, for display. */
data class OfflineMapFile(
    val name: String,
    val path: String,
    val kind: OfflineMapKind,
    val sizeBytes: Long = 0,
    val location: String = "",
)

data class GeoPoint(val latitude: Double, val longitude: Double)

data class GeoBounds(val south: Double, val west: Double, val north: Double, val east: Double) {
    val center: GeoPoint get() = GeoPoint((south + north) / 2, (west + east) / 2)
}

/**
 * What the viewer needs to know about an open map. [minZoom] to [maxZoom] are the zoom levels the map
 * has tiles for; the viewer scales the nearest level beyond them.
 */
data class OfflineMapInfo(
    val bounds: GeoBounds?,
    val minZoom: Int,
    val maxZoom: Int,
    val start: GeoPoint? = null,
    val startZoom: Int? = null,
    /** The render theme a vector map is drawn with, or the tile image format of a raster map. */
    val style: String,
    /** How far in the map may be zoomed, when it says so (SmartNav's raster .json `zoom_max`). */
    val maxViewZoom: Int? = null,
    /** The theme file a vector map is drawn with on the handhelds, when it has one. */
    val themePath: String? = null,
)

enum class MapHitKind { Point, Line, Area }

/** One thing in a vector map file: its OpenStreetMap tags, like `highway=motorway` and `name=NH 48`. */
data class MapHit(val tags: Map<String, String>, val kind: MapHitKind) {
    val name: String? get() = tags["name"]?.substringBefore('\r')?.takeIf { it.isNotBlank() }

    /** The tag that says what it is (`highway=motorway`), passing over names, numbers and heights. */
    val mainTag: String? get() = tags.entries.firstOrNull { it.key !in descriptiveKeys }?.let { "${it.key}=${it.value}" }

    private companion object {
        val descriptiveKeys = setOf("name", "ref", "ele", "layer", "addr:housenumber", "addr:street", "int_name", "loc_name", "alt_name")
    }
}

/** An open offline map. Tiles use the usual Web Mercator XYZ numbering, 256 pixels square. */
interface OfflineMap {
    val file: OfflineMapFile
    val info: OfflineMapInfo

    /** The encoded image (PNG, JPEG or WebP) for one tile, or null where the map has nothing. */
    suspend fun tile(zoom: Int, x: Int, y: Int): ByteArray?

    /**
     * What the map file has at [point], as seen at [zoom]: nearest first, with the areas the point is
     * inside last. Only vector maps know; a raster map is just pictures.
     */
    suspend fun featuresAt(point: GeoPoint, zoom: Int): List<MapHit> = emptyList()

    /** Releases the file. Tiles asked for afterwards come back null. */
    fun close()
}

/** The map files anywhere in a workspace folder, vector first. */
fun LocalFolder.offlineMaps(): List<OfflineMapFile> =
    files.mapNotNull { file ->
        OfflineMapKind.of(file.name)?.let { kind ->
            val location = if (file.relativeDirectory.isEmpty()) name else "$name/${file.relativeDirectory}"
            OfflineMapFile(file.name, file.path, kind, file.sizeBytes, location)
        }
    }.sortedWith(compareBy({ it.kind }, { it.name.lowercase() }))
