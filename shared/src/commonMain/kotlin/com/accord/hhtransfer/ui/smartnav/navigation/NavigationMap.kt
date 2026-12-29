package com.accord.hhtransfer.ui.smartnav.navigation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddLocationAlt
import androidx.compose.material.icons.outlined.AddRoad
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.accord.hhtransfer.domain.model.GeoPoint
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
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.count_route
import com.accord.hhtransfer.resources.count_waypoint
import com.accord.hhtransfer.resources.navpage_hint_move
import com.accord.hhtransfer.resources.navpage_hint_place
import com.accord.hhtransfer.resources.navpage_hint_place_unnamed
import com.accord.hhtransfer.resources.navpage_hint_route
import com.accord.hhtransfer.resources.navpage_map_new_waypoint
import com.accord.hhtransfer.resources.navpage_new_route
import com.accord.hhtransfer.resources.rt_new_route
import com.accord.hhtransfer.resources.rt_other_faint
import com.accord.hhtransfer.resources.rt_other_hidden
import com.accord.hhtransfer.resources.rt_other_in_view
import com.accord.hhtransfer.resources.wp_add_waypoint
import com.accord.hhtransfer.resources.wp_click_to_place
import com.accord.hhtransfer.resources.wp_map_tools
import com.accord.hhtransfer.resources.wp_on_map
import com.accord.hhtransfer.resources.wp_on_map_names_hidden
import com.accord.hhtransfer.resources.wp_select
import com.accord.hhtransfer.ui.smartnav.common.HeroColors
import com.accord.hhtransfer.ui.smartnav.common.countOf
import com.accord.hhtransfer.ui.smartnav.map.BaseMapChooser
import com.accord.hhtransfer.ui.smartnav.map.BlankMap
import com.accord.hhtransfer.ui.smartnav.map.MapFocus
import com.accord.hhtransfer.ui.smartnav.map.MapLine
import com.accord.hhtransfer.ui.smartnav.map.MapMarker
import com.accord.hhtransfer.ui.smartnav.map.MapViewport
import com.accord.hhtransfer.ui.theme.HHTheme
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun NavigationMap(
    state: NavigationUiState,
    viewModel: NavigationDataViewModel,
    maps: List<OfflineMapFile>,
    viewer: MapViewerUiState,
    mapViewer: MapViewerViewModel,
    focus: MapFocus?,
    /** While on, a click on the map adds a waypoint there (the Add waypoint tool). */
    addMode: Boolean = false,
    onAddMode: (Boolean) -> Unit = {},
) {
    val data = state.data ?: return
    val blank = remember { BlankMap(BlankMap.areaAround(data.waypoints.map { it.point })) }
    // A device's waypoints (or routes) are shown instead of this computer's while its tab is open.
    val device = state.sourceCopy?.navigation?.data?.takeIf { state.tab == NavigationTab.Waypoints && state.source != null }
    val deviceRoutes = state.sourceCopy?.navigation?.data?.takeIf { state.tab == NavigationTab.Routes && state.source != null }
    // Routes other than the open one: faint (dashed) or hidden, as the Other routes button says.
    var faintOthers by remember { mutableStateOf(true) }
    // One painter per SmartNav symbol in use, shared by every marker that shows it.
    val draft = (state.editor as? NavigationEditor.EditWaypoint)?.draft
    val routePoint = symbolIconOrCategory(NavigationRules.ROUTE_POINT_SUBCATEGORY, WaypointCategory.Building)
    val symbols = ((device ?: deviceRoutes ?: data).waypoints.map { symbolIconOrCategory(it.subCategory, it.category) } + listOfNotNull(draft?.let { symbolIconOrCategory(it.subCategory, it.category) }) + routePoint).toSet()
    val painters = symbols.associateWith { key(it) { painterResource(it) } }
    fun Waypoint.marker(label: Boolean = true) =
        MapMarker(WAYPOINT + id, point, category.color, name.takeIf { label }, icon = painters[symbolIconOrCategory(subCategory, category)])
    val primary = MaterialTheme.colorScheme.primary
    val routeGrey = MaterialTheme.colorScheme.outline
    val editor = state.editor
    val markers = mutableListOf<MapMarker>()
    val lines = mutableListOf<MapLine>()

    val openRoute: Pair<String, List<GeoPoint>>? = when {
        editor is NavigationEditor.EditRoute -> editor.draft.name to state.draftPoints(editor.draft)
        deviceRoutes != null -> state.selectedDeviceRoute?.let { r -> r.name to deviceRoutes.pointsOf(r).map { it.point } }
        else -> null
    }
    val others = when {
        editor is NavigationEditor.EditRoute -> data.routes.filter { it.id != editor.draft.id }.map { data.pointsOf(it).map { w -> w.point } }
        deviceRoutes != null && state.selectedDeviceRoute != null -> deviceRoutes.routes.filter { it.id != state.selectedDeviceRouteId }.map { deviceRoutes.pointsOf(it).map { w -> w.point } }
        else -> emptyList()
    }
    if (state.tab == NavigationTab.Routes && faintOthers) others.forEach { lines += MapLine(it, routeGrey, dashed = true) }

    when {
        deviceRoutes != null -> {
            val open = state.selectedDeviceRoute
            if (open == null) {
                deviceRoutes.routes.forEach { lines += MapLine(deviceRoutes.pointsOf(it).map { w -> w.point }, primary.copy(alpha = 0.6f)) }
            } else {
                val points = deviceRoutes.pointsOf(open)
                lines += MapLine(points.map { it.point }, primary, selected = true)
                points.forEachIndexed { index, it ->
                    markers += MapMarker(
                        DEVICE + it.id, it.point, primary, it.name, badge = "${index + 1}",
                        icon = painters[symbolIconOrCategory(it.subCategory, it.category)], selected = true,
                    )
                }
            }
        }
        device != null -> device.waypoints.forEach {
            markers += MapMarker(
                DEVICE + it.id, it.point, it.category.color, it.name.takeIf { _ -> device.waypoints.size <= LABEL_LIMIT || it.id == state.selectedDeviceWaypointId },
                icon = painters[symbolIconOrCategory(it.subCategory, it.category)], selected = it.id == state.selectedDeviceWaypointId,
            )
        }
        editor is NavigationEditor.EditWaypoint -> {
            data.waypoints.filter { it.id != editor.draft.id }.forEach { markers += it.marker() }
            editor.draft.point?.let {
                markers += MapMarker(
                    DRAFT, it, editor.draft.category.color, editor.draft.name.ifBlank { stringResource(Res.string.navpage_map_new_waypoint) },
                    icon = painters[symbolIconOrCategory(editor.draft.subCategory, editor.draft.category)], selected = true, draggable = true,
                )
            }
        }
        editor is NavigationEditor.EditRoute -> {
            val inRoute = editor.draft.stops.filterIsInstance<RouteStop.Existing>().map { it.waypointId }.toSet()
            data.waypoints.filter { it.id !in inRoute }.forEach { markers += it.marker(label = false) }
            lines += MapLine(state.draftPoints(editor.draft), primary, selected = true)
            val names = state.draftPointNames(editor.draft)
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
                        NEW_STOP + index, stop.point, primary, names[index].orEmpty(), badge = "${index + 1}",
                        icon = painters[routePoint], selected = true, draggable = true,
                    )
                }
            }
        }
        else -> {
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
        controlsAtBottom = true,
        onMapClick = when {
            device != null || deviceRoutes != null -> null
            editor is NavigationEditor.EditWaypoint -> viewModel::placeWaypoint
            editor is NavigationEditor.EditRoute -> { point -> viewModel.addRouteStop(RouteStop.NewPoint(point)) }
            addMode -> { point -> viewModel.newWaypoint(point); onAddMode(false) }
            else -> null
        },
        onMarkerClick = { id ->
            if (id.startsWith(DEVICE)) {
                if (device != null) id.removePrefix(DEVICE).toLongOrNull()?.let(viewModel::selectDeviceWaypoint)
                return@MapViewport
            }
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

    Box(Modifier.fillMaxSize().padding(16.dp)) {
        Column(Modifier.align(Alignment.TopStart), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                BaseMapChooser(maps, viewer, mapViewer)
                if (state.tab == NavigationTab.Routes) {
                    val building = (editor as? NavigationEditor.EditRoute)?.draft?.isNew == true
                    MapTools(Icons.Outlined.AddRoad, stringResource(Res.string.rt_new_route), building, enabled = deviceRoutes == null && state.hasDatabase) { add ->
                        when {
                            add && !building -> viewModel.newRoute()
                            !add && building -> viewModel.closeEditor()
                        }
                    }
                    OtherRoutesButton(faintOthers) { faintOthers = !faintOthers }
                }
                if (state.tab == NavigationTab.Waypoints) {
                    MapTools(Icons.Outlined.AddLocationAlt, stringResource(Res.string.wp_add_waypoint), addMode || editor is NavigationEditor.EditWaypoint, enabled = device == null && state.hasDatabase) { add ->
                        when {
                            add && editor == null -> onAddMode(true)
                            // Add with a waypoint open starts a new one; click the map to place it.
                            add -> viewModel.newWaypoint()
                            else -> { onAddMode(false); if (editor is NavigationEditor.EditWaypoint) viewModel.closeEditor() }
                        }
                    }
                }
            }
            (hintFor(state) ?: stringResource(Res.string.wp_click_to_place).takeIf { addMode && editor == null && device == null })?.let { MapHint(it) }
        }
        if (state.tab == NavigationTab.Routes) {
            val corner = Modifier.align(Alignment.BottomStart)
            if (openRoute != null) {
                RouteLegend(openRoute.first.ifBlank { stringResource(Res.string.navpage_new_route) }, showOthers = faintOthers && others.isNotEmpty(), corner)
            } else {
                CountCard(stringResource(Res.string.wp_on_map, countOf(Res.plurals.count_route, (deviceRoutes ?: data).routes.size)), corner)
            }
        }
        if (state.tab == NavigationTab.Waypoints) {
            val count = (device ?: data).waypoints.size
            val text = countOf(Res.plurals.count_waypoint, count)
            CountCard(
                if (count > LABEL_LIMIT) stringResource(Res.string.wp_on_map_names_hidden, text, LABEL_LIMIT) else stringResource(Res.string.wp_on_map, text),
                Modifier.align(Alignment.BottomStart),
            )
        }
    }
}

