package com.accord.hhtransfer.ui.smartnav.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.Apartment
import androidx.compose.material.icons.outlined.CheckCircle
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
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.accord.hhtransfer.domain.model.NavRoute
import com.accord.hhtransfer.domain.model.OfflineMapFile
import com.accord.hhtransfer.domain.model.UsbDevice
import com.accord.hhtransfer.domain.model.Waypoint
import com.accord.hhtransfer.domain.model.WaypointCategory
import com.accord.hhtransfer.presentation.common.asString
import com.accord.hhtransfer.presentation.maps.MapViewerUiState
import com.accord.hhtransfer.presentation.maps.MapViewerViewModel
import com.accord.hhtransfer.presentation.navigation.DeviceSync
import com.accord.hhtransfer.presentation.navigation.NavigationDataViewModel
import com.accord.hhtransfer.presentation.navigation.NavigationEditor
import com.accord.hhtransfer.presentation.navigation.NavigationUiState
import com.accord.hhtransfer.presentation.port.DisplayFormatter
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.navpage_copy_from_phone
import com.accord.hhtransfer.resources.navpage_failed
import com.accord.hhtransfer.resources.navpage_no_target_phones_connect_phones
import com.accord.hhtransfer.resources.navpage_not_pushed
import com.accord.hhtransfer.resources.navpage_only_ticked_items_pushed_rest
import com.accord.hhtransfer.resources.navpage_opening_database
import com.accord.hhtransfer.resources.navpage_push_2
import com.accord.hhtransfer.resources.navpage_push_all
import com.accord.hhtransfer.resources.navpage_pushed
import com.accord.hhtransfer.resources.navpage_pushing
import com.accord.hhtransfer.resources.navpage_save_close_editor_before_pushing
import com.accord.hhtransfer.resources.navpage_target_phones
import com.accord.hhtransfer.ui.navigation.BackHandler
import com.accord.hhtransfer.ui.smartnav.common.Eyebrow
import com.accord.hhtransfer.ui.smartnav.common.InfoCallout
import com.accord.hhtransfer.ui.smartnav.common.Muted
import com.accord.hhtransfer.ui.smartnav.common.Pill
import com.accord.hhtransfer.ui.smartnav.common.PrimaryButton
import com.accord.hhtransfer.ui.smartnav.common.SecondaryButton
import com.accord.hhtransfer.ui.smartnav.map.BlankMap
import com.accord.hhtransfer.ui.smartnav.map.MapFocus
import com.accord.hhtransfer.ui.theme.HHTheme
import org.jetbrains.compose.resources.stringResource

/**
 * Create, edit and delete SmartNav waypoints and routes on a map, in the work directory's master
 * smartnav.db, then push it to the target phones. Laid out like Map preview: list, map, editor.
 */
@Composable
internal fun NavigationPage(
    state: NavigationUiState,
    viewModel: NavigationDataViewModel,
    targets: List<UsbDevice>,
    maps: List<OfflineMapFile>,
    viewer: MapViewerUiState,
    mapViewer: MapViewerViewModel,
    formatter: DisplayFormatter,
    modifier: Modifier = Modifier,
) {
    state.confirmation?.let { NavigationConfirmationDialog(it, viewModel) }
    // Back closes the waypoint or route being edited, as its Close button does.
    BackHandler(state.editor != null) { viewModel.closeEditor() }
    // Moves the map to what was picked in a list; clicks on the map itself don't move it.
    var focus by remember { mutableStateOf<MapFocus?>(null) }
    val focusOn: (Waypoint) -> Unit = { focus = MapFocus(point = it.point, minZoom = 13.0) }
    val focusOnRoute: (NavRoute) -> Unit = { route ->
        BlankMap.areaAround(state.data?.pointsOf(route).orEmpty().map { it.point }, margin = 0.25)?.let { focus = MapFocus(area = it) }
    }

    Row(modifier.fillMaxSize()) {
        ListPanel(state, viewModel, targets, formatter, focusOn, focusOnRoute, Modifier.width(340.dp).fillMaxHeight())
        VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Box(Modifier.weight(1f).fillMaxHeight().background(MaterialTheme.colorScheme.surfaceContainer)) {
            when {
                state.isLoading && state.data == null -> Centered { Muted(stringResource(Res.string.navpage_opening_database)) }
                !state.hasDatabase && state.error == null -> NoDatabase(viewModel, targets)
                state.data == null -> Centered { InfoCallout(state.error?.asString().orEmpty(), tone = HHTheme.colors.danger, icon = Icons.Outlined.ErrorOutline) }
                else -> NavigationMap(state, viewModel, maps, viewer, mapViewer, focus)
            }
            Banner(state, viewModel::dismissMessage, Modifier.align(Alignment.BottomCenter).padding(bottom = 52.dp))
            if (state.isBusy) LinearProgressIndicator(Modifier.fillMaxWidth().height(2.dp).align(Alignment.TopCenter))
        }
        state.editor?.let { editor ->
            VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Column(Modifier.width(360.dp).fillMaxHeight().background(MaterialTheme.colorScheme.surfaceContainerLowest)) {
                when (editor) {
                    is NavigationEditor.EditWaypoint -> WaypointEditor(editor.draft, state, viewModel)
                    is NavigationEditor.EditRoute -> RouteEditor(editor.draft, state, viewModel)
                }
            }
        }
    }
}

