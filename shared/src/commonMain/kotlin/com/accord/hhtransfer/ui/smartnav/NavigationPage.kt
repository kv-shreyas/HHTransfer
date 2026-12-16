package com.accord.hhtransfer.ui.smartnav

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.HorizontalScrollbar
import androidx.compose.foundation.defaultScrollbarStyle
import androidx.compose.foundation.rememberScrollbarAdapter
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.border
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AddLocationAlt
import androidx.compose.material.icons.outlined.Apartment
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.LocalHospital
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.Route
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SportsSoccer
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.TempleHindu
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.accord.hhtransfer.domain.model.NavRoute
import com.accord.hhtransfer.domain.model.NavigationRules
import com.accord.hhtransfer.domain.model.OfflineMapFile
import com.accord.hhtransfer.domain.model.RouteStop
import com.accord.hhtransfer.domain.model.UsbDevice
import com.accord.hhtransfer.domain.model.Waypoint
import com.accord.hhtransfer.domain.model.WaypointCategory
import com.accord.hhtransfer.presentation.maps.MapViewerUiState
import com.accord.hhtransfer.presentation.maps.MapViewerViewModel
import com.accord.hhtransfer.presentation.navigation.DeviceSync
import com.accord.hhtransfer.presentation.navigation.NavigationConfirmation
import com.accord.hhtransfer.presentation.navigation.NavigationDataViewModel
import com.accord.hhtransfer.presentation.navigation.NavigationEditor
import com.accord.hhtransfer.presentation.navigation.NavigationTab
import com.accord.hhtransfer.presentation.navigation.NavigationUiState
import com.accord.hhtransfer.presentation.navigation.RouteDraft
import com.accord.hhtransfer.presentation.navigation.WaypointDraft
import com.accord.hhtransfer.presentation.port.DisplayFormatter
import com.accord.hhtransfer.ui.navigation.BackHandler
import com.accord.hhtransfer.ui.components.TooltipIconButton
import com.accord.hhtransfer.ui.smartnav.map.BlankMap
import com.accord.hhtransfer.ui.smartnav.map.MapFocus
import com.accord.hhtransfer.ui.smartnav.map.MapLine
import com.accord.hhtransfer.ui.smartnav.map.MapMarker
import com.accord.hhtransfer.ui.smartnav.map.BaseMapChooser
import com.accord.hhtransfer.ui.smartnav.map.MapViewport
import com.accord.hhtransfer.ui.smartnav.map.formatLatitude
import com.accord.hhtransfer.ui.smartnav.map.formatLongitude
import com.accord.hhtransfer.ui.theme.CodeTextStyle
import com.accord.hhtransfer.ui.theme.HHTheme
import org.jetbrains.compose.resources.painterResource

/**
 * Create, edit and delete SmartNav waypoints and routes on a map, in the work directory's master
 * smartnav.db, then push it to the target phones. Laid out like Map preview: list, map, editor.
 */
@Composable
internal fun NavigationPage(
    state: NavigationUiState,
    viewModel: NavigationDataViewModel,
    targets: List<UsbDevice>,
    maps: List<OfflineMapFile>,
    viewer: MapViewerUiState,
    mapViewer: MapViewerViewModel,
    formatter: DisplayFormatter,
    modifier: Modifier = Modifier,
) {
    state.confirmation?.let { Confirmation(it, viewModel) }
    // Back closes the waypoint or route being edited, as its Close button does.
    BackHandler(state.editor != null) { viewModel.closeEditor() }
    // Moves the map to what was picked in a list; clicks on the map itself don't move it.
    var focus by remember { mutableStateOf<MapFocus?>(null) }
    val focusOn: (Waypoint) -> Unit = { focus = MapFocus(point = it.point, minZoom = 13.0) }
    val focusOnRoute: (NavRoute) -> Unit = { route ->
        BlankMap.areaAround(state.data?.pointsOf(route).orEmpty().map { it.point }, margin = 0.25)?.let { focus = MapFocus(area = it) }
    }

    Row(modifier.fillMaxSize()) {
        ListPanel(state, viewModel, targets, formatter, focusOn, focusOnRoute, Modifier.width(340.dp).fillMaxHeight())
        VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Box(Modifier.weight(1f).fillMaxHeight().background(MaterialTheme.colorScheme.surfaceContainer)) {
            when {
                state.isLoading && state.data == null -> Centered { Muted("Opening the database…") }
                !state.hasDatabase && state.error == null -> NoDatabase(viewModel, targets)
                state.data == null -> Centered { InfoCallout(state.error.orEmpty(), tone = HHTheme.colors.danger, icon = Icons.Outlined.ErrorOutline) }
                else -> NavigationMap(state, viewModel, maps, viewer, mapViewer, focus)
            }
            Banner(state, viewModel::dismissMessage, Modifier.align(Alignment.BottomCenter).padding(bottom = 52.dp))
            if (state.isBusy) LinearProgressIndicator(Modifier.fillMaxWidth().height(2.dp).align(Alignment.TopCenter))
        }
        state.editor?.let { editor ->
            VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Column(Modifier.width(360.dp).fillMaxHeight().background(MaterialTheme.colorScheme.surfaceContainerLowest)) {
                when (editor) {
                    is NavigationEditor.EditWaypoint -> WaypointEditor(editor.draft, state, viewModel)
                    is NavigationEditor.EditRoute -> RouteEditor(editor.draft, state, viewModel)
                }
            }
        }
    }
}

