package com.accord.hhtransfer.ui.smartnav.device

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.accord.hhtransfer.domain.model.NavigationRules
import com.accord.hhtransfer.domain.model.WaypointCategory
import com.accord.hhtransfer.presentation.common.asString
import com.accord.hhtransfer.presentation.common.labelRes
import com.accord.hhtransfer.presentation.common.toUiText
import com.accord.hhtransfer.presentation.devicemanagement.DatabaseConfirmation
import com.accord.hhtransfer.presentation.devicemanagement.DeviceDatabaseUiState
import com.accord.hhtransfer.presentation.devicemanagement.DeviceDatabaseViewModel
import com.accord.hhtransfer.presentation.devicemanagement.RecordEditor
import com.accord.hhtransfer.presentation.devicemanagement.ZoneFieldsDraft
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.common_cancel
import com.accord.hhtransfer.resources.devdb_add
import com.accord.hhtransfer.resources.devdb_add_least_waypoints_below
import com.accord.hhtransfer.resources.devdb_add_waypoint
import com.accord.hhtransfer.resources.devdb_altitude_m
import com.accord.hhtransfer.resources.devdb_area_covered
import com.accord.hhtransfer.resources.devdb_cant_undone
import com.accord.hhtransfer.resources.devdb_category
import com.accord.hhtransfer.resources.devdb_central_meridian
import com.accord.hhtransfer.resources.devdb_database_has_no_waypoints_yet
import com.accord.hhtransfer.resources.devdb_decimal_degrees_wgs_84
import com.accord.hhtransfer.resources.devdb_delete
import com.accord.hhtransfer.resources.devdb_delete_2
import com.accord.hhtransfer.resources.devdb_discard_fetch
import com.accord.hhtransfer.resources.devdb_discard_your_edits
import com.accord.hhtransfer.resources.devdb_edit_grid_zone
import com.accord.hhtransfer.resources.devdb_edit_igrs_zone
import com.accord.hhtransfer.resources.devdb_edit_route
import com.accord.hhtransfer.resources.devdb_edit_waypoint
import com.accord.hhtransfer.resources.devdb_false_easting_m
import com.accord.hhtransfer.resources.devdb_false_northing_m
import com.accord.hhtransfer.resources.devdb_fetching_again_from_replaces_fetched
import com.accord.hhtransfer.resources.devdb_lambert_conformal_conic_parameters
import com.accord.hhtransfer.resources.devdb_latitude
import com.accord.hhtransfer.resources.devdb_latitude_origin
import com.accord.hhtransfer.resources.devdb_longitude
import com.accord.hhtransfer.resources.devdb_maximum_latitude
import com.accord.hhtransfer.resources.devdb_maximum_longitude
import com.accord.hhtransfer.resources.devdb_minimum_latitude
import com.accord.hhtransfer.resources.devdb_minimum_longitude
import com.accord.hhtransfer.resources.devdb_missing_waypoint
import com.accord.hhtransfer.resources.devdb_move_down
import com.accord.hhtransfer.resources.devdb_move_up
import com.accord.hhtransfer.resources.devdb_name
import com.accord.hhtransfer.resources.devdb_new_grid_zone
import com.accord.hhtransfer.resources.devdb_new_igrs_zone
import com.accord.hhtransfer.resources.devdb_new_route
import com.accord.hhtransfer.resources.devdb_new_waypoint
import com.accord.hhtransfer.resources.devdb_note
import com.accord.hhtransfer.resources.devdb_devices_smartnav_db_replaced_working
import com.accord.hhtransfer.resources.devdb_points_most
import com.accord.hhtransfer.resources.devdb_s_database_any_edits_made
import com.accord.hhtransfer.resources.devdb_save
import com.accord.hhtransfer.resources.devdb_save_2
import com.accord.hhtransfer.resources.devdb_save_computer
import com.accord.hhtransfer.resources.devdb_save_computer_2
import com.accord.hhtransfer.resources.devdb_save_device
import com.accord.hhtransfer.resources.devdb_scaling_factor
import com.accord.hhtransfer.resources.devdb_search_name
import com.accord.hhtransfer.resources.devdb_show_smartnavs_map
import com.accord.hhtransfer.resources.devdb_smartnav_uses_one_grid_zone
import com.accord.hhtransfer.resources.devdb_standard_parallel_1
import com.accord.hhtransfer.resources.devdb_standard_parallel_2
import com.accord.hhtransfer.resources.devdb_symbol
import com.accord.hhtransfer.resources.devdb_take_out
import com.accord.hhtransfer.resources.devdb_use_zone_smartnav
import com.accord.hhtransfer.ui.components.TooltipIconButton
import com.accord.hhtransfer.ui.components.dialog.DialogAction
import com.accord.hhtransfer.ui.components.dialog.DialogKind
import com.accord.hhtransfer.ui.components.dialog.HHDialog
import com.accord.hhtransfer.ui.smartnav.common.ConfirmDialog
import com.accord.hhtransfer.ui.smartnav.common.Muted
import com.accord.hhtransfer.ui.smartnav.common.countOf
import com.accord.hhtransfer.ui.smartnav.navigation.Field
import com.accord.hhtransfer.ui.smartnav.navigation.SwitchRow
import com.accord.hhtransfer.ui.smartnav.navigation.SymbolChoice
import com.accord.hhtransfer.ui.smartnav.navigation.SymbolTile
import com.accord.hhtransfer.ui.smartnav.navigation.color
import com.accord.hhtransfer.ui.smartnav.navigation.icon
import com.accord.hhtransfer.ui.smartnav.navigation.distance
import com.accord.hhtransfer.ui.theme.HHTheme
import com.accord.hhtransfer.ui.theme.cardBorder
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun RecordEditorDialog(editor: RecordEditor, state: DeviceDatabaseUiState, viewModel: DeviceDatabaseViewModel) {
    val problem = viewModel.editorProblem(editor)?.toUiText()?.asString()
    val title = stringResource(
        when (editor) {
            is RecordEditor.EditWaypoint -> if (editor.isNew) Res.string.devdb_new_waypoint else Res.string.devdb_edit_waypoint
            is RecordEditor.EditRoute -> if (editor.isNew) Res.string.devdb_new_route else Res.string.devdb_edit_route
            is RecordEditor.EditZone -> if (editor.isNew) Res.string.devdb_new_grid_zone else Res.string.devdb_edit_grid_zone
            is RecordEditor.EditIgrsZone -> if (editor.isNew) Res.string.devdb_new_igrs_zone else Res.string.devdb_edit_igrs_zone
        },
    )
    HHDialog(
        kind = DialogKind.Info,
        title = title,
        icon = if (editor.isNew) Icons.Outlined.Add else Icons.Outlined.Edit,
        onDismissRequest = viewModel::closeEditor,
        dismissOnClickOutside = false,
        maxWidth = 620.dp,
        primary = DialogAction(stringResource(Res.string.devdb_save), enabled = problem == null && !state.isBusy, onClick = viewModel::saveEditor),
        dismiss = DialogAction(stringResource(Res.string.common_cancel), onClick = viewModel::closeEditor),
    ) {
        Column(
            Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            when (editor) {
                is RecordEditor.EditWaypoint -> WaypointFields(editor, viewModel)
                is RecordEditor.EditRoute -> RouteFields(editor, state, viewModel)
                is RecordEditor.EditZone -> {
                    Field(stringResource(Res.string.devdb_name), editor.name, { v -> viewModel.updateEditor { (it as RecordEditor.EditZone).copy(name = v) } })
                    ZoneFields(editor.fields) { f -> viewModel.updateEditor { (it as RecordEditor.EditZone).copy(fields = f) } }
                    SwitchRow(stringResource(Res.string.devdb_use_zone_smartnav), editor.isSelected) { v -> viewModel.updateEditor { (it as RecordEditor.EditZone).copy(isSelected = v) } }
                    Muted(stringResource(Res.string.devdb_smartnav_uses_one_grid_zone))
                }
                is RecordEditor.EditIgrsZone -> {
                    Field(stringResource(Res.string.devdb_name), editor.name, { v -> viewModel.updateEditor { (it as RecordEditor.EditIgrsZone).copy(name = v) } })
                    ZoneFields(editor.fields) { f -> viewModel.updateEditor { (it as RecordEditor.EditIgrsZone).copy(fields = f) } }
                    Text(stringResource(Res.string.devdb_area_covered), style = MaterialTheme.typography.titleSmall)
                    PairedFields(
                        stringResource(Res.string.devdb_minimum_latitude) to editor.latitudeMin, { v -> viewModel.updateEditor { (it as RecordEditor.EditIgrsZone).copy(latitudeMin = v) } },
                        stringResource(Res.string.devdb_maximum_latitude) to editor.latitudeMax, { v -> viewModel.updateEditor { (it as RecordEditor.EditIgrsZone).copy(latitudeMax = v) } },
                    )
                    PairedFields(
                        stringResource(Res.string.devdb_minimum_longitude) to editor.longitudeMin, { v -> viewModel.updateEditor { (it as RecordEditor.EditIgrsZone).copy(longitudeMin = v) } },
                        stringResource(Res.string.devdb_maximum_longitude) to editor.longitudeMax, { v -> viewModel.updateEditor { (it as RecordEditor.EditIgrsZone).copy(longitudeMax = v) } },
                    )
                }
            }
        }
        // Why Save is off, in red under the fields.
        problem?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = HHTheme.colors.danger.content, maxLines = 2) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WaypointFields(editor: RecordEditor.EditWaypoint, viewModel: DeviceDatabaseViewModel) {
    fun change(transform: (RecordEditor.EditWaypoint) -> RecordEditor.EditWaypoint) = viewModel.updateEditor { transform(it as RecordEditor.EditWaypoint) }
    Field(stringResource(Res.string.devdb_name), editor.name, { v -> change { it.copy(name = v) } })
    PairedFields(stringResource(Res.string.devdb_latitude) to editor.latitude, { v -> change { it.copy(latitude = v) } }, stringResource(Res.string.devdb_longitude) to editor.longitude, { v -> change { it.copy(longitude = v) } })
    Field(stringResource(Res.string.devdb_altitude_m), editor.altitude, { v -> change { it.copy(altitude = v) } }, code = true)
    Muted(stringResource(Res.string.devdb_decimal_degrees_wgs_84))
    Text(stringResource(Res.string.devdb_category), style = MaterialTheme.typography.titleSmall)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        WaypointCategory.entries.forEach { category ->
            FilterChip(
                editor.category == category,
                onClick = { change { it.copy(category = category, subCategory = category.subCategories.first()) } },
                label = { Text(stringResource(category.labelRes)) },
                leadingIcon = { Icon(category.icon, contentDescription = null, tint = category.color, modifier = Modifier.size(16.dp)) },
            )
        }
    }
    Text(stringResource(Res.string.devdb_symbol), style = MaterialTheme.typography.titleSmall)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        editor.category.subCategories.forEach { name ->
            SymbolChoice(name, editor.category, selected = editor.subCategory == name) { change { it.copy(subCategory = name) } }
        }
    }
    Field(stringResource(Res.string.devdb_note), editor.note, { v -> change { it.copy(note = v) } }, singleLine = false)
    SwitchRow(stringResource(Res.string.devdb_show_smartnavs_map), editor.isOnMap) { v -> change { it.copy(isOnMap = v) } }
}

