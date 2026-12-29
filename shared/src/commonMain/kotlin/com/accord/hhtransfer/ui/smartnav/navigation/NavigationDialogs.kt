package com.accord.hhtransfer.ui.smartnav.navigation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Route
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.accord.hhtransfer.domain.model.UsbDevice
import com.accord.hhtransfer.domain.model.Waypoint
import com.accord.hhtransfer.presentation.common.asString
import com.accord.hhtransfer.presentation.navigation.NavigationConfirmation
import com.accord.hhtransfer.presentation.navigation.NavigationDataViewModel
import com.accord.hhtransfer.presentation.navigation.NavigationUiState
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.common_dismiss
import com.accord.hhtransfer.resources.count_item
import com.accord.hhtransfer.resources.count_device
import com.accord.hhtransfer.resources.count_waypoint
import com.accord.hhtransfer.resources.navpage_add
import com.accord.hhtransfer.resources.navpage_copy_from_device
import com.accord.hhtransfer.resources.navpage_create_empty
import com.accord.hhtransfer.resources.navpage_delete
import com.accord.hhtransfer.resources.navpage_delete_2
import com.accord.hhtransfer.resources.navpage_delete_3
import com.accord.hhtransfer.resources.navpage_delete_from_computer
import com.accord.hhtransfer.resources.navpage_each_devices_waypoints_routes_become
import com.accord.hhtransfer.resources.navpage_isnt_any_route
import com.accord.hhtransfer.resources.navpage_no_database_yet_start_from
import com.accord.hhtransfer.resources.navpage_no_smartnav_database_computer_yet
import com.accord.hhtransfer.resources.navpage_push
import com.accord.hhtransfer.resources.navpage_replace_computers_database
import com.accord.hhtransfer.resources.navpage_replace_everything
import com.accord.hhtransfer.resources.navpage_route
import com.accord.hhtransfer.resources.navpage_route_deleted
import com.accord.hhtransfer.resources.navpage_route_deleted_too_few_points
import com.accord.hhtransfer.resources.navpage_route_shortened
import com.accord.hhtransfer.resources.navpage_routes_left_fewer_than_two
import com.accord.hhtransfer.resources.navpage_routes_own_waypoints_go_too
import com.accord.hhtransfer.resources.navpage_routes_waypoints_stay
import com.accord.hhtransfer.resources.navpage_stay_only_route_goes
import com.accord.hhtransfer.resources.navpage_taken_out_routes_routes_left
import com.accord.hhtransfer.resources.navpage_taken_out_routes_which_re
import com.accord.hhtransfer.resources.navpage_theyre_removed_from_computers_database
import com.accord.hhtransfer.resources.navpage_use_file
import com.accord.hhtransfer.resources.navpage_waypoint
import com.accord.hhtransfer.resources.navpage_waypoint_route
import com.accord.hhtransfer.resources.navpage_waypoints_routes_here_replaced_those
import com.accord.hhtransfer.resources.navpage_waypoints_routes_same_name_device
import com.accord.hhtransfer.ui.components.TooltipIconButton
import com.accord.hhtransfer.ui.smartnav.common.ConfirmDialog
import com.accord.hhtransfer.ui.smartnav.common.Muted
import com.accord.hhtransfer.ui.smartnav.common.SecondaryButton
import com.accord.hhtransfer.ui.smartnav.common.Tile
import com.accord.hhtransfer.ui.smartnav.common.TransferInProgressDialog
import com.accord.hhtransfer.ui.smartnav.common.countOf
import com.accord.hhtransfer.ui.theme.HHTheme
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun NoDatabase(viewModel: NavigationDataViewModel, targets: List<UsbDevice>) {
    Centered {
        Column(Modifier.widthIn(max = 460.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Tile(Icons.Outlined.Storage, HHTheme.colors.mapsTile, size = 48.dp)
            Text(stringResource(Res.string.navpage_no_smartnav_database_computer_yet), style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
            Muted(stringResource(Res.string.navpage_no_database_yet_start_from))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PullButton(targets, enabled = true, onPull = viewModel::askPull)
                SecondaryButton(stringResource(Res.string.navpage_use_file), viewModel::importFromDisk, icon = Icons.Outlined.FolderOpen)
                SecondaryButton(stringResource(Res.string.navpage_create_empty), viewModel::createDatabase, icon = Icons.Outlined.Add)
            }
        }
    }
}

@Composable
internal fun Centered(content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) { content() }
}

