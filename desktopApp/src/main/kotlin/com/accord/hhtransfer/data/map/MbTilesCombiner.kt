package com.accord.hhtransfer.data.map

import com.accord.hhtransfer.domain.model.CombineEstimate
import com.accord.hhtransfer.domain.model.CombineLayer
import com.accord.hhtransfer.domain.model.CombineProgress
import com.accord.hhtransfer.domain.model.CombineRules
import com.accord.hhtransfer.domain.model.CombinedMapNames
import com.accord.hhtransfer.domain.model.GeoBounds
import com.accord.hhtransfer.domain.model.HostError
import com.accord.hhtransfer.domain.model.OfflineMap
import com.accord.hhtransfer.domain.model.OfflineMapFile
import com.accord.hhtransfer.domain.model.OfflineMapInfo
import com.accord.hhtransfer.domain.model.OfflineMapKind
import com.accord.hhtransfer.domain.model.TileGrid
import com.accord.hhtransfer.domain.model.TileResolution
import com.accord.hhtransfer.domain.model.hasLevels
import com.accord.hhtransfer.domain.model.limitedTo
import com.accord.hhtransfer.domain.model.settingsText
import com.accord.hhtransfer.domain.model.spanOf
import com.accord.hhtransfer.domain.model.intersects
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
import org.mapsforge.map.reader.MapFile
import org.sqlite.SQLiteConfig

/**
 * Joins MBTiles maps, and Mapsforge vector maps drawn into them. The preview reads every map's tiles
 * live (drawing vector tiles as needed). Saving first copies the raster maps' tiles with SQLite itself
 * (`INSERT OR IGNORE`, top map first, so the top map's tile is kept where two have the same one), which
 * is far faster than tile by tile. Then:
 * - with no vector maps, only where a see-through map lies over another are tiles mixed with
 *   [TileBlender] and written over the copied ones;
 * - with vector maps, every copied tile where a vector map shows is drawn again with the vector map
 *   in its place. The raster maps' tiles decide where and at which zoom levels: a vector map is never
 *   drawn across its whole area.
 */
class MbTilesCombiner : RasterMapCombiner {

    override suspend fun describe(file: OfflineMapFile): Result<OfflineMapInfo> = withContext(Dispatchers.IO) {
        guarded { if (file.kind == OfflineMapKind.Vector) vectorInfo(file) else MbTilesMap.open(file).let { map -> map.info.also { map.close() } } }
    }

    /**
     * A vector map's area from its header, without reading its theme. It can be drawn at any zoom
     * level; in a combination it is drawn at the raster maps' levels.
     */
    private fun vectorInfo(file: OfflineMapFile): OfflineMapInfo {
        val source = File(file.path)
        if (!source.isFile) throw HostError.InvalidInput("${file.name} no longer exists.")
        val mapFile = try {
            MapFile(source)
        } catch (error: Exception) {
            throw HostError.InvalidInput("${file.name} isn't a Mapsforge map, or it is incomplete.")
        }
        try {
            val box = mapFile.boundingBox()
            return OfflineMapInfo(GeoBounds(box.minLatitude, box.minLongitude, box.maxLatitude, box.maxLongitude), 0, VECTOR_MAX_ZOOM, style = "Vector map")
        } finally {
            mapFile.close()
        }
    }

