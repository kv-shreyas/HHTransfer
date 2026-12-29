package com.accord.hhtransfer

import com.accord.hhtransfer.ui.smartnav.navigation.distance
import kotlin.test.Test
import kotlin.test.assertEquals

class RouteDistanceTest {
    @Test
    fun `total distances are always in km`() {
        assertEquals("0.00 km", distance(0.0))
        assertEquals("0.45 km", distance(449.6))
        assertEquals("7.80 km", distance(7_801.0))
        assertEquals("10.0 km", distance(9_999.0))
        assertEquals("12.4 km", distance(12_380.0))
    }
}
