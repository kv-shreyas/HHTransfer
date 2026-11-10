package com.accord.hhtransfer.ui.smartnav.map

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.FitScreen
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.accord.hhtransfer.domain.model.GeoPoint
import com.accord.hhtransfer.domain.model.OfflineMap
import com.accord.hhtransfer.ui.components.TooltipIconButton
import com.accord.hhtransfer.ui.theme.CodeTextStyle
import kotlin.coroutines.cancellation.CancellationException
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.roundToLong
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.withContext

private val TILE_SIZE = 256.dp
private const val WHEEL_ZOOM_STEP = 0.5
private const val CACHED_TILES = 200
private const val PARENT_FALLBACK_LEVELS = 4

/**
 * A slippy map of one offline map: drag to move, scroll or double-click to zoom. Tiles load nearest
 * the centre first, and while a tile loads the closest zoomed-out tile already loaded stands in for it.
 */
@Composable
internal fun MapViewport(map: OfflineMap, modifier: Modifier = Modifier) {
    val info = map.info
    val tilePx = with(LocalDensity.current) { TILE_SIZE.toPx() }
    val zoomRange = remember(info) { info.zoomRange() }
    val tiles = remember(map) { TileImages(map) }
    var viewSize by remember { mutableStateOf(IntSize.Zero) }
    var camera by remember(map) { mutableStateOf<MapCamera?>(null) }
    var pointer by remember(map) { mutableStateOf<Offset?>(null) }
    var loading by remember(map) { mutableStateOf(false) }

    fun wholeMap(size: IntSize): MapCamera =
        info.bounds?.let { MapCamera.fitting(it, size.width.toFloat(), size.height.toFloat(), tilePx, zoomRange) }
            ?: MapCamera.at(info.start ?: GeoPoint(0.0, 0.0), (info.startZoom ?: info.minZoom).toDouble().coerceIn(zoomRange))

    fun zoomTo(current: MapCamera, at: Offset, zoom: Double): MapCamera =
        current.zoomAround(at.x - viewSize.width / 2f, at.y - viewSize.height / 2f, zoom.coerceIn(zoomRange), tilePx)

    LaunchedEffect(map, viewSize) {
        if (camera == null && viewSize != IntSize.Zero) camera = wholeMap(viewSize)
    }
    // Moving the map drops tiles that are no longer wanted, so loading follows the view.
    LaunchedEffect(tiles, tilePx) {
        snapshotFlow {
            val current = camera ?: return@snapshotFlow emptyList()
            current.visibleTiles(viewSize.width.toFloat(), viewSize.height.toFloat(), tilePx, info.tileZoomFor(current.zoom))
        }.distinctUntilChanged().collectLatest { wanted ->
            val missing = wanted.filterNot(tiles::has)
            loading = missing.isNotEmpty()
            tiles.load(missing)
            loading = false
        }
    }

    Box(
        modifier
            // Tiles reach past the edges of the view; keep them inside it.
            .clipToBounds()
            .onSizeChanged { viewSize = it }
            .pointerHoverIcon(PointerIcon.Hand)
            .pointerInput(map, tilePx) {
                detectDragGestures { change, drag ->
                    change.consume()
                    camera = camera?.pan(drag.x, drag.y, tilePx)
                }
            }
            .pointerInput(map, tilePx) {
                detectTapGestures(onDoubleTap = { at -> camera = camera?.let { zoomTo(it, at, it.zoom + 1) } })
            }
            .pointerInput(map, tilePx) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull() ?: continue
                        when (event.type) {
                            PointerEventType.Scroll -> {
                                camera = camera?.let { zoomTo(it, change.position, it.zoom - change.scrollDelta.y * WHEEL_ZOOM_STEP) }
                                // Keep the page from scrolling while the pointer is over the map.
                                change.consume()
                            }
                            PointerEventType.Move, PointerEventType.Enter -> pointer = change.position
                            PointerEventType.Exit -> pointer = null
                        }
                    }
                }
            },
    ) {
        val background = MaterialTheme.colorScheme.surfaceContainer
        val outline = MaterialTheme.colorScheme.primary
        Canvas(Modifier.fillMaxSize()) {
            drawRect(background)
            val current = camera ?: return@Canvas
            tiles.version // Redraw as tiles arrive.
            drawTiles(current, tiles, info.tileZoomFor(current.zoom), tilePx)
            info.bounds?.let { bounds ->
                val (left, top) = current.offsetOf(Mercator.x(bounds.west), Mercator.y(bounds.north), tilePx)
                val (right, bottom) = current.offsetOf(Mercator.x(bounds.east), Mercator.y(bounds.south), tilePx)
                drawRect(
                    outline.copy(alpha = 0.6f),
                    topLeft = Offset(size.width / 2 + left, size.height / 2 + top),
                    size = Size(right - left, bottom - top),
                    style = Stroke(1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx()))),
                )
            }
        }

        if (loading) LinearProgressIndicator(Modifier.fillMaxWidth().height(2.dp).align(Alignment.TopCenter))

        val current = camera
        Column(Modifier.align(Alignment.TopEnd).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            MapControlGroup {
                TooltipIconButton(
                    Icons.Outlined.Add, "Zoom in",
                    { camera = current?.let { zoomTo(it, Offset(viewSize.width / 2f, viewSize.height / 2f), it.zoom + 1) } },
                    enabled = current != null && current.zoom < zoomRange.endInclusive,
                )
                HorizontalDivider(Modifier.width(40.dp), color = MaterialTheme.colorScheme.outlineVariant)
                TooltipIconButton(
                    Icons.Outlined.Remove, "Zoom out",
                    { camera = current?.let { zoomTo(it, Offset(viewSize.width / 2f, viewSize.height / 2f), it.zoom - 1) } },
                    enabled = current != null && current.zoom > zoomRange.start,
                )
            }
            MapControlGroup {
                TooltipIconButton(Icons.Outlined.FitScreen, "Show the whole map", { camera = wholeMap(viewSize) }, enabled = viewSize != IntSize.Zero)
            }
        }

        if (current != null) {
            val under = pointer?.let { current.pointAt(it.x - viewSize.width / 2f, it.y - viewSize.height / 2f, tilePx) } ?: current.center
            MapLabel(
                "${formatLatitude(under.latitude)}  ${formatLongitude(under.longitude)}  ·  zoom ${oneDecimal(current.zoom)}",
                Modifier.align(Alignment.BottomStart).padding(12.dp),
            )
        }
        MapLabel("© OpenStreetMap contributors", Modifier.align(Alignment.BottomEnd).padding(12.dp), code = false)
    }
}

