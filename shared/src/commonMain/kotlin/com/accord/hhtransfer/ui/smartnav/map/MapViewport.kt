package com.accord.hhtransfer.ui.smartnav.map

import com.accord.hhtransfer.ui.theme.cardBorder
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
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import com.accord.hhtransfer.domain.model.GeoBounds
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
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.painter.Painter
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
import com.accord.hhtransfer.domain.model.MapView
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
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.withContext

private val TILE_SIZE = 256.dp
private const val WHEEL_ZOOM_STEP = 0.5
private const val CACHED_TILES = 200
private const val PARENT_FALLBACK_LEVELS = 4

/**
 * A point drawn on the map. With an [icon] it is a white disc ringed in [color] with the icon inside;
 * otherwise a coloured dot, with [badge] (such as a route point's number) inside.
 */
@Immutable
internal data class MapMarker(
    val id: String,
    val point: GeoPoint,
    val color: Color,
    val label: String? = null,
    val badge: String? = null,
    val icon: Painter? = null,
    val selected: Boolean = false,
    val draggable: Boolean = false,
)

/** A line through points, such as a route. A [dashed] line is drawn fainter, for something not shown. */
@Immutable
internal data class MapLine(val points: List<GeoPoint>, val color: Color, val selected: Boolean = false, val dashed: Boolean = false)

/** Asks the map to show a point (at least [minZoom]) or an area. A new instance moves the map again. */
internal class MapFocus(val point: GeoPoint? = null, val area: GeoBounds? = null, val minZoom: Double = 0.0)

private const val MARKER_HIT_DP = 18

/**
 * A slippy map of one offline map: drag to move, scroll or double-click to zoom. Tiles load nearest
 * the centre first, and while a tile loads the closest zoomed-out tile already loaded stands in for it.
 *
 * [markers] and [lines] are drawn over it, with [overlay] between them for features that draw their
 * own. A click on a marker goes to [onMarkerClick], anywhere else
 * to [onMapClick]; dragging a draggable marker reports where it is dropped through [onMarkerDrag].
 */
