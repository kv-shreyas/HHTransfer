package com.accord.hhtransfer.data.map

import com.accord.hhtransfer.domain.model.CombineLayer
import com.accord.hhtransfer.domain.model.GeoBounds
import com.accord.hhtransfer.domain.model.OfflineMap
import com.accord.hhtransfer.domain.model.OfflineMapFile
import com.accord.hhtransfer.domain.model.OfflineMapInfo
import com.accord.hhtransfer.domain.model.OfflineMapKind
import com.accord.hhtransfer.domain.model.TileGrid
import com.accord.hhtransfer.domain.model.TileResolution
import com.accord.hhtransfer.domain.model.hasLevels
import com.accord.hhtransfer.domain.model.intersect
import com.accord.hhtransfer.domain.model.limitedTo
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.mapsforge.map.reader.MapFile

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
    /** Where filling vector layers (by place in [layers]) draw tiles of their own. */
    private val fillAreas: Map<Int, GeoBounds> = emptyMap(),
    /** Only the tiles touching this area, as the save keeps them; null for all. */
    private val crop: GeoBounds? = null,
) : OfflineMap {

    private val rasterIndices = maps.indices.filter { !layers[it].isVector }
    // Each raster map's levels as chosen for it; the combination's levels and area come from these.
    // Each raster map's levels as chosen for it, and each filling vector map's: the combination's levels and area.
    private val rasterInfos = (rasterIndices.map { maps[it].info.limitedTo(layers[it].zoomRange).croppedTo(crop) } + fillAreas.map { (index, area) -> filledInfo(area, layers[index].zoomRange!!) })
        .filter { it.hasLevels }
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
        if (crop != null && !covers(crop, zoom, x, y)) return null
        // Only where a raster map used at this level has a tile, or a vector map fills, as the save holds them.
        val filled = fillAreas.any { (index, area) -> layers[index].showsAt(zoom) && covers(area, zoom, x, y) }
        if (!filled && rasterIndices.none { layers[it].showsAt(zoom) && maps[it].tile(zoom, x, y) != null }) return null
        val stack = MbTilesCombiner.stackAt(maps, layers, zoom, x, y)
        return withContext(Dispatchers.IO) { TileBlender.blend(stack.map { it.first }, tileSize.takeIf { it != TileResolution.STANDARD_TILE }) }
    }

    override fun close() = maps.forEach { it.close() }
}

/** This map's info within [crop]: its area cut down to it, and no levels when it lies outside. */
internal fun OfflineMapInfo.croppedTo(crop: GeoBounds?): OfflineMapInfo {
    if (crop == null) return this
    val inside = bounds?.intersect(crop) ?: return copy(bounds = null, minZoom = maxZoom + 1)
    return copy(bounds = inside)
}

/** The levels and area a filling vector layer adds to a combination. */
internal fun filledInfo(area: GeoBounds, levels: IntRange) = OfflineMapInfo(area, levels.first, levels.last, style = "Filled by a vector map", maxViewZoom = levels.last)

/** Whether the tile at [zoom], [x], [y] (rows from the top) is one of those covering [area]. */
internal fun covers(area: GeoBounds, zoom: Int, x: Int, y: Int): Boolean {
    val (columns, rows) = TileGrid.tmsRange(area, zoom)
    return x in columns && TileGrid.tmsRow(y, zoom) in rows
}

/** Opens a combination's maps. A seam, so the combining can be tested without a real vector map. */
internal interface LayerMaps {
    fun open(layer: CombineLayer, tileSize: Int): OfflineMap

    /** A vector map's area, from its header. */
    fun vectorBounds(file: OfflineMapFile): GeoBounds?
}

/** The real maps: raster maps from their MBTiles files, vector maps drawn by Mapsforge with their theme. */
internal object FileLayerMaps : LayerMaps {
    override fun open(layer: CombineLayer, tileSize: Int): OfflineMap =
        if (layer.isVector) MapsforgeMap.open(layer.file, labelsOnly = layer.labelsOnly, tileSize = tileSize) else MbTilesMap.open(layer.file)

    override fun vectorBounds(file: OfflineMapFile): GeoBounds? = runCatching {
        val mapFile = MapFile(File(file.path))
        try {
            mapFile.boundingBox().let { GeoBounds(it.minLatitude, it.minLongitude, it.maxLatitude, it.maxLongitude) }
        } finally {
            mapFile.close()
        }
    }.getOrNull()
}
