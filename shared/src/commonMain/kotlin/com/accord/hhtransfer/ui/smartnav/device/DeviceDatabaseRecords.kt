package com.accord.hhtransfer.ui.smartnav.device

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.accord.hhtransfer.domain.model.IgrsZone
import com.accord.hhtransfer.domain.model.NavRoute
import com.accord.hhtransfer.domain.model.ProjectionZone
import com.accord.hhtransfer.domain.model.Type18Message
import com.accord.hhtransfer.domain.model.Waypoint
import com.accord.hhtransfer.presentation.common.labelRes
import com.accord.hhtransfer.presentation.devicemanagement.DatabaseCategory
import com.accord.hhtransfer.presentation.devicemanagement.DeviceDatabaseUiState
import com.accord.hhtransfer.presentation.devicemanagement.DeviceDatabaseViewModel
import com.accord.hhtransfer.presentation.port.DisplayFormatter
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.devdb_altitude_value
import com.accord.hhtransfer.resources.devdb_blocks_of
import com.accord.hhtransfer.resources.devdb_col_altitude
import com.accord.hhtransfer.resources.devdb_col_blocks
import com.accord.hhtransfer.resources.devdb_col_distance
import com.accord.hhtransfer.resources.devdb_col_extent
import com.accord.hhtransfer.resources.devdb_col_in_routes
import com.accord.hhtransfer.resources.devdb_col_message
import com.accord.hhtransfer.resources.devdb_col_name
import com.accord.hhtransfer.resources.devdb_col_note
import com.accord.hhtransfer.resources.devdb_col_offsets
import com.accord.hhtransfer.resources.devdb_col_position
import com.accord.hhtransfer.resources.devdb_col_projection
import com.accord.hhtransfer.resources.devdb_col_received
import com.accord.hhtransfer.resources.devdb_col_satellite
import com.accord.hhtransfer.resources.devdb_col_symbol
import com.accord.hhtransfer.resources.devdb_col_text_id
import com.accord.hhtransfer.resources.devdb_col_waypoints
import com.accord.hhtransfer.resources.devdb_edit_2
import com.accord.hhtransfer.resources.devdb_edit_named
import com.accord.hhtransfer.resources.devdb_false_e_m_false_n
import com.accord.hhtransfer.resources.devdb_footer_datum
import com.accord.hhtransfer.resources.devdb_incomplete
import com.accord.hhtransfer.resources.devdb_lat_lon
import com.accord.hhtransfer.resources.devdb_map
import com.accord.hhtransfer.resources.devdb_message_empty
import com.accord.hhtransfer.resources.devdb_no_database
import com.accord.hhtransfer.resources.devdb_nothing_matches
import com.accord.hhtransfer.resources.devdb_one_zone_at_a_time
import com.accord.hhtransfer.resources.devdb_origin_meridian_parallels
import com.accord.hhtransfer.resources.devdb_origin_meridian_scale
import com.accord.hhtransfer.resources.devdb_showing
import com.accord.hhtransfer.resources.devdb_use
import com.accord.hhtransfer.ui.smartnav.common.CellText
import com.accord.hhtransfer.ui.smartnav.common.DataTable
import com.accord.hhtransfer.ui.smartnav.common.FormButton
import com.accord.hhtransfer.ui.smartnav.common.InfoCallout
import com.accord.hhtransfer.ui.smartnav.common.Muted
import com.accord.hhtransfer.ui.smartnav.common.Pill
import com.accord.hhtransfer.ui.smartnav.common.TableColumn
import com.accord.hhtransfer.ui.smartnav.common.TableHeader
import com.accord.hhtransfer.ui.smartnav.common.TableRow
import com.accord.hhtransfer.ui.smartnav.common.countOf
import com.accord.hhtransfer.ui.smartnav.navigation.SymbolTile
import com.accord.hhtransfer.ui.smartnav.navigation.color
import com.accord.hhtransfer.ui.smartnav.navigation.distance
import com.accord.hhtransfer.ui.theme.CodeTextStyle
import com.accord.hhtransfer.ui.theme.HHTheme
import org.jetbrains.compose.resources.stringResource

