package com.accord.hhtransfer.ui.smartnav

import com.accord.hhtransfer.ui.theme.cardBorder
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
import com.accord.hhtransfer.presentation.devicemanagement.DatabaseConfirmation
import com.accord.hhtransfer.presentation.devicemanagement.DeviceDatabaseUiState
import com.accord.hhtransfer.presentation.devicemanagement.DeviceDatabaseViewModel
import com.accord.hhtransfer.presentation.devicemanagement.RecordEditor
import com.accord.hhtransfer.presentation.devicemanagement.ZoneFieldsDraft
import com.accord.hhtransfer.ui.components.TooltipIconButton
import com.accord.hhtransfer.ui.theme.HHTheme
import com.accord.hhtransfer.ui.components.dialog.HHDialog
import com.accord.hhtransfer.ui.components.dialog.DialogKind
import com.accord.hhtransfer.ui.components.dialog.DialogAction
import com.accord.hhtransfer.presentation.common.asString
import com.accord.hhtransfer.presentation.common.toUiText
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun RecordEditorDialog(editor: RecordEditor, state: DeviceDatabaseUiState, viewModel: DeviceDatabaseViewModel) {
    val problem = viewModel.editorProblem(editor)?.toUiText()?.asString()
    val title = (if (editor.isNew) "New " else "Edit ") + when (editor) {
        is RecordEditor.EditWaypoint -> "waypoint"
        is RecordEditor.EditRoute -> "route"
        is RecordEditor.EditZone -> "grid zone"
        is RecordEditor.EditIgrsZone -> "IGRS zone"
    }
    HHDialog(
        kind = DialogKind.Info,
        title = title,
        icon = if (editor.isNew) Icons.Outlined.Add else Icons.Outlined.Edit,
        onDismissRequest = viewModel::closeEditor,
        dismissOnClickOutside = false,
        maxWidth = 620.dp,
        primary = DialogAction("Save", enabled = problem == null && !state.isBusy, onClick = viewModel::saveEditor),
        dismiss = DialogAction("Cancel", onClick = viewModel::closeEditor),
    ) {
        Column(
            Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            when (editor) {
                is RecordEditor.EditWaypoint -> WaypointFields(editor, viewModel)
                is RecordEditor.EditRoute -> RouteFields(editor, state, viewModel)
                is RecordEditor.EditZone -> {
                    Field("Name", editor.name, { v -> viewModel.updateEditor { (it as RecordEditor.EditZone).copy(name = v) } })
                    ZoneFields(editor.fields) { f -> viewModel.updateEditor { (it as RecordEditor.EditZone).copy(fields = f) } }
                    SwitchRow("Use this zone in SmartNav", editor.isSelected) { v -> viewModel.updateEditor { (it as RecordEditor.EditZone).copy(isSelected = v) } }
                    Muted("SmartNav uses one grid zone at a time, so turning this on turns it off for the others.")
                }
                is RecordEditor.EditIgrsZone -> {
                    Field("Name", editor.name, { v -> viewModel.updateEditor { (it as RecordEditor.EditIgrsZone).copy(name = v) } })
                    ZoneFields(editor.fields) { f -> viewModel.updateEditor { (it as RecordEditor.EditIgrsZone).copy(fields = f) } }
                    Text("Area covered", style = MaterialTheme.typography.titleSmall)
                    PairedFields(
                        "Minimum latitude" to editor.latitudeMin, { v -> viewModel.updateEditor { (it as RecordEditor.EditIgrsZone).copy(latitudeMin = v) } },
                        "Maximum latitude" to editor.latitudeMax, { v -> viewModel.updateEditor { (it as RecordEditor.EditIgrsZone).copy(latitudeMax = v) } },
                    )
                    PairedFields(
                        "Minimum longitude" to editor.longitudeMin, { v -> viewModel.updateEditor { (it as RecordEditor.EditIgrsZone).copy(longitudeMin = v) } },
                        "Maximum longitude" to editor.longitudeMax, { v -> viewModel.updateEditor { (it as RecordEditor.EditIgrsZone).copy(longitudeMax = v) } },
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
    Field("Name", editor.name, { v -> change { it.copy(name = v) } })
    PairedFields("Latitude" to editor.latitude, { v -> change { it.copy(latitude = v) } }, "Longitude" to editor.longitude, { v -> change { it.copy(longitude = v) } })
    Field("Altitude (m)", editor.altitude, { v -> change { it.copy(altitude = v) } }, code = true)
    Muted("Decimal degrees, WGS 84.")
    Text("Category", style = MaterialTheme.typography.titleSmall)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        WaypointCategory.entries.forEach { category ->
            FilterChip(
                editor.category == category,
                onClick = { change { it.copy(category = category, subCategory = category.subCategories.first()) } },
                label = { Text(category.title) },
                leadingIcon = { Icon(category.icon, contentDescription = null, tint = category.color, modifier = Modifier.size(16.dp)) },
            )
        }
    }
    Text("Symbol", style = MaterialTheme.typography.titleSmall)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        editor.category.subCategories.forEach { name ->
            SymbolChoice(name, editor.category, selected = editor.subCategory == name) { change { it.copy(subCategory = name) } }
        }
    }
    Field("Note", editor.note, { v -> change { it.copy(note = v) } }, singleLine = false)
    SwitchRow("Show on SmartNav's map", editor.isOnMap) { v -> change { it.copy(isOnMap = v) } }
}

/** A route's name, then its points in order: move them, take them out, and add waypoints by searching. */
@Composable
private fun RouteFields(editor: RecordEditor.EditRoute, state: DeviceDatabaseUiState, viewModel: DeviceDatabaseViewModel) {
    fun change(transform: (RecordEditor.EditRoute) -> RecordEditor.EditRoute) = viewModel.updateEditor { transform(it as RecordEditor.EditRoute) }
    val data = state.data
    Field("Name", editor.name, { v -> change { it.copy(name = v) } })
    Field("Note", editor.note, { v -> change { it.copy(note = v) } }, singleLine = false)
    SwitchRow("Show on SmartNav's map", editor.isOnMap) { v -> change { it.copy(isOnMap = v) } }

    val points = editor.waypointIds.mapNotNull { data?.waypoint(it) }
    Text(
        "Points · ${editor.waypointIds.size} of at most ${NavigationRules.MAX_ROUTE_POINTS} · ${distance(NavigationRules.routeDistance(points.map { it.point }))}",
        style = MaterialTheme.typography.titleSmall,
    )
    if (editor.waypointIds.isEmpty()) Muted("Add at least ${NavigationRules.MIN_ROUTE_POINTS} waypoints below.")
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
                    Text(waypoint?.name ?: "Missing waypoint", style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    TooltipIconButton(Icons.Outlined.KeyboardArrowUp, "Move up", { change { it.copy(waypointIds = it.waypointIds.moved(index, index - 1)) } }, enabled = index > 0)
                    TooltipIconButton(Icons.Outlined.KeyboardArrowDown, "Move down", { change { it.copy(waypointIds = it.waypointIds.moved(index, index + 1)) } }, enabled = index < editor.waypointIds.lastIndex)
                    TooltipIconButton(Icons.Outlined.Close, "Take out", { change { it.copy(waypointIds = it.waypointIds.filterIndexed { i, _ -> i != index }) } })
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
        label = { Text("Add a waypoint") },
        placeholder = { Text("Search by name") },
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
            Icon(Icons.Outlined.Add, contentDescription = "Add ${waypoint.name}", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
        }
    }
    if (state.waypoints.isEmpty()) Muted("This database has no waypoints yet. Add some on the Waypoints list first.")
}

@Composable
private fun ZoneFields(fields: ZoneFieldsDraft, onChange: (ZoneFieldsDraft) -> Unit) {
    Text("Lambert conformal conic parameters", style = MaterialTheme.typography.titleSmall)
    PairedFields("Latitude of origin (°)" to fields.latitudeOrigin, { onChange(fields.copy(latitudeOrigin = it)) }, "Central meridian (°)" to fields.centralMeridian, { onChange(fields.copy(centralMeridian = it)) })
    PairedFields("Standard parallel 1 (°)" to fields.standardParallel1, { onChange(fields.copy(standardParallel1 = it)) }, "Standard parallel 2 (°)" to fields.standardParallel2, { onChange(fields.copy(standardParallel2 = it)) })
    PairedFields("False easting (m)" to fields.falseEasting, { onChange(fields.copy(falseEasting = it)) }, "False northing (m)" to fields.falseNorthing, { onChange(fields.copy(falseNorthing = it)) })
    Field("Scaling factor", fields.scalingFactor, { onChange(fields.copy(scalingFactor = it)) }, code = true)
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
            title = "Delete ${plural(confirmation.ids.size, confirmation.category.singular, stringResource(confirmation.category.title).lowercase())}?",
            body = listOfNotNull(confirmation.detail?.asString(), "This can't be undone.").joinToString(" "),
            confirmLabel = "Delete",
            onResult = viewModel::resolveConfirmation,
            details = confirmation.names,
            destructive = true,
        )
        is DatabaseConfirmation.SaveToPhone -> ConfirmDialog(
            title = "Save to ${confirmation.device.label}?",
            body = "The phone's smartnav.db is replaced with this working copy. SmartNav reopens its database by itself; anything it saved since the copy was made is lost.",
            confirmLabel = "Save to phone",
            onResult = viewModel::resolveConfirmation,
        )
        is DatabaseConfirmation.SaveToComputer -> ConfirmDialog(
            title = "Save to this computer?",
            body = "${confirmation.device.label}'s database, with any edits made here, becomes this computer's smartnav.db. The database it replaces is kept in database/backups.",
            confirmLabel = "Save to this computer",
            onResult = viewModel::resolveConfirmation,
        )
        is DatabaseConfirmation.DiscardEdits -> ConfirmDialog(
            title = "Discard your edits?",
            body = "Fetching again from ${confirmation.device.label} replaces the fetched copy, and the edits you haven't saved are lost.",
            confirmLabel = "Discard and fetch",
            onResult = viewModel::resolveConfirmation,
            destructive = true,
        )
    }
}

// ---- Helpers