// ---- Left panel

@Composable
private fun ListPanel(
    state: NavigationUiState,
    viewModel: NavigationDataViewModel,
    targets: List<UsbDevice>,
    formatter: DisplayFormatter,
    focusOn: (Waypoint) -> Unit,
    focusOnRoute: (NavRoute) -> Unit,
    modifier: Modifier,
) {
    Column(modifier.background(MaterialTheme.colorScheme.surfaceContainerLowest)) {
        Column(Modifier.padding(start = 20.dp, end = 16.dp, top = 20.dp, bottom = 14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Tile(Icons.Outlined.AddLocationAlt, HHTheme.colors.mapsTile, size = 40.dp)
                Text("Waypoints & routes", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            }
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                NavigationTab.entries.forEachIndexed { index, tab ->
                    val count = if (tab == NavigationTab.Waypoints) state.waypoints.size else state.routes.size
                    SegmentedButton(
                        selected = state.tab == tab,
                        onClick = { viewModel.selectTab(tab) },
                        shape = SegmentedButtonDefaults.itemShape(index, NavigationTab.entries.size),
                        icon = {},
                    ) { Text("${tab.name} · $count", style = MaterialTheme.typography.labelLarge) }
                }
            }
            OutlinedTextField(
                value = state.query,
                onValueChange = viewModel::search,
                placeholder = { Text(if (state.tab == NavigationTab.Waypoints) "Search waypoints" else "Search routes") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                singleLine = true,
                shape = MaterialTheme.shapes.small,
                textStyle = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            )
            if (state.tab == NavigationTab.Waypoints) CategoryFilter(state.categoryFilter, viewModel::filterCategory)
        }
        SelectionBar(state, viewModel)
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        Box(Modifier.weight(1f).fillMaxWidth()) {
            val editingWaypoint = (state.editor as? NavigationEditor.EditWaypoint)?.draft?.id
            val editingRoute = (state.editor as? NavigationEditor.EditRoute)?.draft?.id
            if (state.tab == NavigationTab.Waypoints) {
                val shown = state.visibleWaypoints
                if (shown.isEmpty()) EmptyList(if (state.waypoints.isEmpty()) "No waypoints yet." else "No waypoints match.")
                LazyColumn(Modifier.fillMaxSize().padding(horizontal = 8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    items(shown, key = { it.id }) { waypoint ->
                        WaypointRow(
                            waypoint,
                            routes = state.data?.routesUsing(waypoint.id)?.size ?: 0,
                            selected = waypoint.id == editingWaypoint,
                            checked = waypoint.id in state.checkedWaypoints,
                            onCheck = { viewModel.toggleWaypointChecked(waypoint.id) },
                            onDelete = { viewModel.askDeleteWaypoint(waypoint.id) },
                        ) {
                            viewModel.editWaypoint(waypoint.id)
                            focusOn(waypoint)
                        }
                    }
                }
            } else {
                val shown = state.visibleRoutes
                if (shown.isEmpty()) EmptyList(if (state.routes.isEmpty()) "No routes yet." else "No routes match.")
                LazyColumn(Modifier.fillMaxSize().padding(horizontal = 8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    items(shown, key = { it.id }) { route ->
                        RouteRow(
                            route,
                            selected = route.id == editingRoute,
                            checked = route.id in state.checkedRoutes,
                            onCheck = { viewModel.toggleRouteChecked(route.id) },
                            onDelete = { viewModel.askDeleteRoute(route.id) },
                        ) {
                            viewModel.editRoute(route.id)
                            focusOnRoute(route)
                        }
                    }
                }
            }
        }

        Box(Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
            if (state.tab == NavigationTab.Waypoints) {
                SecondaryButton("New waypoint", { viewModel.newWaypoint() }, enabled = state.hasDatabase, icon = Icons.Outlined.Add, modifier = Modifier.fillMaxWidth())
            } else {
                SecondaryButton("New route", viewModel::newRoute, enabled = state.hasDatabase, icon = Icons.Outlined.Add, modifier = Modifier.fillMaxWidth())
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        SyncPanel(state, viewModel, targets, formatter)
    }
}

/** How many items are ticked for pushing or deleting, across both tabs, with select all, clear and delete. */
@Composable
private fun SelectionBar(state: NavigationUiState, viewModel: NavigationDataViewModel) {
    Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 10.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        val ticked = listOfNotNull(
            state.checkedWaypoints.size.takeIf { it > 0 }?.let { plural(it, "waypoint") },
            state.checkedRoutes.size.takeIf { it > 0 }?.let { plural(it, "route") },
        ).joinToString(", ")
        Text(
            if (ticked.isEmpty()) "Tick items to push or delete" else "$ticked ticked",
            style = MaterialTheme.typography.bodySmall,
            color = if (ticked.isEmpty()) MaterialTheme.colorScheme.onSurfaceVariant else HHTheme.colors.info.content,
            modifier = Modifier.weight(1f),
        )
        val shown = if (state.tab == NavigationTab.Waypoints) state.visibleWaypoints.isNotEmpty() else state.visibleRoutes.isNotEmpty()
        TextAction("Select all", viewModel::checkAllShown, enabled = shown)
        TextAction("Clear", viewModel::clearChecked, enabled = state.checkedCount > 0)
        TooltipIconButton(
            Icons.Outlined.DeleteOutline,
            "Delete the ticked items from this computer",
            viewModel::askDeleteChecked,
            enabled = state.checkedCount > 0 && !state.isBusy,
            tint = if (state.checkedCount > 0) HHTheme.colors.danger.content else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun EmptyList(text: String) {
    Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.TopCenter) { Muted(text) }
}

@Composable
private fun CategoryFilter(selected: WaypointCategory?, onSelect: (WaypointCategory?) -> Unit) {
    val scrollState = rememberScrollState()
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            Modifier
                .fillMaxWidth()
                .horizontalScroll(scrollState)
                .pointerInput(scrollState) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent()
                            if (event.type == PointerEventType.Scroll) {
                                val change = event.changes.firstOrNull()
                                if (change != null) {
                                    val delta = change.scrollDelta
                                    val scrollAmount = if (delta.x != 0f) delta.x else delta.y
                                    if (scrollAmount != 0f) {
                                        scrollState.dispatchRawDelta(scrollAmount * 24f)
                                    }
                                }
                            }
                        }
                    }
                },
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            FilterChip(selected == null, onClick = { onSelect(null) }, label = { Text("All") })
            WaypointCategory.entries.forEach { category ->
                FilterChip(
                    selected == category,
                    onClick = { onSelect(if (selected == category) null else category) },
                    label = { Text(category.title) },
                    leadingIcon = { Icon(category.icon, contentDescription = null, tint = category.color, modifier = Modifier.size(16.dp)) },
                )
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .background(
                    color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(3.dp),
                ),
        ) {
            HorizontalScrollbar(
                adapter = rememberScrollbarAdapter(scrollState),
                modifier = Modifier.fillMaxSize(),
                style = defaultScrollbarStyle().copy(
                    unhoverColor = MaterialTheme.colorScheme.outlineVariant,
                    hoverColor = MaterialTheme.colorScheme.primary,
                    thickness = 6.dp,
                    shape = RoundedCornerShape(3.dp),
                ),
            )
        }
    }
}

@Composable
private fun WaypointRow(waypoint: Waypoint, routes: Int, selected: Boolean, checked: Boolean, onCheck: () -> Unit, onDelete: () -> Unit, onClick: () -> Unit) {
    ListRow(selected, onClick) {
        Checkbox(checked, onCheckedChange = { onCheck() }, modifier = Modifier.size(28.dp))
        SymbolTile(waypoint.subCategory, waypoint.category)
        Column(Modifier.weight(1f)) {
            RowTitle(waypoint.name, selected)
            RowDetail("${formatLatitude(waypoint.latitude)}  ${formatLongitude(waypoint.longitude)}")
        }
        if (routes > 0) Pill(if (routes == 1) "1 route" else "$routes routes", HHTheme.colors.neutral)
        DeleteRowButton("Delete ${waypoint.name} from this computer", onDelete)
    }
}

@Composable
private fun RouteRow(route: NavRoute, selected: Boolean, checked: Boolean, onCheck: () -> Unit, onDelete: () -> Unit, onClick: () -> Unit) {
    ListRow(selected, onClick) {
        Checkbox(checked, onCheckedChange = { onCheck() }, modifier = Modifier.size(28.dp))
        Box(Modifier.size(32.dp).background(HHTheme.colors.info.container, RoundedCornerShape(9.dp)), contentAlignment = Alignment.Center) {
            Icon(Icons.Outlined.Route, contentDescription = null, tint = HHTheme.colors.info.content, modifier = Modifier.size(18.dp))
        }
        Column(Modifier.weight(1f)) {
            RowTitle(route.name, selected)
            RowDetail("${plural(route.waypointIds.size, "point")} · ${distance(route.distanceMeters)}")
        }
        DeleteRowButton("Delete ${route.name} from this computer", onDelete)
    }
}

@Composable
private fun DeleteRowButton(label: String, onDelete: () -> Unit) =
    TooltipIconButton(Icons.Outlined.DeleteOutline, label, onDelete, tint = HHTheme.colors.danger.content)

@Composable
private fun ListRow(selected: Boolean, onClick: () -> Unit, content: @Composable RowScope.() -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp))
            .background(if (selected) HHTheme.colors.info.container else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) { content() }
}

