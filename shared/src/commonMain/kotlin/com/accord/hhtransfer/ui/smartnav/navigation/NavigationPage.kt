package com.accord.hhtransfer.ui.smartnav.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.Apartment
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.LocalHospital
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.SportsSoccer
import androidx.compose.material.icons.outlined.TempleHindu
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.accord.hhtransfer.domain.model.NavRoute
import com.accord.hhtransfer.domain.model.OfflineMapFile
import com.accord.hhtransfer.domain.model.UsbDevice
import com.accord.hhtransfer.domain.model.Waypoint
import com.accord.hhtransfer.domain.model.WaypointCategory
import com.accord.hhtransfer.presentation.common.asString
import com.accord.hhtransfer.presentation.maps.MapViewerUiState
import com.accord.hhtransfer.presentation.maps.MapViewerViewModel
import com.accord.hhtransfer.presentation.navigation.NavigationDataViewModel
import com.accord.hhtransfer.presentation.navigation.NavigationEditor
import com.accord.hhtransfer.presentation.navigation.NavigationTab
import com.accord.hhtransfer.presentation.navigation.NavigationUiState
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.count_route
import com.accord.hhtransfer.resources.count_waypoint
import com.accord.hhtransfer.resources.navpage_copy_from_device
import com.accord.hhtransfer.resources.navpage_opening_database
import com.accord.hhtransfer.resources.wp_on_this_computer
import com.accord.hhtransfer.ui.navigation.BackHandler
import com.accord.hhtransfer.ui.smartnav.common.BandSummary
import com.accord.hhtransfer.ui.smartnav.common.InfoCallout
import com.accord.hhtransfer.ui.smartnav.common.Muted
import com.accord.hhtransfer.ui.smartnav.common.SecondaryButton
import com.accord.hhtransfer.ui.smartnav.common.countOf
import com.accord.hhtransfer.ui.smartnav.map.BlankMap
import com.accord.hhtransfer.ui.smartnav.map.MapFocus
import com.accord.hhtransfer.ui.theme.HHTheme
import org.jetbrains.compose.resources.stringResource

/**
 * Create, edit and delete SmartNav waypoints and routes on a map, in the work directory's master
 * smartnav.db, and send them to the devices. Waypoints: whose waypoints (this computer's or a device's,
 * read-only) in a list, the map, and the waypoint open beside it. Routes: their list, the map and the
 * route being edited.
 */
@Composable
internal fun NavigationPage(
    state: NavigationUiState,
    viewModel: NavigationDataViewModel,
    devices: List<UsbDevice>,
    targets: List<UsbDevice>,
    maps: List<OfflineMapFile>,
    viewer: MapViewerUiState,
    mapViewer: MapViewerViewModel,
    modifier: Modifier = Modifier,
) {
    state.confirmation?.let { NavigationConfirmationDialog(it, viewModel) }
    // Back closes the waypoint or route being edited, as its Close button does.
    BackHandler(state.editor != null) { viewModel.closeEditor() }
    // A device unplugged is no longer viewed or compared with.
    LaunchedEffect(devices) { viewModel.keepDevices(devices.map { it.id }.toSet()) }
    // Moves the map to what was picked in a list; clicks on the map itself don't move it.
    var focus by remember { mutableStateOf<MapFocus?>(null) }
    var addMode by remember { mutableStateOf(false) }
    var sending by remember { mutableStateOf(false) }
    val focusOn: (Waypoint) -> Unit = { focus = MapFocus(point = it.point, minZoom = 13.0) }
    val focusOnRoute: (NavRoute, Boolean) -> Unit = { route, fromDevice ->
        val data = if (fromDevice) state.sourceCopy?.navigation?.data else state.data
        BlankMap.areaAround(data?.pointsOf(route).orEmpty().map { it.point }, margin = 0.25)?.let { focus = MapFocus(area = it) }
    }
    val waypoints = state.tab == NavigationTab.Waypoints
    val sourceDevice = devices.firstOrNull { it.id == state.source }

    BoxWithConstraints(modifier.fillMaxSize()) {
        // The design's 440 dp list and 380 dp panel, narrower when the window is.
        val roomy = maxWidth >= 1280.dp
        Row(Modifier.fillMaxSize()) {
            if (waypoints) {
                WaypointListPanel(state, viewModel, devices, focusOn, onSend = { sending = true }, modifier = Modifier.width(if (roomy) 440.dp else 360.dp).fillMaxHeight())
            } else {
                RouteListPanel(state, viewModel, devices, focusOnRoute, onSend = { sending = true }, modifier = Modifier.width(if (roomy) 440.dp else 360.dp).fillMaxHeight())
            }
            VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Box(Modifier.weight(1f).fillMaxHeight().background(MaterialTheme.colorScheme.surfaceContainer)) {
                when {
                    state.isLoading && state.data == null -> Centered { Muted(stringResource(Res.string.navpage_opening_database)) }
                    !state.hasDatabase && state.error == null -> NoDatabase(viewModel, targets)
                    state.data == null -> Centered { InfoCallout(state.error?.asString().orEmpty(), tone = HHTheme.colors.danger, icon = Icons.Outlined.ErrorOutline) }
                    else -> NavigationMap(state, viewModel, maps, viewer, mapViewer, focus, addMode, onAddMode = { addMode = it })
                }
                Banner(state, viewModel::dismissMessage, Modifier.align(Alignment.BottomCenter).padding(bottom = 52.dp))
                if (state.isBusy) LinearProgressIndicator(Modifier.fillMaxWidth().height(2.dp).align(Alignment.TopCenter))
            }
            val panel = Modifier.width(if (roomy) 380.dp else 340.dp).fillMaxHeight()
            val editor = state.editor
            val deviceWaypoint = state.selectedDeviceWaypoint.takeIf { waypoints }
            val deviceRoute = state.selectedDeviceRoute.takeIf { !waypoints }
            val deviceData = state.sourceCopy?.navigation?.data
            when {
                editor is NavigationEditor.EditWaypoint -> {
                    VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    WaypointEditPanel(editor.draft, state, viewModel, devices, panel)
                }
                editor is NavigationEditor.EditRoute -> {
                    VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    RouteEditPanel(editor.draft, state, viewModel, devices, Modifier.width(if (roomy) 400.dp else 360.dp).fillMaxHeight())
                }
                deviceWaypoint != null && sourceDevice != null -> {
                    VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    DeviceWaypointPanel(deviceWaypoint, sourceDevice, state, viewModel, panel)
                }
                deviceRoute != null && sourceDevice != null && deviceData != null -> {
                    VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    DeviceRoutePanel(deviceRoute, deviceData, sourceDevice, state, viewModel, Modifier.width(if (roomy) 400.dp else 360.dp).fillMaxHeight())
                }
            }
        }
    }
    if (sending) SendWaypointsDialog(state, viewModel, devices, targets, onDismiss = { sending = false })
}

