package com.accord.hhtransfer.ui.smartnav.device

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Sms
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.accord.hhtransfer.domain.model.DataSource
import com.accord.hhtransfer.presentation.common.asString
import com.accord.hhtransfer.presentation.devicemanagement.DatabaseCategory
import com.accord.hhtransfer.presentation.devicemanagement.DeviceDatabaseUiState
import com.accord.hhtransfer.presentation.devicemanagement.DeviceDatabaseViewModel
import com.accord.hhtransfer.presentation.port.DisplayFormatter
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.common_clear
import com.accord.hhtransfer.resources.common_select_all
import com.accord.hhtransfer.resources.count_grid_zone
import com.accord.hhtransfer.resources.count_igrs_zone
import com.accord.hhtransfer.resources.count_message
import com.accord.hhtransfer.resources.count_route
import com.accord.hhtransfer.resources.count_waypoint
import com.accord.hhtransfer.resources.devdb_add
import com.accord.hhtransfer.resources.devdb_add_record_grid_zone
import com.accord.hhtransfer.resources.devdb_add_record_igrs_zone
import com.accord.hhtransfer.resources.devdb_add_record_message
import com.accord.hhtransfer.resources.devdb_add_record_route
import com.accord.hhtransfer.resources.devdb_add_record_waypoint
import com.accord.hhtransfer.resources.devdb_computers_database
import com.accord.hhtransfer.resources.devdb_create_empty_database
import com.accord.hhtransfer.resources.devdb_create_empty_one_here_save
import com.accord.hhtransfer.resources.devdb_delete_2
import com.accord.hhtransfer.resources.devdb_disconnected
import com.accord.hhtransfer.resources.devdb_fetch_again
import com.accord.hhtransfer.resources.devdb_fetch_from_device
import com.accord.hhtransfer.resources.devdb_fetched_copy
import com.accord.hhtransfer.resources.devdb_fetched_data_was_cleared_reconnect
import com.accord.hhtransfer.resources.devdb_fetched_into_temporary_storage_not
import com.accord.hhtransfer.resources.devdb_fetching_copies_temporary_storage_look
import com.accord.hhtransfer.resources.devdb_fetching_devices_database
import com.accord.hhtransfer.resources.devdb_no_database_computer_yet
import com.accord.hhtransfer.resources.devdb_not_fetched_from_device_yet
import com.accord.hhtransfer.resources.devdb_devices_database_isnt_fetched
import com.accord.hhtransfer.resources.devdb_same_device
import com.accord.hhtransfer.resources.devdb_save_computer_2
import com.accord.hhtransfer.resources.devdb_save_device
import com.accord.hhtransfer.resources.devdb_search
import com.accord.hhtransfer.resources.devdb_selected
import com.accord.hhtransfer.resources.devdb_unsaved_edits
import com.accord.hhtransfer.resources.devdb_waypoints_routes_zones_messages_appear
import com.accord.hhtransfer.ui.components.EmptyState
import com.accord.hhtransfer.ui.smartnav.common.Muted
import com.accord.hhtransfer.ui.smartnav.common.PathText
import com.accord.hhtransfer.ui.smartnav.common.Pill
import com.accord.hhtransfer.ui.smartnav.common.PrimaryButton
import com.accord.hhtransfer.ui.smartnav.common.SecondaryButton
import com.accord.hhtransfer.ui.smartnav.common.TextAction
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
        SourceBar(state, viewModel, formatter)
        state.busy?.let {
            LinearProgressIndicator(Modifier.fillMaxWidth())
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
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
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                RecordList(state, viewModel, formatter, Modifier.weight(1f))
            }
        }
    }
}

/** Where the data comes from, and for a device: copy it, and save edits back. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SourceBar(state: DeviceDatabaseUiState, viewModel: DeviceDatabaseViewModel, formatter: DisplayFormatter) {
    FlowRow(
        Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainerLow).padding(horizontal = 18.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        val device = state.device
        Column(Modifier.widthIn(min = 220.dp).weight(1f)) {
            Text(
                state.busy?.asString() ?: if (device == null) stringResource(Res.string.devdb_computers_database) else stringResource(Res.string.devdb_fetched_copy, device.label),
                style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold,
            )
            val copy = state.deviceCopy
            when {
                device == null -> PathText(state.dbPath)
                copy == null -> Muted(stringResource(Res.string.devdb_not_fetched_from_device_yet))
                else -> Muted(stringResource(Res.string.devdb_fetched_into_temporary_storage_not, formatter.date(copy.fetchedAtEpochMs)))
            }
        }
        if (device != null) {
            val copy = state.deviceCopy
            if (copy != null) {
                if (copy.unsaved) Pill(stringResource(Res.string.devdb_unsaved_edits), HHTheme.colors.warning, dot = true) else Pill(stringResource(Res.string.devdb_same_device), HHTheme.colors.success, dot = true)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                SecondaryButton(if (copy == null) stringResource(Res.string.devdb_fetch_from_device) else stringResource(Res.string.devdb_fetch_again), viewModel::fetchFromDevice, enabled = !state.isBusy, icon = Icons.Outlined.Download)
                if (copy != null) {
                    SecondaryButton(stringResource(Res.string.devdb_save_computer_2), viewModel::saveToComputer, enabled = !state.isBusy && state.hasDatabase, icon = Icons.Outlined.Computer)
                    PrimaryButton(stringResource(Res.string.devdb_save_device), viewModel::saveToDevice, enabled = copy.unsaved && !state.isBusy, icon = Icons.Outlined.CloudUpload)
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
                    label = { Text("${stringResource(category.title)} · ${state.count(category)}") },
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
                placeholder = { Text(stringResource(Res.string.devdb_search, stringResource(state.category.title).lowercase())) },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                singleLine = true,
                shape = MaterialTheme.shapes.small,
                textStyle = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.widthIn(min = 220.dp, max = 360.dp).weight(1f),
            )
            if (state.checked.isNotEmpty()) {
                Text(stringResource(Res.string.devdb_selected, state.checked.size), style = MaterialTheme.typography.labelLarge)
                SecondaryButton(stringResource(Res.string.devdb_delete_2), { viewModel.askDelete() }, enabled = !state.isBusy, icon = Icons.Outlined.DeleteOutline)
                TextAction(stringResource(Res.string.common_clear), viewModel::clearChecked)
            } else if (state.visibleIds.isNotEmpty()) {
                TextAction(stringResource(Res.string.common_select_all), viewModel::checkAllShown)
            }
            if (state.category.canAdd) {
                PrimaryButton(stringResource(state.category.addLabel), viewModel::newRecord, enabled = !state.isBusy, icon = Icons.Outlined.Add)
            }
        }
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