@Composable
private fun RowTitle(text: String, selected: Boolean) = Text(
    text,
    style = MaterialTheme.typography.bodyMedium,
    fontWeight = FontWeight.SemiBold,
    color = if (selected) HHTheme.colors.info.content else MaterialTheme.colorScheme.onSurface,
    maxLines = 1,
    overflow = TextOverflow.Ellipsis,
)

@Composable
private fun RowDetail(text: String) = Text(
    text,
    style = CodeTextStyle.copy(fontSize = 11.sp, lineHeight = 15.sp),
    color = MaterialTheme.colorScheme.onSurfaceVariant,
    maxLines = 1,
    overflow = TextOverflow.Ellipsis,
)

/** The waypoint's SmartNav symbol on a light tint of its category colour. */
@Composable
internal fun SymbolTile(subCategory: String?, category: WaypointCategory, size: Int = 32) {
    Box(Modifier.size(size.dp).background(category.color.copy(alpha = 0.10f), RoundedCornerShape((size * 0.28).dp)), contentAlignment = Alignment.Center) {
        Image(painterResource(symbolIconOrCategory(subCategory, category)), contentDescription = subCategory ?: category.title, modifier = Modifier.size((size * 0.7).dp))
    }
}

/** The target phones, how each push went, and the two ways data moves: from a phone, or to all of them. */
@Composable
private fun SyncPanel(state: NavigationUiState, viewModel: NavigationDataViewModel, targets: List<UsbDevice>, formatter: DisplayFormatter) {
    Column(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainerLow).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Eyebrow("Target phones")
        if (targets.isEmpty()) {
            Muted("No target phones. Connect phones and tick them on the SmartNav overview.")
        }
        targets.forEach { device ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(device.label, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                when (val sync = state.sync[device.id]) {
                    null -> Pill("Not pushed", HHTheme.colors.neutral)
                    DeviceSync.Pushing -> Pill("Pushing…", HHTheme.colors.info)
                    is DeviceSync.Pushed -> Pill("Pushed ${formatter.date(sync.atEpochMs).substringAfter(' ')}", HHTheme.colors.success, icon = Icons.Outlined.CheckCircle)
                    is DeviceSync.Failed -> Pill("Failed", HHTheme.colors.danger)
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            PullButton(targets, enabled = !state.isBusy && !state.isPushing, onPull = viewModel::askPull)
            Spacer(Modifier.weight(1f))
            val selective = state.checkedCount > 0
            PrimaryButton(
                when {
                    // Short enough for one line in the panel; the bar above the list says what is ticked.
                    selective -> "Push ${state.checkedCount}"
                    else -> "Push all"
                },
                { if (selective) viewModel.askPushSelected(targets) else viewModel.askPush(targets) },
                enabled = targets.isNotEmpty() && state.hasDatabase && !state.isBusy && state.editor == null,
                icon = Icons.Outlined.Upload,
                busy = state.isPushing,
            )
        }
        when {
            state.editor != null -> Muted("Save or close the editor before pushing.")
            state.checkedCount > 0 -> Muted("Only ticked items are pushed; the rest stay on the phone.")
        }
    }
}

@Composable
private fun PullButton(targets: List<UsbDevice>, enabled: Boolean, onPull: (UsbDevice) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        SecondaryButton(
            "Copy from phone",
            { if (targets.size == 1) onPull(targets.single()) else open = true },
            enabled = enabled && targets.isNotEmpty(),
            icon = Icons.Outlined.Download,
        )
        DropdownMenu(open, onDismissRequest = { open = false }) {
            targets.forEach { device ->
                DropdownMenuItem(text = { Text(device.label) }, onClick = { open = false; onPull(device) })
            }
        }
    }
}

