package com.accord.hhtransfer.data

import com.accord.hhtransfer.data.map.HitTest
import com.accord.hhtransfer.data.map.Px
import com.accord.hhtransfer.domain.model.MapHitKind
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class HitTestTest {

    private fun square(left: Double, top: Double, size: Double) =
        listOf(Px(left, top), Px(left + size, top), Px(left + size, top + size), Px(left, top + size), Px(left, top))

    private val road = HitTest.Shape(mapOf("highway" to "primary"), listOf(listOf(Px(0.0, 100.0), Px(200.0, 100.0))))
    private val cafe = HitTest.Shape(mapOf("amenity" to "cafe"), listOf(listOf(Px(110.0, 110.0))), isPoint = true)
    private val park = HitTest.Shape(mapOf("leisure" to "park"), listOf(square(0.0, 0.0, 300.0)))
    private val pond = HitTest.Shape(mapOf("natural" to "water"), listOf(square(90.0, 90.0, 40.0)))

    @Test
    fun nearestPointsAndLinesComeFirstThenTheSmallestAreaAround() {
        val hits = HitTest.rank(Px(105.0, 103.0), listOf(park, pond, road, cafe))
        assertEquals(listOf("highway", "amenity", "natural", "leisure"), hits.map { it.tags.keys.first() })
        assertEquals(listOf(MapHitKind.Line, MapHitKind.Point, MapHitKind.Area, MapHitKind.Area), hits.map { it.kind })
    }

    @Test
    fun thingsOutOfReachAreLeftOut() {
        val hits = HitTest.rank(Px(250.0, 250.0), listOf(road, cafe, pond, park))
        assertEquals(listOf("leisure"), hits.map { it.tags.keys.first() })
        assertTrue(HitTest.rank(Px(500.0, 500.0), listOf(road, cafe, pond, park)).isEmpty())
    }

    @Test
    fun aHoleInAnAreaIsNotInsideIt() {
        val ring = HitTest.Shape(mapOf("landuse" to "forest"), listOf(square(0.0, 0.0, 100.0), square(40.0, 40.0, 20.0)))
        assertTrue(HitTest.rank(Px(50.0, 50.0), listOf(ring)).isEmpty())
        assertEquals(1, HitTest.rank(Px(10.0, 50.0), listOf(ring)).size)
        assertFalse(HitTest.contains(square(0.0, 0.0, 10.0), Px(11.0, 5.0)))
    }
}