/** A route's name, then its points in order: move them, take them out, and add waypoints by searching. */
@Composable
private fun RouteFields(editor: RecordEditor.EditRoute, state: DeviceDatabaseUiState, viewModel: DeviceDatabaseViewModel) {
    fun change(transform: (RecordEditor.EditRoute) -> RecordEditor.EditRoute) = viewModel.updateEditor { transform(it as RecordEditor.EditRoute) }
    val data = state.data
    Field(stringResource(Res.string.devdb_name), editor.name, { v -> change { it.copy(name = v) } })
    Field(stringResource(Res.string.devdb_note), editor.note, { v -> change { it.copy(note = v) } }, singleLine = false)
    SwitchRow(stringResource(Res.string.devdb_show_smartnavs_map), editor.isOnMap) { v -> change { it.copy(isOnMap = v) } }

    val points = editor.waypointIds.mapNotNull { data?.waypoint(it) }
    Text(
        stringResource(Res.string.devdb_points_most, editor.waypointIds.size, NavigationRules.MAX_ROUTE_POINTS, distance(NavigationRules.routeDistance(points.map { it.point }))),
        style = MaterialTheme.typography.titleSmall,
    )
    if (editor.waypointIds.isEmpty()) Muted(stringResource(Res.string.devdb_add_least_waypoints_below, NavigationRules.MIN_ROUTE_POINTS))
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(10.dp),
        border = cardBorder(),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.heightIn(max = 220.dp).verticalScroll(rememberScrollState())) {
            editor.waypointIds.forEachIndexed { index, id ->
                val waypoint = data?.waypoint(id)
                Row(Modifier.padding(start = 12.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("${index + 1}.", style = MaterialTheme.typography.labelLarge, modifier = Modifier.width(28.dp))
                    Text(waypoint?.name ?: stringResource(Res.string.devdb_missing_waypoint), style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    TooltipIconButton(Icons.Outlined.KeyboardArrowUp, stringResource(Res.string.devdb_move_up), { change { it.copy(waypointIds = it.waypointIds.moved(index, index - 1)) } }, enabled = index > 0)
                    TooltipIconButton(Icons.Outlined.KeyboardArrowDown, stringResource(Res.string.devdb_move_down), { change { it.copy(waypointIds = it.waypointIds.moved(index, index + 1)) } }, enabled = index < editor.waypointIds.lastIndex)
                    TooltipIconButton(Icons.Outlined.Close, stringResource(Res.string.devdb_take_out), { change { it.copy(waypointIds = it.waypointIds.filterIndexed { i, _ -> i != index }) } })
                }
            }
        }
    }

    var search by remember { mutableStateOf("") }
    val used = editor.waypointIds.toSet()
    val matches = state.waypoints.filter { it.id !in used && it.name.contains(search.trim(), ignoreCase = true) }.take(8)
    OutlinedTextField(
        value = search,
        onValueChange = { search = it },
        label = { Text(stringResource(Res.string.devdb_add_waypoint)) },
        placeholder = { Text(stringResource(Res.string.devdb_search_name)) },
        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
        singleLine = true,
        shape = MaterialTheme.shapes.small,
        textStyle = MaterialTheme.typography.bodyMedium,
        modifier = Modifier.fillMaxWidth(),
    )
    val full = editor.waypointIds.size >= NavigationRules.MAX_ROUTE_POINTS
    matches.forEach { waypoint ->
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).clickable(enabled = !full) { change { it.copy(waypointIds = it.waypointIds + waypoint.id) } }.padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SymbolTile(waypoint.subCategory, waypoint.category, size = 26)
            Text(waypoint.name, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Icon(Icons.Outlined.Add, contentDescription = stringResource(Res.string.devdb_add, waypoint.name), tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
        }
    }
    if (state.waypoints.isEmpty()) Muted(stringResource(Res.string.devdb_database_has_no_waypoints_yet))
}