// ---- Left panel

/** The target phones, how each push went, and the two ways data moves: from a phone, or to all of them. */
@Composable
internal fun SyncPanel(state: NavigationUiState, viewModel: NavigationDataViewModel, targets: List<UsbDevice>, formatter: DisplayFormatter) {
    Column(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainerLow).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Eyebrow(stringResource(Res.string.navpage_target_phones))
        if (targets.isEmpty()) {
            Muted(stringResource(Res.string.navpage_no_target_phones_connect_phones))
        }
        targets.forEach { device ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(device.label, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                when (val sync = state.sync[device.id]) {
                    null -> Pill(stringResource(Res.string.navpage_not_pushed), HHTheme.colors.neutral)
                    DeviceSync.Pushing -> Pill(stringResource(Res.string.navpage_pushing), HHTheme.colors.info)
                    is DeviceSync.Pushed -> Pill(stringResource(Res.string.navpage_pushed, formatter.date(sync.atEpochMs).substringAfter(' ')), HHTheme.colors.success, icon = Icons.Outlined.CheckCircle)
                    is DeviceSync.Failed -> Pill(stringResource(Res.string.navpage_failed), HHTheme.colors.danger)
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            PullButton(targets, enabled = !state.isBusy && !state.isPushing, onPull = viewModel::askPull)
            Spacer(Modifier.weight(1f))
            val selective = state.checkedCount > 0
            PrimaryButton(
                when {
                    // Short enough for one line in the panel; the bar above the list says what is ticked.
                    selective -> stringResource(Res.string.navpage_push_2, state.checkedCount)
                    else -> stringResource(Res.string.navpage_push_all)
                },
                { if (selective) viewModel.askPushSelected(targets) else viewModel.askPush(targets) },
                enabled = targets.isNotEmpty() && state.hasDatabase && !state.isBusy && state.editor == null,
                icon = Icons.Outlined.Upload,
                busy = state.isPushing,
            )
        }
        when {
            state.editor != null -> Muted(stringResource(Res.string.navpage_save_close_editor_before_pushing))
            state.checkedCount > 0 -> Muted(stringResource(Res.string.navpage_only_ticked_items_pushed_rest))
        }
    }
}

@Composable
internal fun PullButton(targets: List<UsbDevice>, enabled: Boolean, onPull: (UsbDevice) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        SecondaryButton(
            stringResource(Res.string.navpage_copy_from_phone),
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

internal const val DRAFT = "draft"

/** Beyond this many waypoints, names are only shown for the one being edited, to keep the map readable. */
internal const val LABEL_LIMIT = 80

/** SmartNav's distance: metres up to a kilometre, then kilometres. */
internal fun distance(meters: Double): String = when {
    meters < 1000 -> "${meters.toLong()} m"
    else -> {
        val tenths = (meters / 100).toLong()
        "${tenths / 10}.${tenths % 10} km"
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
