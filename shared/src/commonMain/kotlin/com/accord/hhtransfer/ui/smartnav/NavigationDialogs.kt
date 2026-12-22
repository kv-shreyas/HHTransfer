package com.accord.hhtransfer.ui.smartnav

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
import com.accord.hhtransfer.presentation.navigation.NavigationConfirmation
import com.accord.hhtransfer.presentation.navigation.NavigationDataViewModel
import com.accord.hhtransfer.presentation.navigation.NavigationUiState
import com.accord.hhtransfer.ui.components.TooltipIconButton
import com.accord.hhtransfer.ui.theme.HHTheme
import com.accord.hhtransfer.presentation.common.asString

@Composable
internal fun NoDatabase(viewModel: NavigationDataViewModel, targets: List<UsbDevice>) {
    Centered {
        Column(Modifier.widthIn(max = 460.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Tile(Icons.Outlined.Storage, HHTheme.colors.mapsTile, size = 48.dp)
            Text("No SmartNav database on this computer yet", style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
            Muted("No database yet. Start from a phone's, a file, or an empty one.")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PullButton(targets, enabled = true, onPull = viewModel::askPull)
                SecondaryButton("Use a file…", viewModel::importFromDisk, icon = Icons.Outlined.FolderOpen)
                SecondaryButton("Create empty", viewModel::createDatabase, icon = Icons.Outlined.Add)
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
            TooltipIconButton(Icons.Outlined.Close, "Dismiss", onDismiss, tint = tone.content)
        }
    }
}

// ---- Editors

@Composable
internal fun NavigationConfirmationDialog(confirmation: NavigationConfirmation, viewModel: NavigationDataViewModel) {
    when (confirmation) {
        is NavigationConfirmation.DeleteWaypoint -> ConfirmDialog(
            title = "Delete ${confirmation.waypoint.name}?",
            body = when {
                confirmation.removedRoutes.isNotEmpty() -> "It is taken out of its routes. Routes left with fewer than two points are deleted too."
                confirmation.shortenedRoutes.isNotEmpty() -> "It is taken out of its routes, which are re-measured."
                else -> "It isn't in any route."
            },
            details = confirmation.removedRoutes.map { "Route deleted: $it" } + confirmation.shortenedRoutes.map { "Route shortened: $it" },
            confirmLabel = "Delete",
            destructive = true,
            icon = Icons.Outlined.DeleteOutline,
            onResult = viewModel::confirm,
        )
        is NavigationConfirmation.DeleteRoute -> ConfirmDialog(
            title = "Delete ${confirmation.route.name}?",
            body = "Its ${plural(confirmation.route.waypointIds.size, "waypoint")} stay; only the route goes.",
            confirmLabel = "Delete",
            destructive = true,
            icon = Icons.Outlined.DeleteOutline,
            onResult = viewModel::confirm,
        )
        is NavigationConfirmation.DeleteChecked -> ConfirmDialog(
            title = "Delete ${plural(confirmation.count, "item")} from this computer?",
            body = buildString {
                append("They're removed from this computer's database. The phones keep theirs until you push everything to them.")
                if (confirmation.routes.isNotEmpty() && confirmation.waypoints.isEmpty()) append(" The routes' waypoints stay.")
                if (confirmation.removedRoutes.isNotEmpty()) append(" Routes left with fewer than two points are deleted too.")
            },
            details = confirmation.routes.map { "Route: ${it.name}" } + confirmation.waypoints.map { "Waypoint: ${it.name}" } +
                confirmation.removedRoutes.map { "Route deleted (too few points left): $it" } + confirmation.shortenedRoutes.map { "Route shortened: $it" },
            confirmLabel = "Delete ${confirmation.count}",
            destructive = true,
            icon = Icons.Outlined.DeleteOutline,
            onResult = viewModel::confirm,
        )
        is NavigationConfirmation.ReplaceFromDevice -> ConfirmDialog(
            title = "Replace this computer's database?",
            body = "The waypoints and routes here are replaced with those on ${confirmation.device.label}. The current copy is kept in database/backups.",
            confirmLabel = "Copy from phone",
            icon = Icons.Outlined.Download,
            onResult = viewModel::confirm,
        )
        is NavigationConfirmation.PushSelected -> ConfirmDialog(
            title = "Add ${plural(confirmation.waypoints.size + confirmation.routes.size, "item")} to ${plural(confirmation.devices.size, "phone")}?",
            body = "Waypoints and routes with the same name on the phone are updated; the rest are added. Everything else on the phone stays as it is." +
                if (confirmation.broughtAlong.isEmpty()) "" else " The routes' own waypoints go too.",
            details = confirmation.routes.map { "Route: $it" } + confirmation.waypoints.map { "Waypoint: $it" } +
                confirmation.broughtAlong.map { "Waypoint (in a route): $it" },
            confirmLabel = "Push",
            icon = Icons.Outlined.Upload,
            onResult = viewModel::confirm,
        )
        is NavigationConfirmation.PushToDevices -> ConfirmDialog(
            title = "Replace everything on ${plural(confirmation.devices.size, "phone")}?",
            body = "Each phone's waypoints and routes become exactly this computer's. Anything added on a phone since its last copy is lost. " +
                "SmartNav reloads the new database within a few seconds.",
            details = confirmation.devices.map { it.label },
            confirmLabel = "Push",
            icon = Icons.Outlined.Upload,
            onResult = viewModel::confirm,
        )
        // A phone is already transferring: queue the push behind it, or leave it for now.
        is NavigationConfirmation.TransferInProgress -> TransferInProgressDialog(
            busy = confirmation.busy,
            action = "push",
            onClose = { viewModel.confirm(false) },
            onAddToQueue = { viewModel.confirm(true) },
        )
    }
}

// ---- Shared bits