/** What the Waypoints page's band says: how many waypoints (or routes) this computer has. */
@Composable
internal fun NavigationSummary(state: NavigationUiState, tab: NavigationTab) {
    val count = if (tab == NavigationTab.Waypoints) state.waypoints.size else state.routes.size
    val text = countOf(if (tab == NavigationTab.Waypoints) Res.plurals.count_waypoint else Res.plurals.count_route, count)
    BandSummary(stringResource(Res.string.wp_on_this_computer, text), count.toString())
}

// ---- Left panel

@Composable
internal fun PullButton(targets: List<UsbDevice>, enabled: Boolean, onPull: (UsbDevice) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        SecondaryButton(
            stringResource(Res.string.navpage_copy_from_device),
            { if (targets.size == 1) onPull(targets.single()) else open = true },
            enabled = enabled && targets.isNotEmpty(),
            icon = Icons.Outlined.Download,
        )
        DropdownMenu(open, onDismissRequest = { open = false }) {
            targets.forEach { device ->
                DropdownMenuItem(text = { Text(device.label) }, onClick = { open = false; onPull(device) })
            }
        }
    }
}

// ---- Map

internal const val WAYPOINT = "wp:"

internal const val NEW_STOP = "new:"

/** A device's waypoint on the map, while its tab is open. */
internal const val DEVICE = "dev:"

internal const val DRAFT = "draft"

/** Beyond this many waypoints, names are only shown for the one being edited, to keep the map readable. */
internal const val LABEL_LIMIT = 80

/** SmartNav's distance: metres up to a kilometre, then kilometres. */
/** The unit a route's total distance is shown in. */
internal const val DISTANCE_UNIT = "km"

/** A route's total distance with its unit: 0.45 km, 7.82 km, 12.4 km. */
internal fun distance(meters: Double): String = "${distanceValue(meters)} $DISTANCE_UNIT"

/**
 * A route's total distance in km, without the unit: to 0.01 km under 10 km (0.45, 7.82), then to
 * 0.1 km (12.4). Rounded, and written with a point whatever the locale, as SmartNav shows it.
 */
internal fun distanceValue(meters: Double): String {
    val km = meters.coerceAtLeast(0.0) / 1000
    // Decided after rounding, so 9,999 m reads 10.0 rather than 10.00.
    val hundredths = kotlin.math.round(km * 100).toLong()
    return if (hundredths < 1000) {
        "${hundredths / 100}.${(hundredths % 100).toString().padStart(2, '0')}"
    } else {
        val tenths = kotlin.math.round(km * 10).toLong()
        "${tenths / 10}.${tenths % 10}"
    }
}

/** One colour per SmartNav category, so markers can be told apart at a glance. */
internal val WaypointCategory.color: Color
    get() = when (this) {
        WaypointCategory.Building -> Color(0xFF2453C4)
        WaypointCategory.Civic -> Color(0xFF0E7490)
        WaypointCategory.Education -> Color(0xFF6D28D9)
        WaypointCategory.Emergency -> Color(0xFFB42318)
        WaypointCategory.Food -> Color(0xFFB54708)
        WaypointCategory.Sports -> Color(0xFF067647)
        WaypointCategory.Others -> Color(0xFF475467)
        WaypointCategory.Worship -> Color(0xFFC11574)
    }

internal val WaypointCategory.icon: ImageVector
    get() = when (this) {
        WaypointCategory.Building -> Icons.Outlined.Apartment
        WaypointCategory.Civic -> Icons.Outlined.AccountBalance
        WaypointCategory.Education -> Icons.Outlined.School
        WaypointCategory.Emergency -> Icons.Outlined.LocalHospital
        WaypointCategory.Food -> Icons.Outlined.Restaurant
        WaypointCategory.Sports -> Icons.Outlined.SportsSoccer
        WaypointCategory.Others -> Icons.Outlined.PushPin
        WaypointCategory.Worship -> Icons.Outlined.TempleHindu
    }
