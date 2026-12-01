package com.accord.hhtransfer.data.map

import com.accord.hhtransfer.domain.model.MapHit
import com.accord.hhtransfer.domain.model.MapHitKind
import kotlin.math.abs
import kotlin.math.hypot

/** A point in map pixels at one zoom level. */
internal data class Px(val x: Double, val y: Double)

/**
 * Finds what a click is on, in map pixels so the reach is the same at every zoom. Points (places,
 * POIs, whose labels sit next to them) reach furthest, lines need a near-direct hit, and an area
 * counts when the click is inside it. Points and lines come nearest first; areas follow, smallest
 * first, since a lake inside a park is the more likely target.
 */
internal object HitTest {
    const val POINT_REACH = 24.0
    const val LINE_REACH = 8.0
    const val MAX_HITS = 8

    class Shape(val tags: Map<String, String>, val rings: List<List<Px>>, val isPoint: Boolean = false)

    fun rank(at: Px, shapes: List<Shape>): List<MapHit> {
        val near = mutableListOf<Pair<MapHit, Double>>()
        val inside = mutableListOf<Pair<MapHit, Double>>()
        for (shape in shapes) {
            if (shape.tags.isEmpty()) continue
            if (shape.isPoint) {
                val point = shape.rings.firstOrNull()?.firstOrNull() ?: continue
                val distance = hypot(point.x - at.x, point.y - at.y)
                if (distance <= POINT_REACH) near += MapHit(shape.tags, MapHitKind.Point) to distance
                continue
            }
            val outline = shape.rings.minOfOrNull { ring -> distanceToLine(at, ring) } ?: continue
            val outer = shape.rings.first()
            if (isClosed(outer) && contains(outer, at) && shape.rings.drop(1).none { contains(it, at) }) {
                inside += MapHit(shape.tags, MapHitKind.Area) to abs(area(outer))
            } else if (outline <= LINE_REACH) {
                near += MapHit(shape.tags, MapHitKind.Line) to outline
            }
        }
        return (near.sortedBy { it.second } + inside.sortedBy { it.second })
            .map { it.first }
            .distinctBy { it.tags }
            .take(MAX_HITS)
    }

    private fun isClosed(ring: List<Px>) = ring.size >= 4 && ring.first() == ring.last()

    /** Ray casting: inside when a ray from [at] crosses the ring an odd number of times. */
    fun contains(ring: List<Px>, at: Px): Boolean {
        var inside = false
        var j = ring.lastIndex
        for (i in ring.indices) {
            val a = ring[i]
            val b = ring[j]
            if ((a.y > at.y) != (b.y > at.y) && at.x < (b.x - a.x) * (at.y - a.y) / (b.y - a.y) + a.x) inside = !inside
            j = i
        }
        return inside
    }

    fun distanceToLine(at: Px, line: List<Px>): Double {
        if (line.size == 1) return hypot(line[0].x - at.x, line[0].y - at.y)
        return line.zipWithNext().minOfOrNull { (a, b) -> distanceToSegment(at, a, b) } ?: Double.MAX_VALUE
    }

    private fun distanceToSegment(p: Px, a: Px, b: Px): Double {
        val dx = b.x - a.x
        val dy = b.y - a.y
        val length = dx * dx + dy * dy
        val t = if (length == 0.0) 0.0 else (((p.x - a.x) * dx + (p.y - a.y) * dy) / length).coerceIn(0.0, 1.0)
        return hypot(p.x - (a.x + t * dx), p.y - (a.y + t * dy))
    }

    /** Shoelace formula, in square pixels. */
    private fun area(ring: List<Px>): Double = ring.zipWithNext().sumOf { (a, b) -> a.x * b.y - b.x * a.y } / 2
}
