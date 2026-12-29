package com.accord.hhtransfer.ui.dock

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.InstallDesktop
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.LinkOff
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.accord.hhtransfer.domain.model.ConnectionState
import com.accord.hhtransfer.domain.model.UsbDevice
import com.accord.hhtransfer.presentation.common.asString
import com.accord.hhtransfer.presentation.common.labelRes
import com.accord.hhtransfer.presentation.connection.ConnectionUiState
import com.accord.hhtransfer.presentation.tools.FlashStationUiState
import com.accord.hhtransfer.presentation.transfer.DeviceTransferActivity
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.app_not_connected
import com.accord.hhtransfer.resources.app_rail_connected
import com.accord.hhtransfer.resources.app_rail_connecting
import com.accord.hhtransfer.resources.app_rail_device
import com.accord.hhtransfer.resources.app_rail_flash
import com.accord.hhtransfer.resources.app_sign_out
import com.accord.hhtransfer.resources.app_signed_in_as
import com.accord.hhtransfer.resources.app_transferring
import com.accord.hhtransfer.resources.connection_connect
import com.accord.hhtransfer.resources.connection_connect_all
import com.accord.hhtransfer.resources.connection_disconnect
import com.accord.hhtransfer.resources.connection_unlock_hint
import com.accord.hhtransfer.resources.overview_slot_port
import com.accord.hhtransfer.ui.Destination
import com.accord.hhtransfer.ui.auth.LocalSignedIn
import com.accord.hhtransfer.ui.auth.SignedIn
import com.accord.hhtransfer.ui.availableDestinations
import com.accord.hhtransfer.ui.components.HHTransferIcon
import com.accord.hhtransfer.ui.theme.SidebarColors
import org.jetbrains.compose.resources.stringResource

// The rail's own colours, from the design: a deep green ink, whatever the theme.
private val RailInk = Color(0xFF0F1F1D)
private val RailText = Color(0xFFA9BBB7)
private val RailLine = Color(0xFF2C4A45)
private val RailAvatar = Color(0xFF1C3531)
private val RailMint = Color(0xFF5FD3B5)

/**
 * One item of the rail, as in the design: its icon over a short name in a 64 dp rounded pill, a light
 * fill while selected and a fainter one on hover. A tooltip gives the full name or status.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RailItem(
    icon: ImageVector,
    label: String,
    description: String,
    selected: Boolean,
    onClick: () -> Unit,
    role: Role = Role.Tab,
    dimmed: Boolean = false,
    overlay: @Composable BoxScope.() -> Unit = {},
) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val fill by animateColorAsState(
        when {
            selected -> Color.White.copy(alpha = 0.10f)
            hovered -> Color.White.copy(alpha = 0.06f)
            else -> Color.Transparent
        },
        label = "railItem",
    )
    val content = when {
        selected -> Color.White
        dimmed -> RailText.copy(alpha = 0.55f)
        else -> RailText
    }
    TooltipBox(
        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Right),
        tooltip = { PlainTooltip { Text(description) } },
        state = rememberTooltipState(),
    ) {
        Column(
            Modifier.width(64.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(fill)
                .selectable(selected, interactionSource = interaction, indication = null, role = role, onClick = onClick)
                .semantics { contentDescription = description }
                .padding(top = 10.dp, bottom = 8.dp, start = 4.dp, end = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box {
                Icon(icon, contentDescription = null, tint = content, modifier = Modifier.size(22.dp))
                overlay()
            }
            Text(
                label,
                color = content,
                fontSize = 11.sp,
                lineHeight = 13.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** A small status dot ringed in the rail colour, on the corner of an item's icon. */
@Composable
private fun BoxScope.CornerDot(color: Color) {
    Box(
        Modifier.align(Alignment.BottomEnd).offset(x = 4.dp, y = 3.dp).size(10.dp)
            .background(RailInk, CircleShape).padding(2.dp)
            .background(color, CircleShape),
    )
}

