package com.accord.hhtransfer.data.map

import com.accord.hhtransfer.domain.model.ValidationProblem
import com.accord.hhtransfer.domain.model.GeoBounds
import com.accord.hhtransfer.domain.model.GeoPoint
import com.accord.hhtransfer.domain.model.HostError
import com.accord.hhtransfer.domain.model.OfflineMap
import com.accord.hhtransfer.domain.model.OfflineMapFile
import com.accord.hhtransfer.domain.model.OfflineMapInfo
import java.io.File
import java.sql.Connection
import java.sql.DriverManager
import java.sql.SQLException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.sqlite.SQLiteConfig

/**
 * An MBTiles raster map: an SQLite database of tile images. MBTiles numbers rows from the bottom
 * (TMS), so rows are flipped to the XYZ numbering the viewer uses.
 */
internal class MbTilesMap private constructor(
    override val file: OfflineMapFile,
    private val connection: Connection,
    override val info: OfflineMapInfo,
) : OfflineMap {

    private val lock = Any()
    private var closed = false
    private val query = connection.prepareStatement("SELECT tile_data FROM tiles WHERE zoom_level = ? AND tile_column = ? AND tile_row = ?")

    override suspend fun tile(zoom: Int, x: Int, y: Int): ByteArray? = withContext(Dispatchers.IO) {
        synchronized(lock) {
            if (closed) return@withContext null
            query.setInt(1, zoom)
            query.setInt(2, x)
            query.setInt(3, (1 shl zoom) - 1 - y)
            query.executeQuery().use { rows -> if (rows.next()) rows.getBytes(1) else null }
        }
    }

    override fun close() {
        synchronized(lock) {
            if (closed) return
            closed = true
            runCatching { query.close() }
            runCatching { connection.close() }
        }
    }

    companion object {
        fun open(file: OfflineMapFile): MbTilesMap {
            val source = File(file.path)
            if (!source.isFile) throw HostError.Invalid(ValidationProblem.FileGone(file.name))
            val connection = try {
                val config = SQLiteConfig().apply { setReadOnly(true) }
                DriverManager.getConnection("jdbc:sqlite:${source.absolutePath}", config.toProperties())
            } catch (error: SQLException) {
                throw HostError.Invalid(ValidationProblem.NotMbTiles(file.name, error.message.orEmpty()))
            }
            try {
                return MbTilesMap(file, connection, readInfo(connection, source, file.name))
            } catch (error: Exception) {
                runCatching { connection.close() }
                throw error
            }
        }

        private fun readInfo(connection: Connection, source: File, name: String): OfflineMapInfo {
            val metadata = runCatching {
                connection.createStatement().use { statement ->
                    statement.executeQuery("SELECT name, value FROM metadata").use { rows ->
                        buildMap { while (rows.next()) put(rows.getString(1).lowercase(), rows.getString(2).orEmpty()) }
                    }
                }
            }.getOrDefault(emptyMap())

            val (minZoom, maxZoom) = try {
                connection.createStatement().use { statement ->
                    // MIN and MAX come straight from the tiles index, where counting would read every row.
                    statement.executeQuery("SELECT MIN(zoom_level), MAX(zoom_level) FROM tiles").use { rows ->
                        rows.next()
                        if (rows.getObject(1) == null) throw HostError.Invalid(ValidationProblem.MbTilesNoTiles(name))
                        rows.getInt(1) to rows.getInt(2)
                    }
                }
            } catch (error: SQLException) {
                throw HostError.Invalid(ValidationProblem.MbTilesNoTileTable(name))
            }

            // SmartNav ships a .json next to each raster map with its area; MBTiles metadata may have it too.
            val sidecar = File(source.parentFile, source.nameWithoutExtension + ".json").takeIf { it.isFile }?.let { SidecarInfo.read(it) }
            val bounds = sidecar?.bounds ?: metadata["bounds"]?.let(::parseBounds) ?: tileBounds(connection, minZoom)
            val center = sidecar?.center ?: metadata["center"]?.split(',')?.mapNotNull { it.trim().toDoubleOrNull() }
                ?.takeIf { it.size >= 2 }?.let { GeoPoint(it[1], it[0]) }
            val format = metadata["format"]?.takeIf { it.isNotBlank() } ?: "png"
            // Like SmartNav, the .json's zoom_max is as far in as the map goes.
            val maxViewZoom = sidecar?.maxZoom?.takeIf { it in minZoom..22 }
            return OfflineMapInfo(bounds, minZoom, maxZoom, start = center, style = "${format.uppercase()} tiles", maxViewZoom = maxViewZoom)
        }

        /** MBTiles bounds are "west,south,east,north". */
        private fun parseBounds(value: String): GeoBounds? {
            val parts = value.split(',').mapNotNull { it.trim().toDoubleOrNull() }
            if (parts.size != 4) return null
            return GeoBounds(south = parts[1], west = parts[0], north = parts[3], east = parts[2])
        }

        /** Without metadata, the area the lowest zoom level's tiles cover. */
        private fun tileBounds(connection: Connection, zoom: Int): GeoBounds? = runCatching {
            connection.prepareStatement("SELECT MIN(tile_column), MAX(tile_column), MIN(tile_row), MAX(tile_row) FROM tiles WHERE zoom_level = ?").use { statement ->
                statement.setInt(1, zoom)
                statement.executeQuery().use { rows ->
                    rows.next()
                    val n = 1 shl zoom
                    val (minX, maxX) = rows.getInt(1) to rows.getInt(2) + 1
                    // TMS rows count from the bottom, so the highest row is the northern edge.
                    val (top, bottom) = (n - 1 - rows.getInt(4)) to (n - rows.getInt(3))
                    GeoBounds(
                        south = WebMercatorMath.latitude(bottom.toDouble() / n),
                        west = WebMercatorMath.longitude(minX.toDouble() / n),
                        north = WebMercatorMath.latitude(top.toDouble() / n),
                        east = WebMercatorMath.longitude(maxX.toDouble() / n),
                    )
                }
            }
        }.getOrNull()
    }
}

/** The fields SmartNav's raster .json files carry. They are flat, so a pattern is enough to read them. */
internal data class SidecarInfo(val bounds: GeoBounds?, val center: GeoPoint?, val maxZoom: Int? = null) {
    companion object {
        fun read(file: File): SidecarInfo? = runCatching { parse(file.readText()) }.getOrNull()

        fun parse(json: String): SidecarInfo {
            fun number(key: String) = Regex("\"$key\"\\s*:\\s*(-?[0-9.]+(?:[eE][-+]?[0-9]+)?)").find(json)?.groupValues?.get(1)?.toDoubleOrNull()
            val south = number("min_latitude")
            val west = number("min_longitude")
            val north = number("max_latitude")
            val east = number("max_longitude")
            val bounds = if (south != null && west != null && north != null && east != null) GeoBounds(south, west, north, east) else null
            val lat = number("center_latitude")
            val lon = number("center_longitude")
            return SidecarInfo(bounds, if (lat != null && lon != null) GeoPoint(lat, lon) else null, number("zoom_max")?.toInt())
        }
    }
}

internal object WebMercatorMath {
    fun longitude(x: Double) = x * 360.0 - 180.0
    fun latitude(y: Double) = Math.toDegrees(kotlin.math.atan(kotlin.math.sinh(Math.PI * (1 - 2 * y))))
}
