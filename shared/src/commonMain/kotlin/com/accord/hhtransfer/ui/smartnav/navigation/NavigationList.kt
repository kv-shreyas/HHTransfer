package com.accord.hhtransfer.ui.smartnav.navigation

import androidx.compose.foundation.HorizontalScrollbar
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.defaultScrollbarStyle
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.rememberScrollbarAdapter
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AddLocationAlt
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Route
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.accord.hhtransfer.domain.model.NavRoute
import com.accord.hhtransfer.domain.model.UsbDevice
import com.accord.hhtransfer.domain.model.Waypoint
import com.accord.hhtransfer.domain.model.WaypointCategory
import com.accord.hhtransfer.presentation.common.labelRes
import com.accord.hhtransfer.presentation.navigation.NavigationDataViewModel
import com.accord.hhtransfer.presentation.navigation.NavigationEditor
import com.accord.hhtransfer.presentation.navigation.NavigationTab
import com.accord.hhtransfer.presentation.navigation.NavigationUiState
import com.accord.hhtransfer.presentation.port.DisplayFormatter
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.common_clear
import com.accord.hhtransfer.resources.common_select_all
import com.accord.hhtransfer.resources.count_point
import com.accord.hhtransfer.resources.count_route
import com.accord.hhtransfer.resources.count_waypoint
import com.accord.hhtransfer.resources.navpage_1_route
import com.accord.hhtransfer.resources.navpage_all
import com.accord.hhtransfer.resources.navpage_delete_from_computer_2
import com.accord.hhtransfer.resources.navpage_delete_ticked_items_from_computer
import com.accord.hhtransfer.resources.navpage_new_route
import com.accord.hhtransfer.resources.navpage_new_waypoint
import com.accord.hhtransfer.resources.navpage_no_routes_match
import com.accord.hhtransfer.resources.navpage_no_routes_yet
import com.accord.hhtransfer.resources.navpage_no_waypoints_match
import com.accord.hhtransfer.resources.navpage_no_waypoints_yet
import com.accord.hhtransfer.resources.navpage_routes
import com.accord.hhtransfer.resources.navpage_search_routes
import com.accord.hhtransfer.resources.navpage_search_waypoints
import com.accord.hhtransfer.resources.navpage_tick_items_push_delete
import com.accord.hhtransfer.resources.navpage_ticked
import com.accord.hhtransfer.resources.navpage_waypoints_amp_routes
import com.accord.hhtransfer.ui.components.TooltipIconButton
import com.accord.hhtransfer.ui.smartnav.common.Muted
import com.accord.hhtransfer.ui.smartnav.common.Pill
import com.accord.hhtransfer.ui.smartnav.common.SecondaryButton
import com.accord.hhtransfer.ui.smartnav.common.TextAction
import com.accord.hhtransfer.ui.smartnav.common.Tile
import com.accord.hhtransfer.ui.smartnav.common.countOf
import com.accord.hhtransfer.ui.smartnav.map.formatLatitude
import com.accord.hhtransfer.ui.smartnav.map.formatLongitude
import com.accord.hhtransfer.ui.theme.CodeTextStyle
import com.accord.hhtransfer.ui.theme.HHTheme
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun ListPanel(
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
                Text(stringResource(Res.string.navpage_waypoints_amp_routes), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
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
                placeholder = { Text(if (state.tab == NavigationTab.Waypoints) stringResource(Res.string.navpage_search_waypoints) else stringResource(Res.string.navpage_search_routes)) },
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
                if (shown.isEmpty()) EmptyList(if (state.waypoints.isEmpty()) stringResource(Res.string.navpage_no_waypoints_yet) else stringResource(Res.string.navpage_no_waypoints_match))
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
                if (shown.isEmpty()) EmptyList(if (state.routes.isEmpty()) stringResource(Res.string.navpage_no_routes_yet) else stringResource(Res.string.navpage_no_routes_match))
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
                SecondaryButton(stringResource(Res.string.navpage_new_waypoint), { viewModel.newWaypoint() }, enabled = state.hasDatabase, icon = Icons.Outlined.Add, modifier = Modifier.fillMaxWidth())
            } else {
                SecondaryButton(stringResource(Res.string.navpage_new_route), viewModel::newRoute, enabled = state.hasDatabase, icon = Icons.Outlined.Add, modifier = Modifier.fillMaxWidth())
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
            state.checkedWaypoints.size.takeIf { it > 0 }?.let { countOf(Res.plurals.count_waypoint, it) },
            state.checkedRoutes.size.takeIf { it > 0 }?.let { countOf(Res.plurals.count_route, it) },
        ).joinToString(", ")
        Text(
            if (ticked.isEmpty()) stringResource(Res.string.navpage_tick_items_push_delete) else stringResource(Res.string.navpage_ticked, ticked),
            style = MaterialTheme.typography.bodySmall,
            color = if (ticked.isEmpty()) MaterialTheme.colorScheme.onSurfaceVariant else HHTheme.colors.info.content,
            modifier = Modifier.weight(1f),
        )
        val shown = if (state.tab == NavigationTab.Waypoints) state.visibleWaypoints.isNotEmpty() else state.visibleRoutes.isNotEmpty()
        TextAction(stringResource(Res.string.common_select_all), viewModel::checkAllShown, enabled = shown)
        TextAction(stringResource(Res.string.common_clear), viewModel::clearChecked, enabled = state.checkedCount > 0)
        TooltipIconButton(
            Icons.Outlined.DeleteOutline,
            stringResource(Res.string.navpage_delete_ticked_items_from_computer),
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
            FilterChip(selected == null, onClick = { onSelect(null) }, label = { Text(stringResource(Res.string.navpage_all)) })
            WaypointCategory.entries.forEach { category ->
                FilterChip(
                    selected == category,
                    onClick = { onSelect(if (selected == category) null else category) },
                    label = { Text(stringResource(category.labelRes)) },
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
        if (routes > 0) Pill(if (routes == 1) stringResource(Res.string.navpage_1_route) else stringResource(Res.string.navpage_routes, routes), HHTheme.colors.neutral)
        DeleteRowButton(stringResource(Res.string.navpage_delete_from_computer_2, waypoint.name), onDelete)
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
            RowDetail("${countOf(Res.plurals.count_point, route.waypointIds.size)} · ${distance(route.distanceMeters)}")
        }
        DeleteRowButton(stringResource(Res.string.navpage_delete_from_computer_2, route.name), onDelete)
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
internal fun RowDetail(text: String) = Text(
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
        Image(painterResource(symbolIconOrCategory(subCategory, category)), contentDescription = subCategory ?: stringResource(category.labelRes), modifier = Modifier.size((size * 0.7).dp))
    }
}
