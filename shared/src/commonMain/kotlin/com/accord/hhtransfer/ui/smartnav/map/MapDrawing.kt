package com.accord.hhtransfer.ui.smartnav.map

import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.accord.hhtransfer.domain.model.GeoPoint
import com.accord.hhtransfer.domain.model.OfflineMap
import kotlin.coroutines.cancellation.CancellationException
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private fun DrawScope.screenOf(camera: MapCamera, point: GeoPoint, tilePx: Float): Offset {
    val (dx, dy) = camera.offsetOf(Mercator.x(point.longitude), Mercator.y(point.latitude), tilePx)
    return Offset(size.width / 2 + dx, size.height / 2 + dy)
}

/** A route line with a white edge, so it shows on any map. */
internal fun DrawScope.drawLine(camera: MapCamera, line: MapLine, tilePx: Float) {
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
internal fun DrawScope.drawMarker(camera: MapCamera, marker: MapMarker, tilePx: Float, textMeasurer: TextMeasurer) {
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

internal fun DrawScope.drawTiles(camera: MapCamera, tiles: TileImages, tileZoom: Int, tilePx: Float, stale: TileImages? = null) {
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
internal class TileHistory {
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
internal class TileImages(private val map: OfflineMap) {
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
