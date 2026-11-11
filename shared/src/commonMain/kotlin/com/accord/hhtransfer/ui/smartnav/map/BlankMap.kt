package com.accord.hhtransfer.ui.smartnav.map

import com.accord.hhtransfer.domain.model.GeoBounds
import com.accord.hhtransfer.domain.model.GeoPoint
import com.accord.hhtransfer.domain.model.OfflineMap
import com.accord.hhtransfer.domain.model.OfflineMapFile
import com.accord.hhtransfer.domain.model.OfflineMapInfo
import com.accord.hhtransfer.domain.model.OfflineMapKind

/**
 * A map with no tiles, for placing waypoints when no map file is open. It opens on [area], or on
 * India, where SmartNav also starts when it has nothing better.
 */
internal class BlankMap(area: GeoBounds?) : OfflineMap {
    override val file = OfflineMapFile("No base map", "", OfflineMapKind.Raster)
    override val info = OfflineMapInfo(area ?: INDIA, minZoom = 2, maxZoom = 19, style = "", maxViewZoom = 19)

    override suspend fun tile(zoom: Int, x: Int, y: Int): ByteArray? = null

    override fun close() = Unit

    companion object {
        private val INDIA = GeoBounds(6.0, 67.5, 37.5, 98.0)

        /** The area around [points], with a margin of at least [minPad] degrees, so none sits on the edge. */
        fun areaAround(points: List<GeoPoint>, margin: Double = 0.15, minPad: Double = 0.01): GeoBounds? {
            if (points.isEmpty()) return null
            val south = points.minOf { it.latitude }
            val north = points.maxOf { it.latitude }
            val west = points.minOf { it.longitude }
            val east = points.maxOf { it.longitude }
            val padLat = maxOf((north - south) * margin, minPad)
            val padLon = maxOf((east - west) * margin, minPad)
            return GeoBounds((south - padLat).coerceAtLeast(-85.0), (west - padLon).coerceAtLeast(-180.0), (north + padLat).coerceAtMost(85.0), (east + padLon).coerceAtMost(180.0))
        }
    }
}
