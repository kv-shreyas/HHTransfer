package com.accord.hhtransfer.ui.smartnav.combine

import com.accord.hhtransfer.domain.model.GeoPoint
import com.accord.hhtransfer.domain.model.LayerVisibility
import com.accord.hhtransfer.presentation.maps.CombineUiState
import com.accord.hhtransfer.ui.smartnav.map.MapLine

/**
 * Each chosen map's area as a rectangle in its list colour: the part its tiles cover at the level
 * drawn, when known; dashed where it isn't drawn here.
 */
internal fun combineOutlines(state: CombineUiState): List<MapLine> =
    state.selected.mapIndexedNotNull { index, file ->
        val b = state.outlineOf(file) ?: return@mapIndexedNotNull null
        val corners = listOf(
            GeoPoint(b.north, b.west), GeoPoint(b.north, b.east), GeoPoint(b.south, b.east), GeoPoint(b.south, b.west), GeoPoint(b.north, b.west),
        )
        val visibility = state.visibilityOf(file)
        MapLine(corners, layerColor(index), dashed = visibility != null && visibility != LayerVisibility.Showing)
    }
