package com.accord.hhtransfer.data.map

import com.accord.hhtransfer.domain.model.ValidationProblem
import com.accord.hhtransfer.domain.model.CombineEstimate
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
import com.accord.hhtransfer.domain.model.TileResolution
import com.accord.hhtransfer.domain.model.VectorFill
import com.accord.hhtransfer.domain.model.tilesToFill
import com.accord.hhtransfer.domain.model.hasLevels
import com.accord.hhtransfer.domain.model.intersect
import com.accord.hhtransfer.domain.model.limitedTo
import com.accord.hhtransfer.domain.model.intersects
import com.accord.hhtransfer.domain.repository.MapCombiner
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
import com.accord.hhtransfer.domain.model.FileExtensions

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
class MbTilesCombiner internal constructor(private val layerMaps: LayerMaps) : MapCombiner {

    constructor() : this(FileLayerMaps)

    override suspend fun describe(file: OfflineMapFile): Result<OfflineMapInfo> = withContext(Dispatchers.IO) {
        guarded { if (file.kind == OfflineMapKind.Vector) vectorInfo(file) else MbTilesMap.open(file).let { map -> map.info.also { map.close() } } }
    }

    /**
     * A vector map's area from its header, without reading its theme. It can be drawn at any zoom
     * level; in a combination it is drawn at the raster maps' levels.
     */
    private fun vectorInfo(file: OfflineMapFile): OfflineMapInfo {
        val source = File(file.path)
        if (!source.isFile) throw HostError.Invalid(ValidationProblem.FileGone(file.name))
        val mapFile = try {
            MapFile(source)
        } catch (error: Exception) {
            throw HostError.Invalid(ValidationProblem.NotMapsforgeMap(file.name))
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
        if (!source.isFile) throw HostError.Invalid(ValidationProblem.FileGone(file.name))
        val config = SQLiteConfig().apply { setReadOnly(true) }
        return DriverManager.getConnection("jdbc:sqlite:${source.absolutePath}", config.toProperties()).use(block)
    }

    override suspend fun open(layers: List<CombineLayer>, tileSize: Int, crop: GeoBounds?): Result<OfflineMap> = withContext(Dispatchers.IO) {
        guarded {
            checkLayers(layers)
            val maps = openAll(layers, tileSize)
            val rasterBounds = union(maps.indices.filter { !layers[it].isVector }.mapNotNull { maps[it].info.limitedTo(layers[it].zoomRange).croppedTo(crop).takeIf { info -> info.hasLevels }?.bounds })
            StackedMap(maps, layers, tileSize, fillAreas(layers, rasterBounds, crop), crop)
        }
    }

    /**
     * Each layer as a map to read tiles from: raster maps as they are, vector maps drawn with their
     * theme at [tileSize], so a large tile gets more detail rather than being stretched.
     */
    private fun openAll(layers: List<CombineLayer>, tileSize: Int): List<OfflineMap> {
        val opened = mutableListOf<OfflineMap>()
        try {
            layers.forEach { layer -> opened += layerMaps.open(layer, tileSize) }
            return opened
        } catch (error: Exception) {
            opened.forEach { it.close() }
            throw error
        }
    }

    override suspend fun estimate(layers: List<CombineLayer>, tileSize: Int, crop: GeoBounds?): Result<CombineEstimate> = withContext(Dispatchers.IO) {
        guarded {
            checkLayers(layers)
            // The places the raster maps have tiles, each counted once, as the save will have them.
            val tiles = DriverManager.getConnection("jdbc:sqlite::memory:").use { db ->
                db.run("CREATE TABLE spots (z INTEGER, x INTEGER, y INTEGER, PRIMARY KEY (z, x, y)) WITHOUT ROWID")
                layers.filterNot { it.isVector }.forEach { layer ->
                    coroutineContext.ensureActive()
                    db.attached(layer.file) { db.run("INSERT OR IGNORE INTO spots SELECT zoom_level, tile_column, tile_row FROM source.tiles ${where(layer, crop)}") }
                }
                // And where filling vector maps draw tiles of their own.
                val areas = fillAreas(layers, union(layers.filterNot { it.isVector }.mapNotNull { rasterInfo(it, crop).takeIf { info -> info.hasLevels }?.bounds }), crop)
                val filled = fillTiles(layers, areas)
                // Past the warning size the places aren't listed one by one (that alone could take
                // gigabytes): the fill is added to the count, so where it lies over raster tiles they
                // are counted twice, and the estimate errs on the long side.
                val listed = filled <= VectorFill.MAX_TILES
                if (listed) insertFill(db, "INSERT OR IGNORE INTO spots (z, x, y) VALUES (?, ?, ?)", layers, areas)
                fun count(where: String) = db.createStatement().use { statement -> statement.executeQuery("SELECT COUNT(*) FROM spots $where").use { it.next(); it.getLong(1) } }
                // Vector maps are drawn only at their own zoom levels.
                val drawnLevels = (0..MAX_LEVEL).filter { zoom -> layers.any { it.isVector && it.showsAt(zoom) } }
                val drawn = (if (drawnLevels.isEmpty()) 0L else count("WHERE z IN (${drawnLevels.joinToString(",")})")) + (if (listed) 0L else filled)
                // Larger tiles: every other tile is enlarged too, so all are redrawn.
                val enlarged = if (tileSize != TileResolution.STANDARD_TILE) (count("") + (if (listed) 0L else filled) - drawn).coerceAtLeast(0) else 0L
                Triple(drawn, enlarged, filled)
            }
            val (drawn, enlarged, filled) = tiles
            val scale = (tileSize.toLong() * tileSize) / (TileResolution.STANDARD_TILE.toLong() * TileResolution.STANDARD_TILE)
            val millis = drawn * MILLIS_PER_DRAWN_TILE * scale + enlarged * MILLIS_PER_ENLARGED_TILE
            CombineEstimate(drawn + enlarged, (millis + 999) / 1000, filledTiles = filled)
        }
    }

    override suspend fun save(layers: List<CombineLayer>, name: String, tileSize: Int, crop: GeoBounds?, onProgress: (CombineProgress) -> Unit): Result<OfflineMapFile> =
        withContext(Dispatchers.IO) {
            val job = coroutineContext
            guarded {
                checkLayers(layers)
                // Only raster maps hold tiles to copy; vector maps are drawn into them afterwards.
                val rasterLayers = layers.filterNot { it.isVector }
                val rasters = rasterLayers.map { it.file }
                val folder = File(rasters.first().path).absoluteFile.parentFile
                val existing = folder.listFiles().orEmpty().map { OfflineMapFile(it.name, it.path, OfflineMapKind.Raster) }
                CombinedMapNames.problem(name, existing)?.let { throw HostError.Invalid(it) }
                val target = File(folder, "${name.trim()}${FileExtensions.RASTER_MAP_SUFFIX}")
                // Each raster map's levels as chosen for it: the saved map's levels, area and .json come from these.
                // Within the area to save, when one is chosen: the saved map's area and .json are that part.
                val usedInfos = rasterLayers.associateWith { rasterInfo(it, crop) }
                val rasterInfos = usedInfos.values.filter { it.hasLevels }
                if (rasterInfos.isEmpty()) {
                    throw HostError.Invalid(if (crop != null) ValidationProblem.CombineNoTilesInArea else ValidationProblem.CombineNoTilesAtLevels)
                }
                // Filling vector maps add levels and area of their own; the saved map's levels, area and .json include them.
                val areas = fillAreas(layers, union(rasterInfos.mapNotNull { it.bounds }), crop)
                // How many tiles filling makes was shown, and agreed to past the warning size, before saving.
                val infos = rasterInfos + areas.map { (index, area) -> filledInfo(area, layers[index].zoomRange!!) }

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
                        // What each raster map has to copy, level by level, so it can be copied in parts and
                        // how far it has got shown, with the time left.
                        val plans = rasterLayers.map { layer ->
                            var levels = emptyList<LevelToCopy>()
                            db.attached(layer.file) { levels = levelsToCopy(db, where(layer, crop)) }
                            levels
                        }
                        val total = plans.sumOf { levels -> levels.sumOf { it.tiles } }
                        var done = 0L
                        rasterLayers.forEachIndexed { index, layer ->
                            job.ensureActive()
                            fun report() = onProgress(
                                CombineProgress(index + 1, rasterLayers.size, layer.file.name, copying = CombineProgress.Blending(done.toInt(), total.toInt())),
                            )
                            report()
                            db.attached(layer.file) {
                                if (index == 0) firstMetadata = readMetadata(db)
                                val filter = where(layer, crop).ifEmpty { "WHERE 1" }
                                for (level in plans[index]) {
                                    // Slices of columns of about COPY_SLICE tiles each, as if spread evenly.
                                    val columns = level.lastColumn - level.firstColumn + 1L
                                    val width = (columns * COPY_SLICE / level.tiles.coerceAtLeast(1)).coerceIn(1, columns).toInt()
                                    val before = done
                                    var from = level.firstColumn
                                    while (from <= level.lastColumn) {
                                        job.ensureActive()
                                        val to = minOf(level.lastColumn, from + width - 1)
                                        db.inTransaction {
                                            db.run(
                                                "INSERT OR IGNORE INTO tiles (zoom_level, tile_column, tile_row, tile_data) SELECT zoom_level, tile_column, tile_row, tile_data " +
                                                    "FROM source.tiles $filter AND zoom_level = ${level.zoom} AND tile_column BETWEEN $from AND $to",
                                            )
                                        }
                                        done = before + level.tiles * (to - level.firstColumn + 1) / columns
                                        report()
                                        from = to + 1
                                    }
                                    done = before + level.tiles
                                }
                            }
                        }
                        // Empty places for the filling vector maps' own tiles, drawn below like the others.
                        insertFill(db, "INSERT OR IGNORE INTO tiles (zoom_level, tile_column, tile_row, tile_data) VALUES (?, ?, ?, X'')", layers, areas)
                        // Mixing see-through maps by SQL doesn't know about zoom ranges; drawing tile by tile does.
                        // So does another tile size, which every copied tile has to be made.
                        val redraw = tileSize != TileResolution.STANDARD_TILE || layers.any { it.isVector } ||
                            (layers.any { it.zoomRange != null } && layers.dropLast(1).any { it.isSeeThrough })
                        if (redraw) drawVectors(db, layers, tileSize, job, onProgress) else blendOverlaps(db, layers, job, onProgress)
                        // A filled place the vector map had nothing for stays out, rather than an empty tile.
                        db.run("DELETE FROM tiles WHERE length(tile_data) = 0")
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
                // Only tiles the saved map holds: outside the area to save, there is nothing to mix.
                db.run("DELETE FROM temp.spots WHERE NOT EXISTS (SELECT 1 FROM main.tiles t WHERE t.zoom_level = spots.z AND t.tile_column = spots.x AND t.tile_row = spots.y)")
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
        // Read a page of places at a time: a large fill has millions, too many to hold at once.
        val total = db.createStatement().use { statement -> statement.executeQuery("SELECT COUNT(*) FROM tiles").use { it.next(); it.getLong(1) } }.toInt()
        val name = layers.filter { it.isVector }.joinToString(", ") { it.file.name }
        val maps = openAll(layers, tileSize)
        try {
            onProgress(CombineProgress(layers.size, layers.size, name, CombineProgress.Blending(0, total)))
            var done = 0
            var after = 0L
            db.prepareStatement("SELECT rowid, zoom_level, tile_column, tile_row FROM tiles WHERE rowid > ? ORDER BY rowid LIMIT $PAGE").use { query ->
                db.prepareStatement("UPDATE tiles SET tile_data = ? WHERE rowid = ?").use { update ->
                    while (true) {
                        job.ensureActive()
                        query.setLong(1, after)
                        val page = query.executeQuery().use { rows ->
                            buildList { while (rows.next()) add(Spot(rows.getLong(1), rows.getInt(2), rows.getInt(3), rows.getInt(4))) }
                        }
                        if (page.isEmpty()) break
                        after = page.last().rowid
                        for (chunk in page.chunked(BATCH)) {
                            job.ensureActive()
                            db.inTransaction {
                                chunk.forEach { (rowid, z, x, row) ->
                                    val y = (1 shl z) - 1 - row
                                    val tiles = stackAt(maps, layers, z, x, y)
                                    // The top raster tile was copied already; only a vector map above it, or another
                                    // tile size, changes anything.
                                    val topIsCopied = tileSize == TileResolution.STANDARD_TILE &&
                                        (tiles.size == 1 && !tiles.single().second.isVector || tiles.firstOrNull()?.let { !it.second.isVector && it.second.covers } == true)
                                    if (!topIsCopied) {
                                        TileBlender.blend(tiles.map { it.first }, tileSize)?.let { bytes ->
                                            update.setBytes(1, bytes)
                                            update.setLong(2, rowid)
                                            update.executeUpdate()
                                        }
                                    }
                                }
                            }
                            done += chunk.size
                            onProgress(CombineProgress(layers.size, layers.size, name, CombineProgress.Blending(done, total)))
                        }
                    }
                }
            }
        } finally {
            maps.forEach { it.close() }
        }
    }

    /** A raster layer's map info within its chosen levels. */
    private fun rasterInfo(layer: CombineLayer, crop: GeoBounds?): OfflineMapInfo =
        MbTilesMap.open(layer.file).let { map -> map.info.also { map.close() } }.limitedTo(layer.zoomRange).croppedTo(crop)

    /**
     * Where each filling vector layer (by its place in [layers]) draws tiles of its own: the raster
     * maps' area ([rasterBounds]) or its own.
     */
    private fun fillAreas(layers: List<CombineLayer>, rasterBounds: GeoBounds?, crop: GeoBounds?): Map<Int, GeoBounds> =
        layers.withIndex().filter { it.value.fills }.mapNotNull { (index, layer) ->
            val area = when (layer.fill) {
                VectorFill.RasterArea -> rasterBounds
                VectorFill.VectorArea -> layerMaps.vectorBounds(layer.file)
                VectorFill.None -> null
            }
            // Only inside the area to save, when one is chosen.
            area?.let { if (crop == null) it else it.intersect(crop) }?.let { index to it }
        }.toMap()

    /** How many tiles the filling layers make of their own (some may lie over raster tiles). */
    private fun fillTiles(layers: List<CombineLayer>, areas: Map<Int, GeoBounds>): Long =
        areas.entries.sumOf { (index, area) -> tilesToFill(area, layers[index].zoomRange!!) }

    /** Puts every place the filling layers cover into the table [insert] writes to: zoom, column, TMS row. */
    private fun insertFill(db: Connection, insert: String, layers: List<CombineLayer>, areas: Map<Int, GeoBounds>) {
        if (areas.isEmpty()) return
        db.prepareStatement(insert).use { statement ->
            var pending = 0
            db.inTransaction {
                for ((index, area) in areas) {
                    for (zoom in layers[index].zoomRange!!) {
                        val (columns, rows) = TileGrid.tmsRange(area, zoom)
                        for (x in columns) for (row in rows) {
                            statement.setInt(1, zoom)
                            statement.setInt(2, x)
                            statement.setInt(3, row)
                            statement.addBatch()
                            // Sent in parts: a deep level of a large fill is millions of rows.
                            if (++pending == PAGE) {
                                statement.executeBatch()
                                pending = 0
                            }
                        }
                        statement.executeBatch()
                        pending = 0
                    }
                }
            }
        }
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
        /** Places read, or written, at a time when there are many. */
        private const val PAGE = 10_000
        /** About how many tiles are copied at a time, between reports of how far copying has got. */
        private const val COPY_SLICE = 20_000L
        private const val VECTOR_MAX_ZOOM = 22
        internal const val MAX_LEVEL = 22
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