/**
 * Select, or the tool that adds ([addLabel]: Add waypoint, New route), in a white track; the one in
 * use in ink.
 */
@Composable
private fun MapTools(addIcon: ImageVector, addLabel: String, addMode: Boolean, enabled: Boolean, onChange: (Boolean) -> Unit) {
    val label = stringResource(Res.string.wp_map_tools)
    Row(
        Modifier.shadow(6.dp, RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLowest, RoundedCornerShape(14.dp))
            .padding(4.dp)
            .selectableGroup()
            .semantics { contentDescription = label },
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        MapTool(Icons.Outlined.Visibility, stringResource(Res.string.wp_select), selected = !addMode, enabled = enabled) { onChange(false) }
        MapTool(addIcon, addLabel, selected = addMode, enabled = enabled) { onChange(true) }
    }
}

@Composable
private fun MapTool(icon: ImageVector, text: String, selected: Boolean, enabled: Boolean, onClick: () -> Unit) {
    val ink = if (selected) Color.White else MaterialTheme.colorScheme.onSurface
    Row(
        Modifier.height(36.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) HeroColors.Ink else Color.Transparent)
            .selectable(selected, enabled = enabled, role = Role.Tab, onClick = onClick)
            .alpha(if (enabled) 1f else 0.5f)
            .padding(horizontal = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = ink, modifier = Modifier.size(16.dp))
        Text(text, color = ink, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

/** How many waypoints the map shows, on a white card at its bottom left. */
@Composable
private fun CountCard(text: String, modifier: Modifier) {
    Row(
        modifier.background(MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.94f), RoundedCornerShape(12.dp)).padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(18.dp).background(HeroColors.Ink, CircleShape).border(2.dp, Color.White, CircleShape))
        Text(text, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun hintFor(state: NavigationUiState): String? = when (val editor = state.editor) {
    is NavigationEditor.EditWaypoint -> when {
        editor.draft.point != null -> stringResource(Res.string.navpage_hint_move)
        editor.draft.name.isBlank() -> stringResource(Res.string.navpage_hint_place_unnamed)
        else -> stringResource(Res.string.navpage_hint_place, editor.draft.name)
    }
    is NavigationEditor.EditRoute -> stringResource(Res.string.navpage_hint_route, state.nextDraftPointName(editor.draft), editor.draft.stops.size, NavigationRules.MAX_ROUTE_POINTS)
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

/** Other routes: faint, or hidden, a white button over the map that switches between the two. */
@Composable
private fun OtherRoutesButton(faint: Boolean, onToggle: () -> Unit) {
    Row(
        Modifier.height(44.dp)
            .shadow(6.dp, RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLowest, RoundedCornerShape(12.dp))
            .clip(RoundedCornerShape(12.dp))
            .clickable(role = Role.Button, onClick = onToggle)
            .padding(horizontal = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Outlined.Layers, contentDescription = null, modifier = Modifier.size(16.dp))
        Text(stringResource(if (faint) Res.string.rt_other_faint else Res.string.rt_other_hidden), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

/** What the lines are: the open route in the accent and, when shown, the others dashed. */
@Composable
private fun RouteLegend(name: String, showOthers: Boolean, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier.background(colors.surfaceContainerLowest.copy(alpha = 0.94f), RoundedCornerShape(12.dp)).padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(width = 18.dp, height = 4.dp).background(colors.primary, RoundedCornerShape(2.dp)))
            Text(name, fontSize = 12.sp, color = colors.onSurfaceVariant, maxLines = 1)
        }
        if (showOthers) {
            val grey = colors.outline
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Canvas(Modifier.size(width = 18.dp, height = 2.dp)) {
                    drawLine(grey, Offset(0f, size.height / 2), Offset(size.width, size.height / 2), size.height, pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 3.dp.toPx())))
                }
                Text(stringResource(Res.string.rt_other_in_view), fontSize = 12.sp, color = colors.onSurfaceVariant, maxLines = 1)
            }
        }
    }
}
