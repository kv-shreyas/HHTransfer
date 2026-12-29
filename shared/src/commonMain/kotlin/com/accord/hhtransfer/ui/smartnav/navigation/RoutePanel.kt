package com.accord.hhtransfer.ui.smartnav.navigation

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.accord.hhtransfer.domain.model.NavRoute
import com.accord.hhtransfer.domain.model.NavigationData
import com.accord.hhtransfer.domain.model.NavigationRules
import com.accord.hhtransfer.domain.model.RouteStop
import com.accord.hhtransfer.domain.model.UsbDevice
import com.accord.hhtransfer.domain.model.WaypointMatch
import com.accord.hhtransfer.presentation.common.asString
import com.accord.hhtransfer.presentation.common.toUiText
import com.accord.hhtransfer.presentation.navigation.DeviceCopy
import com.accord.hhtransfer.presentation.navigation.NavigationDataViewModel
import com.accord.hhtransfer.presentation.navigation.NavigationUiState
import com.accord.hhtransfer.presentation.navigation.RouteDraft
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.count_point
import com.accord.hhtransfer.resources.navpage_close_without_saving
import com.accord.hhtransfer.resources.navpage_deleted_waypoint
import com.accord.hhtransfer.resources.navpage_name
import com.accord.hhtransfer.resources.navpage_new_route
import com.accord.hhtransfer.resources.navpage_note
import com.accord.hhtransfer.resources.navpage_save
import com.accord.hhtransfer.resources.navpage_show_smartnavs_map
import com.accord.hhtransfer.resources.rt_add_point
import com.accord.hhtransfer.resources.rt_click_map_hint
import com.accord.hhtransfer.resources.rt_drag_hint
import com.accord.hhtransfer.resources.rt_drag_point
import com.accord.hhtransfer.resources.rt_move_down
import com.accord.hhtransfer.resources.rt_move_up
import com.accord.hhtransfer.resources.rt_new_point
import com.accord.hhtransfer.resources.rt_point_limit
import com.accord.hhtransfer.resources.rt_points
import com.accord.hhtransfer.resources.rt_points_n
import com.accord.hhtransfer.resources.rt_remove_point
import com.accord.hhtransfer.resources.rt_reverse
import com.accord.hhtransfer.resources.rt_route
import com.accord.hhtransfer.resources.rt_saved_waypoint
import com.accord.hhtransfer.resources.rt_total_distance
import com.accord.hhtransfer.resources.wp_close
import com.accord.hhtransfer.resources.wp_copy_this
import com.accord.hhtransfer.resources.wp_delete
import com.accord.hhtransfer.resources.wp_on_devices
import com.accord.hhtransfer.resources.wp_on_map_detail
import com.accord.hhtransfer.resources.wp_read
import com.accord.hhtransfer.resources.wp_read_only_note
import com.accord.hhtransfer.resources.wp_reading
import com.accord.hhtransfer.resources.wp_save_changes
import com.accord.hhtransfer.resources.wp_state_differs
import com.accord.hhtransfer.resources.wp_state_missing
import com.accord.hhtransfer.resources.wp_state_not_read
import com.accord.hhtransfer.resources.wp_state_same
import com.accord.hhtransfer.ui.components.TooltipIconButton
import com.accord.hhtransfer.ui.smartnav.common.CheckRow
import com.accord.hhtransfer.ui.smartnav.common.FieldLabel
import com.accord.hhtransfer.ui.smartnav.common.FormButton
import com.accord.hhtransfer.ui.smartnav.common.FormButtonStyle
import com.accord.hhtransfer.ui.smartnav.common.FormField
import com.accord.hhtransfer.ui.smartnav.common.HelpText
import com.accord.hhtransfer.ui.smartnav.common.HeroColors
import com.accord.hhtransfer.ui.smartnav.common.countOf
import com.accord.hhtransfer.ui.smartnav.maps.MapsIcons
import com.accord.hhtransfer.ui.theme.HHTheme
import com.accord.hhtransfer.ui.theme.brandHeadingFont
import org.jetbrains.compose.resources.stringResource

