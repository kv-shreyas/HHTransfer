package com.accord.hhtransfer.ui.smartnav.navigation

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.accord.hhtransfer.domain.model.NavigationRules
import com.accord.hhtransfer.domain.model.RouteStop
import com.accord.hhtransfer.domain.model.WaypointCategory
import com.accord.hhtransfer.presentation.common.asString
import com.accord.hhtransfer.presentation.common.labelRes
import com.accord.hhtransfer.presentation.common.toUiText
import com.accord.hhtransfer.presentation.navigation.NavigationDataViewModel
import com.accord.hhtransfer.presentation.navigation.NavigationUiState
import com.accord.hhtransfer.presentation.navigation.RouteDraft
import com.accord.hhtransfer.presentation.navigation.WaypointDraft
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.common_cancel
import com.accord.hhtransfer.resources.count_point
import com.accord.hhtransfer.resources.count_route
import com.accord.hhtransfer.resources.navpage_add_waypoint
import com.accord.hhtransfer.resources.navpage_altitude_m
import com.accord.hhtransfer.resources.navpage_category
import com.accord.hhtransfer.resources.navpage_close_without_saving
import com.accord.hhtransfer.resources.navpage_decimal_degrees_wgs_84_click
import com.accord.hhtransfer.resources.navpage_delete_2
import com.accord.hhtransfer.resources.navpage_deleted_waypoint
import com.accord.hhtransfer.resources.navpage_edit_route
import com.accord.hhtransfer.resources.navpage_edit_waypoint
import com.accord.hhtransfer.resources.navpage_latitude
import com.accord.hhtransfer.resources.navpage_longitude
import com.accord.hhtransfer.resources.navpage_move_down
import com.accord.hhtransfer.resources.navpage_move_up
import com.accord.hhtransfer.resources.navpage_moving_re_measures_them
import com.accord.hhtransfer.resources.navpage_name
import com.accord.hhtransfer.resources.navpage_new_point_saved
import com.accord.hhtransfer.resources.navpage_new_route
import com.accord.hhtransfer.resources.navpage_new_waypoint
import com.accord.hhtransfer.resources.navpage_no_points_yet_click_waypoints
import com.accord.hhtransfer.resources.navpage_note
import com.accord.hhtransfer.resources.navpage_remove_from_route
import com.accord.hhtransfer.resources.navpage_save
import com.accord.hhtransfer.resources.navpage_show_smartnavs_map
import com.accord.hhtransfer.resources.navpage_symbol
import com.accord.hhtransfer.ui.components.TooltipIconButton
import com.accord.hhtransfer.ui.smartnav.common.Muted
import com.accord.hhtransfer.ui.smartnav.common.Pill
import com.accord.hhtransfer.ui.smartnav.common.PrimaryButton
import com.accord.hhtransfer.ui.smartnav.common.TextAction
import com.accord.hhtransfer.ui.smartnav.common.countOf
import com.accord.hhtransfer.ui.smartnav.map.formatLatitude
import com.accord.hhtransfer.ui.smartnav.map.formatLongitude
import com.accord.hhtransfer.ui.theme.CodeTextStyle
import com.accord.hhtransfer.ui.theme.HHTheme
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ColumnScope.WaypointEditor(draft: WaypointDraft, state: NavigationUiState, viewModel: NavigationDataViewModel) {
    val problem = viewModel.waypointProblem(draft)?.toUiText()?.asString()
    val nameProblem = NavigationRules.nameProblem(draft.name, state.takenWaypointNames(draft.id))?.toUiText()?.asString()
    EditorHeader(if (draft.isNew) stringResource(Res.string.navpage_new_waypoint) else stringResource(Res.string.navpage_edit_waypoint), viewModel::closeEditor)
    Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Field(stringResource(Res.string.navpage_name), draft.name, { v -> viewModel.updateWaypointDraft { it.copy(name = v) } }, error = nameProblem.takeIf { draft.name.isNotEmpty() })
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Field(stringResource(Res.string.navpage_latitude), draft.latitude, { v -> viewModel.updateWaypointDraft { it.copy(latitude = v) } }, Modifier.weight(1f), code = true)
            Field(stringResource(Res.string.navpage_longitude), draft.longitude, { v -> viewModel.updateWaypointDraft { it.copy(longitude = v) } }, Modifier.weight(1f), code = true)
        }
        Field(stringResource(Res.string.navpage_altitude_m), draft.altitude, { v -> viewModel.updateWaypointDraft { it.copy(altitude = v) } }, code = true)
        Muted(stringResource(Res.string.navpage_decimal_degrees_wgs_84_click))

        Text(stringResource(Res.string.navpage_category), style = MaterialTheme.typography.titleSmall)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            WaypointCategory.entries.forEach { category ->
                FilterChip(
                    draft.category == category,
                    onClick = { viewModel.updateWaypointDraft { it.copy(category = category, subCategory = category.subCategories.first()) } },
                    label = { Text(stringResource(category.labelRes)) },
                    leadingIcon = { Icon(category.icon, contentDescription = null, tint = category.color, modifier = Modifier.size(16.dp)) },
                )
            }
        }
        Text(stringResource(Res.string.navpage_symbol), style = MaterialTheme.typography.titleSmall)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            draft.category.subCategories.forEach { name ->
                SymbolChoice(name, draft.category, selected = draft.subCategory == name) {
                    viewModel.updateWaypointDraft { it.copy(subCategory = name) }
                }
            }
        }

        Field(stringResource(Res.string.navpage_note), draft.note, { v -> viewModel.updateWaypointDraft { it.copy(note = v) } }, singleLine = false)
        SwitchRow(stringResource(Res.string.navpage_show_smartnavs_map), draft.isOnMap) { v -> viewModel.updateWaypointDraft { it.copy(isOnMap = v) } }

        if (!draft.isNew) {
            val routes = state.data?.routesUsing(draft.id).orEmpty()
            if (routes.isNotEmpty()) Muted(stringResource(Res.string.navpage_moving_re_measures_them, countOf(Res.plurals.count_route, routes.size), routes.joinToString { it.name }))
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
internal fun ColumnScope.RouteEditor(draft: RouteDraft, state: NavigationUiState, viewModel: NavigationDataViewModel) {
    val problem = viewModel.routeProblem(draft)?.toUiText()?.asString()
    val nameProblem = NavigationRules.nameProblem(draft.name, state.takenRouteNames(draft.id))?.toUiText()?.asString()
    val points = state.draftPoints(draft)
    EditorHeader(if (draft.isNew) stringResource(Res.string.navpage_new_route) else stringResource(Res.string.navpage_edit_route), viewModel::closeEditor)
    Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Field(stringResource(Res.string.navpage_name), draft.name, { v -> viewModel.updateRouteDraft { it.copy(name = v) } }, error = nameProblem.takeIf { draft.name.isNotEmpty() })
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Pill(countOf(Res.plurals.count_point, draft.stops.size), if (draft.stops.size in NavigationRules.MIN_ROUTE_POINTS..NavigationRules.MAX_ROUTE_POINTS) HHTheme.colors.info else HHTheme.colors.warning)
            Pill(distance(NavigationRules.routeDistance(points)), HHTheme.colors.neutral)
            Spacer(Modifier.weight(1f))
            AddWaypointMenu(state, draft, viewModel)
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            if (draft.stops.isEmpty()) Muted(stringResource(Res.string.navpage_no_points_yet_click_waypoints))
            draft.stops.forEachIndexed { index, stop ->
                val (name, detail) = when (stop) {
                    is RouteStop.Existing -> state.data?.waypoint(stop.waypointId).let { (it?.name ?: stringResource(Res.string.navpage_deleted_waypoint)) to it?.let { w -> "${formatLatitude(w.latitude)}  ${formatLongitude(w.longitude)}" }.orEmpty() }
                    is RouteStop.NewPoint -> stringResource(Res.string.navpage_new_point_saved, NavigationRules.ROUTE_POINT_PREFIX) to "${formatLatitude(stop.point.latitude)}  ${formatLongitude(stop.point.longitude)}"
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
                    TooltipIconButton(Icons.Outlined.ArrowUpward, stringResource(Res.string.navpage_move_up), { viewModel.moveRouteStop(index, -1) }, enabled = index > 0)
                    TooltipIconButton(Icons.Outlined.ArrowDownward, stringResource(Res.string.navpage_move_down), { viewModel.moveRouteStop(index, 1) }, enabled = index < draft.stops.lastIndex)
                    TooltipIconButton(Icons.Outlined.Close, stringResource(Res.string.navpage_remove_from_route), { viewModel.removeRouteStop(index) })
                }
            }
        }
        Field(stringResource(Res.string.navpage_note), draft.note, { v -> viewModel.updateRouteDraft { it.copy(note = v) } }, singleLine = false)
        SwitchRow(stringResource(Res.string.navpage_show_smartnavs_map), draft.isOnMap) { v -> viewModel.updateRouteDraft { it.copy(isOnMap = v) } }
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
        TextAction(stringResource(Res.string.navpage_add_waypoint), { open = true }, enabled = available.isNotEmpty() && draft.stops.size < NavigationRules.MAX_ROUTE_POINTS)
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
        TooltipIconButton(Icons.Outlined.Close, stringResource(Res.string.navpage_close_without_saving), onClose)
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
}

@Composable
private fun EditorFooter(canDelete: Boolean, onDelete: () -> Unit, onCancel: () -> Unit, onSave: () -> Unit, saveEnabled: Boolean, problem: String?) {
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    Column(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainerLow).padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        problem?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = HHTheme.colors.danger.content) }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            if (canDelete) TooltipIconButton(Icons.Outlined.DeleteOutline, stringResource(Res.string.navpage_delete_2), onDelete, tint = HHTheme.colors.danger.content)
            Spacer(Modifier.weight(1f))
            TextAction(stringResource(Res.string.common_cancel), onCancel)
            PrimaryButton(stringResource(Res.string.navpage_save), onSave, enabled = saveEnabled)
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
