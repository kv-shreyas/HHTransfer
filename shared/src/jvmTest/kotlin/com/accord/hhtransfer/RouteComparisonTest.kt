package com.accord.hhtransfer

import com.accord.hhtransfer.domain.model.NavRoute
import com.accord.hhtransfer.domain.model.NavigationData
import com.accord.hhtransfer.domain.model.Waypoint
import com.accord.hhtransfer.domain.model.WaypointMatch
import com.accord.hhtransfer.domain.usecase.CompareRoutesUseCase
import kotlin.test.Test
import kotlin.test.assertEquals

class RouteComparisonTest {

    private val compare = CompareRoutesUseCase()

    private fun waypoint(id: Long, name: String, lat: Double = 12.0) = Waypoint(id = id, name = name, latitude = lat, longitude = 77.0)

    @Test
    fun `routes match by name and count the points that differ in order`() {
        val a = waypoint(1, "A"); val b = waypoint(2, "B"); val c = waypoint(3, "C")
        val local = NavigationData(
            listOf(a, b, c),
            listOf(NavRoute(10, "Loop", listOf(1, 2, 3)), NavRoute(11, "Tour", listOf(1, 2)), NavRoute(12, "Gone", listOf(3))),
        )
        // On the device: Loop has B moved and C left out; Tour is the same under other ids.
        val device = NavigationData(
            listOf(waypoint(21, "a"), waypoint(22, "B", lat = 12.5), waypoint(23, "B")),
            listOf(NavRoute(30, "loop", listOf(21, 22)), NavRoute(31, "Tour", listOf(21, 23))),
        )
        val result = compare(local, device)
        assertEquals(WaypointMatch.Differs, result.getValue(10).match)
        assertEquals(2, result.getValue(10).differingPoints)
        assertEquals(WaypointMatch.Same, result.getValue(11).match)
        assertEquals(WaypointMatch.Missing, result.getValue(12).match)
    }
}
