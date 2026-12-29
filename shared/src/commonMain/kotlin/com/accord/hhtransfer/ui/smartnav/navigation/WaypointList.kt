package com.accord.hhtransfer.ui.smartnav.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.accord.hhtransfer.domain.model.UsbDevice
import com.accord.hhtransfer.domain.model.Waypoint
import com.accord.hhtransfer.domain.model.WaypointCategory
import com.accord.hhtransfer.presentation.common.labelRes
import com.accord.hhtransfer.presentation.navigation.DeviceFilter
import com.accord.hhtransfer.presentation.navigation.NavigationDataViewModel
import com.accord.hhtransfer.presentation.navigation.NavigationEditor
import com.accord.hhtransfer.presentation.navigation.NavigationUiState
import com.accord.hhtransfer.presentation.navigation.WaypointSort
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.count_waypoint
import com.accord.hhtransfer.resources.navpage_no_waypoints_match
import com.accord.hhtransfer.resources.navpage_no_waypoints_yet
import com.accord.hhtransfer.resources.wp_all
import com.accord.hhtransfer.resources.wp_copy_all
import com.accord.hhtransfer.resources.wp_copy_n
import com.accord.hhtransfer.resources.wp_delete
import com.accord.hhtransfer.resources.wp_devices_any
import com.accord.hhtransfer.resources.wp_devices_differs
import com.accord.hhtransfer.resources.wp_devices_label
import com.accord.hhtransfer.resources.wp_devices_missing
import com.accord.hhtransfer.resources.wp_devices_same
import com.accord.hhtransfer.resources.wp_search_n
import com.accord.hhtransfer.resources.wp_selected
import com.accord.hhtransfer.resources.wp_send_all
import com.accord.hhtransfer.resources.wp_send_n
import com.accord.hhtransfer.resources.wp_sort_label
import com.accord.hhtransfer.resources.wp_sort_name_az
import com.accord.hhtransfer.resources.wp_sort_name_za
import com.accord.hhtransfer.resources.wp_sort_newest
import com.accord.hhtransfer.resources.wp_symbol_label
import com.accord.hhtransfer.resources.wp_tick_to_copy
import com.accord.hhtransfer.resources.wp_tick_to_send
import com.accord.hhtransfer.ui.smartnav.common.FormButton
import com.accord.hhtransfer.ui.smartnav.common.FormButtonStyle
import com.accord.hhtransfer.ui.smartnav.common.countOf
import org.jetbrains.compose.resources.stringResource

/**
 * The Waypoints page's list: whose waypoints (this computer's, or a device's, read-only), search and
 * filters, the list with each device's dot, and what to do with those ticked.
 */
@Composable
internal fun WaypointListPanel(
    state: NavigationUiState,
    viewModel: NavigationDataViewModel,
    devices: List<UsbDevice>,
    onFocus: (Waypoint) -> Unit,
    onSend: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val device = devices.firstOrNull { it.id == state.source }
    // The devices this computer's waypoints have been compared with, in the tabs' order.
    val compared = devices.filter { it.id in state.comparisons }
    Column(modifier.background(MaterialTheme.colorScheme.surfaceContainerLowest)) {
        if (devices.isNotEmpty()) SourceTabs(state, devices, state.waypoints.size, { it.waypoints.size }, viewModel::viewSource)
        device?.let { SourceNote(state, it, viewModel) }
        val shown = if (device != null) state.visibleDeviceWaypoints else state.visibleWaypoints
        val total = if (device != null) state.deviceWaypoints.size else state.waypoints.size
        val checked = if (device != null) state.checkedDeviceWaypoints else state.checkedWaypoints
        SearchAndFilters(state, viewModel, total, compared.takeIf { device == null }.orEmpty())
        SelectAllBar(
            total = total,
            shown = shown.size,
            checkedShown = shown.count { it.id in checked },
            onAll = if (device != null) viewModel::checkAllDeviceWaypoints else viewModel::checkAllShown,
            onClear = if (device != null) viewModel::clearDeviceChecked else viewModel::clearChecked,
        )
        Box(Modifier.weight(1f).fillMaxWidth()) {
            val waiting = device != null && state.sourceCopy == null
            if (shown.isEmpty() && !waiting) {
                val none = if (device != null) state.deviceWaypoints.isEmpty() else state.waypoints.isEmpty()
                Text(
                    stringResource(if (none) Res.string.navpage_no_waypoints_yet else Res.string.navpage_no_waypoints_match),
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.align(Alignment.TopCenter).padding(24.dp),
                )
            }
            val editing = (state.editor as? NavigationEditor.EditWaypoint)?.draft?.id
            LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                items(shown, key = { it.id }) { waypoint ->
                    NavListRow(
                        waypoint.name,
                        stringResource(waypoint.category.labelRes),
                        tile = { selected -> WaypointSymbol(waypoint.subCategory, waypoint.category, selected) },
                        selected = if (device != null) waypoint.id == state.selectedDeviceWaypointId else waypoint.id == editing,
                        checked = waypoint.id in checked,
                        dots = if (device != null) emptyList() else compared.mapNotNull { d -> state.comparisons[d.id]?.get(waypoint.id)?.let { d.label to it.match } },
                        onCheck = { if (device != null) viewModel.toggleDeviceWaypointChecked(waypoint.id) else viewModel.toggleWaypointChecked(waypoint.id) },
                    ) {
                        if (device != null) viewModel.selectDeviceWaypoint(waypoint.id) else viewModel.editWaypoint(waypoint.id)
                        onFocus(waypoint)
                    }
                }
            }
        }
        ListFooter(state, viewModel, device, devices, checked.size, onSend)
    }
}

