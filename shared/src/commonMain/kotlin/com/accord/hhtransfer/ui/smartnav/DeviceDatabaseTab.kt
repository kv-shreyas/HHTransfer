package com.accord.hhtransfer.ui.smartnav

import com.accord.hhtransfer.ui.theme.cardBorder
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.Computer
import androidx.compose.material.icons.outlined.PhonelinkErase
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.GridOn
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Route
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Sms
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.accord.hhtransfer.domain.model.DataSource
import com.accord.hhtransfer.domain.model.IgrsZone
import com.accord.hhtransfer.domain.model.NavRoute
import com.accord.hhtransfer.domain.model.NavigationRules
import com.accord.hhtransfer.domain.model.ProjectionZone
import com.accord.hhtransfer.domain.model.Type18Message
import com.accord.hhtransfer.domain.model.Waypoint
import com.accord.hhtransfer.domain.model.WaypointCategory
import com.accord.hhtransfer.presentation.devicemanagement.DatabaseCategory
import com.accord.hhtransfer.presentation.devicemanagement.DatabaseConfirmation
import com.accord.hhtransfer.presentation.devicemanagement.DeviceDatabaseUiState
import com.accord.hhtransfer.presentation.devicemanagement.DeviceDatabaseViewModel
import com.accord.hhtransfer.presentation.devicemanagement.RecordEditor
import com.accord.hhtransfer.presentation.devicemanagement.ZoneFieldsDraft
import com.accord.hhtransfer.presentation.port.DisplayFormatter
import com.accord.hhtransfer.ui.components.EmptyState
import com.accord.hhtransfer.ui.components.TooltipIconButton
import com.accord.hhtransfer.ui.theme.HHTheme

@Composable
internal fun DatabaseTab(state: DeviceDatabaseUiState, viewModel: DeviceDatabaseViewModel, formatter: DisplayFormatter) {
    state.editor?.let { RecordEditorDialog(it, state, viewModel) }
    state.confirmation?.let { DatabaseConfirmationDialog(it, viewModel) }

    Column(Modifier.fillMaxSize()) {
        SourceBar(state, viewModel, formatter)
        state.busy?.let {
            LinearProgressIndicator(Modifier.fillMaxWidth())
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        when {
            state.phoneDisconnected -> EmptyState(
                Icons.Outlined.PhonelinkErase, "${state.phoneLabel} is disconnected",
                "Its fetched data was cleared. Reconnect it and its database is fetched again, fresh.",
            )
            state.source is DataSource.Phone && state.phoneCopy == null -> if (state.isBusy) {
                EmptyState(Icons.Outlined.Download, "Fetching the phone's database…", "Its waypoints, routes, zones and messages appear here in a moment.")
            } else {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(Modifier.widthIn(max = 420.dp).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("The phone's database isn't fetched", style = MaterialTheme.typography.titleMedium)
                        Muted("Fetching copies it to temporary storage to look at and edit. Nothing is saved to this computer, and nothing on the phone changes, until you choose to.")
                        PrimaryButton("Fetch from phone", viewModel::fetchFromPhone, icon = Icons.Outlined.Download)
                    }
                }
            }
            state.isLoading && state.data == null -> Unit
            !state.hasDatabase && state.source == DataSource.Desktop -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(Modifier.widthIn(max = 420.dp).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("No database on this computer yet", style = MaterialTheme.typography.titleMedium)
                    Muted("Create an empty one here, or save a phone's database to this computer from Connected devices.")
                    PrimaryButton("Create empty database", viewModel::createDesktopDatabase, enabled = !state.isBusy, icon = Icons.Outlined.Add)
                }
            }
            state.hasDatabase -> {
                CategoryBar(state, viewModel)
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                RecordList(state, viewModel, formatter, Modifier.weight(1f))
            }
        }
    }
}