    override suspend fun hasTiles(file: OfflineMapFile, zoom: Int, area: GeoBounds): Result<Boolean> = withContext(Dispatchers.IO) {
        // A vector map draws wherever it has data, at any zoom level.
        if (file.kind == OfflineMapKind.Vector) return@withContext guarded { vectorInfo(file).bounds?.intersects(area) != false }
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
        if (file.kind == OfflineMapKind.Vector) return@withContext guarded { vectorInfo(file).bounds }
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

    override suspend fun open(layers: List<CombineLayer>, tileSize: Int): Result<OfflineMap> = withContext(Dispatchers.IO) {
        guarded {
            checkLayers(layers)
            StackedMap(openAll(layers, tileSize), layers, tileSize)
        }
    }

    /**
     * Each layer as a map to read tiles from: raster maps as they are, vector maps drawn with their
     * theme at [tileSize], so a large tile gets more detail rather than being stretched.
     */
    private fun openAll(layers: List<CombineLayer>, tileSize: Int): List<OfflineMap> {
        val opened = mutableListOf<OfflineMap>()
        try {
            layers.forEach { layer ->
                opened += if (layer.isVector) MapsforgeMap.open(layer.file, labelsOnly = layer.labelsOnly, tileSize = tileSize) else MbTilesMap.open(layer.file)
            }
            return opened
        } catch (error: Exception) {
            opened.forEach { it.close() }
            throw error
        }
    }

    override suspend fun estimate(layers: List<CombineLayer>, tileSize: Int): Result<CombineEstimate> = withContext(Dispatchers.IO) {
        guarded {
            checkLayers(layers)
            // The places the raster maps have tiles, each counted once, as the save will have them.
            val tiles = DriverManager.getConnection("jdbc:sqlite::memory:").use { db ->
                db.run("CREATE TABLE spots (z INTEGER, x INTEGER, y INTEGER, PRIMARY KEY (z, x, y)) WITHOUT ROWID")
                layers.filterNot { it.isVector }.forEach { layer ->
                    coroutineContext.ensureActive()
                    db.attached(layer.file) { db.run("INSERT OR IGNORE INTO spots SELECT zoom_level, tile_column, tile_row FROM source.tiles ${levels(layer)}") }
                }
                fun count(where: String) = db.createStatement().use { statement -> statement.executeQuery("SELECT COUNT(*) FROM spots $where").use { it.next(); it.getLong(1) } }
                // Vector maps are drawn only at their own zoom levels.
                val drawnLevels = (0..MAX_LEVEL).filter { zoom -> layers.any { it.isVector && it.showsAt(zoom) } }
                val drawn = if (drawnLevels.isEmpty()) 0L else count("WHERE z IN (${drawnLevels.joinToString(",")})")
                // Larger tiles: every other tile is enlarged too, so all are redrawn.
                val enlarged = if (tileSize != TileResolution.STANDARD_TILE) count("") - drawn else 0L
                drawn to enlarged
            }
            val (drawn, enlarged) = tiles
            val scale = (tileSize.toLong() * tileSize) / (TileResolution.STANDARD_TILE.toLong() * TileResolution.STANDARD_TILE)
            val millis = drawn * MILLIS_PER_DRAWN_TILE * scale + enlarged * MILLIS_PER_ENLARGED_TILE
            CombineEstimate(drawn + enlarged, (millis + 999) / 1000)
        }
    }

    override suspend fun save(layers: List<CombineLayer>, name: String, tileSize: Int, onProgress: (CombineProgress) -> Unit): Result<OfflineMapFile> =
        withContext(Dispatchers.IO) {
            val job = coroutineContext
            guarded {
                checkLayers(layers)
                // Only raster maps hold tiles to copy; vector maps are drawn into them afterwards.
                val rasterLayers = layers.filterNot { it.isVector }
                val rasters = rasterLayers.map { it.file }
                val folder = File(rasters.first().path).absoluteFile.parentFile
                val existing = folder.listFiles().orEmpty().map { OfflineMapFile(it.name, it.path, OfflineMapKind.Raster) }
                CombinedMapNames.problem(name, existing)?.let { throw HostError.InvalidInput(it) }
                val target = File(folder, "${name.trim()}.mbtiles")
                // Each raster map's levels as chosen for it: the saved map's levels, area and .json come from these.
                val usedInfos = rasterLayers.associateWith { layer -> MbTilesMap.open(layer.file).let { map -> map.info.also { map.close() } }.limitedTo(layer.zoomRange) }
                val infos = usedInfos.values.filter { it.hasLevels }
                if (infos.isEmpty()) throw HostError.InvalidInput("The zoom levels chosen leave no raster map with any tiles to save.")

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
                        rasterLayers.forEachIndexed { index, layer ->
                            job.ensureActive()
                            onProgress(CombineProgress(index + 1, rasterLayers.size, layer.file.name))
                            db.attached(layer.file) {
                                if (index == 0) firstMetadata = readMetadata(db)
                                db.inTransaction {
                                    db.run("INSERT OR IGNORE INTO tiles (zoom_level, tile_column, tile_row, tile_data) SELECT zoom_level, tile_column, tile_row, tile_data FROM source.tiles ${levels(layer)}")
                                }
                            }
                        }
                        // Mixing see-through maps by SQL doesn't know about zoom ranges; drawing tile by tile does.
                        // So does another tile size, which every copied tile has to be made.
                        val redraw = tileSize != TileResolution.STANDARD_TILE || layers.any { it.isVector } ||
                            (layers.any { it.zoomRange != null } && layers.dropLast(1).any { it.isSeeThrough })
                        if (redraw) drawVectors(db, layers, tileSize, job, onProgress) else blendOverlaps(db, layers, job, onProgress)
                        writeMetadata(db, name.trim(), layers, levelsUsed(layers, usedInfos), infos, firstMetadata, tileSize)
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
                                    maps[index].tile(z, x, y)?.let { LayerTile(it, layers[index].opacity, layers[index].covers) }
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

    /**
     * Draws the vector maps into every copied tile where one of them shows: above the top tile that
     * covers. Where the top tile there is a raster tile that covers, the copied tile is already right.
     */
    private suspend fun drawVectors(db: Connection, layers: List<CombineLayer>, tileSize: Int, job: CoroutineContext, onProgress: (CombineProgress) -> Unit) {
        val spots = db.createStatement().use { statement ->
            statement.executeQuery("SELECT zoom_level, tile_column, tile_row FROM tiles").use { rows ->
                buildList { while (rows.next()) add(Triple(rows.getInt(1), rows.getInt(2), rows.getInt(3))) }
            }
        }
        val name = layers.filter { it.isVector }.joinToString(", ") { it.file.name }
        val maps = openAll(layers, tileSize)
        try {
            onProgress(CombineProgress(layers.size, layers.size, name, CombineProgress.Blending(0, spots.size)))
            db.prepareStatement("UPDATE tiles SET tile_data = ? WHERE zoom_level = ? AND tile_column = ? AND tile_row = ?").use { update ->
                spots.chunked(BATCH).forEachIndexed { batch, chunk ->
                    job.ensureActive()
                    db.inTransaction {
                        chunk.forEach { (z, x, row) ->
                            val y = (1 shl z) - 1 - row
                            val tiles = stackAt(maps, layers, z, x, y)
                            // The top raster tile was copied already; only a vector map above it, or another
                            // tile size, changes anything.
                            val topIsCopied = tileSize == TileResolution.STANDARD_TILE &&
                                (tiles.size == 1 && !tiles.single().second.isVector || tiles.firstOrNull()?.let { !it.second.isVector && it.second.covers } == true)
                            if (!topIsCopied) {
                                TileBlender.blend(tiles.map { it.first }, tileSize)?.let { bytes ->
                                    update.setBytes(1, bytes)
                                    update.setInt(2, z)
                                    update.setInt(3, x)
                                    update.setInt(4, row)
                                    update.executeUpdate()
                                }
                            }
                        }
                    }
                    onProgress(CombineProgress(layers.size, layers.size, name, CombineProgress.Blending(minOf((batch + 1) * BATCH, spots.size), spots.size)))
                }
            }
        } finally {
            maps.forEach { it.close() }
        }
    }

    /** The SQL that keeps only [layer]'s chosen zoom levels, or nothing when it uses them all. */
    private fun levels(layer: CombineLayer): String = layer.zoomRange?.let { "WHERE zoom_level BETWEEN ${it.first} AND ${it.last}" }.orEmpty()

    private fun checkLayers(layers: List<CombineLayer>) {
        CombineRules.problem(layers)?.let { throw HostError.InvalidInput(it) }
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
    /**
     * The levels each layer is drawn at in the saved map: a raster map's chosen levels; a vector map's,
     * within the raster maps' levels, as it is drawn nowhere else.
     */
    private fun levelsUsed(layers: List<CombineLayer>, rasterInfos: Map<CombineLayer, OfflineMapInfo>): List<IntRange?> {
        val rasterLevels = rasterInfos.mapValues { (_, info) -> (info.minZoom..info.maxZoom).takeIf { info.hasLevels } }
        val span = spanOf(rasterLevels.values.filterNotNull())
        return layers.map { layer ->
            if (!layer.isVector) rasterLevels[layer]
            else span?.let { raster ->
                val range = layer.zoomRange ?: raster
                (maxOf(raster.first, range.first)..minOf(raster.last, range.last)).takeIf { !it.isEmpty() }
            }
        }
    }

    private fun writeMetadata(
        db: Connection,
        name: String,
        layers: List<CombineLayer>,
        levels: List<IntRange?>,
        infos: List<OfflineMapInfo>,
        first: Map<String, String>,
        tileSize: Int,
    ) {
        val sources = layers.map { it.file }
        val bounds = union(infos.mapNotNull { it.bounds })
        val values = buildMap {
            put("name", name)
            // How it was made, so Map information shows each map's settings later.
            put(
                "description",
                "Combined at $tileSize px tiles, top first: " +
                    layers.mapIndexed { index, layer -> "${layer.file.name} (${layer.settingsText(levels[index])})" }.joinToString("; "),
            )
            put("type", first["type"]?.takeIf { it.isNotBlank() } ?: "overlay")
            put("version", first["version"]?.takeIf { it.isNotBlank() } ?: "1.1")
            // Every tile is a PNG once anything has been drawn into it.
            val redrawn = tileSize != TileResolution.STANDARD_TILE || sources.any { it.kind == OfflineMapKind.Vector }
            put("format", if (redrawn) "png" else first["format"]?.takeIf { it.isNotBlank() } ?: "png")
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
        private const val VECTOR_MAX_ZOOM = 22
        private const val MAX_LEVEL = 22
        /** Roughly how long drawing one vector tile and mixing it takes, for the estimate. */
        private const val MILLIS_PER_DRAWN_TILE = 40L
        /** Enlarging a raster tile and saving it as PNG, for the estimate. */
        private const val MILLIS_PER_ENLARGED_TILE = 15L

        /**
         * The tiles the [layers] have at one spot, top first, down to the first that covers, each with
         * its layer. Vector maps are drawn only when reached, so one below a covering tile costs nothing.
         */
        internal suspend fun stackAt(maps: List<OfflineMap>, layers: List<CombineLayer>, zoom: Int, x: Int, y: Int): List<Pair<LayerTile, CombineLayer>> {
            val found = mutableListOf<Pair<LayerTile, CombineLayer>>()
            for (index in maps.indices) {
                val layer = layers[index]
                if (!layer.showsAt(zoom)) continue
                val bytes = maps[index].tile(zoom, x, y) ?: continue
                found += LayerTile(bytes, layer.opacity, layer.covers) to layer
                if (layer.covers) break
            }
            return found
        }

        fun union(bounds: List<GeoBounds>): GeoBounds? = bounds.reduceOrNull { a, b ->
            GeoBounds(minOf(a.south, b.south), minOf(a.west, b.west), maxOf(a.north, b.north), maxOf(a.east, b.east))
        }
    }
}

/**
 * Several maps drawn as one, top first, by the same rule the saved file is made with ([TileBlender]).
 * It has tiles where the raster maps have them, at their zoom levels, as the saved file will; vector
 * maps are drawn there. Maps below a tile that covers are never read.
 */
internal class StackedMap(
    private val maps: List<OfflineMap>,
    private val layers: List<CombineLayer>,
    /** Each tile's size, as the save makes them. */
    private val tileSize: Int = TileResolution.STANDARD_TILE,
) : OfflineMap {

    private val rasterIndices = maps.indices.filter { !layers[it].isVector }
    // Each raster map's levels as chosen for it; the combination's levels and area come from these.
    private val rasterInfos = rasterIndices.map { maps[it].info.limitedTo(layers[it].zoomRange) }.filter { it.hasLevels }
        .ifEmpty { rasterIndices.map { maps[it].info } }

    override val file = OfflineMapFile(
        name = "${maps.size} maps combined",
        path = maps.joinToString("+", prefix = "combined:") { it.file.path },
        kind = OfflineMapKind.Raster,
    )

    override val info = OfflineMapInfo(
        bounds = MbTilesCombiner.union(rasterInfos.mapNotNull { it.bounds }),
        minZoom = rasterInfos.minOf { it.minZoom },
        maxZoom = rasterInfos.maxOf { it.maxZoom },
        style = "Tiles from ${maps.joinToString(", ") { it.file.name }}",
        maxViewZoom = rasterInfos.maxOf { it.maxViewZoom ?: it.maxZoom },
    )

    override suspend fun tile(zoom: Int, x: Int, y: Int): ByteArray? {
        // Only where a raster map used at this level has a tile, so vector maps aren't drawn beyond what the save holds.
        if (rasterIndices.none { layers[it].showsAt(zoom) && maps[it].tile(zoom, x, y) != null }) return null
        val stack = MbTilesCombiner.stackAt(maps, layers, zoom, x, y)
        return withContext(Dispatchers.IO) { TileBlender.blend(stack.map { it.first }, tileSize.takeIf { it != TileResolution.STANDARD_TILE }) }
    }

    override fun close() = maps.forEach { it.close() }
}