@Composable
internal fun MapViewport(
    map: OfflineMap,
    modifier: Modifier = Modifier,
    markers: List<MapMarker> = emptyList(),
    lines: List<MapLine> = emptyList(),
    focus: MapFocus? = null,
    onMapClick: ((GeoPoint) -> Unit)? = null,
    onMarkerClick: ((String) -> Unit)? = null,
    onMarkerDrag: ((String, GeoPoint) -> Unit)? = null,
    showMapArea: Boolean = true,
    attribution: Boolean = true,
    overlay: MapOverlay? = null,
    /**
     * What the view belongs to. A new [map] with the same key (the same file in another style) keeps
     * the view where it is, and its old tiles show until the new ones are drawn.
     */
    viewKey: Any? = map,
    /** Like [onMapClick], with the zoom the map is shown at, for asking what is at that spot. */
    onMapTap: ((GeoPoint, Double) -> Unit)? = null,
    /** Told the area on screen and the zoom whenever the map is moved or zoomed. */
    onViewChange: ((MapView) -> Unit)? = null,
    /** While set, a drag draws a rectangle (the map stays put) and the area drawn is passed here. */
    onAreaDrawn: ((GeoBounds) -> Unit)? = null,
    /** An area to pick out, such as the part to save: outlined, with the rest of the map dimmed. */
    focusArea: GeoBounds? = null,
) {
    val info = map.info
    val textMeasurer = rememberTextMeasurer()
    val currentMarkers by rememberUpdatedState(markers)
    val mapClick by rememberUpdatedState(onMapClick)
    val mapTap by rememberUpdatedState(onMapTap)
    val viewChange by rememberUpdatedState(onViewChange)
    val markerClick by rememberUpdatedState(onMarkerClick)
    val markerDrag by rememberUpdatedState(onMarkerDrag)
    val areaDrawn by rememberUpdatedState(onAreaDrawn)
    // The corners of the rectangle being drawn, on screen.
    var drawFrom by remember(viewKey) { mutableStateOf<Offset?>(null) }
    var drawTo by remember(viewKey) { mutableStateOf<Offset?>(null) }
    val tilePx = with(LocalDensity.current) { TILE_SIZE.toPx() }
    val zoomRange = remember(info) { info.zoomRange() }
    val tiles = remember(map) { TileImages(map) }
    val history = remember(viewKey) { TileHistory() }
    val stale = history.previousOf(tiles)
    var viewSize by remember { mutableStateOf(IntSize.Zero) }
    var camera by remember(viewKey) { mutableStateOf<MapCamera?>(null) }
    var pointer by remember(viewKey) { mutableStateOf<Offset?>(null) }
    var loading by remember(map) { mutableStateOf(false) }

    fun wholeMap(size: IntSize): MapCamera =
        info.bounds?.let { MapCamera.fitting(it, size.width.toFloat(), size.height.toFloat(), tilePx, zoomRange) }
            ?: MapCamera.at(info.start ?: GeoPoint(0.0, 0.0), (info.startZoom ?: info.minZoom).toDouble().coerceIn(zoomRange))

    fun zoomTo(current: MapCamera, at: Offset, zoom: Double): MapCamera =
        current.zoomAround(at.x - viewSize.width / 2f, at.y - viewSize.height / 2f, zoom.coerceIn(zoomRange), tilePx)

    LaunchedEffect(map, viewSize) {
        if (camera == null && viewSize != IntSize.Zero) camera = wholeMap(viewSize)
    }
    LaunchedEffect(focus, viewSize) {
        val target = focus ?: return@LaunchedEffect
        if (viewSize == IntSize.Zero) return@LaunchedEffect
        camera = target.area?.let { MapCamera.fitting(it, viewSize.width.toFloat(), viewSize.height.toFloat(), tilePx, zoomRange) }
            ?: target.point?.let { MapCamera.at(it, maxOf(camera?.zoom ?: 0.0, target.minZoom).coerceIn(zoomRange)) }
            ?: camera
    }

    fun pointAt(at: Offset): GeoPoint? = camera?.pointAt(at.x - viewSize.width / 2f, at.y - viewSize.height / 2f, tilePx)

    // The marker under the pointer, topmost (last drawn) first.
    fun markerAt(at: Offset, radiusPx: Float): MapMarker? {
        val current = camera ?: return null
        return currentMarkers.lastOrNull { marker ->
            val (dx, dy) = current.offsetOf(Mercator.x(marker.point.longitude), Mercator.y(marker.point.latitude), tilePx)
            val x = viewSize.width / 2f + dx - at.x
            val y = viewSize.height / 2f + dy - at.y
            x * x + y * y <= radiusPx * radiusPx
        }
    }
    LaunchedEffect(tilePx, info) {
        snapshotFlow {
            val current = camera ?: return@snapshotFlow null
            if (viewSize == IntSize.Zero) return@snapshotFlow null
            val halfWidth = viewSize.width / 2f
            val halfHeight = viewSize.height / 2f
            val northWest = current.pointAt(-halfWidth, -halfHeight, tilePx)
            val southEast = current.pointAt(halfWidth, halfHeight, tilePx)
            MapView(
                GeoBounds(south = southEast.latitude, west = northWest.longitude, north = northWest.latitude, east = southEast.longitude),
                current.zoom,
                info.tileZoomFor(current.zoom),
            )
        }.filterNotNull().distinctUntilChanged().collect { viewChange?.invoke(it) }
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
            .pointerHoverIcon(if (onMapClick != null || onMapTap != null || onAreaDrawn != null) PointerIcon.Crosshair else PointerIcon.Hand)
            .pointerInput(map, tilePx) {
                // Dragging a draggable marker moves it; dragging anywhere else moves the map.
                var dragging: String? = null
                // While drawing an area, a drag draws it instead.
                fun finishDrawing() {
                    val from = drawFrom
                    val to = drawTo
                    drawFrom = null
                    drawTo = null
                    if (from == null || to == null || abs(from.x - to.x) < 4 || abs(from.y - to.y) < 4) return
                    val a = pointAt(from) ?: return
                    val b = pointAt(to) ?: return
                    areaDrawn?.invoke(
                        GeoBounds(minOf(a.latitude, b.latitude), minOf(a.longitude, b.longitude), maxOf(a.latitude, b.latitude), maxOf(a.longitude, b.longitude)),
                    )
                }
                detectDragGestures(
                    onDragStart = { at ->
                        if (areaDrawn != null) {
                            drawFrom = at
                            drawTo = at
                            dragging = null
                        } else {
                            dragging = markerAt(at, MARKER_HIT_DP.dp.toPx())?.takeIf { it.draggable && markerDrag != null }?.id
                        }
                    },
                    onDragEnd = {
                        finishDrawing()
                        dragging = null
                    },
                    onDragCancel = {
                        drawFrom = null
                        drawTo = null
                        dragging = null
                    },
                ) { change, drag ->
                    change.consume()
                    val id = dragging
                    if (drawFrom != null) {
                        drawTo = change.position
                    } else if (id != null) {
                        pointAt(change.position)?.let { markerDrag?.invoke(id, it) }
                    } else {
                        camera = camera?.pan(drag.x, drag.y, tilePx)
                    }
                }
            }
            .pointerInput(map, tilePx) {
                detectTapGestures(
                    onTap = { at ->
                        val marker = markerAt(at, MARKER_HIT_DP.dp.toPx())
                        if (marker != null && markerClick != null) {
                            markerClick?.invoke(marker.id)
                        } else {
                            pointAt(at)?.let { point ->
                                mapClick?.invoke(point)
                                camera?.let { mapTap?.invoke(point, it.zoom) }
                            }
                        }
                    },
                    onDoubleTap = { at -> camera = camera?.let { zoomTo(it, at, it.zoom + 1) } },
                )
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
            drawTiles(current, tiles, info.tileZoomFor(current.zoom), tilePx, stale)
            info.bounds?.takeIf { showMapArea }?.let { bounds ->
                val (left, top) = current.offsetOf(Mercator.x(bounds.west), Mercator.y(bounds.north), tilePx)
                val (right, bottom) = current.offsetOf(Mercator.x(bounds.east), Mercator.y(bounds.south), tilePx)
                drawRect(
                    outline.copy(alpha = 0.6f),
                    topLeft = Offset(size.width / 2 + left, size.height / 2 + top),
                    size = Size(right - left, bottom - top),
                    style = Stroke(1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx()))),
                )
            }
            focusArea?.let { area ->
                val (left, top) = current.offsetOf(Mercator.x(area.west), Mercator.y(area.north), tilePx)
                val (right, bottom) = current.offsetOf(Mercator.x(area.east), Mercator.y(area.south), tilePx)
                val l = size.width / 2 + left
                val t = size.height / 2 + top
                val r = size.width / 2 + right
                val b = size.height / 2 + bottom
                // Dim around it: above, below, left and right.
                val dim = Color.Black.copy(alpha = 0.4f)
                drawRect(dim, Offset.Zero, Size(size.width, t.coerceIn(0f, size.height)))
                drawRect(dim, Offset(0f, b.coerceIn(0f, size.height)), Size(size.width, (size.height - b).coerceAtLeast(0f)))
                val bandTop = t.coerceIn(0f, size.height)
                val bandHeight = (b.coerceIn(0f, size.height) - bandTop).coerceAtLeast(0f)
                drawRect(dim, Offset(0f, bandTop), Size(l.coerceIn(0f, size.width), bandHeight))
                drawRect(dim, Offset(r.coerceIn(0f, size.width), bandTop), Size((size.width - r).coerceAtLeast(0f), bandHeight))
                drawRect(outline, Offset(l, t), Size(r - l, b - t), style = Stroke(2.dp.toPx()))
            }
            lines.forEach { drawLine(current, it, tilePx) }
            overlay?.invoke(this, current.projection(tilePx, size.width, size.height))
            val from = drawFrom
            val to = drawTo
            if (from != null && to != null) {
                val topLeft = Offset(minOf(from.x, to.x), minOf(from.y, to.y))
                val box = Size(abs(from.x - to.x), abs(from.y - to.y))
                drawRect(outline.copy(alpha = 0.15f), topLeft, box)
                drawRect(outline, topLeft, box, style = Stroke(2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(8.dp.toPx(), 5.dp.toPx()))))
            }
            markers.forEach { drawMarker(current, it, tilePx, textMeasurer) }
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
            val from = drawFrom?.let(::pointAt)
            MapLabel(
                // While drawing, where the rectangle starts and where it reaches.
                if (from != null) "From ${formatLatitude(from.latitude)} ${formatLongitude(from.longitude)}  to  ${formatLatitude(under.latitude)} ${formatLongitude(under.longitude)}"
                else if (onAreaDrawn != null) "Drag a rectangle over the area  ·  ${formatLatitude(under.latitude)}  ${formatLongitude(under.longitude)}"
                else "${formatLatitude(under.latitude)}  ${formatLongitude(under.longitude)}  ·  zoom ${oneDecimal(current.zoom)}",
                Modifier.align(Alignment.BottomStart).padding(12.dp),
            )
        }
        if (attribution) MapLabel("© OpenStreetMap contributors", Modifier.align(Alignment.BottomEnd).padding(12.dp), code = false)
    }
}

