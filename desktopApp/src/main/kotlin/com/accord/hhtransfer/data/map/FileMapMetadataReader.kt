package com.accord.hhtransfer.data.map

import com.accord.hhtransfer.domain.model.ValidationProblem
import com.accord.hhtransfer.domain.model.GeoBounds
import com.accord.hhtransfer.domain.model.HostError
import com.accord.hhtransfer.domain.model.MapMetadata
import com.accord.hhtransfer.domain.model.MetadataEntry
import com.accord.hhtransfer.domain.model.MetadataSection
import com.accord.hhtransfer.domain.model.OfflineMapFile
import com.accord.hhtransfer.domain.model.OfflineMapKind
import com.accord.hhtransfer.domain.model.TileGrid
import com.accord.hhtransfer.domain.repository.MapMetadataReader
import java.io.ByteArrayInputStream
import java.io.File
import java.sql.Connection
import java.sql.DriverManager
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.imageio.ImageIO
import kotlin.math.abs
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.mapsforge.map.reader.MapFile
import org.sqlite.SQLiteConfig

/**
 * Reads a map file's own description. For an MBTiles file: its `metadata` table as written, what its
 * tiles really are (format, size, how many at each zoom level and where), SmartNav's `.json` beside it,
 * and its tables. For a Mapsforge file: its header, the theme SmartNav would use, and its tags.
 */
class FileMapMetadataReader : MapMetadataReader {

    override suspend fun read(file: OfflineMapFile): Result<MapMetadata> = withContext(Dispatchers.IO) {
        try {
            val source = File(file.path)
            if (!source.isFile) throw HostError.Invalid(ValidationProblem.FileGone(file.name))
            val sections = when (file.kind) {
                OfflineMapKind.Raster -> raster(source)
                OfflineMapKind.Vector -> vector(source)
            }
            Result.success(MapMetadata(file, listOf(fileSection(source)) + sections))
        } catch (error: CancellationException) {
            throw error
        } catch (error: HostError) {
            Result.failure(error)
        } catch (error: Exception) {
            Result.failure(HostError.Unexpected(error))
        }
    }

    private fun fileSection(source: File) = MetadataSection(
        "File",
        listOf(
            MetadataEntry("Name", source.name),
            MetadataEntry("Folder", source.absoluteFile.parent.orEmpty(), code = true),
            MetadataEntry("Size", "${size(source.length())} (${"%,d".format(source.length())} bytes)"),
            MetadataEntry("Modified", date(source.lastModified())),
        ),
    )

    // ---- MBTiles ----------------------------------------------------------------------------------

    private fun raster(source: File): List<MetadataSection> {
        val config = SQLiteConfig().apply { setReadOnly(true) }
        return try {
            DriverManager.getConnection("jdbc:sqlite:${source.absolutePath}", config.toProperties()).use { db ->
                val metadata = metadataRows(db)
                listOfNotNull(metadataSection(metadata), tilesSection(db, metadata["format"]), sidecarSection(source), schemaSection(db))
            }
        } catch (error: java.sql.SQLException) {
            throw HostError.Invalid(ValidationProblem.NotMbTiles(source.name, error.message.orEmpty()))
        }
    }

    private fun metadataRows(db: Connection): Map<String, String> = runCatching {
        db.createStatement().use { statement ->
            statement.executeQuery("SELECT name, value FROM metadata").use { rows ->
                buildMap { while (rows.next()) put(rows.getString(1).orEmpty(), rows.getString(2).orEmpty()) }
            }
        }
    }.getOrDefault(emptyMap())

    /** The metadata table as written, the usual MBTiles keys first. */
    private fun metadataSection(metadata: Map<String, String>): MetadataSection {
        if (metadata.isEmpty()) return MetadataSection("MBTiles metadata", emptyList(), note = "This file has no metadata table, or it is empty.")
        val known = listOf("name", "description", "type", "version", "format", "bounds", "center", "minzoom", "maxzoom", "attribution", "scheme")
        val ordered = metadata.entries.sortedWith(compareBy({ entry -> known.indexOf(entry.key.lowercase()).let { if (it < 0) known.size else it } }, { it.key.lowercase() }))
        return MetadataSection(
            "MBTiles metadata",
            ordered.map { (key, value) -> MetadataEntry(key, shorten(value), code = true) },
            note = "As written in the file's metadata table.",
        )
    }