/** One point of a route as the panel lists it. */
private class PointLine(val name: String, val detail: String)

/**
 * The route being built or edited, beside the map: its name, points, total distance and the point limit, how
 * it stands on each device, then its points in order to reorder, reverse, add to or take out.
 */
@Composable
internal fun RouteEditPanel(draft: RouteDraft, state: NavigationUiState, viewModel: NavigationDataViewModel, devices: List<UsbDevice>, modifier: Modifier = Modifier) {
    val problem = viewModel.routeProblem(draft)?.toUiText()?.asString()
    val nameProblem = NavigationRules.nameProblem(draft.name, state.takenRouteNames(draft.id))?.toUiText()?.asString()
    val deleted = stringResource(Res.string.navpage_deleted_waypoint)
    val saved = stringResource(Res.string.rt_saved_waypoint)
    val newPoint = stringResource(Res.string.rt_new_point)
    val names = state.draftPointNames(draft)
    val lines = draft.stops.mapIndexed { index, stop ->
        when (stop) {
            is RouteStop.Existing -> PointLine(names[index] ?: deleted, saved)
            is RouteStop.NewPoint -> PointLine(names[index].orEmpty(), newPoint)
        }
    }
    PanelFrame(modifier) {
        PanelHeader(
            if (draft.isNew) stringResource(Res.string.navpage_new_route) else stringResource(Res.string.rt_route),
            draft.name.ifBlank { stringResource(Res.string.navpage_new_route) },
            stringResource(Res.string.navpage_close_without_saving),
            viewModel::closeEditor,
        )
        TopSection {
            FormField(stringResource(Res.string.navpage_name), draft.name, { v -> viewModel.updateRouteDraft { it.copy(name = v) } }, Modifier.fillMaxWidth(), error = nameProblem.takeIf { draft.name.isNotEmpty() })
            RouteStats(draft.stops.size, NavigationRules.routeDistance(state.draftPoints(draft)))
            if (!draft.isNew) RouteOnDevices(draft.id, state, viewModel, devices)
        }
        PointsHeader(draft.stops.size) {
            SmallButton(stringResource(Res.string.rt_reverse), outlined = true, enabled = draft.stops.size > 1, onClick = viewModel::reverseRoute)
            AddPointMenu(state, draft, viewModel)
        }
        if (draft.stops.size > 1) {
            Row(Modifier.padding(start = 20.dp, end = 20.dp, bottom = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(MapsIcons.Grip, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(14.dp))
                Text(stringResource(Res.string.rt_drag_hint), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(start = 12.dp, end = 12.dp, bottom = 12.dp)) {
            draft.stops.forEachIndexed { index, stop ->
                key(stop) {
                    PointRow(
                        index, lines.size, lines[index],
                        onMove = { by -> viewModel.moveRouteStop(index, by) },
                        onRemove = { viewModel.removeRouteStop(index) },
                    )
                }
            }
            Column(Modifier.padding(horizontal = 8.dp).padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                HelpText(stringResource(Res.string.rt_click_map_hint, state.nextDraftPointName(draft)))
                FormField(stringResource(Res.string.navpage_note), draft.note, { v -> viewModel.updateRouteDraft { it.copy(note = v) } }, Modifier.fillMaxWidth())
                CheckRow(stringResource(Res.string.navpage_show_smartnavs_map), stringResource(Res.string.wp_on_map_detail), draft.isOnMap, { v -> viewModel.updateRouteDraft { it.copy(isOnMap = v) } })
            }
        }
        PanelFooter {
            problem?.takeIf { draft.stops.isNotEmpty() }?.let { Text(it, fontSize = 12.sp, color = HHTheme.colors.danger.content) }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!draft.isNew) FormButton(stringResource(Res.string.wp_delete), { viewModel.askDeleteRoute(draft.id) }, enabled = !state.isBusy, height = 44.dp)
                FormButton(
                    if (draft.isNew) stringResource(Res.string.navpage_save) else stringResource(Res.string.wp_save_changes),
                    viewModel::saveRoute,
                    Modifier.weight(1f),
                    enabled = problem == null && !state.isBusy,
                    style = FormButtonStyle.Primary,
                    height = 44.dp,
                )
            }
        }
    }
}

/** A device's route, read-only, with a way to copy it (and its waypoints) to this computer. */
@Composable
internal fun DeviceRoutePanel(route: NavRoute, data: NavigationData, device: UsbDevice, state: NavigationUiState, viewModel: NavigationDataViewModel, modifier: Modifier = Modifier) {
    val saved = stringResource(Res.string.rt_saved_waypoint)
    val points = data.pointsOf(route)
    PanelFrame(modifier) {
        PanelHeader(stringResource(Res.string.rt_route), route.name, stringResource(Res.string.wp_close)) { viewModel.selectDeviceRoute(null) }
        TopSection {
            FormField(stringResource(Res.string.navpage_name), route.name, {}, Modifier.fillMaxWidth(), enabled = false)
            RouteStats(points.size, route.distanceMeters)
        }
        PointsHeader(points.size) {}
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(start = 12.dp, end = 12.dp, bottom = 12.dp)) {
            points.forEachIndexed { index, point -> PointRow(index, points.size, PointLine(point.name, saved), onMove = null, onRemove = null) }
        }
        PanelFooter {
            HelpText(stringResource(Res.string.wp_read_only_note))
            FormButton(
                stringResource(Res.string.wp_copy_this),
                { viewModel.copyRoutesFromDevice(device, setOf(route.id)) },
                Modifier.fillMaxWidth(),
                icon = Icons.Outlined.Download,
                enabled = state.hasDatabase && !state.isBusy,
                busy = state.isBusy,
                style = FormButtonStyle.Dark,
                height = 44.dp,
            )
        }
    }
}