/**
 * The current category as a table, as SmartNav keeps it: a tick per row (the header ticks them all),
 * the record's fields in columns, and Edit (messages can only be read and deleted). Under it, how many
 * are shown and, for positions, the datum.
 */
@Composable
internal fun RecordList(state: DeviceDatabaseUiState, viewModel: DeviceDatabaseViewModel, formatter: DisplayFormatter, modifier: Modifier) {
    val shownIds = state.visibleIds
    if (shownIds.isEmpty()) {
        Box(modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Muted(if (state.query.isBlank()) stringResource(Res.string.devdb_no_database, stringResource(state.category.title).lowercase()) else stringResource(Res.string.devdb_nothing_matches, state.query.trim()))
        }
        return
    }
    val busy = state.isBusy
    val columns = columnsFor(state.category)
    val allTicked = shownIds.all { it in state.checked }
    Column(modifier.fillMaxWidth().padding(horizontal = 24.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (state.category == DatabaseCategory.Zones) InfoCallout(stringResource(Res.string.devdb_one_zone_at_a_time))
        DataTable(
            Modifier.fillMaxWidth().weight(1f, fill = false),
            header = {
                TableHeader(columns, allTicked = allTicked, partlyTicked = state.checked.isNotEmpty()) {
                    if (allTicked) viewModel.clearChecked() else viewModel.checkAllShown()
                }
            },
        ) {
            LazyColumn(Modifier.fillMaxWidth().weight(1f, fill = false)) {
                when (state.category) {
                    DatabaseCategory.Waypoints -> items(state.visibleWaypoints, key = { it.id }) { waypoint ->
                        WaypointRow(waypoint, state.data?.routesUsing(waypoint.id)?.size ?: 0, columns, waypoint.id in state.checked, busy, viewModel)
                    }
                    DatabaseCategory.Routes -> items(state.visibleRoutes, key = { it.id }) { route ->
                        RouteRow(route, columns, route.id in state.checked, busy, viewModel)
                    }
                    DatabaseCategory.Zones -> items(state.visibleZones, key = { it.id }) { zone ->
                        ZoneRow(zone, columns, zone.id in state.checked, busy, viewModel)
                    }
                    DatabaseCategory.IgrsZones -> items(state.visibleIgrsZones, key = { it.id }) { zone ->
                        IgrsRow(zone, columns, zone.id in state.checked, busy, viewModel)
                    }
                    DatabaseCategory.Messages -> items(state.visibleMessages, key = { it.textId }) { message ->
                        MessageRow(message, columns, message.textId in state.checked, formatter, viewModel)
                    }
                }
            }
        }
        val total = state.count(state.category)
        val shown = if (shownIds.size == total) countOf(state.category.countNoun, total) else stringResource(Res.string.devdb_showing, shownIds.size, total)
        Text(
            if (state.category.hasPositions) stringResource(Res.string.devdb_footer_datum, shown) else shown,
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 2.dp, bottom = 12.dp),
        )
    }
}

/** Categories whose records are positions, so the footer names the datum. */
private val DatabaseCategory.hasPositions: Boolean
    get() = this == DatabaseCategory.Waypoints || this == DatabaseCategory.IgrsZones