private fun DrawScope.screenOf(camera: MapCamera, point: GeoPoint, tilePx: Float): Offset {
    val (dx, dy) = camera.offsetOf(Mercator.x(point.longitude), Mercator.y(point.latitude), tilePx)
    return Offset(size.width / 2 + dx, size.height / 2 + dy)
}

/** A route line with a white edge, so it shows on any map. */
private fun DrawScope.drawLine(camera: MapCamera, line: MapLine, tilePx: Float) {
    if (line.points.size < 2) return
    val path = Path().apply {
        line.points.forEachIndexed { index, point ->
            val at = screenOf(camera, point, tilePx)
            if (index == 0) moveTo(at.x, at.y) else lineTo(at.x, at.y)
        }
    }
    val width = (if (line.selected) 4 else 3).dp.toPx()
    val dash = if (line.dashed) PathEffect.dashPathEffect(floatArrayOf(8.dp.toPx(), 6.dp.toPx())) else null
    drawPath(path, Color.White.copy(alpha = if (line.dashed) 0.6f else 0.9f), style = Stroke(width + 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round, pathEffect = dash))
    drawPath(
        path,
        line.color.copy(alpha = if (line.dashed) 0.55f else if (line.selected) 1f else 0.75f),
        style = Stroke(width, cap = StrokeCap.Round, join = StrokeJoin.Round, pathEffect = dash),
    )
}