    /** What the tiles really are, which the metadata doesn't always say right. */
    private fun tilesSection(db: Connection, declaredFormat: String?): MetadataSection {
        val levels = db.createStatement().use { statement ->
            statement.executeQuery(
                "SELECT zoom_level, COUNT(*), MIN(tile_column), MAX(tile_column), MIN(tile_row), MAX(tile_row) FROM tiles GROUP BY zoom_level ORDER BY zoom_level",
            ).use { rows ->
                buildList {
                    while (rows.next()) {
                        val zoom = rows.getInt(1)
                        add(Triple(zoom, rows.getLong(2), TileGrid.area(zoom, rows.getInt(3)..rows.getInt(4), rows.getInt(5)..rows.getInt(6))))
                    }
                }
            }
        }
        val first = db.createStatement().use { statement ->
            statement.executeQuery("SELECT tile_data FROM tiles LIMIT 1").use { if (it.next()) it.getBytes(1) else null }
        }
        val format = first?.let(::imageFormat)
        val entries = buildList {
            add(MetadataEntry("Tiles", "%,d".format(levels.sumOf { it.second })))
            add(MetadataEntry("Zoom levels", if (levels.isEmpty()) "None" else "${levels.first().first} to ${levels.last().first}"))
            first?.let { bytes ->
                val dimensions = imageSize(bytes)?.let { (w, h) -> ", $w × $h px" }.orEmpty()
                add(MetadataEntry("Tile images", (format ?: "Not a known image format") + dimensions))
            }
            if (format != null && declaredFormat != null && !sameFormat(declaredFormat, format)) {
                add(MetadataEntry("Note", "The metadata says \"$declaredFormat\", but the tiles are $format. Most readers go by the tiles."))
            }
            levels.forEach { (zoom, count, area) ->
                add(MetadataEntry("Level $zoom", "${"%,d".format(count)} ${if (count == 1L) "tile" else "tiles"} · ${area(area)}", code = true))
            }
        }
        return MetadataSection("Tiles", entries, note = "Counted from the tiles themselves. Each level's area is where its tiles are; a level may cover only part of the map.")
    }

    /** SmartNav's raster `.json`, which sets the area and how far in the map can be zoomed. */
    private fun sidecarSection(source: File): MetadataSection? {
        val json = File(source.parentFile, source.nameWithoutExtension + ".json").takeIf { it.isFile } ?: return null
        val pairs = Regex("\"([^\"]+)\"\\s*:\\s*(\"[^\"]*\"|[^,}\\s]+)").findAll(json.readText()).map { it.groupValues[1] to it.groupValues[2].trim('"') }.toList()
        return MetadataSection(
            "SmartNav .json",
            listOf(MetadataEntry("File", json.name, code = true)) + pairs.map { (key, value) -> MetadataEntry(key, value, code = true) },
            note = "Kept beside the map; SmartNav reads its area and zoom levels from it.",
        )
    }

    private fun schemaSection(db: Connection): MetadataSection {
        val objects = db.createStatement().use { statement ->
            statement.executeQuery("SELECT type, name FROM sqlite_master WHERE type IN ('table', 'view', 'index') AND name NOT LIKE 'sqlite_%' ORDER BY type, name").use { rows ->
                buildList { while (rows.next()) add(rows.getString(1) to rows.getString(2)) }
            }
        }
        return MetadataSection(
            "Database",
            objects.groupBy({ it.first }, { it.second }).map { (type, names) -> MetadataEntry(type.replaceFirstChar { it.uppercase() } + "s", names.joinToString(", "), code = true) },
        )
    }

    // ---- Mapsforge --------------------------------------------------------------------------------

    private fun vector(source: File): List<MetadataSection> {
        val mapFile = try {
            MapFile(source)
        } catch (error: Exception) {
            throw HostError.Invalid(ValidationProblem.NotMapsforgeMap(source.name, error.message))
        }
        try {
            val info = mapFile.mapFileInfo
            val box = info.boundingBox
            val header = MetadataSection(
                "Map header",
                listOfNotNull(
                    MetadataEntry("Format", "Mapsforge binary map, version ${info.fileVersion}"),
                    MetadataEntry("Map data date", date(info.mapDate)),
                    info.createdBy?.takeIf { it.isNotBlank() }?.let { MetadataEntry("Created by", it) },
                    info.comment?.takeIf { it.isNotBlank() }?.let { MetadataEntry("Comment", shorten(it)) },
                    MetadataEntry("Projection", info.projectionName.orEmpty()),
                    MetadataEntry("Tile size", "${info.tilePixelSize} px"),
                    MetadataEntry("Zoom levels", "${info.zoomLevelMin} to ${info.zoomLevelMax}, in ${info.numberOfSubFiles} parts"),
                    MetadataEntry("Area", area(GeoBounds(box.minLatitude, box.minLongitude, box.maxLatitude, box.maxLongitude)), code = true),
                    info.startPosition?.let { MetadataEntry("Start position", "${latitude(it.latitude)}, ${longitude(it.longitude)}", code = true) },
                    info.startZoomLevel?.let { MetadataEntry("Start zoom", it.toString()) },
                    MetadataEntry("Languages", info.languagesPreference?.takeIf { it.isNotBlank() } ?: "Not set"),
                    MetadataEntry("Debug information", if (info.debugFile) "Included" else "None"),
                ),
                note = "From the file's header, written when the map was made.",
            )
            val theme = MapsforgeMap.themeFileFor(source)
            val themeSection = MetadataSection(
                "Theme",
                if (theme == null) {
                    listOf(MetadataEntry("Theme file", "None: SmartNav draws this map with its built-in style"))
                } else {
                    listOf(MetadataEntry("Theme file", theme.name, code = true), MetadataEntry("Size", size(theme.length())), MetadataEntry("Modified", date(theme.lastModified())))
                },
                note = "The .xml SmartNav looks for next to the map.",
            )
            return listOf(header, themeSection, tagSection("Point tags", info.poiTags), tagSection("Way and area tags", info.wayTags))
        } finally {
            mapFile.close()
        }
    }