/** Where the data comes from, and for a phone: copy it, and save edits back. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SourceBar(state: DeviceDatabaseUiState, viewModel: DeviceDatabaseViewModel, formatter: DisplayFormatter) {
    FlowRow(
        Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainerLow).padding(horizontal = 18.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        val phone = state.phone
        Column(Modifier.widthIn(min = 220.dp).weight(1f)) {
            Text(
                state.busy ?: if (phone == null) "This computer's database" else "${phone.label} · fetched copy",
                style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold,
            )
            val copy = state.phoneCopy
            when {
                phone == null -> PathText(state.dbPath)
                copy == null -> Muted("Not fetched from the phone yet.")
                else -> Muted("Fetched ${formatter.date(copy.fetchedAtEpochMs)} into temporary storage. It is not saved to this computer unless you choose Save to this computer, and it is cleared when the phone disconnects.")
            }
        }
        if (phone != null) {
            val copy = state.phoneCopy
            if (copy != null) {
                if (copy.unsaved) Pill("Unsaved edits", HHTheme.colors.warning, dot = true) else Pill("Same as phone", HHTheme.colors.success, dot = true)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                SecondaryButton(if (copy == null) "Fetch from phone" else "Fetch again", viewModel::fetchFromPhone, enabled = !state.isBusy, icon = Icons.Outlined.Download)
                if (copy != null) {
                    SecondaryButton("Save to this computer", viewModel::saveToComputer, enabled = !state.isBusy && state.hasDatabase, icon = Icons.Outlined.Computer)
                    PrimaryButton("Save to phone", viewModel::saveToPhone, enabled = copy.unsaved && !state.isBusy, icon = Icons.Outlined.CloudUpload)
                }
            }
        }
    }
}

/** Category chips with counts, the search, and what can be done with the ticked rows. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CategoryBar(state: DeviceDatabaseUiState, viewModel: DeviceDatabaseViewModel) {
    Column(Modifier.padding(horizontal = 18.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            DatabaseCategory.entries.forEach { category ->
                FilterChip(
                    selected = state.category == category,
                    onClick = { viewModel.selectCategory(category) },
                    label = { Text("${category.title} · ${state.count(category)}") },
                    leadingIcon = { Icon(category.icon, contentDescription = null, modifier = Modifier.size(16.dp)) },
                )
            }
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedTextField(
                value = state.query,
                onValueChange = viewModel::search,
                placeholder = { Text("Search ${state.category.title.lowercase()}") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                singleLine = true,
                shape = MaterialTheme.shapes.small,
                textStyle = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.widthIn(min = 220.dp, max = 360.dp).weight(1f),
            )
            if (state.checked.isNotEmpty()) {
                Text("${state.checked.size} selected", style = MaterialTheme.typography.labelLarge)
                SecondaryButton("Delete", { viewModel.askDelete() }, enabled = !state.isBusy, icon = Icons.Outlined.DeleteOutline)
                TextAction("Clear", viewModel::clearChecked)
            } else if (state.visibleIds.isNotEmpty()) {
                TextAction("Select all", viewModel::checkAllShown)
            }
            if (state.category.canAdd) {
                PrimaryButton("Add ${state.category.singular}", viewModel::newRecord, enabled = !state.isBusy, icon = Icons.Outlined.Add)
            }
        }
    }
}

@Composable
private fun RecordList(state: DeviceDatabaseUiState, viewModel: DeviceDatabaseViewModel, formatter: DisplayFormatter, modifier: Modifier) {
    val empty = state.visibleIds.isEmpty()
    if (empty) {
        Box(modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Muted(if (state.query.isBlank()) "No ${state.category.title.lowercase()} in this database." else "Nothing matches “${state.query.trim()}”.")
        }
        return
    }
    val busy = state.isBusy
    LazyColumn(modifier.fillMaxWidth()) {
        when (state.category) {
            DatabaseCategory.Waypoints -> items(state.visibleWaypoints, key = { it.id }) { waypoint ->
                WaypointRecord(waypoint, state.data?.routesUsing(waypoint.id)?.size ?: 0, waypoint.id in state.checked, busy, viewModel)
            }
            DatabaseCategory.Routes -> items(state.visibleRoutes, key = { it.id }) { route ->
                RouteRecord(route, route.id in state.checked, busy, viewModel)
            }
            DatabaseCategory.Zones -> items(state.visibleZones, key = { it.id }) { zone ->
                ZoneRecord(zone, zone.id in state.checked, busy, viewModel)
            }
            DatabaseCategory.IgrsZones -> items(state.visibleIgrsZones, key = { it.id }) { zone ->
                IgrsRecord(zone, zone.id in state.checked, busy, viewModel)
            }
            DatabaseCategory.Messages -> items(state.visibleMessages, key = { it.textId }) { message ->
                MessageRecord(message, message.textId in state.checked, busy, formatter, viewModel)
            }
        }
    }
}

// ---- Rows

@Composable
private fun RecordRow(
    id: Long,
    checked: Boolean,
    busy: Boolean,
    viewModel: DeviceDatabaseViewModel,
    canEdit: Boolean = true,
    leading: @Composable () -> Unit,
    content: @Composable RowScope.() -> Unit,
) {
    Column {
        Row(
            Modifier.fillMaxWidth().clickable(enabled = canEdit && !busy) { viewModel.edit(id) }.padding(start = 8.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Checkbox(checked, onCheckedChange = { viewModel.toggleChecked(id) })
            leading()
            content()
            if (canEdit) TooltipIconButton(Icons.Outlined.Edit, "Edit", { viewModel.edit(id) }, enabled = !busy)
            TooltipIconButton(Icons.Outlined.DeleteOutline, "Delete", { viewModel.askDelete(setOf(id)) }, enabled = !busy, tint = HHTheme.colors.danger.content)
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.padding(start = 60.dp))
    }
}

@Composable
private fun RowScope.RecordText(title: String, detail: String, extra: String? = null, trailing: @Composable () -> Unit = {}) {
    Column(Modifier.weight(1f)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
            trailing()
        }
        Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        extra?.takeIf { it.isNotBlank() }?.let {
            Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun WaypointRecord(waypoint: Waypoint, routes: Int, checked: Boolean, busy: Boolean, viewModel: DeviceDatabaseViewModel) {
    RecordRow(waypoint.id, checked, busy, viewModel, leading = { SymbolTile(waypoint.subCategory, waypoint.category) }) {
        RecordText(
            waypoint.name,
            "${coordinate(waypoint.latitude)}, ${coordinate(waypoint.longitude)} · ${waypoint.altitude.toLong()} m · ${waypoint.category.title}" +
                if (routes > 0) " · in ${plural(routes, "route")}" else "",
            waypoint.note,
        ) { if (waypoint.isOnMap) Pill("On map", HHTheme.colors.info) }
    }
}

@Composable
private fun RouteRecord(route: NavRoute, checked: Boolean, busy: Boolean, viewModel: DeviceDatabaseViewModel) {
    RecordRow(route.id, checked, busy, viewModel, leading = { Tile(Icons.Outlined.Route, HHTheme.colors.transferTile, size = 32.dp) }) {
        RecordText(route.name, "${plural(route.waypointIds.size, "point")} · ${distance(route.distanceMeters)}", route.note) {
            if (route.isOnMap) Pill("On map", HHTheme.colors.info)
        }
    }
}

@Composable
private fun ZoneRecord(zone: ProjectionZone, checked: Boolean, busy: Boolean, viewModel: DeviceDatabaseViewModel) {
    val p = zone.parameters
    RecordRow(zone.id, checked, busy, viewModel, leading = { Tile(Icons.Outlined.GridOn, HHTheme.colors.mapsTile, size = 32.dp) }) {
        RecordText(
            zone.name,
            "Origin ${coordinate(p.latitudeOrigin)}° · meridian ${coordinate(p.centralMeridian)}° · parallels ${coordinate(p.standardParallel1)}°, ${coordinate(p.standardParallel2)}°",
            "False E ${p.falseEasting} m · false N ${p.falseNorthing} m · scale ${p.scalingFactor}",
        ) { if (zone.isSelected) Pill("In use", HHTheme.colors.success, dot = true) }
    }
}

@Composable
private fun IgrsRecord(zone: IgrsZone, checked: Boolean, busy: Boolean, viewModel: DeviceDatabaseViewModel) {
    val b = zone.bounds
    RecordRow(zone.id, checked, busy, viewModel, leading = { Tile(Icons.Outlined.Public, HHTheme.colors.updatesTile, size = 32.dp) }) {
        RecordText(
            zone.name,
            "Lat ${coordinate(b.latitudeMin)}° to ${coordinate(b.latitudeMax)}° · lon ${coordinate(b.longitudeMin)}° to ${coordinate(b.longitudeMax)}°",
            "Origin ${coordinate(zone.parameters.latitudeOrigin)}° · meridian ${coordinate(zone.parameters.centralMeridian)}° · scale ${zone.parameters.scalingFactor}",
        )
    }
}

@Composable
private fun MessageRecord(message: Type18Message, checked: Boolean, busy: Boolean, formatter: DisplayFormatter, viewModel: DeviceDatabaseViewModel) {
    RecordRow(message.textId, checked, busy, viewModel, canEdit = false, leading = { Tile(Icons.Outlined.Sms, HHTheme.colors.logsTile, size = 32.dp) }) {
        RecordText(
            message.content.ifBlank { "(empty)" },
            "Satellite ${message.svid} · ${formatter.date(message.receivedAtEpochMs)} · blocks ${message.receivedBlocks} of ${message.totalBlocks} · text ${message.textId}",
        ) { if (!message.isComplete) Pill("Incomplete", HHTheme.colors.warning) }
    }
}

// ---- Editors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RecordEditorDialog(editor: RecordEditor, state: DeviceDatabaseUiState, viewModel: DeviceDatabaseViewModel) {
    val problem = viewModel.editorProblem(editor)
    val title = (if (editor.isNew) "New " else "Edit ") + when (editor) {
        is RecordEditor.EditWaypoint -> "waypoint"
        is RecordEditor.EditRoute -> "route"
        is RecordEditor.EditZone -> "grid zone"
        is RecordEditor.EditIgrsZone -> "IGRS zone"
    }
    BasicAlertDialog(onDismissRequest = viewModel::closeEditor, modifier = Modifier.widthIn(max = 620.dp)) {
        Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceContainerLowest, shadowElevation = 12.dp) {
            Column {
                Row(Modifier.padding(start = 22.dp, end = 10.dp, top = 14.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                    TooltipIconButton(Icons.Outlined.Close, "Close", viewModel::closeEditor)
                }
                Column(
                    Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(horizontal = 22.dp, vertical = 8.dp),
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
                Row(
                    Modifier.padding(top = 10.dp).fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainerLow).padding(horizontal = 22.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        problem.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = HHTheme.colors.danger.content,
                        maxLines = 2,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(viewModel::closeEditor, shape = MaterialTheme.shapes.small) { Text("Cancel", color = MaterialTheme.colorScheme.secondary) }
                    Button(viewModel::saveEditor, enabled = problem == null && !state.isBusy, shape = MaterialTheme.shapes.small) {
                        Text("Save", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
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
private fun DatabaseConfirmationDialog(confirmation: DatabaseConfirmation, viewModel: DeviceDatabaseViewModel) {
    when (confirmation) {
        is DatabaseConfirmation.Delete -> ConfirmDialog(
            title = "Delete ${plural(confirmation.ids.size, confirmation.category.singular, confirmation.category.title.lowercase())}?",
            body = listOfNotNull(confirmation.detail, "This can't be undone.").joinToString(" "),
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

private val DatabaseCategory.icon
    get() = when (this) {
        DatabaseCategory.Waypoints -> Icons.Outlined.Storage
        DatabaseCategory.Routes -> Icons.Outlined.Route
        DatabaseCategory.Zones -> Icons.Outlined.GridOn
        DatabaseCategory.IgrsZones -> Icons.Outlined.Public
        DatabaseCategory.Messages -> Icons.Outlined.Sms
    }

private val DatabaseCategory.singular
    get() = when (this) {
        DatabaseCategory.Waypoints -> "waypoint"
        DatabaseCategory.Routes -> "route"
        DatabaseCategory.Zones -> "grid zone"
        DatabaseCategory.IgrsZones -> "IGRS zone"
        DatabaseCategory.Messages -> "message"
    }

/** Six decimals: about 10 cm, which is as precise as SmartNav shows. */
private fun coordinate(value: Double): String {
    val rounded = kotlin.math.round(value * 1_000_000) / 1_000_000
    return rounded.toString()
}

private fun <T> List<T>.moved(from: Int, to: Int): List<T> {
    if (to !in indices) return this
    return toMutableList().apply { add(to, removeAt(from)) }
}

