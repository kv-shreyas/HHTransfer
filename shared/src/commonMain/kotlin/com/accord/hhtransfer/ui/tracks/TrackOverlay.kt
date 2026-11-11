package com.accord.hhtransfer.ui.tracks

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.unit.dp
import com.accord.hhtransfer.domain.model.Track
import com.accord.hhtransfer.ui.smartnav.map.MapOverlay
import com.accord.hhtransfer.ui.smartnav.map.MapProjection
import kotlin.math.sqrt

/** How a stretch of track is drawn: Google Maps' style, a solid core in a darker casing. */
internal class TrackLineStyle(val color: Color, val casing: Color, val coreDp: Float, val arrows: Boolean)

internal object TrackColors {
    /** SmartNav's default track colour (orange_1), cased a shade darker. */
    val Viewed = TrackLineStyle(Color(0xFFE58A4E), Color(0xFFB0602C), coreDp = 5f, arrows = true)

    /** The replay as Google Maps shows travelled and remaining route: blue behind, grey ahead. */
    val Travelled = TrackLineStyle(Color(0xFF1A73E8), Color(0xFF0B57D0), coreDp = 6f, arrows = true)
    val Remaining = TrackLineStyle(Color(0xFFBDC1C6), Color(0xFF9AA0A6), coreDp = 5f, arrows = false)

    val Position = Color(0xFF1A73E8)
}

/** A track's points in Mercator units, worked out once so drawing a frame needs no trigonometry. */
internal class ProjectedTrack(val track: Track) {
    val xs = DoubleArray(track.points.size) { MapProjection.mercatorX(track.points[it].longitude) }
    val ys = DoubleArray(track.points.size) { MapProjection.mercatorY(track.points[it].latitude) }
}

/**
 * Draws the tracks switched on and the replay, if any. Tracks are projected once per track; the
 * replay's position is read from [replayIndex] while drawing, so a replay step redraws the map
 * without recomposing anything.
 */
@Composable
internal fun rememberTrackOverlay(visible: List<Track>, replay: Track?, replayIndex: State<Int>): MapOverlay {
    val cache = remember { HashMap<Track, ProjectedTrack>() }
    val painter = remember { TrackPainter() }
    return remember(visible, replay) {
        // Forget tracks no longer shown, so the cache holds only what is on the map.
        val shown = (visible + listOfNotNull(replay)).toSet()
        cache.keys.retainAll(shown)
        val viewed = visible.filter { it !== replay }.map { cache.getOrPut(it) { ProjectedTrack(it) } }
        val replayed = replay?.let { cache.getOrPut(it) { ProjectedTrack(it) } }
        val flagged = viewed + listOfNotNull(replayed)
        val overlay: MapOverlay = { projection ->
            with(painter) {
                viewed.forEach { drawStretch(projection, it, 0, it.xs.lastIndex, TrackColors.Viewed) }
                if (replayed != null) {
                    val at = replayIndex.value.coerceIn(0, replayed.xs.lastIndex)
                    drawStretch(projection, replayed, at, replayed.xs.lastIndex, TrackColors.Remaining)
                    drawStretch(projection, replayed, 0, at, TrackColors.Travelled)
                }
                drawFlags(projection, flagged)
                if (replayed != null) {
                    val at = replayIndex.value.coerceIn(0, replayed.xs.lastIndex)
                    drawPosition(Offset(projection.screenX(replayed.xs[at]), projection.screenY(replayed.ys[at])), TrackColors.Position)
                }
            }
        }
        overlay
    }
}

/**
 * Turns projected tracks into paths, reusing two [Path]s between frames. Only what is on screen is
 * added: segments wholly off one side are skipped, and points under ~1 px apart are merged.
 */
internal class TrackPainter {
    private val line = Path()
    private val arrows = Path()