// ---- Search and filters

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SearchAndFilters(state: NavigationUiState, viewModel: NavigationDataViewModel, total: Int, compared: List<UsbDevice>) {
    val line = MaterialTheme.colorScheme.outlineVariant
    Column(
        Modifier.fillMaxWidth()
            .drawBehind { drawLine(line, Offset(0f, size.height - 0.5f), Offset(size.width, size.height - 0.5f), 1.dp.toPx()) }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        SearchBox(state.query, stringResource(Res.string.wp_search_n, total), viewModel::search)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            val sorts = listOf(
                WaypointSort.NameAscending to stringResource(Res.string.wp_sort_name_az),
                WaypointSort.NameDescending to stringResource(Res.string.wp_sort_name_za),
                WaypointSort.Newest to stringResource(Res.string.wp_sort_newest),
            )
            FilterChipMenu(stringResource(Res.string.wp_sort_label, sorts.first { it.first == state.sort }.second), sorts, state.sort, viewModel::sortBy)
            val all = stringResource(Res.string.wp_all)
            val symbols: List<Pair<WaypointCategory?, String>> = listOf<Pair<WaypointCategory?, String>>(null to all) +
                WaypointCategory.entries.map { it to stringResource(it.labelRes) }
            FilterChipMenu(
                stringResource(Res.string.wp_symbol_label, state.categoryFilter?.let { stringResource(it.labelRes) } ?: all),
                symbols,
                state.categoryFilter,
                viewModel::filterCategory,
            )
            if (compared.isNotEmpty()) {
                val filters = listOf(
                    DeviceFilter.Any to stringResource(Res.string.wp_devices_any),
                    DeviceFilter.Differs to stringResource(Res.string.wp_devices_differs),
                    DeviceFilter.Missing to stringResource(Res.string.wp_devices_missing),
                    DeviceFilter.Same to stringResource(Res.string.wp_devices_same),
                )
                FilterChipMenu(stringResource(Res.string.wp_devices_label, filters.first { it.first == state.deviceFilter }.second), filters, state.deviceFilter, viewModel::filterDevices)
            }
        }
        if (compared.isNotEmpty()) Legend(compared)
    }
}

// ---- Footer

/** How many are ticked, then delete and send (this computer) or copy here (a device). */
@Composable
private fun ListFooter(state: NavigationUiState, viewModel: NavigationDataViewModel, device: UsbDevice?, devices: List<UsbDevice>, ticked: Int, onSend: () -> Unit) {
    SelectionFooter(
        when {
            ticked > 0 -> stringResource(Res.string.wp_selected, countOf(Res.plurals.count_waypoint, ticked))
            device != null -> stringResource(Res.string.wp_tick_to_copy)
            else -> stringResource(Res.string.wp_tick_to_send)
        },
        strong = ticked > 0,
        onClear = if (ticked == 0) null else ({ if (device != null) viewModel.clearDeviceChecked() else viewModel.clearChecked() }),
    ) {
        if (device != null) {
            FormButton(
                if (ticked > 0) stringResource(Res.string.wp_copy_n, ticked) else stringResource(Res.string.wp_copy_all),
                { viewModel.copyFromDevice(device) },
                Modifier.fillMaxWidth(),
                icon = Icons.Outlined.Download,
                enabled = state.sourceCopy != null && state.hasDatabase && state.deviceWaypoints.isNotEmpty(),
                busy = state.isBusy,
                style = FormButtonStyle.Dark,
                height = 44.dp,
            )
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FormButton(stringResource(Res.string.wp_delete), viewModel::askDeleteChecked, enabled = state.checkedCount > 0 && !state.isBusy, height = 44.dp)
                FormButton(
                    if (ticked > 0) stringResource(Res.string.wp_send_n, ticked) else stringResource(Res.string.wp_send_all),
                    onSend,
                    Modifier.weight(1f),
                    icon = Icons.Outlined.Upload,
                    enabled = devices.isNotEmpty() && state.hasDatabase && state.waypoints.isNotEmpty() && !state.isBusy && state.editor == null,
                    busy = state.isPushing,
                    style = FormButtonStyle.Dark,
                    height = 44.dp,
                )
            }
        }
    }
}