private fun DrawScope.drawTiles(camera: MapCamera, tiles: TileImages, tileZoom: Int, tilePx: Float) {
    val count = 1 shl tileZoom
    val tileOnScreen = tilePx * 2.0.pow(camera.zoom - tileZoom)
    val originX = size.width / 2 - camera.x * count * tileOnScreen
    val originY = size.height / 2 - camera.y * count * tileOnScreen
    for (key in camera.visibleTiles(size.width, size.height, tilePx, tileZoom)) {
        // Rounding both edges from the same grid leaves no hairline gaps between tiles.
        val left = (originX + key.x * tileOnScreen).roundToInt()
        val top = (originY + key.y * tileOnScreen).roundToInt()
        val right = (originX + (key.x + 1) * tileOnScreen).roundToInt()
        val bottom = (originY + (key.y + 1) * tileOnScreen).roundToInt()
        val dstOffset = IntOffset(left, top)
        val dstSize = IntSize(right - left, bottom - top)

        val image = tiles.get(key)
        if (image != null) {
            drawImage(image, dstOffset = dstOffset, dstSize = dstSize)
            continue
        }
        for (up in 1..minOf(PARENT_FALLBACK_LEVELS, key.zoom)) {
            val parent = tiles.get(TileKey(key.zoom - up, key.x shr up, key.y shr up)) ?: continue
            val part = parent.width / (1 shl up)
            val srcOffset = IntOffset((key.x - ((key.x shr up) shl up)) * part, (key.y - ((key.y shr up) shl up)) * part)
            drawImage(parent, srcOffset = srcOffset, srcSize = IntSize(part, part), dstOffset = dstOffset, dstSize = dstSize)
            break
        }
    }
}

/** Decoded tiles for one map, most recently drawn kept. Only touched from the UI thread. */
@Stable
private class TileImages(private val map: OfflineMap) {
    // A tile the map has nothing for is stored as null, so it isn't asked for again.
    private val images = object : LinkedHashMap<TileKey, ImageBitmap?>(64, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<TileKey, ImageBitmap?>) = size > CACHED_TILES
    }

    var version by mutableIntStateOf(0)
        private set

    fun has(key: TileKey) = images.containsKey(key)

    fun get(key: TileKey): ImageBitmap? = images[key]

    suspend fun load(keys: List<TileKey>) {
        for (key in keys) {
            if (has(key)) continue
            val image = try {
                map.tile(key.zoom, key.x, key.y)?.let { bytes -> withContext(Dispatchers.Default) { decodeTile(bytes) } }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                null
            }
            images[key] = image
            version++
        }
    }
}

@Composable
private fun MapControlGroup(content: @Composable () -> Unit) {
    Surface(
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = 2.dp,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) { content() }
    }
}

@Composable
private fun MapLabel(text: String, modifier: Modifier, code: Boolean = true) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.extraSmall,
        color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.9f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(Modifier.padding(horizontal = 8.dp, vertical = 4.dp)) {
            Text(
                text,
                style = if (code) CodeTextStyle.copy(fontSize = 12.sp, lineHeight = 16.sp) else MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

internal fun formatLatitude(value: Double) = "${fiveDecimals(abs(value))}° ${if (value >= 0) "N" else "S"}"

internal fun formatLongitude(value: Double) = "${fiveDecimals(abs(value))}° ${if (value >= 0) "E" else "W"}"

private fun fiveDecimals(value: Double): String {
    val scaled = (value * 100_000).roundToLong()
    return "${scaled / 100_000}.${(scaled % 100_000).toString().padStart(5, '0')}"
}

private fun oneDecimal(value: Double): String {
    val scaled = (value * 10).roundToLong()
    return "${scaled / 10}.${abs(scaled % 10)}"
}