@Composable
private fun ZoneFields(fields: ZoneFieldsDraft, onChange: (ZoneFieldsDraft) -> Unit) {
    Text(stringResource(Res.string.devdb_lambert_conformal_conic_parameters), style = MaterialTheme.typography.titleSmall)
    PairedFields(stringResource(Res.string.devdb_latitude_origin) to fields.latitudeOrigin, { onChange(fields.copy(latitudeOrigin = it)) }, stringResource(Res.string.devdb_central_meridian) to fields.centralMeridian, { onChange(fields.copy(centralMeridian = it)) })
    PairedFields(stringResource(Res.string.devdb_standard_parallel_1) to fields.standardParallel1, { onChange(fields.copy(standardParallel1 = it)) }, stringResource(Res.string.devdb_standard_parallel_2) to fields.standardParallel2, { onChange(fields.copy(standardParallel2 = it)) })
    PairedFields(stringResource(Res.string.devdb_false_easting_m) to fields.falseEasting, { onChange(fields.copy(falseEasting = it)) }, stringResource(Res.string.devdb_false_northing_m) to fields.falseNorthing, { onChange(fields.copy(falseNorthing = it)) })
    Field(stringResource(Res.string.devdb_scaling_factor), fields.scalingFactor, { onChange(fields.copy(scalingFactor = it)) }, code = true)
}

