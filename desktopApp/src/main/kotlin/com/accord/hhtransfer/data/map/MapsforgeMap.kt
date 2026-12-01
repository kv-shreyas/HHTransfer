package com.accord.hhtransfer.data.map

import com.accord.hhtransfer.domain.model.GeoBounds
import com.accord.hhtransfer.domain.model.GeoPoint
import com.accord.hhtransfer.domain.model.HostError
import com.accord.hhtransfer.domain.model.MapHit
import com.accord.hhtransfer.domain.model.MapStyle
import com.accord.hhtransfer.domain.model.OfflineMap
import com.accord.hhtransfer.domain.model.OfflineMapFile
import com.accord.hhtransfer.domain.model.OfflineMapInfo
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.logging.Level
import java.util.logging.Logger
import javax.imageio.ImageIO
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.mapsforge.core.model.LatLong
import org.mapsforge.core.model.Tag
import org.mapsforge.core.model.Tile
import org.mapsforge.core.util.MercatorProjection
import org.mapsforge.map.awt.graphics.AwtGraphicFactory
import org.mapsforge.map.layer.cache.InMemoryTileCache
import org.mapsforge.map.layer.renderer.DatabaseRenderer
import org.mapsforge.map.layer.renderer.RendererJob
import org.mapsforge.map.model.DisplayModel
import org.mapsforge.map.reader.MapFile
import org.mapsforge.map.rendertheme.ExternalRenderTheme
import org.mapsforge.map.rendertheme.StreamRenderTheme
import org.mapsforge.map.rendertheme.internal.MapsforgeThemes
import org.mapsforge.map.rendertheme.XmlRenderTheme
import org.mapsforge.map.rendertheme.rule.RenderThemeFuture

/**
 * A Mapsforge vector map, drawn tile by tile with the render theme SmartNav keeps next to it
 * (`India_latest.map` uses `India_latest.xml` and its `symbols` folder), or Mapsforge's own theme.
 */