// ---- Parts

/** The fixed part above the points, ruled off below. */
@Composable
private fun TopSection(content: @Composable ColumnScope.() -> Unit) {
    val line = MaterialTheme.colorScheme.outlineVariant
    Column(
        Modifier.fillMaxWidth()
            .drawBehind { drawLine(line, Offset(0f, size.height - 0.5f), Offset(size.width, size.height - 0.5f), 1.dp.toPx()) }
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        content = content,
    )
}

/** Points, total distance and the point limit, as three grey tiles. */
@Composable
private fun RouteStats(points: Int, meters: Double) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        StatTile(points.toString(), stringResource(Res.string.rt_points), Modifier.weight(1f), warn = points > NavigationRules.MAX_ROUTE_POINTS)
        // Wider than the others, so the value and its unit fit on one line.
        StatTile(distanceValue(meters), stringResource(Res.string.rt_total_distance), Modifier.weight(1.4f), unit = DISTANCE_UNIT)
        StatTile(NavigationRules.MAX_ROUTE_POINTS.toString(), stringResource(Res.string.rt_point_limit), Modifier.weight(1f))
    }
}

@Composable
private fun StatTile(value: String, label: String, modifier: Modifier, warn: Boolean = false, unit: String? = null) {
    Column(
        modifier.background(MaterialTheme.colorScheme.surfaceContainerLow, RoundedCornerShape(12.dp)).padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        // The number large, its unit (when it has one) smaller beside it, sharing the baseline.
        Text(
            buildAnnotatedString {
                append(value)
                if (unit != null) withStyle(SpanStyle(fontSize = 13.sp, fontWeight = FontWeight.Medium)) { append(" $unit") }
            },
            fontFamily = brandHeadingFont(),
            fontSize = 20.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (warn) HHTheme.colors.danger.content else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            softWrap = false,
        )
        Text(label, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
    }
}

/** How the route stands on each connected device, or that the device hasn't been read yet. */
@Composable
private fun RouteOnDevices(routeId: Long, state: NavigationUiState, viewModel: NavigationDataViewModel, devices: List<UsbDevice>) {
    if (devices.isEmpty()) return
    val colors = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        FieldLabel(stringResource(Res.string.wp_on_devices))
        devices.forEach { device ->
            val comparison = state.routeComparisons[device.id]?.get(routeId)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                comparison?.let { SyncDot(it.match, matchLabel(it.match)) }
                Text(device.label, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                when {
                    comparison == null && state.deviceCopies[device.id] == DeviceCopy.Reading ->
                        Text(stringResource(Res.string.wp_reading), fontSize = 13.sp, color = colors.onSurfaceVariant)
                    comparison == null -> {
                        Text(stringResource(Res.string.wp_state_not_read), fontSize = 13.sp, color = colors.onSurfaceVariant)
                        LinkText(stringResource(Res.string.wp_read)) { viewModel.readDevice(device.id) }
                    }
                    comparison.match == WaypointMatch.Same -> Text(stringResource(Res.string.wp_state_same), fontSize = 13.sp, color = colors.onSurfaceVariant)
                    comparison.match == WaypointMatch.Missing -> Text(stringResource(Res.string.wp_state_missing), fontSize = 13.sp, color = colors.onSurfaceVariant)
                    else -> Text(
                        stringResource(Res.string.wp_state_differs, countOf(Res.plurals.count_point, comparison.differingPoints)),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}

/** "Points · 24", then the actions on them. */
@Composable
private fun PointsHeader(count: Int, actions: @Composable () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.weight(1f)) { FieldLabel(stringResource(Res.string.rt_points_n, count)) }
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) { actions() }
    }
}

/** A 30 dp button: outlined (Reverse) or grey (Add). */
@Composable
private fun SmallButton(text: String, outlined: Boolean, enabled: Boolean = true, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(8.dp)
    Text(
        text,
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        color = if (enabled) colors.onSurface else colors.onSurfaceVariant,
        maxLines = 1,
        modifier = Modifier.height(30.dp)
            .clip(shape)
            .background(if (outlined) colors.surfaceContainerLowest else colors.surfaceContainer)
            .then(if (outlined) Modifier.border(1.dp, colors.surfaceContainerHighest, shape) else Modifier)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 7.dp),
    )
}

/** Adds one of this computer's waypoints not in the route yet. */
@Composable
private fun AddPointMenu(state: NavigationUiState, draft: RouteDraft, viewModel: NavigationDataViewModel) {
    var open by remember { mutableStateOf(false) }
    val used = draft.stops.filterIsInstance<RouteStop.Existing>().map { it.waypointId }.toSet()
    val available = state.waypoints.filter { it.id !in used }.sortedBy { it.name.lowercase() }
    Box {
        SmallButton(
            stringResource(Res.string.rt_add_point),
            outlined = false,
            enabled = available.isNotEmpty() && draft.stops.size < NavigationRules.MAX_ROUTE_POINTS,
        ) { open = true }
        DropdownMenu(open, onDismissRequest = { open = false }, modifier = Modifier.heightIn(max = 360.dp)) {
            available.forEach { waypoint ->
                DropdownMenuItem(
                    text = { Text(waypoint.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    leadingIcon = { WaypointSymbol(waypoint.subCategory, waypoint.category, size = 24) },
                    onClick = { open = false; viewModel.addRouteStop(RouteStop.Existing(waypoint.id)) },
                )
            }
        }
    }
}

/**
 * One point: its grip, its number (the ends in ink), its name and what it is, and take out.
 * Read-only without [onMove] and [onRemove].
 *
 * Dragged by the grip, the row lifts (white, shadowed, outlined in the accent) and follows the
 * pointer; each time it passes a neighbour's height it swaps places with it. Hovered, the row is
 * tinted and its grip darkens, so it reads as something to pick up. Screen readers get Move up and
 * Move down instead.
 */
@Composable
private fun PointRow(index: Int, count: Int, line: PointLine, onMove: ((Int) -> Unit)?, onRemove: (() -> Unit)?) {
    val colors = MaterialTheme.colorScheme
    val end = index == 0 || index == count - 1
    val hover = remember { MutableInteractionSource() }
    val hovered by hover.collectIsHoveredAsState()
    var dragging by remember { mutableStateOf(false) }
    var offset by remember { mutableFloatStateOf(0f) }
    // One row's height: how far it is dragged to pass its neighbour.
    var rowHeight by remember { mutableIntStateOf(1) }
    val move by rememberUpdatedState(onMove)
    val canUp by rememberUpdatedState(index > 0)
    val canDown by rememberUpdatedState(index < count - 1)
    val lift by animateDpAsState(if (dragging) 8.dp else 0.dp)
    val shape = RoundedCornerShape(10.dp)
    val moveUp = stringResource(Res.string.rt_move_up, line.name)
    val moveDown = stringResource(Res.string.rt_move_down, line.name)
    Row(
        Modifier.fillMaxWidth()
            .onSizeChanged { rowHeight = it.height.coerceAtLeast(1) }
            .zIndex(if (dragging) 1f else 0f)
            .graphicsLayer { translationY = offset }
            .shadow(lift, shape)
            .background(
                when {
                    dragging -> colors.surfaceContainerLowest
                    hovered && onMove != null -> colors.surfaceContainerLow
                    else -> Color.Transparent
                },
                shape,
            )
            .border(1.dp, if (dragging) colors.primary else Color.Transparent, shape)
            .hoverable(hover)
            .then(
                if (onMove == null) Modifier else Modifier.semantics {
                    customActions = listOfNotNull(
                        CustomAccessibilityAction(moveUp) { onMove(-1); true }.takeIf { index > 0 },
                        CustomAccessibilityAction(moveDown) { onMove(1); true }.takeIf { index < count - 1 },
                    )
                },
            )
            .padding(horizontal = 8.dp, vertical = 7.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onMove != null) {
            val label = stringResource(Res.string.rt_drag_point, index + 1)
            Box(
                Modifier.size(28.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (dragging || hovered) colors.surfaceContainerHigh else Color.Transparent)
                    .semantics { contentDescription = label }
                    .pointerHoverIcon(PointerIcon.Hand)
                    .pointerInput(Unit) {
                        detectVerticalDragGestures(
                            onDragStart = { dragging = true },
                            onDragEnd = { dragging = false; offset = 0f },
                            onDragCancel = { dragging = false; offset = 0f },
                        ) { change, dy ->
                            change.consume()
                            offset += dy
                            val step = rowHeight.toFloat()
                            when {
                                // Past half the neighbour, swap; the row stays under the pointer.
                                offset > step / 2 && canDown -> { move?.invoke(1); offset -= step }
                                offset < -step / 2 && canUp -> { move?.invoke(-1); offset += step }
                                // At either end it only gives a little.
                                !canDown && offset > 0f -> offset = offset.coerceAtMost(step / 4)
                                !canUp && offset < 0f -> offset = offset.coerceAtLeast(-step / 4)
                            }
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    MapsIcons.Grip, contentDescription = null,
                    tint = if (dragging) colors.primary else if (hovered) colors.onSurface else colors.outline,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
        Box(
            Modifier.size(24.dp).background(
                when {
                    dragging -> colors.primary
                    end -> HeroColors.Ink
                    else -> colors.surfaceContainer
                },
                CircleShape,
            ),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                "${index + 1}", fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1,
                color = when {
                    dragging -> colors.onPrimary
                    end -> Color.White
                    else -> HeroColors.Ink
                },
            )
        }
        Column(Modifier.weight(1f)) {
            Text(line.name, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(line.detail, fontSize = 12.sp, color = colors.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (onRemove != null) TooltipIconButton(Icons.Outlined.Close, stringResource(Res.string.rt_remove_point, index + 1), onRemove)
    }
}