/** Each category's columns; the last is the Edit button's, without a heading. */
@Composable
private fun columnsFor(category: DatabaseCategory): List<TableColumn> {
    val edit = TableColumn("", width = 76.dp, end = true)
    return when (category) {
        DatabaseCategory.Waypoints -> listOf(
            TableColumn(stringResource(Res.string.devdb_col_name), 2f),
            TableColumn(stringResource(Res.string.devdb_col_symbol), 1.4f),
            TableColumn(stringResource(Res.string.devdb_col_position), 1.9f),
            TableColumn(stringResource(Res.string.devdb_col_altitude), 0.9f),
            TableColumn(stringResource(Res.string.devdb_col_in_routes), 0.8f),
            edit,
        )
        DatabaseCategory.Routes -> listOf(
            TableColumn(stringResource(Res.string.devdb_col_name), 2f),
            TableColumn(stringResource(Res.string.devdb_col_waypoints), 1f),
            TableColumn(stringResource(Res.string.devdb_col_distance), 1f),
            TableColumn(stringResource(Res.string.devdb_col_note), 2.2f),
            edit,
        )
        DatabaseCategory.Zones -> listOf(
            TableColumn(stringResource(Res.string.devdb_col_name), 1.6f),
            TableColumn(stringResource(Res.string.devdb_col_projection), 3f),
            TableColumn(stringResource(Res.string.devdb_col_offsets), 2f),
            edit,
        )
        DatabaseCategory.IgrsZones -> listOf(
            TableColumn(stringResource(Res.string.devdb_col_name), 1.6f),
            TableColumn(stringResource(Res.string.devdb_col_extent), 2.6f),
            TableColumn(stringResource(Res.string.devdb_col_projection), 2.4f),
            edit,
        )
        DatabaseCategory.Messages -> listOf(
            TableColumn(stringResource(Res.string.devdb_col_message), 3f),
            TableColumn(stringResource(Res.string.devdb_col_satellite), 0.8f),
            TableColumn(stringResource(Res.string.devdb_col_received), 1.5f),
            TableColumn(stringResource(Res.string.devdb_col_blocks), 0.8f),
            TableColumn(stringResource(Res.string.devdb_col_text_id), 0.8f),
        )
    }
}

// ---- Rows

/** The small outlined Edit button at a row's end. */
@Composable
private fun EditButton(label: String, enabled: Boolean, onClick: () -> Unit) {
    FormButton(stringResource(Res.string.devdb_edit_2), onClick, Modifier.semantics { contentDescription = label }, enabled = enabled, height = 30.dp)
}

