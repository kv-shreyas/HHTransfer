package com.accord.hhtransfer.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.SwitchLeft
import androidx.compose.material.icons.outlined.SwitchRight
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.accord.hhtransfer.presentation.connection.ConnectionUiState
import com.accord.hhtransfer.presentation.tools.FlashStationUiState
import com.accord.hhtransfer.presentation.tools.toUiText
import com.accord.hhtransfer.presentation.transfer.DeviceTransferActivity
import com.accord.hhtransfer.presentation.common.asString
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.app_dock_left
import com.accord.hhtransfer.resources.app_dock_right
import com.accord.hhtransfer.resources.flash_tooltip_ready
import com.accord.hhtransfer.resources.flash_tooltip_running
import com.accord.hhtransfer.resources.flash_tooltip_unavailable
import com.accord.hhtransfer.ui.dock.DockSide
import com.accord.hhtransfer.ui.dock.SidebarLayout
import com.accord.hhtransfer.ui.theme.SidebarColors
import org.jetbrains.compose.resources.stringResource

/** The sidebar: the icon rail, docked to the left or right edge of the window. */
@Composable
internal fun DockedSidebar(
    layout: SidebarLayout,
    onLayoutChange: (SidebarLayout) -> Unit,
    selected: Destination,
    activeTransfers: Int,
    connection: ConnectionUiState,
    transfersByDevice: Map<String, DeviceTransferActivity>,
    flashStation: FlashStationUiState,
    onOpenFlashStation: () -> Unit,
    onNavigate: (Destination) -> Unit,
    onSelectDevice: (String) -> Unit,
    onConnect: (String) -> Unit,
    onConnectAll: () -> Unit,
    onDisconnect: (String) -> Unit,
) {
    val innerEdge = if (layout.side == DockSide.Left) Alignment.CenterEnd else Alignment.CenterStart
    Box(Modifier.width(SidebarLayout.RAIL_WIDTH_DP.dp).fillMaxHeight()) {
        SidebarRail(
            layout, onLayoutChange, selected, activeTransfers, connection, transfersByDevice, flashStation,
            onOpenFlashStation, onNavigate, onSelectDevice, onConnect, onConnectAll, onDisconnect,
        )
        // A hairline along the inner edge, so the rail ends cleanly against the page.
        Box(Modifier.align(innerEdge).width(1.dp).fillMaxHeight().background(SidebarColors.divider))
    }
}

/** Moves the rail to the other edge of the window. */
@Composable
internal fun DockButton(layout: SidebarLayout, onLayoutChange: (SidebarLayout) -> Unit) {
    val icon = if (layout.side == DockSide.Left) Icons.Outlined.SwitchRight else Icons.Outlined.SwitchLeft
    val description = stringResource(if (layout.side == DockSide.Left) Res.string.app_dock_right else Res.string.app_dock_left)
    SidebarIconButton(icon, description) { onLayoutChange(layout.movedToOtherSide()) }
}

/** A small icon button on the ink, named by a tooltip as well as for screen readers. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SidebarIconButton(icon: ImageVector, description: String, onClick: () -> Unit) {
    TooltipBox(
        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Right),
        tooltip = { PlainTooltip { Text(description) } },
        state = rememberTooltipState(),
    ) {
        IconButton(
            onClick,
            modifier = Modifier.size(32.dp),
            colors = IconButtonDefaults.iconButtonColors(contentColor = SidebarColors.textMuted),
        ) {
            Icon(icon, contentDescription = description, modifier = Modifier.size(18.dp))
        }
    }
}

/** A count on the ink, in the accent: the Transfers badge. */
@Composable
internal fun CountBadge(count: Int, modifier: Modifier = Modifier) {
    Text(
        "$count",
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.SemiBold,
        color = SidebarColors.textStrong,
        modifier = modifier.background(SidebarColors.logo, CircleShape).padding(horizontal = 6.dp, vertical = 1.dp),
    )
}

@Composable
internal fun flashStationTooltip(state: FlashStationUiState): String = when {
    state.isRunning -> stringResource(Res.string.flash_tooltip_running)
    state.unavailableReason != null -> stringResource(Res.string.flash_tooltip_unavailable, state.unavailableReason.toUiText().asString())
    else -> stringResource(Res.string.flash_tooltip_ready)
}