    fun DrawScope.drawStretch(projection: MapProjection, track: ProjectedTrack, from: Int, to: Int, style: TrackLineStyle) {
        if (to <= from) return
        val margin = 24.dp.toPx()
        val left = -margin
        val top = -margin
        val right = size.width + margin
        val bottom = size.height + margin
        // Lines are 5–6 dp wide, so points closer than this make no visible difference.
        val minStep = 2.5f
        val arrowSpacing = 90.dp.toPx()
        val arrowHalf = style.coreDp.dp.toPx() * 0.42f
        val longest = 4 * (size.width + size.height)

        line.reset()
        arrows.reset()
        var penDown = false
        var px = projection.screenX(track.xs[from])
        var py = projection.screenY(track.ys[from])
        var pCode = outcode(px, py, left, top, right, bottom)
        var untilArrow = arrowSpacing / 2
        for (i in from + 1..to) {
            val x = projection.screenX(track.xs[i])
            val y = projection.screenY(track.ys[i])
            val dx = x - px
            val dy = y - py
            if (i != to && dx * dx + dy * dy < minStep * minStep) continue
            val code = outcode(x, y, left, top, right, bottom)
            if (pCode and code != 0) {
                // Both ends beyond the same edge: nothing of this segment shows.
                penDown = false
            } else {
                if (!penDown) {
                    line.moveTo(px, py)
                    penDown = true
                }
                line.lineTo(x, y)
                if (style.arrows) {
                    val length = sqrt(dx * dx + dy * dy)
                    if (length in 0.01f..longest) {
                        var along = untilArrow
                        while (along <= length) {
                            addChevron(px + dx * along / length, py + dy * along / length, dx / length, dy / length, arrowHalf)
                            along += arrowSpacing
                        }
                        untilArrow = along - length
                    }
                }
            }
            px = x
            py = y
            pCode = code
        }
        val core = style.coreDp.dp.toPx()
        drawPath(line, style.casing, style = Stroke(core + 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawPath(line, style.color, style = Stroke(core, cap = StrokeCap.Round, join = StrokeJoin.Round))
        if (style.arrows) drawPath(arrows, Color.White.copy(alpha = 0.95f), style = Stroke(1.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
    }

    private fun addChevron(x: Float, y: Float, dirX: Float, dirY: Float, half: Float) {
        val nx = -dirY
        val ny = dirX
        arrows.moveTo(x - dirX * half + nx * half, y - dirY * half + ny * half)
        arrows.lineTo(x + dirX * half, y + dirY * half)
        arrows.lineTo(x - dirX * half - nx * half, y - dirY * half - ny * half)
    }

    /** Start and finish flags; a start right by a finish (a loop, a short track) flies the other way. */
    fun DrawScope.drawFlags(projection: MapProjection, tracks: List<ProjectedTrack>) {
        val ends = tracks.map { t ->
            Offset(projection.screenX(t.xs.first()), projection.screenY(t.ys.first())) to
                Offset(projection.screenX(t.xs.last()), projection.screenY(t.ys.last()))
        }
        val near = 18.dp.toPx()
        ends.forEach { (start, finish) ->
            if (isOnScreen(start)) drawFlag(start, finish = false, mirrored = ends.any { (it.second - start).getDistance() < near })
            if (isOnScreen(finish)) drawFlag(finish, finish = true)
        }
    }

    private fun DrawScope.isOnScreen(at: Offset) = at.x in -60f..size.width + 60f && at.y in -10f..size.height + 60f

    private fun outcode(x: Float, y: Float, left: Float, top: Float, right: Float, bottom: Float): Int {
        var code = 0
        if (x < left) code = code or 1 else if (x > right) code = code or 2
        if (y < top) code = code or 4 else if (y > bottom) code = code or 8
        return code
    }
}

/**
 * A flag on a pole planted at [at]: green for the start, chequered for the finish, as SmartNav marks a
 * track's ends. The point itself is a small white anchor so the exact spot stays clear.
 */
internal fun DrawScope.drawFlag(at: Offset, finish: Boolean, mirrored: Boolean = false) {
    if (mirrored) {
        scale(-1f, 1f, pivot = at) { drawFlag(at, finish, mirrored = false) }
        return
    }
    val pole = 26.dp.toPx()
    val flagW = 17.dp.toPx()
    val flagH = 12.dp.toPx()
    val wave = 2.dp.toPx()
    val top = at - Offset(0f, pole)
    drawOval(Color.Black.copy(alpha = 0.22f), topLeft = at - Offset(6.dp.toPx(), 2.dp.toPx()), size = Size(12.dp.toPx(), 4.dp.toPx()))
    drawLine(Color(0xFF3C4043), at, top, strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
    val cloth = Path().apply {
        moveTo(top.x, top.y)
        cubicTo(top.x + flagW * 0.35f, top.y - wave, top.x + flagW * 0.65f, top.y + wave, top.x + flagW, top.y)
        lineTo(top.x + flagW, top.y + flagH)
        cubicTo(top.x + flagW * 0.65f, top.y + flagH + wave, top.x + flagW * 0.35f, top.y + flagH - wave, top.x, top.y + flagH)
        close()
    }
    drawPath(cloth, Color.Black.copy(alpha = 0.18f), style = Stroke(3.dp.toPx(), join = StrokeJoin.Round))
    if (finish) {
        drawPath(cloth, Color.White)
        val cols = 4
        val rows = 3
        val cellW = flagW / cols
        // Rows cover the wave's full height; the clip trims them to the cloth.
        val cellH = (flagH + 2 * wave) / rows
        clipPath(cloth) {
            for (r in 0 until rows) for (c in 0 until cols) {
                if ((r + c) % 2 == 0) drawRect(Color(0xFF202124), topLeft = Offset(top.x + c * cellW, top.y - wave + r * cellH), size = Size(cellW + 0.5f, cellH + 0.5f))
            }
        }
        drawPath(cloth, Color(0xFF202124), style = Stroke(1.dp.toPx(), join = StrokeJoin.Round))
    } else {
        drawPath(cloth, Color(0xFF1E8E3E))
        drawPath(cloth, Color(0xFF137333), style = Stroke(1.dp.toPx(), join = StrokeJoin.Round))
    }
    drawCircle(Color(0xFF3C4043), 4.5.dp.toPx(), at)
    drawCircle(Color.White, 3.dp.toPx(), at)
}

/** Google Maps' "you are here": a blue dot in a white ring, with a soft halo. */
internal fun DrawScope.drawPosition(at: Offset, color: Color) {
    drawCircle(color.copy(alpha = 0.16f), 18.dp.toPx(), at)
    drawCircle(Color.Black.copy(alpha = 0.2f), 10.dp.toPx(), at + Offset(0f, 1.dp.toPx()))
    drawCircle(Color.White, 9.5.dp.toPx(), at)
    drawCircle(color, 7.dp.toPx(), at)
}