// ---- Map

@Composable
private fun NavigationMap(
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
                    DRAFT, it, editor.draft.category.color, editor.draft.name.ifBlank { "New waypoint" },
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
                        NEW_STOP + index, stop.point, primary, "New point", badge = "${index + 1}",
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

private fun hintFor(state: NavigationUiState): String? = when (val editor = state.editor) {
    is NavigationEditor.EditWaypoint -> if (editor.draft.point == null) "Click the map to place ${editor.draft.name.ifBlank { "the waypoint" }}." else "Drag the marker or click the map to move it."
    is NavigationEditor.EditRoute -> "Click a waypoint to add it, or anywhere on the map for a new point (${editor.draft.stops.size}/${NavigationRules.MAX_ROUTE_POINTS})."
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

@Composable
private fun NoDatabase(viewModel: NavigationDataViewModel, targets: List<UsbDevice>) {
    Centered {
        Column(Modifier.widthIn(max = 460.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Tile(Icons.Outlined.Storage, HHTheme.colors.mapsTile, size = 48.dp)
            Text("No SmartNav database on this computer yet", style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
            Muted("No database yet. Start from a phone's, a file, or an empty one.")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PullButton(targets, enabled = true, onPull = viewModel::askPull)
                SecondaryButton("Use a file…", viewModel::importFromDisk, icon = Icons.Outlined.FolderOpen)
                SecondaryButton("Create empty", viewModel::createDatabase, icon = Icons.Outlined.Add)
            }
        }
    }
}

@Composable
private fun Centered(content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) { content() }
}

@Composable
private fun Banner(state: NavigationUiState, onDismiss: () -> Unit, modifier: Modifier) {
    val (text, tone) = when {
        state.error != null && state.data != null -> state.error to HHTheme.colors.danger
        state.message != null -> state.message to HHTheme.colors.success
        else -> return
    }
    Surface(modifier.widthIn(max = 640.dp), shape = MaterialTheme.shapes.small, color = tone.container, shadowElevation = 4.dp) {
        Row(Modifier.padding(start = 14.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(text, style = MaterialTheme.typography.bodyMedium, color = tone.content, modifier = Modifier.weight(1f, fill = false).padding(vertical = 10.dp))
            TooltipIconButton(Icons.Outlined.Close, "Dismiss", onDismiss, tint = tone.content)
        }
    }
}

// ---- Editors

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColumnScope.WaypointEditor(draft: WaypointDraft, state: NavigationUiState, viewModel: NavigationDataViewModel) {
    val problem = viewModel.waypointProblem(draft)
    val nameProblem = NavigationRules.nameProblem(draft.name, state.takenWaypointNames(draft.id))
    EditorHeader(if (draft.isNew) "New waypoint" else "Edit waypoint", viewModel::closeEditor)
    Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Field("Name", draft.name, { v -> viewModel.updateWaypointDraft { it.copy(name = v) } }, error = nameProblem.takeIf { draft.name.isNotEmpty() })
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Field("Latitude", draft.latitude, { v -> viewModel.updateWaypointDraft { it.copy(latitude = v) } }, Modifier.weight(1f), code = true)
            Field("Longitude", draft.longitude, { v -> viewModel.updateWaypointDraft { it.copy(longitude = v) } }, Modifier.weight(1f), code = true)
        }
        Field("Altitude (m)", draft.altitude, { v -> viewModel.updateWaypointDraft { it.copy(altitude = v) } }, code = true)
        Muted("Decimal degrees (WGS 84). Click the map or drag the marker.")

        Text("Category", style = MaterialTheme.typography.titleSmall)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            WaypointCategory.entries.forEach { category ->
                FilterChip(
                    draft.category == category,
                    onClick = { viewModel.updateWaypointDraft { it.copy(category = category, subCategory = category.subCategories.first()) } },
                    label = { Text(category.title) },
                    leadingIcon = { Icon(category.icon, contentDescription = null, tint = category.color, modifier = Modifier.size(16.dp)) },
                )
            }
        }
        Text("Symbol", style = MaterialTheme.typography.titleSmall)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            draft.category.subCategories.forEach { name ->
                SymbolChoice(name, draft.category, selected = draft.subCategory == name) {
                    viewModel.updateWaypointDraft { it.copy(subCategory = name) }
                }
            }
        }

        Field("Note", draft.note, { v -> viewModel.updateWaypointDraft { it.copy(note = v) } }, singleLine = false)
        SwitchRow("Show on SmartNav's map", draft.isOnMap) { v -> viewModel.updateWaypointDraft { it.copy(isOnMap = v) } }

        if (!draft.isNew) {
            val routes = state.data?.routesUsing(draft.id).orEmpty()
            if (routes.isNotEmpty()) Muted("In ${plural(routes.size, "route")}: ${routes.joinToString { it.name }}. Moving it re-measures them.")
        }
    }
    EditorFooter(
        canDelete = !draft.isNew,
        onDelete = { viewModel.askDeleteWaypoint(draft.id) },
        onCancel = viewModel::closeEditor,
        onSave = viewModel::saveWaypoint,
        saveEnabled = problem == null && !state.isBusy,
        problem = problem.takeIf { draft.name.isNotEmpty() || draft.latitude.isNotEmpty() },
    )
}