/** Two number fields side by side. */
@Composable
private fun PairedFields(first: Pair<String, String>, onFirst: (String) -> Unit, second: Pair<String, String>, onSecond: (String) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Field(first.first, first.second, onFirst, Modifier.weight(1f), code = true)
        Field(second.first, second.second, onSecond, Modifier.weight(1f), code = true)
    }
}

@Composable
internal fun DatabaseConfirmationDialog(confirmation: DatabaseConfirmation, viewModel: DeviceDatabaseViewModel) {
    when (confirmation) {
        is DatabaseConfirmation.Delete -> ConfirmDialog(
            title = stringResource(Res.string.devdb_delete, countOf(confirmation.category.countNoun, confirmation.ids.size)),
            body = listOfNotNull(confirmation.detail?.asString(), stringResource(Res.string.devdb_cant_undone)).joinToString(" "),
            confirmLabel = stringResource(Res.string.devdb_delete_2),
            onResult = viewModel::resolveConfirmation,
            details = confirmation.names,
            destructive = true,
        )
        is DatabaseConfirmation.SaveToDevice -> ConfirmDialog(
            title = stringResource(Res.string.devdb_save_2, confirmation.device.label),
            body = stringResource(Res.string.devdb_devices_smartnav_db_replaced_working),
            confirmLabel = stringResource(Res.string.devdb_save_device),
            onResult = viewModel::resolveConfirmation,
        )
        is DatabaseConfirmation.SaveToComputer -> ConfirmDialog(
            title = stringResource(Res.string.devdb_save_computer),
            body = stringResource(Res.string.devdb_s_database_any_edits_made, confirmation.device.label),
            confirmLabel = stringResource(Res.string.devdb_save_computer_2),
            onResult = viewModel::resolveConfirmation,
        )
        is DatabaseConfirmation.DiscardEdits -> ConfirmDialog(
            title = stringResource(Res.string.devdb_discard_your_edits),
            body = stringResource(Res.string.devdb_fetching_again_from_replaces_fetched, confirmation.device.label),
            confirmLabel = stringResource(Res.string.devdb_discard_fetch),
            onResult = viewModel::resolveConfirmation,
            destructive = true,
        )
    }
}

// ---- Helpers
