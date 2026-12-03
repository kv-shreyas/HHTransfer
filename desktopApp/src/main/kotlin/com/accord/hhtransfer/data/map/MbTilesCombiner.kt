package com.accord.hhtransfer.data.map

import com.accord.hhtransfer.domain.model.CombineLayer
import com.accord.hhtransfer.domain.model.CombineProgress
import com.accord.hhtransfer.domain.model.CombinedMapNames
import com.accord.hhtransfer.domain.model.GeoBounds
import com.accord.hhtransfer.domain.model.HostError
import com.accord.hhtransfer.domain.model.OfflineMap
import com.accord.hhtransfer.domain.model.OfflineMapFile
import com.accord.hhtransfer.domain.model.OfflineMapInfo
import com.accord.hhtransfer.domain.model.OfflineMapKind
import com.accord.hhtransfer.domain.model.TileGrid
import com.accord.hhtransfer.domain.repository.RasterMapCombiner
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.sql.Connection
import java.sql.DriverManager
import kotlin.coroutines.CoroutineContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.sqlite.SQLiteConfig

/**
 * Joins MBTiles maps. The preview reads every map's tiles live. Saving first copies all tiles with
 * SQLite itself (`INSERT OR IGNORE`, top map first, so the top map's tile is kept where two have the
 * same one), which is far faster than tile by tile; then, only where a see-through map lies over
 * another, the tiles are mixed with [TileBlender] and written over the copied ones.
 */
class MbTilesCombiner : RasterMapCombiner {

    override suspend fun describe(file: OfflineMapFile): Result<OfflineMapInfo> = withContext(Dispatchers.IO) {
        guarded { MbTilesMap.open(file).let { map -> map.info.also { map.close() } } }
    }

    override suspend fun hasTiles(file: OfflineMapFile, zoom: Int, area: GeoBounds): Result<Boolean> = withContext(Dispatchers.IO) {
        guarded {
            val (columns, rows) = TileGrid.tmsRange(area, zoom)
            reading(file) { db ->
                // The (zoom, column, row) index every MBTiles file has makes this one quick look-up.
                db.prepareStatement("SELECT 1 FROM tiles WHERE zoom_level = ? AND tile_column BETWEEN ? AND ? AND tile_row BETWEEN ? AND ? LIMIT 1").use { query ->
                    query.setInt(1, zoom)
                    query.setInt(2, columns.first)
                    query.setInt(3, columns.last)
                    query.setInt(4, rows.first)
                    query.setInt(5, rows.last)
                    query.executeQuery().use { it.next() }
                }
            }
        }
    }

    override suspend fun levelArea(file: OfflineMapFile, zoom: Int): Result<GeoBounds?> = withContext(Dispatchers.IO) {
        guarded {
            reading(file) { db ->
                db.prepareStatement("SELECT MIN(tile_column), MAX(tile_column), MIN(tile_row), MAX(tile_row) FROM tiles WHERE zoom_level = ?").use { query ->
                    query.setInt(1, zoom)
                    query.executeQuery().use { rows ->
                        if (!rows.next() || rows.getObject(1) == null) null
                        else TileGrid.area(zoom, rows.getInt(1)..rows.getInt(2), rows.getInt(3)..rows.getInt(4))
                    }
                }
            }
        }
    }

    /** A short read-only look into [file], without reading its details as opening a map does. */
    private inline fun <T> reading(file: OfflineMapFile, block: (Connection) -> T): T {
        val source = File(file.path)
        if (!source.isFile) throw HostError.InvalidInput("${file.name} no longer exists.")
        val config = SQLiteConfig().apply { setReadOnly(true) }
        return DriverManager.getConnection("jdbc:sqlite:${source.absolutePath}", config.toProperties()).use(block)
    }