@Composable
private fun ColumnScope.RouteEditor(draft: RouteDraft, state: NavigationUiState, viewModel: NavigationDataViewModel) {
    val problem = viewModel.routeProblem(draft)
    val nameProblem = NavigationRules.nameProblem(draft.name, state.takenRouteNames(draft.id))
    val points = state.draftPoints(draft)
    EditorHeader(if (draft.isNew) "New route" else "Edit route", viewModel::closeEditor)
    Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Field("Name", draft.name, { v -> viewModel.updateRouteDraft { it.copy(name = v) } }, error = nameProblem.takeIf { draft.name.isNotEmpty() })
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Pill(plural(draft.stops.size, "point"), if (draft.stops.size in NavigationRules.MIN_ROUTE_POINTS..NavigationRules.MAX_ROUTE_POINTS) HHTheme.colors.info else HHTheme.colors.warning)
            Pill(distance(NavigationRules.routeDistance(points)), HHTheme.colors.neutral)
            Spacer(Modifier.weight(1f))
            AddWaypointMenu(state, draft, viewModel)
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            if (draft.stops.isEmpty()) Muted("No points yet. Click waypoints on the map, or anywhere for a new point.")
            draft.stops.forEachIndexed { index, stop ->
                val (name, detail) = when (stop) {
                    is RouteStop.Existing -> state.data?.waypoint(stop.waypointId).let { (it?.name ?: "Deleted waypoint") to it?.let { w -> "${formatLatitude(w.latitude)}  ${formatLongitude(w.longitude)}" }.orEmpty() }
                    is RouteStop.NewPoint -> "New point (saved as ${NavigationRules.ROUTE_POINT_PREFIX}…)" to "${formatLatitude(stop.point.latitude)}  ${formatLongitude(stop.point.longitude)}"
                }
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(MaterialTheme.colorScheme.surfaceContainerLow).padding(start = 10.dp, end = 2.dp, top = 4.dp, bottom = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(22.dp).background(MaterialTheme.colorScheme.primary, CircleShape), contentAlignment = Alignment.Center) {
                        Text("${index + 1}", style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.sp), color = MaterialTheme.colorScheme.onPrimary)
                    }
                    when (stop) {
                        is RouteStop.Existing -> state.data?.waypoint(stop.waypointId)?.let { SymbolTile(it.subCategory, it.category, size = 28) }
                        is RouteStop.NewPoint -> SymbolTile(NavigationRules.ROUTE_POINT_SUBCATEGORY, WaypointCategory.Building, size = 28)
                    }
                    Column(Modifier.weight(1f)) {
                        Text(name, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        RowDetail(detail)
                    }
                    TooltipIconButton(Icons.Outlined.ArrowUpward, "Move up", { viewModel.moveRouteStop(index, -1) }, enabled = index > 0)
                    TooltipIconButton(Icons.Outlined.ArrowDownward, "Move down", { viewModel.moveRouteStop(index, 1) }, enabled = index < draft.stops.lastIndex)
                    TooltipIconButton(Icons.Outlined.Close, "Remove from route", { viewModel.removeRouteStop(index) })
                }
            }
        }
        Field("Note", draft.note, { v -> viewModel.updateRouteDraft { it.copy(note = v) } }, singleLine = false)
        SwitchRow("Show on SmartNav's map", draft.isOnMap) { v -> viewModel.updateRouteDraft { it.copy(isOnMap = v) } }
    }
    EditorFooter(
        canDelete = !draft.isNew,
        onDelete = { viewModel.askDeleteRoute(draft.id) },
        onCancel = viewModel::closeEditor,
        onSave = viewModel::saveRoute,
        saveEnabled = problem == null && !state.isBusy,
        problem = problem.takeIf { draft.stops.isNotEmpty() },
    )
}