@Composable
private fun WaypointRow(waypoint: Waypoint, routes: Int, columns: List<TableColumn>, ticked: Boolean, busy: Boolean, viewModel: DeviceDatabaseViewModel) {
    val edit = { viewModel.edit(waypoint.id) }
    TableRow(columns, ticked, onTick = { viewModel.toggleChecked(waypoint.id) }, onClick = edit.takeUnless { busy }) { index, _ ->
        when (index) {
            0 -> {
                CellText(waypoint.name, strong = true, modifier = Modifier.weight(1f, fill = false))
                if (waypoint.isOnMap) Pill(stringResource(Res.string.devdb_map), HHTheme.colors.info)
            }
            1 -> {
                SymbolTile(waypoint.subCategory, waypoint.category, size = 22)
                CellText(waypoint.subCategory ?: stringResource(waypoint.category.labelRes))
            }
            2 -> Text("${coordinate(waypoint.latitude)}, ${coordinate(waypoint.longitude)}", style = CodeTextStyle.copy(fontSize = 12.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
            3 -> CellText(stringResource(Res.string.devdb_altitude_value, waypoint.altitude.toLong().toString()))
            4 -> CellText(if (routes > 0) routes.toString() else NONE)
            else -> EditButton(stringResource(Res.string.devdb_edit_named, waypoint.name), !busy, edit)
        }
    }
}

@Composable
private fun RouteRow(route: NavRoute, columns: List<TableColumn>, ticked: Boolean, busy: Boolean, viewModel: DeviceDatabaseViewModel) {
    val edit = { viewModel.edit(route.id) }
    TableRow(columns, ticked, onTick = { viewModel.toggleChecked(route.id) }, onClick = edit.takeUnless { busy }) { index, _ ->
        when (index) {
            0 -> {
                CellText(route.name, strong = true, modifier = Modifier.weight(1f, fill = false))
                if (route.isOnMap) Pill(stringResource(Res.string.devdb_map), HHTheme.colors.info)
            }
            1 -> CellText(route.waypointIds.size.toString())
            2 -> CellText(distance(route.distanceMeters))
            3 -> CellText(route.note?.takeIf { it.isNotBlank() } ?: NONE)
            else -> EditButton(stringResource(Res.string.devdb_edit_named, route.name), !busy, edit)
        }
    }
}

@Composable
private fun ZoneRow(zone: ProjectionZone, columns: List<TableColumn>, ticked: Boolean, busy: Boolean, viewModel: DeviceDatabaseViewModel) {
    val p = zone.parameters
    val edit = { viewModel.edit(zone.id) }
    TableRow(columns, ticked, onTick = { viewModel.toggleChecked(zone.id) }, onClick = edit.takeUnless { busy }) { index, _ ->
        when (index) {
            0 -> {
                CellText(zone.name, strong = true, modifier = Modifier.weight(1f, fill = false))
                if (zone.isSelected) Pill(stringResource(Res.string.devdb_use), HHTheme.colors.success, dot = true)
            }
            1 -> CellText(stringResource(Res.string.devdb_origin_meridian_parallels, coordinate(p.latitudeOrigin), coordinate(p.centralMeridian), coordinate(p.standardParallel1), coordinate(p.standardParallel2)))
            2 -> CellText(stringResource(Res.string.devdb_false_e_m_false_n, p.falseEasting, p.falseNorthing, p.scalingFactor))
            else -> EditButton(stringResource(Res.string.devdb_edit_named, zone.name), !busy, edit)
        }
    }
}

@Composable
private fun IgrsRow(zone: IgrsZone, columns: List<TableColumn>, ticked: Boolean, busy: Boolean, viewModel: DeviceDatabaseViewModel) {
    val b = zone.bounds
    val edit = { viewModel.edit(zone.id) }
    TableRow(columns, ticked, onTick = { viewModel.toggleChecked(zone.id) }, onClick = edit.takeUnless { busy }) { index, _ ->
        when (index) {
            0 -> CellText(zone.name, strong = true)
            1 -> CellText(stringResource(Res.string.devdb_lat_lon, coordinate(b.latitudeMin), coordinate(b.latitudeMax), coordinate(b.longitudeMin), coordinate(b.longitudeMax)))
            2 -> CellText(stringResource(Res.string.devdb_origin_meridian_scale, coordinate(zone.parameters.latitudeOrigin), coordinate(zone.parameters.centralMeridian), zone.parameters.scalingFactor))
            else -> EditButton(stringResource(Res.string.devdb_edit_named, zone.name), !busy, edit)
        }
    }
}

/** Messages are SmartNav's own record of what arrived: no Edit, and clicking the row ticks it. */
@Composable
private fun MessageRow(message: Type18Message, columns: List<TableColumn>, ticked: Boolean, formatter: DisplayFormatter, viewModel: DeviceDatabaseViewModel) {
    val tick = { viewModel.toggleChecked(message.textId) }
    TableRow(columns, ticked, onTick = tick, onClick = tick) { index, _ ->
        when (index) {
            0 -> {
                CellText(message.content.ifBlank { stringResource(Res.string.devdb_message_empty) }, strong = true, modifier = Modifier.weight(1f, fill = false))
                if (!message.isComplete) Pill(stringResource(Res.string.devdb_incomplete), HHTheme.colors.warning)
            }
            1 -> CellText(message.svid.toString())
            2 -> CellText(formatter.date(message.receivedAtEpochMs))
            3 -> CellText(stringResource(Res.string.devdb_blocks_of, message.receivedBlocks, message.totalBlocks))
            else -> CellText(message.textId.toString())
        }
    }
}

/** What an empty cell shows. */
private const val NONE = "—"

// ---- Editors