    override suspend fun open(layers: List<CombineLayer>): Result<OfflineMap> = withContext(Dispatchers.IO) {
        guarded {
            checkLayers(layers)
            val opened = mutableListOf<MbTilesMap>()
            try {
                layers.forEach { opened += MbTilesMap.open(it.file) }
                StackedRasterMap(opened, layers.map { it.opacity })
            } catch (error: Exception) {
                opened.forEach { it.close() }
                throw error
            }
        }
    }

    override suspend fun save(layers: List<CombineLayer>, name: String, onProgress: (CombineProgress) -> Unit): Result<OfflineMapFile> =
        withContext(Dispatchers.IO) {
            val job = coroutineContext
            guarded {
                checkLayers(layers)
                val sources = layers.map { it.file }
                val folder = File(sources.first().path).absoluteFile.parentFile
                val existing = folder.listFiles().orEmpty().map { OfflineMapFile(it.name, it.path, OfflineMapKind.Raster) }
                CombinedMapNames.problem(name, existing)?.let { throw HostError.InvalidInput(it) }
                val target = File(folder, "${name.trim()}.mbtiles")
                val infos = sources.map { source -> MbTilesMap.open(source).let { map -> map.info.also { map.close() } } }

                // Written under another name first, so a failed or cancelled save leaves nothing behind
                // that Clone would send.
                val part = File(folder, ".${target.name}.part").apply { delete() }
                try {
                    DriverManager.getConnection("jdbc:sqlite:${part.path}").use { db ->
                        db.run("PRAGMA journal_mode = OFF")
                        db.run("PRAGMA synchronous = OFF")
                        db.run("CREATE TABLE metadata (name TEXT, value TEXT)")
                        db.run("CREATE TABLE tiles (zoom_level INTEGER NOT NULL, tile_column INTEGER NOT NULL, tile_row INTEGER NOT NULL, tile_data BLOB NOT NULL, UNIQUE (zoom_level, tile_column, tile_row))")
                        var firstMetadata = emptyMap<String, String>()
                        sources.forEachIndexed { index, source ->
                            job.ensureActive()
                            onProgress(CombineProgress(index + 1, sources.size, source.name))
                            db.attached(source) {
                                if (index == 0) firstMetadata = readMetadata(db)
                                db.inTransaction {
                                    db.run("INSERT OR IGNORE INTO tiles (zoom_level, tile_column, tile_row, tile_data) SELECT zoom_level, tile_column, tile_row, tile_data FROM source.tiles")
                                }
                            }
                        }
                        blendOverlaps(db, layers, job, onProgress)
                        writeMetadata(db, name.trim(), sources, infos, firstMetadata)
                    }
                    job.ensureActive()
                    Files.move(part.toPath(), target.toPath(), StandardCopyOption.ATOMIC_MOVE)
                } finally {
                    part.delete()
                }
                writeSidecar(File(folder, "${name.trim()}.json"), infos)
                OfflineMapFile(target.name, target.path, OfflineMapKind.Raster, target.length(), location = folder.path)
            }
        }