@Composable
internal fun SymbolChoice(name: String, category: WaypointCategory, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.size(52.dp).clip(RoundedCornerShape(10.dp))
            .background(if (selected) category.color.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceContainerLowest)
            .border(if (selected) 2.dp else 1.dp, if (selected) category.color else MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(10.dp))
            .selectable(selected, role = Role.RadioButton, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Image(painterResource(symbolIconOrCategory(name, category)), contentDescription = name, modifier = Modifier.size(34.dp))
    }
}

@Composable
private fun AddWaypointMenu(state: NavigationUiState, draft: RouteDraft, viewModel: NavigationDataViewModel) {
    var open by remember { mutableStateOf(false) }
    val used = draft.stops.filterIsInstance<RouteStop.Existing>().map { it.waypointId }.toSet()
    val available = state.waypoints.filter { it.id !in used }
    Box {
        TextAction("Add waypoint…", { open = true }, enabled = available.isNotEmpty() && draft.stops.size < NavigationRules.MAX_ROUTE_POINTS)
        DropdownMenu(open, onDismissRequest = { open = false }, modifier = Modifier.heightIn(max = 360.dp)) {
            available.forEach { waypoint ->
                DropdownMenuItem(
                    text = { Text(waypoint.name) },
                    leadingIcon = { Icon(waypoint.category.icon, contentDescription = null, tint = waypoint.category.color, modifier = Modifier.size(16.dp)) },
                    onClick = { open = false; viewModel.addRouteStop(RouteStop.Existing(waypoint.id)) },
                )
            }
        }
    }
}

