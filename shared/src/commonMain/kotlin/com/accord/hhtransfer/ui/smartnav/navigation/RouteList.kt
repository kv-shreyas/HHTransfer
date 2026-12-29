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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Route
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.accord.hhtransfer.domain.model.NavRoute
import com.accord.hhtransfer.domain.model.UsbDevice
import com.accord.hhtransfer.presentation.navigation.DeviceFilter
import com.accord.hhtransfer.presentation.navigation.NavigationDataViewModel
import com.accord.hhtransfer.presentation.navigation.NavigationEditor
import com.accord.hhtransfer.presentation.navigation.NavigationUiState
import com.accord.hhtransfer.presentation.navigation.RouteDistance
import com.accord.hhtransfer.presentation.navigation.RouteSort
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.count_point
import com.accord.hhtransfer.resources.count_route
import com.accord.hhtransfer.resources.navpage_no_routes_match
import com.accord.hhtransfer.resources.navpage_no_routes_yet
import com.accord.hhtransfer.resources.rt_copy_all
import com.accord.hhtransfer.resources.rt_copy_n
import com.accord.hhtransfer.resources.rt_distance_5_20
import com.accord.hhtransfer.resources.rt_distance_over_20
import com.accord.hhtransfer.resources.rt_distance_under_5
import com.accord.hhtransfer.resources.rt_search_n
import com.accord.hhtransfer.resources.rt_sort_farthest
import com.accord.hhtransfer.resources.rt_sort_most_points
import com.accord.hhtransfer.resources.rt_tick_to_copy
import com.accord.hhtransfer.resources.rt_tick_to_send
import com.accord.hhtransfer.resources.rt_total_distance_label
import com.accord.hhtransfer.resources.wp_delete
import com.accord.hhtransfer.resources.wp_devices_any
import com.accord.hhtransfer.resources.wp_devices_differs
import com.accord.hhtransfer.resources.wp_devices_label
import com.accord.hhtransfer.resources.wp_devices_missing
import com.accord.hhtransfer.resources.wp_devices_same
import com.accord.hhtransfer.resources.wp_selected
import com.accord.hhtransfer.resources.wp_send_all
import com.accord.hhtransfer.resources.wp_send_n
import com.accord.hhtransfer.resources.wp_sort_label
import com.accord.hhtransfer.resources.wp_sort_name_az
import com.accord.hhtransfer.resources.wp_sort_name_za
import com.accord.hhtransfer.ui.smartnav.common.FormButton
import com.accord.hhtransfer.ui.smartnav.common.FormButtonStyle
import com.accord.hhtransfer.ui.smartnav.common.countOf
import org.jetbrains.compose.resources.stringResource

/**
 * The Routes tab's list: whose routes (this computer's, or a device's, read-only), search and filters,
 * the routes with each device's dot, and what to do with those ticked.
 */
@Composable
internal fun RouteListPanel(
    state: NavigationUiState,
    viewModel: NavigationDataViewModel,
    devices: List<UsbDevice>,
    onFocus: (NavRoute, fromDevice: Boolean) -> Unit,
    onSend: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val device = devices.firstOrNull { it.id == state.source }
    val compared = devices.filter { it.id in state.routeComparisons }
    Column(modifier.background(MaterialTheme.colorScheme.surfaceContainerLowest)) {
        if (devices.isNotEmpty()) SourceTabs(state, devices, state.routes.size, { it.routes.size }, viewModel::viewSource)
        device?.let { SourceNote(state, it, viewModel) }
        val shown = if (device != null) state.visibleDeviceRoutes else state.visibleRoutes
        val total = if (device != null) state.deviceRoutes.size else state.routes.size
        val checked = if (device != null) state.checkedDeviceRoutes else state.checkedRoutes
        RouteFilters(state, viewModel, total, compared.takeIf { device == null }.orEmpty())
        SelectAllBar(
            total = total,
            shown = shown.size,
            checkedShown = shown.count { it.id in checked },
            onAll = if (device != null) viewModel::checkAllDeviceRoutes else viewModel::checkAllShown,
            onClear = if (device != null) viewModel::clearDeviceRoutesChecked else viewModel::clearChecked,
        )
        Box(Modifier.weight(1f).fillMaxWidth()) {
            val waiting = device != null && state.sourceCopy == null
            if (shown.isEmpty() && !waiting) {
                val none = if (device != null) state.deviceRoutes.isEmpty() else state.routes.isEmpty()
                Text(
                    stringResource(if (none) Res.string.navpage_no_routes_yet else Res.string.navpage_no_routes_match),
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.align(Alignment.TopCenter).padding(24.dp),
                )
            }
            val editing = (state.editor as? NavigationEditor.EditRoute)?.draft?.id
            LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                items(shown, key = { it.id }) { route ->
                    NavListRow(
                        route.name,
                        "${countOf(Res.plurals.count_point, route.waypointIds.size)} · ${distance(route.distanceMeters)}",
                        tile = { selected -> RouteTile(selected) },
                        selected = if (device != null) route.id == state.selectedDeviceRouteId else route.id == editing,
                        checked = route.id in checked,
                        dots = if (device != null) emptyList() else compared.mapNotNull { d -> state.routeComparisons[d.id]?.get(route.id)?.let { d.label to it.match } },
                        onCheck = { if (device != null) viewModel.toggleDeviceRouteChecked(route.id) else viewModel.toggleRouteChecked(route.id) },
                    ) {
                        if (device != null) viewModel.selectDeviceRoute(route.id) else viewModel.editRoute(route.id)
                        onFocus(route, device != null)
                    }
                }
            }
        }
        RouteFooter(state, viewModel, device, devices, checked.size, onSend)
    }
}