    /**
     * Mixes the tiles where a see-through map is the top one and some map below it has a tile too.
     * Everywhere else the copied tile is already right. Each see-through map's spots are found with
     * SQLite: its tiles, less those a map above it has, kept only where a map below has one.
     */
    private suspend fun blendOverlaps(db: Connection, layers: List<CombineLayer>, job: CoroutineContext, onProgress: (CombineProgress) -> Unit) {
        val seeThrough = layers.indices.filter { layers[it].isSeeThrough && it < layers.lastIndex }
        if (seeThrough.isEmpty()) return
        val maps = layers.map { MbTilesMap.open(it.file) }
        try {
            for (i in seeThrough) {
                db.run("DROP TABLE IF EXISTS temp.spots")
                db.attached(layers[i].file) { db.run("CREATE TEMP TABLE spots AS SELECT zoom_level AS z, tile_column AS x, tile_row AS y, 0 AS below FROM source.tiles") }
                for (above in 0 until i) {
                    db.attached(layers[above].file) { db.run("DELETE FROM temp.spots WHERE EXISTS (SELECT 1 FROM source.tiles t WHERE t.zoom_level = spots.z AND t.tile_column = spots.x AND t.tile_row = spots.y)") }
                }
                for (below in i + 1..layers.lastIndex) {
                    db.attached(layers[below].file) { db.run("UPDATE temp.spots SET below = 1 WHERE below = 0 AND EXISTS (SELECT 1 FROM source.tiles t WHERE t.zoom_level = spots.z AND t.tile_column = spots.x AND t.tile_row = spots.y)") }
                }
                val spots = db.createStatement().use { statement ->
                    statement.executeQuery("SELECT z, x, y FROM temp.spots WHERE below = 1").use { rows ->
                        buildList { while (rows.next()) add(Triple(rows.getInt(1), rows.getInt(2), rows.getInt(3))) }
                    }
                }
                db.run("DROP TABLE temp.spots")

                val name = layers[i].file.name
                onProgress(CombineProgress(layers.size, layers.size, name, CombineProgress.Blending(0, spots.size)))
                db.prepareStatement("UPDATE tiles SET tile_data = ? WHERE zoom_level = ? AND tile_column = ? AND tile_row = ?").use { update ->
                    spots.chunked(BATCH).forEachIndexed { batch, chunk ->
                        job.ensureActive()
                        db.inTransaction {
                            chunk.forEach { (z, x, row) ->
                                // MbTilesMap numbers rows from the top, as the viewer does; the file from the bottom.
                                val y = (1 shl z) - 1 - row
                                val tiles = layers.indices.drop(i).mapNotNull { index ->
                                    maps[index].tile(z, x, y)?.let { it to layers[index].opacity }
                                }
                                TileBlender.blend(tiles)?.let { bytes ->
                                    update.setBytes(1, bytes)
                                    update.setInt(2, z)
                                    update.setInt(3, x)
                                    update.setInt(4, row)
                                    update.executeUpdate()
                                }
                            }
                        }
                        onProgress(CombineProgress(layers.size, layers.size, name, CombineProgress.Blending(minOf((batch + 1) * BATCH, spots.size), spots.size)))
                    }
                }
            }
        } finally {
            maps.forEach { it.close() }
        }
    }

    private fun checkLayers(layers: List<CombineLayer>) {
        if (layers.size < 2) throw HostError.InvalidInput("Choose at least two raster maps to combine.")
        layers.firstOrNull { it.file.kind != OfflineMapKind.Raster }?.let { throw HostError.InvalidInput("${it.file.name} isn't a raster map. Only .mbtiles maps can be combined.") }
    }

    /** Runs [block] with [map] attached as `source`. SQLite can't attach inside a transaction. */
    private inline fun Connection.attached(map: OfflineMapFile, block: () -> Unit) {
        prepareStatement("ATTACH DATABASE ? AS source").use { it.setString(1, File(map.path).absolutePath); it.execute() }
        try {
            block()
        } finally {
            run("DETACH DATABASE source")
        }
    }

    private inline fun Connection.inTransaction(block: () -> Unit) {
        autoCommit = false
        try {
            block()
            commit()
        } catch (error: Throwable) {
            runCatching { rollback() }
            throw error
        } finally {
            autoCommit = true
        }
    }

    private fun readMetadata(db: Connection): Map<String, String> = runCatching {
        db.createStatement().use { statement ->
            statement.executeQuery("SELECT name, value FROM source.metadata").use { rows ->
                buildMap { while (rows.next()) put(rows.getString(1).orEmpty().lowercase(), rows.getString(2).orEmpty()) }
            }
        }
    }.getOrDefault(emptyMap())