@Composable
private fun EditorHeader(title: String, onClose: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 12.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
        TooltipIconButton(Icons.Outlined.Close, "Close without saving", onClose)
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
}

@Composable
private fun EditorFooter(canDelete: Boolean, onDelete: () -> Unit, onCancel: () -> Unit, onSave: () -> Unit, saveEnabled: Boolean, problem: String?) {
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    Column(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainerLow).padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        problem?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = HHTheme.colors.danger.content) }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            if (canDelete) TooltipIconButton(Icons.Outlined.DeleteOutline, "Delete", onDelete, tint = HHTheme.colors.danger.content)
            Spacer(Modifier.weight(1f))
            TextAction("Cancel", onCancel)
            PrimaryButton("Save", onSave, enabled = saveEnabled)
        }
    }
}

@Composable
internal fun Field(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier.fillMaxWidth(),
    error: String? = null,
    code: Boolean = false,
    singleLine: Boolean = true,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        isError = error != null,
        supportingText = error?.let { { Text(it) } },
        singleLine = singleLine,
        minLines = if (singleLine) 1 else 2,
        shape = MaterialTheme.shapes.small,
        textStyle = if (code) CodeTextStyle else MaterialTheme.typography.bodyMedium,
        modifier = modifier,
    )
}

@Composable
internal fun SwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(checked, onCheckedChange = onChange)
    }
}

// ---- Confirmations

