package com.accord.hhtransfer.ui.smartnav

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
import androidx.compose.material.icons.outlined.PhonelinkErase
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.GridOn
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
import com.accord.hhtransfer.presentation.devicemanagement.DatabaseCategory
import com.accord.hhtransfer.presentation.devicemanagement.DeviceDatabaseUiState
import com.accord.hhtransfer.presentation.devicemanagement.DeviceDatabaseViewModel
import com.accord.hhtransfer.presentation.port.DisplayFormatter
import com.accord.hhtransfer.ui.components.EmptyState
import com.accord.hhtransfer.ui.theme.HHTheme
import com.accord.hhtransfer.presentation.common.asString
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
                state.busy?.asString() ?: if (phone == null) "This computer's database" else "${phone.label} · fetched copy",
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
                placeholder = { Text("Search ${stringResource(state.category.title).lowercase()}") },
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

private val DatabaseCategory.icon
    get() = when (this) {
        DatabaseCategory.Waypoints -> Icons.Outlined.Storage
        DatabaseCategory.Routes -> Icons.Outlined.Route
        DatabaseCategory.Zones -> Icons.Outlined.GridOn
        DatabaseCategory.IgrsZones -> Icons.Outlined.Public
        DatabaseCategory.Messages -> Icons.Outlined.Sms
    }

internal val DatabaseCategory.singular
    get() = when (this) {
        DatabaseCategory.Waypoints -> "waypoint"
        DatabaseCategory.Routes -> "route"
        DatabaseCategory.Zones -> "grid zone"
        DatabaseCategory.IgrsZones -> "IGRS zone"
        DatabaseCategory.Messages -> "message"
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
