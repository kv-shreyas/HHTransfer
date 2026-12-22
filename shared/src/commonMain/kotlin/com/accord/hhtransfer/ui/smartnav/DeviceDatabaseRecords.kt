package com.accord.hhtransfer.ui.smartnav

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.GridOn
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Route
import androidx.compose.material.icons.outlined.Sms
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.accord.hhtransfer.domain.model.IgrsZone
import com.accord.hhtransfer.domain.model.NavRoute
import com.accord.hhtransfer.domain.model.ProjectionZone
import com.accord.hhtransfer.domain.model.Type18Message
import com.accord.hhtransfer.domain.model.Waypoint
import com.accord.hhtransfer.presentation.devicemanagement.DatabaseCategory
import com.accord.hhtransfer.presentation.devicemanagement.DeviceDatabaseUiState
import com.accord.hhtransfer.presentation.devicemanagement.DeviceDatabaseViewModel
import com.accord.hhtransfer.presentation.port.DisplayFormatter
import com.accord.hhtransfer.ui.components.TooltipIconButton
import com.accord.hhtransfer.ui.theme.HHTheme
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun RecordList(state: DeviceDatabaseUiState, viewModel: DeviceDatabaseViewModel, formatter: DisplayFormatter, modifier: Modifier) {
    val empty = state.visibleIds.isEmpty()
    if (empty) {
        Box(modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Muted(if (state.query.isBlank()) "No ${stringResource(state.category.title).lowercase()} in this database." else "Nothing matches “${state.query.trim()}”.")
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