@Composable
internal fun Banner(state: NavigationUiState, onDismiss: () -> Unit, modifier: Modifier) {
    val (text, tone) = when {
        state.error != null && state.data != null -> state.error.asString() to HHTheme.colors.danger
        state.message != null -> state.message.asString() to HHTheme.colors.success
        else -> return
    }
    Surface(modifier.widthIn(max = 640.dp), shape = MaterialTheme.shapes.small, color = tone.container, shadowElevation = 4.dp) {
        Row(Modifier.padding(start = 14.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(text, style = MaterialTheme.typography.bodyMedium, color = tone.content, modifier = Modifier.weight(1f, fill = false).padding(vertical = 10.dp))
            TooltipIconButton(Icons.Outlined.Close, stringResource(Res.string.common_dismiss), onDismiss, tint = tone.content)
        }
    }
}

// ---- Editors

@Composable
internal fun NavigationConfirmationDialog(confirmation: NavigationConfirmation, viewModel: NavigationDataViewModel) {
    when (confirmation) {
        is NavigationConfirmation.DeleteWaypoint -> ConfirmDialog(
            title = stringResource(Res.string.navpage_delete, confirmation.waypoint.name),
            body = when {
                confirmation.removedRoutes.isNotEmpty() -> stringResource(Res.string.navpage_taken_out_routes_routes_left)
                confirmation.shortenedRoutes.isNotEmpty() -> stringResource(Res.string.navpage_taken_out_routes_which_re)
                else -> stringResource(Res.string.navpage_isnt_any_route)
            },
            details = confirmation.removedRoutes.map { stringResource(Res.string.navpage_route_deleted, it) } + confirmation.shortenedRoutes.map { stringResource(Res.string.navpage_route_shortened, it) },
            confirmLabel = stringResource(Res.string.navpage_delete_2),
            destructive = true,
            icon = Icons.Outlined.DeleteOutline,
            onResult = viewModel::confirm,
        )
        is NavigationConfirmation.DeleteRoute -> ConfirmDialog(
            title = stringResource(Res.string.navpage_delete, confirmation.route.name),
            body = stringResource(Res.string.navpage_stay_only_route_goes, countOf(Res.plurals.count_waypoint, confirmation.route.waypointIds.size)),
            confirmLabel = stringResource(Res.string.navpage_delete_2),
            destructive = true,
            icon = Icons.Outlined.DeleteOutline,
            onResult = viewModel::confirm,
        )
        is NavigationConfirmation.DeleteChecked -> ConfirmDialog(
            title = stringResource(Res.string.navpage_delete_from_computer, countOf(Res.plurals.count_item, confirmation.count)),
            body = buildString {
                append(stringResource(Res.string.navpage_theyre_removed_from_computers_database))
                if (confirmation.routes.isNotEmpty() && confirmation.waypoints.isEmpty()) append(" " + stringResource(Res.string.navpage_routes_waypoints_stay))
                if (confirmation.removedRoutes.isNotEmpty()) append(" " + stringResource(Res.string.navpage_routes_left_fewer_than_two))
            },
            details = confirmation.routes.map { stringResource(Res.string.navpage_route, it.name) } + confirmation.waypoints.map { stringResource(Res.string.navpage_waypoint, it.name) } +
                confirmation.removedRoutes.map { stringResource(Res.string.navpage_route_deleted_too_few_points, it) } + confirmation.shortenedRoutes.map { stringResource(Res.string.navpage_route_shortened, it) },
            confirmLabel = stringResource(Res.string.navpage_delete_3, confirmation.count),
            destructive = true,
            icon = Icons.Outlined.DeleteOutline,
            onResult = viewModel::confirm,
        )
        is NavigationConfirmation.ReplaceFromDevice -> ConfirmDialog(
            title = stringResource(Res.string.navpage_replace_computers_database),
            body = stringResource(Res.string.navpage_waypoints_routes_here_replaced_those, confirmation.device.label),
            confirmLabel = stringResource(Res.string.navpage_copy_from_device),
            icon = Icons.Outlined.Download,
            onResult = viewModel::confirm,
        )
        is NavigationConfirmation.PushSelected -> ConfirmDialog(
            title = stringResource(Res.string.navpage_add, countOf(Res.plurals.count_item, confirmation.waypoints.size + confirmation.routes.size), countOf(Res.plurals.count_device, confirmation.devices.size)),
            body = stringResource(Res.string.navpage_waypoints_routes_same_name_device) +
                if (confirmation.broughtAlong.isEmpty()) "" else " " + stringResource(Res.string.navpage_routes_own_waypoints_go_too),
            details = confirmation.routes.map { stringResource(Res.string.navpage_route, it) } + confirmation.waypoints.map { stringResource(Res.string.navpage_waypoint, it) } +
                confirmation.broughtAlong.map { stringResource(Res.string.navpage_waypoint_route, it) },
            confirmLabel = stringResource(Res.string.navpage_push),
            icon = Icons.Outlined.Upload,
            onResult = viewModel::confirm,
        )
        is NavigationConfirmation.PushToDevices -> ConfirmDialog(
            title = stringResource(Res.string.navpage_replace_everything, countOf(Res.plurals.count_device, confirmation.devices.size)),
            body = stringResource(Res.string.navpage_each_devices_waypoints_routes_become),
            details = confirmation.devices.map { it.label },
            confirmLabel = stringResource(Res.string.navpage_push),
            icon = Icons.Outlined.Upload,
            onResult = viewModel::confirm,
        )
        // A device is already transferring: queue the push behind it, or leave it for now.
        is NavigationConfirmation.TransferInProgress -> TransferInProgressDialog(
            busy = confirmation.busy,
            action = "push",
            onClose = { viewModel.confirm(false) },
            onAddToQueue = { viewModel.confirm(true) },
        )
    }
}

// ---- Shared bits
