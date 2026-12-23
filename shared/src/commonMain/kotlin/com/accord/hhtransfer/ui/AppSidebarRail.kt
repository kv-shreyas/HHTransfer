package com.accord.hhtransfer.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.InstallDesktop
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.getValue
import androidx.compose.ui.layout.layout
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.accord.hhtransfer.domain.model.ConnectionState
import com.accord.hhtransfer.presentation.connection.ConnectionUiState
import com.accord.hhtransfer.presentation.tools.FlashStationUiState
import com.accord.hhtransfer.presentation.transfer.DeviceTransferActivity
import com.accord.hhtransfer.ui.auth.LocalSignedIn
import androidx.compose.material.icons.automirrored.outlined.Logout
import com.accord.hhtransfer.ui.dock.SidebarLayout
import com.accord.hhtransfer.ui.theme.SidebarColors
import androidx.compose.foundation.layout.BoxScope
import com.accord.hhtransfer.presentation.common.labelRes
import org.jetbrains.compose.resources.stringResource
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.app_sign_out_role
import com.accord.hhtransfer.presentation.common.asString
import com.accord.hhtransfer.resources.app_not_connected
import com.accord.hhtransfer.resources.app_transferring
import com.accord.hhtransfer.resources.app_rail_connected
import com.accord.hhtransfer.resources.app_rail_connecting

/**
 * One button of the collapsed rail: a tooltip names it, and the selected page gets the same accent
 * bar the expanded sidebar uses, on the rail's edge.
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun RailButton(
    icon: ImageVector,
    description: String,
    selected: Boolean,
    onClick: () -> Unit,
    tint: Color = if (selected) SidebarColors.activeIcon else SidebarColors.text,
    overlay: @Composable BoxScope.() -> Unit = {},
) {
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Box(
            Modifier.align(Alignment.CenterStart).width(3.dp).height(22.dp)
                .background(if (selected) SidebarColors.activeIcon else Color.Transparent, RoundedCornerShape(topEnd = 2.dp, bottomEnd = 2.dp)),
        )
        TooltipBox(
            positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Right),
            tooltip = { PlainTooltip { Text(description) } },
            state = rememberTooltipState(),
        ) {
            Box {
                IconButton(
                    onClick = onClick,
                    modifier = Modifier.size(42.dp).clip(MaterialTheme.shapes.small)
                        .then(if (selected) Modifier.background(selectedFill()) else Modifier),
                    colors = IconButtonDefaults.iconButtonColors(contentColor = tint),
                ) {
                    Icon(icon, contentDescription = description, modifier = Modifier.size(20.dp))
                }
                overlay()
            }
        }
    }
}

/** A small status dot ringed in the sidebar colour, for the corner of a rail button. */
@Composable
private fun BoxScope.CornerDot(color: Color) {
    Box(
        Modifier.align(Alignment.BottomEnd).offset(x = (-6).dp, y = (-6).dp).size(10.dp)
            .background(SidebarColors.surface, CircleShape).padding(2.dp)
            .background(color, CircleShape),
    )
}

/** The collapsed sidebar: logo, page icons, the Flash Station, and a button per phone. */
@Composable
internal fun SidebarRail(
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
) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        SidebarLogo(compact = true)
        DockButtons(layout, onLayoutChange, vertical = true)
        RailDivider()
        availableDestinations().forEach { item ->
            RailButton(item.icon, stringResource(item.title), selected = item == selected, onClick = { onNavigate(item) }) {
                if (item == Destination.Transfers && activeTransfers > 0) {
                    CountBadge(activeTransfers, Modifier.align(Alignment.TopEnd).offset(x = 4.dp, y = (-2).dp))
                }
            }
        }
        RailDivider()
        RailButton(
            Icons.Outlined.InstallDesktop,
            flashStation.message?.asString() ?: flashStationTooltip(flashStation),
            selected = false,
            onClick = onOpenFlashStation,
            tint = if (flashStation.isAvailable) SidebarColors.text else SidebarColors.textMuted,
        ) {
            if (flashStation.isRunning) CornerDot(SidebarColors.online)
        }
        if (connection.devices.isNotEmpty()) RailDivider()
        // One button per phone: picks the active phone; a green dot when its secure link is up.
        connection.devices.forEach { device ->
            val isSelected = device.id == connection.selectedDeviceId
            val activity = transfersByDevice[device.id]?.takeIf { it.isActive }
            val status = when {
                activity != null -> stringResource(Res.string.app_transferring, (activity.batchFraction * 100).toInt())
                device.isConnected -> stringResource(Res.string.app_rail_connected)
                device.connection == ConnectionState.Connecting -> stringResource(Res.string.app_rail_connecting)
                else -> stringResource(Res.string.app_not_connected)
            }
            RailButton(
                Icons.Outlined.PhoneAndroid,
                "${device.label} · $status",
                selected = isSelected,
                onClick = { onSelectDevice(device.id) },
                tint = if (isSelected) SidebarColors.textStrong else SidebarColors.text,
            ) {
                // While the phone transfers, a ring around it fills with the batch's progress.
                if (activity != null) {
                    CircularProgressIndicator(
                        progress = { activity.batchFraction },
                        modifier = Modifier.size(42.dp).padding(2.dp),
                        color = SidebarColors.activeIcon,
                        trackColor = SidebarColors.cardBorder,
                        strokeWidth = 2.dp,
                        gapSize = 0.dp,
                    )
                }
                CornerDot(if (device.isConnected) SidebarColors.online else SidebarColors.textMuted)
            }
        }
        LocalSignedIn.current?.let { account ->
            RailDivider()
            RailButton(
                Icons.AutoMirrored.Outlined.Logout,
                stringResource(Res.string.app_sign_out_role, stringResource(account.session.role.labelRes)),
                selected = false,
                onClick = account.signOut,
            )
        }
    }
}

@Composable
private fun RailDivider() {
    HorizontalDivider(Modifier.padding(horizontal = 14.dp, vertical = 6.dp), color = SidebarColors.divider)
}
