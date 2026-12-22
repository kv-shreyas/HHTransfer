package com.accord.hhtransfer.data.map

import com.accord.hhtransfer.domain.model.CombineLayer
import com.accord.hhtransfer.domain.model.CombineRules
import com.accord.hhtransfer.domain.model.GeoBounds
import com.accord.hhtransfer.domain.model.HostError
import com.accord.hhtransfer.domain.model.OfflineMapInfo
import com.accord.hhtransfer.domain.model.OfflineMapKind
import com.accord.hhtransfer.domain.model.SmartNavRasterJson
import com.accord.hhtransfer.domain.model.TileGrid
import com.accord.hhtransfer.domain.model.TileResolution
import com.accord.hhtransfer.domain.model.hasLevels
import com.accord.hhtransfer.domain.model.settingsText
import com.accord.hhtransfer.domain.model.spanOf
import java.io.File
import java.sql.Connection

// What MbTilesCombiner needs to save a combination: checking the layers, the SQL that picks their
// tiles, and the metadata written with them.

/** How many tiles a map has to copy at one level, and the columns they lie in. */
internal data class LevelToCopy(val zoom: Int, val tiles: Long, val firstColumn: Int, val lastColumn: Int)

/** The attached map's tiles that [filter] keeps, level by level. */
internal fun levelsToCopy(db: Connection, filter: String): List<LevelToCopy> = db.createStatement().use { statement ->
    statement.executeQuery("SELECT zoom_level, COUNT(*), MIN(tile_column), MAX(tile_column) FROM source.tiles $filter GROUP BY zoom_level ORDER BY zoom_level").use { rows ->
        buildList { while (rows.next()) add(LevelToCopy(rows.getInt(1), rows.getLong(2), rows.getInt(3), rows.getInt(4))) }
    }
}

/** A place in the file being saved: its row, zoom, column and TMS row. */
internal data class Spot(val rowid: Long, val z: Int, val x: Int, val row: Int)

/** The SQL that keeps only [layer]'s chosen zoom levels and the tiles touching [crop], or nothing when it uses all. */
internal fun where(layer: CombineLayer, crop: GeoBounds?): String = listOfNotNull(
    layer.zoomRange?.let { "zoom_level BETWEEN ${it.first} AND ${it.last}" },
    crop?.let { area ->
        (0..MbTilesCombiner.MAX_LEVEL).joinToString(" OR ", prefix = "(", postfix = ")") { zoom ->
            val (columns, rows) = TileGrid.tmsRange(area, zoom)
            "(zoom_level = $zoom AND tile_column BETWEEN ${columns.first} AND ${columns.last} AND tile_row BETWEEN ${rows.first} AND ${rows.last})"
        }
    },
).takeIf { it.isNotEmpty() }?.joinToString(" AND ", prefix = "WHERE ").orEmpty()

internal fun checkLayers(layers: List<CombineLayer>) {
    CombineRules.problem(layers)?.let { throw HostError.Invalid(it) }
}

internal fun readMetadata(db: Connection): Map<String, String> = runCatching {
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
internal fun levelsUsed(layers: List<CombineLayer>, rasterInfos: Map<CombineLayer, OfflineMapInfo>): List<IntRange?> {
    val rasterLevels = rasterInfos.mapValues { (_, info) -> (info.minZoom..info.maxZoom).takeIf { info.hasLevels } }
    val span = spanOf(rasterLevels.values.filterNotNull())
    return layers.map { layer ->
        if (!layer.isVector) rasterLevels[layer]
        else if (layer.fills) layer.zoomRange
        else span?.let { raster ->
            val range = layer.zoomRange ?: raster
            (maxOf(raster.first, range.first)..minOf(raster.last, range.last)).takeIf { !it.isEmpty() }
        }
    }
}

internal fun writeMetadata(
    db: Connection,
    name: String,
    layers: List<CombineLayer>,
    levels: List<IntRange?>,
    infos: List<OfflineMapInfo>,
    first: Map<String, String>,
    tileSize: Int,
) {
    val sources = layers.map { it.file }
    val bounds = MbTilesCombiner.union(infos.mapNotNull { it.bounds })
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
internal fun writeSidecar(file: File, infos: List<OfflineMapInfo>) {
    file.writeText(SmartNavRasterJson.of(MbTilesCombiner.union(infos.mapNotNull { it.bounds }), infos.minOf { it.minZoom }, infos.maxOf { it.maxViewZoom ?: it.maxZoom }))
}