@Composable
private fun Confirmation(confirmation: NavigationConfirmation, viewModel: NavigationDataViewModel) {
    when (confirmation) {
        is NavigationConfirmation.DeleteWaypoint -> ConfirmDialog(
            title = "Delete ${confirmation.waypoint.name}?",
            body = when {
                confirmation.removedRoutes.isNotEmpty() -> "It is taken out of its routes. Routes left with fewer than two points are deleted too."
                confirmation.shortenedRoutes.isNotEmpty() -> "It is taken out of its routes, which are re-measured."
                else -> "It isn't in any route."
            },
            details = confirmation.removedRoutes.map { "Route deleted: $it" } + confirmation.shortenedRoutes.map { "Route shortened: $it" },
            confirmLabel = "Delete",
            destructive = true,
            icon = Icons.Outlined.DeleteOutline,
            onResult = viewModel::confirm,
        )
        is NavigationConfirmation.DeleteRoute -> ConfirmDialog(
            title = "Delete ${confirmation.route.name}?",
            body = "Its ${plural(confirmation.route.waypointIds.size, "waypoint")} stay; only the route goes.",
            confirmLabel = "Delete",
            destructive = true,
            icon = Icons.Outlined.DeleteOutline,
            onResult = viewModel::confirm,
        )
        is NavigationConfirmation.DeleteChecked -> ConfirmDialog(
            title = "Delete ${plural(confirmation.count, "item")} from this computer?",
            body = buildString {
                append("They're removed from this computer's database. The phones keep theirs until you push everything to them.")
                if (confirmation.routes.isNotEmpty() && confirmation.waypoints.isEmpty()) append(" The routes' waypoints stay.")
                if (confirmation.removedRoutes.isNotEmpty()) append(" Routes left with fewer than two points are deleted too.")
            },
            details = confirmation.routes.map { "Route: ${it.name}" } + confirmation.waypoints.map { "Waypoint: ${it.name}" } +
                confirmation.removedRoutes.map { "Route deleted (too few points left): $it" } + confirmation.shortenedRoutes.map { "Route shortened: $it" },
            confirmLabel = "Delete ${confirmation.count}",
            destructive = true,
            icon = Icons.Outlined.DeleteOutline,
            onResult = viewModel::confirm,
        )
        is NavigationConfirmation.ReplaceFromDevice -> ConfirmDialog(
            title = "Replace this computer's database?",
            body = "The waypoints and routes here are replaced with those on ${confirmation.device.label}. The current copy is kept in database/backups.",
            confirmLabel = "Copy from phone",
            icon = Icons.Outlined.Download,
            onResult = viewModel::confirm,
        )
        is NavigationConfirmation.PushSelected -> ConfirmDialog(
            title = "Add ${plural(confirmation.waypoints.size + confirmation.routes.size, "item")} to ${plural(confirmation.devices.size, "phone")}?",
            body = "Waypoints and routes with the same name on the phone are updated; the rest are added. Everything else on the phone stays as it is." +
                if (confirmation.broughtAlong.isEmpty()) "" else " The routes' own waypoints go too.",
            details = confirmation.routes.map { "Route: $it" } + confirmation.waypoints.map { "Waypoint: $it" } +
                confirmation.broughtAlong.map { "Waypoint (in a route): $it" },
            confirmLabel = "Push",
            icon = Icons.Outlined.Upload,
            onResult = viewModel::confirm,
        )
        is NavigationConfirmation.PushToDevices -> ConfirmDialog(
            title = "Replace everything on ${plural(confirmation.devices.size, "phone")}?",
            body = "Each phone's waypoints and routes become exactly this computer's. Anything added on a phone since its last copy is lost. " +
                "SmartNav reloads the new database within a few seconds.",
            details = confirmation.devices.map { it.label },
            confirmLabel = "Push",
            icon = Icons.Outlined.Upload,
            onResult = viewModel::confirm,
        )
        // A phone is already transferring: queue the push behind it, or leave it for now.
        is NavigationConfirmation.TransferInProgress -> TransferInProgressDialog(
            busy = confirmation.busy,
            action = "push",
            onClose = { viewModel.confirm(false) },
            onAddToQueue = { viewModel.confirm(true) },
        )
    }
}

// ---- Shared bits

private const val WAYPOINT = "wp:"
private const val NEW_STOP = "new:"
private const val DRAFT = "draft"
/** Beyond this many waypoints, names are only shown for the one being edited, to keep the map readable. */
private const val LABEL_LIMIT = 80

/** SmartNav's distance: metres up to a kilometre, then kilometres. */
internal fun distance(meters: Double): String = when {
    meters < 1000 -> "${meters.toLong()} m"
    else -> {
        val tenths = (meters / 100).toLong()
        "${tenths / 10}.${tenths % 10} km"
    }
}

/** One colour per SmartNav category, so markers can be told apart at a glance. */
internal val WaypointCategory.color: Color
    get() = when (this) {
        WaypointCategory.Building -> Color(0xFF2453C4)
        WaypointCategory.Civic -> Color(0xFF0E7490)
        WaypointCategory.Education -> Color(0xFF6D28D9)
        WaypointCategory.Emergency -> Color(0xFFB42318)
        WaypointCategory.Food -> Color(0xFFB54708)
        WaypointCategory.Sports -> Color(0xFF067647)
        WaypointCategory.Others -> Color(0xFF475467)
        WaypointCategory.Worship -> Color(0xFFC11574)
    }

internal val WaypointCategory.icon: ImageVector
    get() = when (this) {
        WaypointCategory.Building -> Icons.Outlined.Apartment
        WaypointCategory.Civic -> Icons.Outlined.AccountBalance
        WaypointCategory.Education -> Icons.Outlined.School
        WaypointCategory.Emergency -> Icons.Outlined.LocalHospital
        WaypointCategory.Food -> Icons.Outlined.Restaurant
        WaypointCategory.Sports -> Icons.Outlined.SportsSoccer
        WaypointCategory.Others -> Icons.Outlined.PushPin
        WaypointCategory.Worship -> Icons.Outlined.TempleHindu
    }
