package com.accord.hhtransfer.ui.smartnav.device

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.Computer
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.GridOn
import androidx.compose.material.icons.outlined.PhonelinkErase
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Route
import androidx.compose.material.icons.outlined.Sms
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.accord.hhtransfer.domain.model.DataSource
import com.accord.hhtransfer.presentation.common.asString
import com.accord.hhtransfer.presentation.devicemanagement.DatabaseCategory
import com.accord.hhtransfer.presentation.devicemanagement.DeviceDatabaseUiState
import com.accord.hhtransfer.presentation.devicemanagement.DeviceDatabaseViewModel
import com.accord.hhtransfer.presentation.port.DisplayFormatter
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.common_clear
import com.accord.hhtransfer.resources.count_grid_zone
import com.accord.hhtransfer.resources.count_igrs_zone
import com.accord.hhtransfer.resources.count_message
import com.accord.hhtransfer.resources.count_route
import com.accord.hhtransfer.resources.count_waypoint
import com.accord.hhtransfer.resources.devdb_add_record_grid_zone
import com.accord.hhtransfer.resources.devdb_add_record_igrs_zone
import com.accord.hhtransfer.resources.devdb_add_record_message
import com.accord.hhtransfer.resources.devdb_add_record_route
import com.accord.hhtransfer.resources.devdb_add_record_waypoint
import com.accord.hhtransfer.resources.devdb_create_empty_database
import com.accord.hhtransfer.resources.devdb_create_empty_one_here_save
import com.accord.hhtransfer.resources.devdb_delete_2
import com.accord.hhtransfer.resources.devdb_devices_database_isnt_fetched
import com.accord.hhtransfer.resources.devdb_disconnected
import com.accord.hhtransfer.resources.devdb_fetch_again
import com.accord.hhtransfer.resources.devdb_fetch_from_device
import com.accord.hhtransfer.resources.devdb_fetched_data_was_cleared_reconnect
import com.accord.hhtransfer.resources.devdb_fetching_copies_temporary_storage_look
import com.accord.hhtransfer.resources.devdb_fetching_devices_database
import com.accord.hhtransfer.resources.devdb_no_database_computer_yet
import com.accord.hhtransfer.resources.devdb_same_device
import com.accord.hhtransfer.resources.devdb_save_computer_2
import com.accord.hhtransfer.resources.devdb_search
import com.accord.hhtransfer.resources.devdb_selected
import com.accord.hhtransfer.resources.devdb_unsaved_edits
import com.accord.hhtransfer.resources.devdb_waypoints_routes_zones_messages_appear
import com.accord.hhtransfer.resources.dm_save_note
import com.accord.hhtransfer.resources.dm_save_to
import com.accord.hhtransfer.ui.components.EmptyState
import com.accord.hhtransfer.ui.smartnav.common.FormButton
import com.accord.hhtransfer.ui.smartnav.common.FormButtonStyle
import com.accord.hhtransfer.ui.smartnav.common.Muted
import com.accord.hhtransfer.ui.smartnav.common.Pill
import com.accord.hhtransfer.ui.smartnav.common.PrimaryButton
import com.accord.hhtransfer.ui.smartnav.common.TextAction
import com.accord.hhtransfer.ui.smartnav.navigation.SearchBox
import com.accord.hhtransfer.ui.smartnav.navigation.color
import com.accord.hhtransfer.ui.theme.HHTheme
import org.jetbrains.compose.resources.PluralStringResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun DatabaseTab(state: DeviceDatabaseUiState, viewModel: DeviceDatabaseViewModel, formatter: DisplayFormatter) {
    state.editor?.let { RecordEditorDialog(it, state, viewModel) }
    state.confirmation?.let { DatabaseConfirmationDialog(it, viewModel) }

    Column(Modifier.fillMaxSize()) {
        state.busy?.let { busy ->
            LinearProgressIndicator(Modifier.fillMaxWidth())
            Text(busy.asString(), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp))
        }
        when {
            state.deviceDisconnected -> EmptyState(
                Icons.Outlined.PhonelinkErase, stringResource(Res.string.devdb_disconnected, state.deviceLabel.orEmpty()),
                stringResource(Res.string.devdb_fetched_data_was_cleared_reconnect),
            )
            state.source is DataSource.Device && state.deviceCopy == null -> if (state.isBusy) {
                EmptyState(Icons.Outlined.Download, stringResource(Res.string.devdb_fetching_devices_database), stringResource(Res.string.devdb_waypoints_routes_zones_messages_appear))
            } else {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(Modifier.widthIn(max = 420.dp).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(stringResource(Res.string.devdb_devices_database_isnt_fetched), style = MaterialTheme.typography.titleMedium)
                        Muted(stringResource(Res.string.devdb_fetching_copies_temporary_storage_look))
                        PrimaryButton(stringResource(Res.string.devdb_fetch_from_device), viewModel::fetchFromDevice, icon = Icons.Outlined.Download)
                    }
                }
            }
            state.isLoading && state.data == null -> Unit
            !state.hasDatabase && state.source == DataSource.Desktop -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(Modifier.widthIn(max = 420.dp).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(stringResource(Res.string.devdb_no_database_computer_yet), style = MaterialTheme.typography.titleMedium)
                    Muted(stringResource(Res.string.devdb_create_empty_one_here_save))
                    PrimaryButton(stringResource(Res.string.devdb_create_empty_database), viewModel::createDesktopDatabase, enabled = !state.isBusy, icon = Icons.Outlined.Add)
                }
            }
            state.hasDatabase -> {
                CategoryBar(state, viewModel)
                RecordList(state, viewModel, formatter, Modifier.weight(1f))
            }
            else -> Spacer(Modifier.weight(1f))
        }
        if (state.device != null && state.deviceCopy != null) SaveBar(state, viewModel)
    }
}