/** The route sign on a neutral tile, white on a selected row. */
@Composable
internal fun RouteTile(selected: Boolean) {
    val colors = MaterialTheme.colorScheme
    Box(
        Modifier.size(32.dp).background(if (selected) colors.surfaceContainerLowest else colors.surfaceContainer, RoundedCornerShape(10.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(Icons.Outlined.Route, contentDescription = null, tint = colors.secondary, modifier = Modifier.size(16.dp))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RouteFilters(state: NavigationUiState, viewModel: NavigationDataViewModel, total: Int, compared: List<UsbDevice>) {
    val line = MaterialTheme.colorScheme.outlineVariant
    Column(
        Modifier.fillMaxWidth()
            .drawBehind { drawLine(line, Offset(0f, size.height - 0.5f), Offset(size.width, size.height - 0.5f), 1.dp.toPx()) }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        SearchBox(state.query, stringResource(Res.string.rt_search_n, total), viewModel::search)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            val sorts = listOf(
                RouteSort.NameAscending to stringResource(Res.string.wp_sort_name_az),
                RouteSort.NameDescending to stringResource(Res.string.wp_sort_name_za),
                RouteSort.MostPoints to stringResource(Res.string.rt_sort_most_points),
                RouteSort.Farthest to stringResource(Res.string.rt_sort_farthest),
            )
            FilterChipMenu(stringResource(Res.string.wp_sort_label, sorts.first { it.first == state.routeSort }.second), sorts, state.routeSort, viewModel::sortRoutesBy)
            val distances = listOf(
                RouteDistance.Any to stringResource(Res.string.wp_devices_any),
                RouteDistance.Under5Km to stringResource(Res.string.rt_distance_under_5),
                RouteDistance.From5To20Km to stringResource(Res.string.rt_distance_5_20),
                RouteDistance.Over20Km to stringResource(Res.string.rt_distance_over_20),
            )
            FilterChipMenu(stringResource(Res.string.rt_total_distance_label, distances.first { it.first == state.routeDistance }.second), distances, state.routeDistance, viewModel::filterRouteDistance)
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

/** How many are ticked, then delete and send (this computer) or copy here with their waypoints (a device). */
@Composable
private fun RouteFooter(state: NavigationUiState, viewModel: NavigationDataViewModel, device: UsbDevice?, devices: List<UsbDevice>, ticked: Int, onSend: () -> Unit) {
    SelectionFooter(
        when {
            ticked > 0 -> stringResource(Res.string.wp_selected, countOf(Res.plurals.count_route, ticked))
            device != null -> stringResource(Res.string.rt_tick_to_copy)
            else -> stringResource(Res.string.rt_tick_to_send)
        },
        strong = ticked > 0,
        onClear = if (ticked == 0) null else ({ if (device != null) viewModel.clearDeviceRoutesChecked() else viewModel.clearChecked() }),
    ) {
        if (device != null) {
            FormButton(
                if (ticked > 0) stringResource(Res.string.rt_copy_n, countOf(Res.plurals.count_route, ticked)) else stringResource(Res.string.rt_copy_all),
                { viewModel.copyRoutesFromDevice(device) },
                Modifier.fillMaxWidth(),
                icon = Icons.Outlined.Download,
                enabled = state.sourceCopy != null && state.hasDatabase && state.deviceRoutes.isNotEmpty(),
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
                    enabled = devices.isNotEmpty() && state.hasDatabase && state.routes.isNotEmpty() && !state.isBusy && state.editor == null,
                    busy = state.isPushing,
                    style = FormButtonStyle.Dark,
                    height = 44.dp,
                )
            }
        }
    }
}