/**
 * The rail, as in the design: the app icon; the pages, each an icon over its name; the Flash Station
 * and a button per device (clicking one makes it the active device and offers Connect or Disconnect);
 * then, at the foot, the button that moves the rail to the other edge, and who is signed in.
 */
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
    onConnect: (String) -> Unit,
    onConnectAll: () -> Unit,
    onDisconnect: (String) -> Unit,
) {
    val notConnected = connection.devices.count { !it.isConnected && it.connection != ConnectionState.Connecting }
    Column(
        Modifier.fillMaxSize().background(RailInk).padding(vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        HHTransferIcon(Modifier.padding(bottom = 20.dp).size(40.dp))
        // The items scroll if the window is too short for them all; the foot stays put.
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).selectableGroup(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            availableDestinations().forEach { item ->
                val title = stringResource(item.title)
                RailItem(item.icon, title, title, selected = item == selected, onClick = { onNavigate(item) }) {
                    if (item == Destination.Transfers && activeTransfers > 0) {
                        CountBadge(activeTransfers, Modifier.align(Alignment.TopEnd).offset(x = 12.dp, y = (-6).dp))
                    }
                }
            }
            RailItem(
                Icons.Outlined.InstallDesktop,
                stringResource(Res.string.app_rail_flash),
                flashStation.message?.asString() ?: flashStationTooltip(flashStation),
                selected = false,
                onClick = onOpenFlashStation,
                role = Role.Button,
                dimmed = !flashStation.isAvailable,
            ) {
                if (flashStation.isRunning) CornerDot(SidebarColors.online)
            }
            if (connection.devices.isNotEmpty()) {
                Box(Modifier.padding(vertical = 4.dp).size(width = 40.dp, height = 1.dp).background(RailLine))
            }
            connection.devices.forEach { device ->
                DeviceItem(
                    device, connection, transfersByDevice, notConnected,
                    onSelect = { onSelectDevice(device.id) },
                    onConnect = { onConnect(device.id) },
                    onDisconnect = { onDisconnect(device.id) },
                    onConnectAll = onConnectAll,
                )
            }
        }
        Column(Modifier.padding(top = 12.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            DockButton(layout, onLayoutChange)
            LocalSignedIn.current?.let { AccountAvatar(it) }
        }
    }
}

/**
 * A device, named by its port, with a dot for whether its secure link is up and a ring while it transfers.
 * Clicking it makes it the active device and opens a menu: its status, why it failed or what to do while it
 * connects, and Connect or Disconnect (and Connect all, when more than one device is waiting).
 */
@Composable
private fun DeviceItem(
    device: UsbDevice,
    connection: ConnectionUiState,
    transfersByDevice: Map<String, DeviceTransferActivity>,
    notConnected: Int,
    onSelect: () -> Unit,
    onConnect: () -> Unit,
    onDisconnect: () -> Unit,
    onConnectAll: () -> Unit,
) {
    val activity = transfersByDevice[device.id]?.takeIf { it.isActive }
    val status = when {
        activity != null -> stringResource(Res.string.app_transferring, (activity.batchFraction * 100).toInt())
        device.isConnected -> stringResource(Res.string.app_rail_connected)
        device.connection == ConnectionState.Connecting -> stringResource(Res.string.app_rail_connecting)
        else -> stringResource(Res.string.app_not_connected)
    }
    val label = device.portPath?.takeIf { it.isNotEmpty() }?.let { stringResource(Res.string.overview_slot_port, it) }
        ?: stringResource(Res.string.app_rail_device)
    var menu by remember { mutableStateOf(false) }
    Box {
        RailItem(
            Icons.Outlined.PhoneAndroid,
            label,
            "${device.label} · $status",
            selected = device.id == connection.selectedDeviceId,
            onClick = {
                onSelect()
                menu = true
            },
        ) {
            // While the device transfers, a ring around it fills with the batch's progress.
            if (activity != null) {
                CircularProgressIndicator(
                    progress = { activity.batchFraction },
                    modifier = Modifier.align(Alignment.Center).size(30.dp),
                    color = RailMint,
                    trackColor = RailLine,
                    strokeWidth = 2.dp,
                    gapSize = 0.dp,
                )
            }
            CornerDot(if (device.isConnected) SidebarColors.online else RailText)
        }
        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
            Column(Modifier.widthIn(max = 280.dp).padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(device.label, style = MaterialTheme.typography.titleSmall)
                Text(status, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                when (val state = device.connection) {
                    is ConnectionState.Failed -> state.error.message?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    }
                    ConnectionState.Connecting -> Text(
                        stringResource(Res.string.connection_unlock_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    else -> Unit
                }
            }
            HorizontalDivider()
            when (device.connection) {
                ConnectionState.Connected -> DropdownMenuItem(
                    text = { Text(stringResource(Res.string.connection_disconnect)) },
                    leadingIcon = { Icon(Icons.Outlined.LinkOff, contentDescription = null) },
                    onClick = { menu = false; onDisconnect() },
                )
                ConnectionState.Connecting -> Unit
                else -> DropdownMenuItem(
                    text = { Text(stringResource(Res.string.connection_connect)) },
                    leadingIcon = { Icon(Icons.Outlined.Link, contentDescription = null) },
                    onClick = { menu = false; onConnect() },
                )
            }
            if (notConnected > 1) {
                DropdownMenuItem(
                    text = { Text(stringResource(Res.string.connection_connect_all, notConnected)) },
                    leadingIcon = { Icon(Icons.Outlined.Link, contentDescription = null) },
                    onClick = { menu = false; onConnectAll() },
                )
            }
        }
    }
}

/** Who is signed in, as a lettered circle at the foot of the rail; clicking it offers Sign out. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AccountAvatar(account: SignedIn) {
    val role = stringResource(account.session.role.labelRes)
    val description = stringResource(Res.string.app_signed_in_as, role)
    var menu by remember { mutableStateOf(false) }
    Box {
        TooltipBox(
            positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Right),
            tooltip = { PlainTooltip { Text(description) } },
            state = rememberTooltipState(),
        ) {
            Box(
                Modifier.size(40.dp)
                    .clip(CircleShape)
                    .background(RailAvatar)
                    .border(2.dp, if (account.session.isDeveloper) RailMint else RailLine, CircleShape)
                    .clickable(role = Role.Button) { menu = true }
                    .semantics { contentDescription = description },
                contentAlignment = Alignment.Center,
            ) {
                Text(role.take(1).uppercase(), color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            }
        }
        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(Res.string.app_sign_out)) },
                leadingIcon = { Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null) },
                onClick = {
                    menu = false
                    account.signOut()
                },
            )
        }
    }
}