/**
 * Under a fetched copy: whether it has edits the device hasn't got, and Fetch again, Save to this
 * computer (making it this computer's database) and Save to the device.
 */
@Composable
private fun SaveBar(state: DeviceDatabaseUiState, viewModel: DeviceDatabaseViewModel) {
    val device = state.device ?: return
    val copy = state.deviceCopy ?: return
    val colors = MaterialTheme.colorScheme
    val line = colors.outlineVariant
    Row(
        Modifier.fillMaxWidth().background(colors.surfaceContainerLowest)
            .drawBehind { drawLine(line, Offset(0f, 0.5f), Offset(size.width, 0.5f), 1.dp.toPx()) }
            .padding(horizontal = 24.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (copy.unsaved) Pill(stringResource(Res.string.devdb_unsaved_edits), HHTheme.colors.warning, dot = true)
        else Pill(stringResource(Res.string.devdb_same_device), HHTheme.colors.success, dot = true)
        Text(
            stringResource(Res.string.dm_save_note),
            fontSize = 13.sp,
            color = colors.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        FormButton(stringResource(Res.string.devdb_fetch_again), viewModel::fetchFromDevice, icon = Icons.Outlined.Download, enabled = !state.isBusy, height = 40.dp)
        FormButton(stringResource(Res.string.devdb_save_computer_2), viewModel::saveToComputer, icon = Icons.Outlined.Computer, enabled = !state.isBusy && state.hasDatabase, height = 40.dp)
        FormButton(
            stringResource(Res.string.dm_save_to, device.label),
            viewModel::saveToDevice,
            icon = Icons.Outlined.CloudUpload,
            enabled = copy.unsaved && !state.isBusy,
            style = FormButtonStyle.Dark,
            height = 40.dp,
        )
    }
}

/**
 * The categories with their counts, then the search and Add; while rows are ticked, how many with
 * Delete and Clear (the table's header box ticks them all).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CategoryBar(state: DeviceDatabaseUiState, viewModel: DeviceDatabaseViewModel) {
    FlowRow(
        Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            Modifier.horizontalScroll(rememberScrollState()).background(MaterialTheme.colorScheme.surfaceContainer, RoundedCornerShape(12.dp)).padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            DatabaseCategory.entries.forEach { category ->
                CategoryOption(stringResource(category.title), state.count(category), category.icon, state.category == category) { viewModel.selectCategory(category) }
            }
        }
        Spacer(Modifier.weight(1f))
        if (state.checked.isNotEmpty()) {
            Text(stringResource(Res.string.devdb_selected, state.checked.size), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            FormButton(stringResource(Res.string.devdb_delete_2), { viewModel.askDelete() }, icon = Icons.Outlined.DeleteOutline, enabled = !state.isBusy, height = 40.dp)
            TextAction(stringResource(Res.string.common_clear), viewModel::clearChecked)
        }
        Box(Modifier.widthIn(min = 220.dp, max = 320.dp)) {
            SearchBox(state.query, stringResource(Res.string.devdb_search, stringResource(state.category.title).lowercase()), viewModel::search)
        }
        if (state.category.canAdd) {
            FormButton(stringResource(state.category.addLabel), viewModel::newRecord, icon = Icons.Outlined.Add, enabled = !state.isBusy, height = 40.dp)
        }
    }
}

/** One part of the category control: its name and count, white and raised while chosen. */
@Composable
private fun CategoryOption(title: String, count: Int, icon: ImageVector, selected: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(9.dp)
    Row(
        Modifier.height(34.dp)
            .then(if (selected) Modifier.shadow(1.dp, shape).background(colors.surfaceContainerLowest, shape) else Modifier)
            .clip(shape)
            .selectable(selected, role = Role.Tab, onClick = onClick)
            .padding(horizontal = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val tint = if (selected) colors.onSurface else colors.onSurfaceVariant
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(15.dp))
        Text(title, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = tint)
        Text(count.toString(), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = colors.onSurfaceVariant)
    }
}

private val DatabaseCategory.icon
    get() = when (this) {
        DatabaseCategory.Waypoints -> Icons.Outlined.Storage
        DatabaseCategory.Routes -> Icons.Outlined.Route
        DatabaseCategory.Zones -> Icons.Outlined.GridOn
        DatabaseCategory.IgrsZones -> Icons.Outlined.Public
        DatabaseCategory.Messages -> Icons.Outlined.Sms
    }

/** The add button's label for this kind of record. */
internal val DatabaseCategory.addLabel: StringResource
    get() = when (this) {
        DatabaseCategory.Waypoints -> Res.string.devdb_add_record_waypoint
        DatabaseCategory.Routes -> Res.string.devdb_add_record_route
        DatabaseCategory.Zones -> Res.string.devdb_add_record_grid_zone
        DatabaseCategory.IgrsZones -> Res.string.devdb_add_record_igrs_zone
        DatabaseCategory.Messages -> Res.string.devdb_add_record_message
    }

/** "1 route", "3 routes": how a number of these records reads. */
internal val DatabaseCategory.countNoun: PluralStringResource
    get() = when (this) {
        DatabaseCategory.Waypoints -> Res.plurals.count_waypoint
        DatabaseCategory.Routes -> Res.plurals.count_route
        DatabaseCategory.Zones -> Res.plurals.count_grid_zone
        DatabaseCategory.IgrsZones -> Res.plurals.count_igrs_zone
        DatabaseCategory.Messages -> Res.plurals.count_message
    }

/** Six decimals: about 10 cm, which is as precise as SmartNav shows. */
internal fun coordinate(value: Double): String {
    val rounded = kotlin.math.round(value * 1_000_000) / 1_000_000
    return rounded.toString()
}

internal fun <T> List<T>.moved(from: Int, to: Int): List<T> {
    if (to !in indices) return this
    return toMutableList().apply { add(to, removeAt(from)) }
}