    /** The tags the map knows, by key, the keys with the most values first. */
    private fun tagSection(title: String, tags: Array<org.mapsforge.core.model.Tag>): MetadataSection {
        val byKey = tags.groupBy({ it.key }, { it.value.orEmpty() }).entries.sortedByDescending { it.value.size }
        val shown = byKey.take(MAX_TAG_KEYS)
        return MetadataSection(
            "$title · ${tags.size}",
            shown.map { (key, values) ->
                val sample = values.filter { it.isNotBlank() }.take(6).joinToString(", ")
                MetadataEntry(key, "${values.size} ${if (values.size == 1) "value" else "values"}" + if (sample.isNotEmpty()) ": $sample${if (values.size > 6) ", …" else ""}" else "", code = true)
            },
            note = if (byKey.size > MAX_TAG_KEYS) "The ${MAX_TAG_KEYS} keys with the most values, of ${byKey.size}." else "Every tag the map file can hold, by key.",
        )
    }

    // ---- Formatting -------------------------------------------------------------------------------

    private fun imageFormat(bytes: ByteArray): String? = when {
        bytes.size >= 8 && bytes[0] == 0x89.toByte() && bytes[1] == 'P'.code.toByte() -> "PNG"
        bytes.size >= 3 && bytes[0] == 0xFF.toByte() && bytes[1] == 0xD8.toByte() -> "JPEG"
        bytes.size >= 12 && String(bytes, 0, 4, Charsets.US_ASCII) == "RIFF" && String(bytes, 8, 4, Charsets.US_ASCII) == "WEBP" -> "WebP"
        bytes.size >= 4 && String(bytes, 0, 3, Charsets.US_ASCII) == "GIF" -> "GIF"
        bytes.size >= 2 && bytes[0] == 0x1F.toByte() && bytes[1] == 0x8B.toByte() -> "Gzip (vector tiles)"
        else -> null
    }

    private fun sameFormat(declared: String, actual: String) =
        declared.equals(actual, ignoreCase = true) || (declared.equals("jpg", ignoreCase = true) && actual == "JPEG") || (declared.equals("pbf", ignoreCase = true) && actual.startsWith("Gzip"))

    /** Width and height from the image header, without decoding the whole image. */
    private fun imageSize(bytes: ByteArray): Pair<Int, Int>? = runCatching {
        ImageIO.createImageInputStream(ByteArrayInputStream(bytes)).use { input ->
            val reader = ImageIO.getImageReaders(input).asSequence().firstOrNull() ?: return null
            try {
                reader.input = input
                reader.getWidth(0) to reader.getHeight(0)
            } finally {
                reader.dispose()
            }
        }
    }.getOrNull()

    private fun area(bounds: GeoBounds) = "${latitude(bounds.north)} to ${latitude(bounds.south)}, ${longitude(bounds.west)} to ${longitude(bounds.east)}"

    private fun latitude(value: Double) = String.format(Locale.ROOT, "%.4f° %s", abs(value), if (value >= 0) "N" else "S")

    private fun longitude(value: Double) = String.format(Locale.ROOT, "%.4f° %s", abs(value), if (value >= 0) "E" else "W")

    private fun date(millis: Long): String =
        if (millis <= 0) "Not set" else DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm 'UTC'", Locale.ENGLISH).format(Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC))

    private fun size(bytes: Long): String {
        val units = listOf("bytes", "KB", "MB", "GB", "TB")
        var value = bytes.toDouble()
        var unit = 0
        while (value >= 1024 && unit < units.lastIndex) {
            value /= 1024
            unit++
        }
        return if (unit == 0) "$bytes bytes" else String.format(Locale.ROOT, "%.1f %s", value, units[unit])
    }

    /** Long values (some MBTiles keep JSON in their metadata) are cut, saying how long they were. */
    private fun shorten(value: String): String =
        if (value.length <= MAX_VALUE) value else value.take(MAX_VALUE) + "… (${"%,d".format(value.length)} characters)"

    private companion object {
        const val MAX_VALUE = 400
        const val MAX_TAG_KEYS = 40
    }
}
