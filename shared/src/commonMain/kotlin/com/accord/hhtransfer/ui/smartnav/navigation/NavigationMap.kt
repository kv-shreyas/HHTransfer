package com.accord.hhtransfer.ui.smartnav.navigation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.accord.hhtransfer.domain.model.NavigationRules
import com.accord.hhtransfer.domain.model.OfflineMapFile
import com.accord.hhtransfer.domain.model.RouteStop
import com.accord.hhtransfer.domain.model.Waypoint
import com.accord.hhtransfer.domain.model.WaypointCategory
import com.accord.hhtransfer.presentation.maps.MapViewerUiState
import com.accord.hhtransfer.presentation.maps.MapViewerViewModel
import com.accord.hhtransfer.presentation.navigation.NavigationDataViewModel
import com.accord.hhtransfer.presentation.navigation.NavigationEditor
import com.accord.hhtransfer.presentation.navigation.NavigationTab
import com.accord.hhtransfer.presentation.navigation.NavigationUiState
import com.accord.hhtransfer.ui.smartnav.map.BlankMap
import com.accord.hhtransfer.ui.smartnav.map.MapFocus
import com.accord.hhtransfer.ui.smartnav.map.MapLine
import com.accord.hhtransfer.ui.smartnav.map.MapMarker
import com.accord.hhtransfer.ui.smartnav.map.BaseMapChooser
import com.accord.hhtransfer.ui.smartnav.map.MapViewport
import com.accord.hhtransfer.ui.theme.HHTheme
import org.jetbrains.compose.resources.painterResource
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.navpage_hint_move
import com.accord.hhtransfer.resources.navpage_hint_place
import com.accord.hhtransfer.resources.navpage_hint_place_unnamed
import com.accord.hhtransfer.resources.navpage_hint_route
import com.accord.hhtransfer.resources.navpage_map_new_point
import com.accord.hhtransfer.resources.navpage_map_new_waypoint
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun NavigationMap(
    state: NavigationUiState,
    viewModel: NavigationDataViewModel,
    maps: List<OfflineMapFile>,
    viewer: MapViewerUiState,
    mapViewer: MapViewerViewModel,
    focus: MapFocus?,
) {
    val data = state.data ?: return
    val blank = remember { BlankMap(BlankMap.areaAround(data.waypoints.map { it.point })) }
    // One painter per SmartNav symbol in use, shared by every marker that shows it.
    val draft = (state.editor as? NavigationEditor.EditWaypoint)?.draft
    val routePoint = symbolIconOrCategory(NavigationRules.ROUTE_POINT_SUBCATEGORY, WaypointCategory.Building)
    val symbols = (data.waypoints.map { symbolIconOrCategory(it.subCategory, it.category) } + listOfNotNull(draft?.let { symbolIconOrCategory(it.subCategory, it.category) }) + routePoint).toSet()
    val painters = symbols.associateWith { key(it) { painterResource(it) } }
    fun Waypoint.marker(label: Boolean = true) =
        MapMarker(WAYPOINT + id, point, category.color, name.takeIf { label }, icon = painters[symbolIconOrCategory(subCategory, category)])
    val primary = MaterialTheme.colorScheme.primary
    val editor = state.editor
    val markers = mutableListOf<MapMarker>()
    val lines = mutableListOf<MapLine>()

    when (editor) {
        is NavigationEditor.EditWaypoint -> {
            data.waypoints.filter { it.id != editor.draft.id }.forEach { markers += it.marker() }
            editor.draft.point?.let {
                markers += MapMarker(
                    DRAFT, it, editor.draft.category.color, editor.draft.name.ifBlank { stringResource(Res.string.navpage_map_new_waypoint) },
                    icon = painters[symbolIconOrCategory(editor.draft.subCategory, editor.draft.category)], selected = true, draggable = true,
                )
            }
        }
        is NavigationEditor.EditRoute -> {
            val inRoute = editor.draft.stops.filterIsInstance<RouteStop.Existing>().map { it.waypointId }.toSet()
            data.waypoints.filter { it.id !in inRoute }.forEach { markers += it.marker(label = false) }
            lines += MapLine(state.draftPoints(editor.draft), primary, selected = true)
            editor.draft.stops.forEachIndexed { index, stop ->
                when (stop) {
                    // The route's colour rings each point; the number on its corner gives the order.
                    is RouteStop.Existing -> data.waypoint(stop.waypointId)?.let {
                        markers += MapMarker(
                            WAYPOINT + it.id, it.point, primary, it.name, badge = "${index + 1}",
                            icon = painters[symbolIconOrCategory(it.subCategory, it.category)], selected = true,
                        )
                    }
                    // Saved as an RWP_ waypoint with SmartNav's route-point symbol, so it is shown with it now.
                    is RouteStop.NewPoint -> markers += MapMarker(
                        NEW_STOP + index, stop.point, primary, stringResource(Res.string.navpage_map_new_point), badge = "${index + 1}",
                        icon = painters[routePoint], selected = true, draggable = true,
                    )
                }
            }
        }
        null -> {
            if (state.tab == NavigationTab.Routes) data.routes.forEach { lines += MapLine(data.pointsOf(it).map { w -> w.point }, primary.copy(alpha = 0.6f)) }
            data.waypoints.forEach { markers += it.marker(label = data.waypoints.size <= LABEL_LIMIT) }
        }
    }

    val map = viewer.map ?: blank
    MapViewport(
        map,
        Modifier.fillMaxSize(),
        markers = markers,
        lines = lines,
        focus = focus,
        showMapArea = viewer.map != null,
        attribution = viewer.map != null,
        onMapClick = when (editor) {
            is NavigationEditor.EditWaypoint -> viewModel::placeWaypoint
            is NavigationEditor.EditRoute -> { point -> viewModel.addRouteStop(RouteStop.NewPoint(point)) }
            null -> null
        },
        onMarkerClick = { id ->
            val waypointId = id.removePrefix(WAYPOINT).toLongOrNull() ?: return@MapViewport
            when (editor) {
                is NavigationEditor.EditRoute -> viewModel.addRouteStop(RouteStop.Existing(waypointId))
                else -> viewModel.editWaypoint(waypointId)
            }
        },
        onMarkerDrag = { id, point ->
            when {
                id == DRAFT -> viewModel.placeWaypoint(point)
                id.startsWith(NEW_STOP) -> id.removePrefix(NEW_STOP).toIntOrNull()?.let { viewModel.moveNewRouteStop(it, point) }
            }
        },
    )

    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        BaseMapChooser(maps, viewer, mapViewer)
        hintFor(state)?.let { MapHint(it) }
    }
}

@Composable
private fun hintFor(state: NavigationUiState): String? = when (val editor = state.editor) {
    is NavigationEditor.EditWaypoint -> when {
        editor.draft.point != null -> stringResource(Res.string.navpage_hint_move)
        editor.draft.name.isBlank() -> stringResource(Res.string.navpage_hint_place_unnamed)
        else -> stringResource(Res.string.navpage_hint_place, editor.draft.name)
    }
    is NavigationEditor.EditRoute -> stringResource(Res.string.navpage_hint_route, editor.draft.stops.size, NavigationRules.MAX_ROUTE_POINTS)
    null -> null
}

@Composable
private fun MapHint(text: String) {
    Surface(
        shape = MaterialTheme.shapes.small,
        color = HHTheme.colors.info.container,
        border = BorderStroke(1.dp, HHTheme.colors.info.content.copy(alpha = 0.25f)),
        shadowElevation = 2.dp,
    ) {
        Text(text, style = MaterialTheme.typography.labelLarge, color = HHTheme.colors.info.content, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp))
    }
}
