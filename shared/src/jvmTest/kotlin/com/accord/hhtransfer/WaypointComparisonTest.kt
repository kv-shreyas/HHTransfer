package com.accord.hhtransfer

import com.accord.hhtransfer.domain.model.Waypoint
import com.accord.hhtransfer.domain.model.WaypointCategory
import com.accord.hhtransfer.domain.model.WaypointDifference
import com.accord.hhtransfer.domain.model.WaypointMatch
import com.accord.hhtransfer.domain.usecase.CompareWaypointsUseCase
import kotlin.test.Test
import kotlin.test.assertEquals

class WaypointComparisonTest {

    private val compare = CompareWaypointsUseCase()

    private fun waypoint(id: Long, name: String, lat: Double = 12.0, lon: Double = 77.0, category: WaypointCategory = WaypointCategory.Food) =
        Waypoint(id = id, name = name, latitude = lat, longitude = lon, category = category)

    @Test
    fun `matches by name ignoring case and tells same, differs and missing apart`() {
        val local = listOf(waypoint(1, "Fuel"), waypoint(2, "Temple"), waypoint(3, "Home"))
        val device = listOf(
            waypoint(10, "fuel"),
            waypoint(11, "Temple", lat = 12.01, category = WaypointCategory.Worship),
        )
        val result = compare(local, device)
        assertEquals(WaypointMatch.Same, result.getValue(1).match)
        assertEquals(WaypointMatch.Differs, result.getValue(2).match)
        assertEquals(setOf(WaypointDifference.Position, WaypointDifference.Symbol), result.getValue(2).differences)
        assertEquals(WaypointMatch.Missing, result.getValue(3).match)
    }

    @Test
    fun `positions closer than the six decimals saved are the same`() {
        val result = compare(listOf(waypoint(1, "A", lat = 12.1234561)), listOf(waypoint(2, "A", lat = 12.1234565)))
        assertEquals(WaypointMatch.Same, result.getValue(1).match)
    }
}