/** The marker's symbol or dot, with its name beside it on a light chip. */
private fun DrawScope.drawMarker(camera: MapCamera, marker: MapMarker, tilePx: Float, textMeasurer: TextMeasurer) {
    val at = screenOf(camera, marker.point, tilePx)
    if (at.x < -100 || at.y < -40 || at.x > size.width + 100 || at.y > size.height + 40) return
    val icon = marker.icon
    val radius = when {
        icon != null -> (if (marker.selected) 18 else 15).dp.toPx()
        else -> (if (marker.selected) 10 else 8).dp.toPx()
    }
    if (marker.selected) drawCircle(marker.color.copy(alpha = 0.25f), radius + 6.dp.toPx(), at)
    drawCircle(Color.Black.copy(alpha = 0.18f), radius + 2.5.dp.toPx(), at + Offset(0f, 1.dp.toPx()))
    if (icon != null) {
        // SmartNav's symbols are full colour, so they sit on white with the category as the ring.
        drawCircle(marker.color, radius + 1.dp.toPx(), at)
        drawCircle(Color.White, radius - 1.5.dp.toPx(), at)
        val side = radius * 1.25f
        translate(at.x - side / 2, at.y - side / 2) { with(icon) { draw(Size(side, side)) } }
    } else {
        drawCircle(Color.White, radius + 2.dp.toPx(), at)
        drawCircle(marker.color, radius, at)
    }
    marker.badge?.let { badge ->
        val text = textMeasurer.measure(badge, TextStyle(color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold))
        // Inside a dot; with an icon, on its top-right edge so the icon stays visible.
        val center = if (icon == null) at else at + Offset(radius * 0.72f, -radius * 0.72f)
        if (icon != null) {
            val badgeRadius = maxOf(7.dp.toPx(), text.size.width / 2f + 3.dp.toPx())
            drawCircle(Color.White, badgeRadius + 1.5.dp.toPx(), center)
            drawCircle(marker.color, badgeRadius, center)
        }
        drawText(text, topLeft = center - Offset(text.size.width / 2f, text.size.height / 2f))
    }
    marker.label?.let { label ->
        val text = textMeasurer.measure(
            label,
            TextStyle(color = Color(0xFF101828), fontSize = 11.sp, fontWeight = if (marker.selected) FontWeight.SemiBold else FontWeight.Medium),
            maxLines = 1,
        )
        val padX = 5.dp.toPx()
        val topLeft = Offset(at.x + radius + 5.dp.toPx(), at.y - text.size.height / 2f - 1.dp.toPx())
        drawRoundRect(
            Color.White.copy(alpha = 0.88f),
            topLeft = topLeft - Offset(padX, 0f),
            size = Size(text.size.width + 2 * padX, text.size.height + 2.dp.toPx()),
            cornerRadius = CornerRadius(4.dp.toPx()),
        )
        drawText(text, topLeft = topLeft + Offset(0f, 1.dp.toPx()))
    }
}

private fun DrawScope.drawTiles(camera: MapCamera, tiles: TileImages, tileZoom: Int, tilePx: Float, stale: TileImages? = null) {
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

        // A tile not drawn yet in the new style shows in the old one meanwhile.
        val image = if (tiles.has(key)) tiles.get(key) else stale?.get(key)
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

/**
 * The tiles before the current ones, while the same view gets a new map. Only the one before is kept,
 * so restyling again and again doesn't hold every old style's tiles.
 */
private class TileHistory {
    private var current: TileImages? = null
    private var previous: TileImages? = null

    fun previousOf(tiles: TileImages): TileImages? {
        if (tiles !== current) {
            previous = current
            current = tiles
        }
        return previous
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
        border = cardBorder(),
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
        border = cardBorder(),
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