internal class MapsforgeMap private constructor(
    override val file: OfflineMapFile,
    private val mapFile: MapFile,
    private val theme: RenderThemeFuture,
    private val displayModel: DisplayModel,
    override val info: OfflineMapInfo,
) : OfflineMap {

    private val lock = Any()
    private var closed = false
    // Mapsforge keeps state per render, so tiles are drawn one at a time.
    private val renderer = DatabaseRenderer(mapFile, AwtGraphicFactory.INSTANCE, InMemoryTileCache(16), null, true, true, null)

    override suspend fun featuresAt(point: GeoPoint, zoom: Int): List<MapHit> = withContext(Dispatchers.IO) {
        synchronized(lock) {
            if (closed) return@withContext emptyList()
            val level = zoom.coerceIn(MIN_ZOOM, MAX_ZOOM).toByte()
            val mapSize = MercatorProjection.getMapSize(level, TILE_SIZE)
            fun px(latLong: LatLong) = MercatorProjection.getPixel(latLong, mapSize).let { Px(it.x, it.y) }
            val at = px(LatLong(point.latitude.coerceIn(-85.0, 85.0), point.longitude.coerceIn(-180.0, 180.0)))
            // The tile clicked and those around it, so a road just over a tile edge is still found.
            val column = MercatorProjection.pixelXToTileX(at.x, level, TILE_SIZE)
            val row = MercatorProjection.pixelYToTileY(at.y, level, TILE_SIZE)
            val last = (1 shl level.toInt()) - 1
            val data = mapFile.readMapData(
                Tile((column - 1).coerceAtLeast(0), (row - 1).coerceAtLeast(0), level, TILE_SIZE),
                Tile((column + 1).coerceAtMost(last), (row + 1).coerceAtMost(last), level, TILE_SIZE),
            ) ?: return@withContext emptyList()
            val shapes = data.pois.map { poi -> HitTest.Shape(poi.tags.toMap(), listOf(listOf(px(poi.position))), isPoint = true) } +
                data.ways.map { way -> HitTest.Shape(way.tags.toMap(), way.latLongs.map { ring -> ring.map(::px) }) }
            HitTest.rank(at, shapes)
        }
    }

    private fun List<Tag>.toMap(): Map<String, String> = associate { it.key to it.value.orEmpty() }

    override suspend fun tile(zoom: Int, x: Int, y: Int): ByteArray? = withContext(Dispatchers.IO) {
        val image = synchronized(lock) {
            if (closed) return@withContext null
            val job = RendererJob(Tile(x, y, zoom.toByte(), TILE_SIZE), mapFile, theme, displayModel, 1f, false, false)
            renderer.executeJob(job)?.let(AwtGraphicFactory::getBitmap)
        } ?: return@withContext null
        ByteArrayOutputStream().use { out ->
            ImageIO.write(image, "png", out)
            out.toByteArray()
        }
    }

    override fun close() {
        synchronized(lock) {
            if (closed) return
            closed = true
            runCatching { theme.decrementRefCount() }
            runCatching { mapFile.close() }
        }
    }

    companion object {
        // SmartNav's theme names icons that aren't always shipped with it, and Mapsforge logs an error for
        // every one each time a tile uses it. The map still draws, so keep those out of the console.
        // Held here, because the logging system only keeps a weak reference to a logger.
        private val themeLogger = Logger.getLogger("org.mapsforge.map.rendertheme").apply { level = Level.OFF }

        private const val TILE_SIZE = 256
        private const val MAGIC = "mapsforge binary OSM"
        private const val MIN_ZOOM = 2
        private const val MAX_ZOOM = 20

        /** [style] replaces the map's own theme, for previewing an edited or saved one. */
        fun open(file: OfflineMapFile, style: MapStyle? = null): MapsforgeMap {
            val source = File(file.path)
            if (!source.isFile) throw HostError.InvalidInput("${file.name} no longer exists.")
            // A file still being copied, or one that isn't a Mapsforge map, fails this before anything is read.
            if (!hasMagic(source)) throw HostError.InvalidInput("${file.name} isn't a Mapsforge map, or it is incomplete.")

            val mapFile = try {
                MapFile(source)
            } catch (error: Exception) {
                throw HostError.InvalidInput("${file.name} couldn't be read: ${error.message}")
            }
            try {
                val displayModel = DisplayModel().apply { setFixedTileSize(TILE_SIZE) }
                val themeFile = themeFileFor(source)
                val (theme, styleName) = if (style == null) loadTheme(themeFile, displayModel) else loadStyle(style, source, displayModel)
                val box = mapFile.boundingBox()
                val info = OfflineMapInfo(
                    bounds = GeoBounds(box.minLatitude, box.minLongitude, box.maxLatitude, box.maxLongitude),
                    minZoom = MIN_ZOOM,
                    maxZoom = MAX_ZOOM,
                    start = mapFile.startPosition()?.let { GeoPoint(it.latitude, it.longitude) },
                    startZoom = mapFile.startZoomLevel()?.toInt(),
                    style = styleName,
                    themePath = themeFile?.path,
                )
                return MapsforgeMap(file, mapFile, theme, displayModel, info)
            } catch (error: Exception) {
                runCatching { mapFile.close() }
                throw error
            }
        }

        /**
         * Finds the theme the way SmartNav does: `x.map`, `x.shp.map` and `x.enc.map` each use the
         * `.xml` with the same name next to them, and SmartNav's base map `base_world.map` uses
         * `base_config.xml`.
         */
        fun themeFileFor(map: File): File? {
            File(map.parentFile, map.name.removeSuffix(".map") + ".xml").takeIf { it.isFile }?.let { return it }
            return if (map.name == BASE_MAP) File(map.parentFile, BASE_THEME).takeIf { it.isFile } else null
        }

        // SmartNav's Constants.MapConstants.BASE_MAP_NAME and BASE_XML_NAME.
        private const val BASE_MAP = "base_world.map"
        private const val BASE_THEME = "base_config.xml"

        /** Parses the theme now, so a broken one falls back to the default instead of failing every tile. */
        private fun loadTheme(themeFile: File?, displayModel: DisplayModel): Pair<RenderThemeFuture, String> {
            if (themeFile != null) {
                val parsed = runCatching { parse(ExternalRenderTheme(themeFile), displayModel) }
                parsed.getOrNull()?.let { return it to themeFile.name }
                return parse(MapsforgeThemes.DEFAULT, displayModel) to "Mapsforge default (${themeFile.name} couldn't be read)"
            }
            return parse(MapsforgeThemes.DEFAULT, displayModel) to "Mapsforge default"
        }

        /**
         * A theme from memory. Its icons are looked up next to the map, where SmartNav keeps them, so it
         * draws the same wherever it was saved. Unlike the map's own theme, a broken one is an error:
         * falling back to the default would make an edit look like it did something else.
         */
        private fun loadStyle(style: MapStyle, map: File, displayModel: DisplayModel): Pair<RenderThemeFuture, String> = try {
            parse(StreamRenderTheme(map.absoluteFile.parent, ByteArrayInputStream(style.xml)), displayModel) to style.name
        } catch (error: Exception) {
            throw HostError.InvalidInput("The theme ${style.name} couldn't be read: ${error.cause?.message ?: error.message}")
        }

        private fun parse(theme: XmlRenderTheme, displayModel: DisplayModel): RenderThemeFuture =
            RenderThemeFuture(AwtGraphicFactory.INSTANCE, theme, displayModel).also {
                it.run()
                it.get()
            }

        private fun hasMagic(file: File): Boolean = runCatching {
            val header = ByteArray(MAGIC.length)
            file.inputStream().use { it.read(header) } == header.size && String(header, Charsets.US_ASCII) == MAGIC
        }.getOrDefault(false)
    }
}