    /** What MBTiles readers (SmartNav among them) look for: name, type, format, area and zoom range. */
    private fun writeMetadata(db: Connection, name: String, sources: List<OfflineMapFile>, infos: List<OfflineMapInfo>, first: Map<String, String>) {
        val bounds = union(infos.mapNotNull { it.bounds })
        val values = buildMap {
            put("name", name)
            put("description", "Combined from ${sources.joinToString(", ") { it.name }}")
            put("type", first["type"]?.takeIf { it.isNotBlank() } ?: "overlay")
            put("version", first["version"]?.takeIf { it.isNotBlank() } ?: "1.1")
            put("format", first["format"]?.takeIf { it.isNotBlank() } ?: "png")
            put("minzoom", infos.minOf { it.minZoom }.toString())
            put("maxzoom", infos.maxOf { it.maxZoom }.toString())
            bounds?.let {
                put("bounds", "${it.west},${it.south},${it.east},${it.north}")
                put("center", "${it.center.longitude},${it.center.latitude},${infos.minOf { info -> info.minZoom }}")
            }
        }
        db.prepareStatement("INSERT INTO metadata (name, value) VALUES (?, ?)").use { insert ->
            values.forEach { (key, value) ->
                insert.setString(1, key)
                insert.setString(2, value)
                insert.addBatch()
            }
            insert.executeBatch()
        }
    }

    /** SmartNav's raster `.json`: the area, its centre, and the zoom levels it may be viewed at. */
    private fun writeSidecar(file: File, infos: List<OfflineMapInfo>) {
        val bounds = union(infos.mapNotNull { it.bounds })
        val fields = buildList {
            add("\"zoom_min\":${infos.minOf { it.minZoom }}")
            add("\"zoom_max\":${infos.maxOf { it.maxViewZoom ?: it.maxZoom }}")
            bounds?.let {
                add("\"center_latitude\":${it.center.latitude}")
                add("\"center_longitude\":${it.center.longitude}")
                add("\"min_latitude\":${it.south}")
                add("\"min_longitude\":${it.west}")
                add("\"max_latitude\":${it.north}")
                add("\"max_longitude\":${it.east}")
            }
        }
        file.writeText(fields.joinToString(",", "{", "}"))
    }

    private fun Connection.run(sql: String) = createStatement().use { it.execute(sql) }

    private inline fun <T> guarded(block: () -> T): Result<T> = try {
        Result.success(block())
    } catch (error: CancellationException) {
        throw error
    } catch (error: HostError) {
        Result.failure(error)
    } catch (error: Exception) {
        Result.failure(HostError.Unexpected(error))
    }

    companion object {
        private const val BATCH = 200

        fun union(bounds: List<GeoBounds>): GeoBounds? = bounds.reduceOrNull { a, b ->
            GeoBounds(minOf(a.south, b.south), minOf(a.west, b.west), maxOf(a.north, b.north), maxOf(a.east, b.east))
        }
    }
}

/**
 * Several raster maps drawn as one, top first, by the same rule the saved file is made with
 * ([TileBlender]). Maps below a fully opaque tile are never read.
 */
internal class StackedRasterMap(private val maps: List<MbTilesMap>, private val opacities: List<Float>) : OfflineMap {

    override val file = OfflineMapFile(
        name = "${maps.size} maps combined",
        path = maps.joinToString("+", prefix = "combined:") { it.file.path },
        kind = OfflineMapKind.Raster,
    )

    override val info = OfflineMapInfo(
        bounds = MbTilesCombiner.union(maps.mapNotNull { it.info.bounds }),
        minZoom = maps.minOf { it.info.minZoom },
        maxZoom = maps.maxOf { it.info.maxZoom },
        style = "Tiles from ${maps.joinToString(", ") { it.file.name }}",
        maxViewZoom = maps.maxOf { it.info.maxViewZoom ?: it.info.maxZoom },
    )

    override suspend fun tile(zoom: Int, x: Int, y: Int): ByteArray? {
        val found = mutableListOf<Pair<ByteArray, Float>>()
        for (index in maps.indices) {
            val bytes = maps[index].tile(zoom, x, y) ?: continue
            found += bytes to opacities[index]
            if (opacities[index] >= 1f) break
        }
        return withContext(Dispatchers.IO) { TileBlender.blend(found) }
    }

    override fun close() = maps.forEach { it.close() }
}
