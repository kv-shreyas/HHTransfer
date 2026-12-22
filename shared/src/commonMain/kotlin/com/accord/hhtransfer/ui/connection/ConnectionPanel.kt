package com.accord.hhtransfer.ui.connection

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material.icons.outlined.Usb
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.accord.hhtransfer.domain.model.ConnectionState
import com.accord.hhtransfer.domain.model.TransferDirection
import com.accord.hhtransfer.domain.model.UsbDevice
import com.accord.hhtransfer.presentation.connection.ConnectionUiState
import com.accord.hhtransfer.presentation.transfer.DeviceTransferActivity
import com.accord.hhtransfer.ui.SidebarLabel
import com.accord.hhtransfer.ui.theme.SidebarColors
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.Brush
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.connection_batch_position
import com.accord.hhtransfer.resources.connection_connect
import com.accord.hhtransfer.resources.connection_connect_all
import com.accord.hhtransfer.resources.connection_devices
import com.accord.hhtransfer.resources.connection_disconnect
import com.accord.hhtransfer.resources.connection_encrypted_count
import com.accord.hhtransfer.resources.connection_fetching
import com.accord.hhtransfer.resources.connection_no_phones
import com.accord.hhtransfer.resources.connection_no_phones_hint
import com.accord.hhtransfer.resources.connection_no_target
import com.accord.hhtransfer.resources.connection_queued_count
import com.accord.hhtransfer.resources.connection_send_to_phone
import com.accord.hhtransfer.resources.connection_sending
import com.accord.hhtransfer.resources.connection_status_accessory
import com.accord.hhtransfer.resources.connection_status_active
import com.accord.hhtransfer.resources.connection_status_connected
import com.accord.hhtransfer.resources.connection_status_connecting
import com.accord.hhtransfer.resources.connection_status_failed
import com.accord.hhtransfer.resources.connection_status_not_connected
import com.accord.hhtransfer.resources.connection_target_count
import com.accord.hhtransfer.resources.connection_tick_all
import com.accord.hhtransfer.resources.connection_unlock_hint
import com.accord.hhtransfer.resources.connection_untick_all
import com.accord.hhtransfer.resources.connection_waiting_to_start
import org.jetbrains.compose.resources.stringResource

/**
 * Which connected phones SmartNav sends to. The sidebar is the one place they are ticked: [ticked] holds
 * their IDs, and the callbacks change the selection.
 */
class SidebarTargets(
    val ticked: Set<String>,
    val onToggle: (String) -> Unit,
    val onTickAll: () -> Unit,
    val onUntickAll: () -> Unit,
)

/**
 * The sidebar's device list. It sits on the ink sidebar, so it uses [SidebarColors]. A header with
 * the count and how many links are encrypted, then a card per phone; the active phone (the one Files
 * and Commands use) is the selected card.
 */
@Composable
fun ConnectionPanel(
    state: ConnectionUiState,
    onSelectDevice: (String) -> Unit,
    onConnect: (String) -> Unit,
    onConnectAll: () -> Unit,
    onDisconnect: (String) -> Unit,
    modifier: Modifier = Modifier,
    /** Each device's share of the transfer queue, by device ID, to show its progress on its card. */
    transfers: Map<String, DeviceTransferActivity> = emptyMap(),
    /** SmartNav's target phones. Null (the other screens) hides the tick boxes. */
    targets: SidebarTargets? = null,
) {
    val connected = state.connectedDevices.size
    val notConnected = state.devices.count { !it.isConnected && it.connection != ConnectionState.Connecting }

    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.padding(end = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            SidebarLabel(stringResource(Res.string.connection_devices))
            if (state.devices.isNotEmpty()) {
                Text(
                    "${state.devices.size}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = SidebarColors.text,
                    modifier = Modifier.offset(x = (-6).dp, y = (-2).dp).background(SidebarColors.card, CircleShape).padding(horizontal = 6.dp, vertical = 1.dp),
                )
            }
            Spacer(Modifier.weight(1f))
            if (connected > 0) EncryptedBadge(connected)
        }

        if (state.devices.isEmpty()) EmptyDevices()
        if (targets != null && connected > 0) TargetSummary(targets, state.connectedDevices)

        LazyColumn(Modifier.weight(1f, fill = false).selectableGroup(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(state.devices, key = { it.id }) { device ->
                DeviceCard(
                    device = device,
                    selected = device.id == state.selectedDeviceId,
                    onSelect = { onSelectDevice(device.id) },
                    onConnect = { onConnect(device.id) },
                    onDisconnect = { onDisconnect(device.id) },
                    transfers = transfers[device.id]?.takeIf { it.isActive },
                    ticked = targets?.takeIf { device.isConnected }?.let { device.id in it.ticked },
                    onToggleTicked = { targets?.onToggle?.invoke(device.id) },
                )
            }
        }

        // Only what the user has to act on: unlock the phone, or why the active one failed.
        if (state.devices.any { it.connection == ConnectionState.Connecting }) {
            Hint(stringResource(Res.string.connection_unlock_hint))
        }
        val selected = state.devices.firstOrNull { it.id == state.selectedDeviceId }
        (selected?.connection as? ConnectionState.Failed)?.let { Hint(it.error.message.orEmpty(), SidebarColors.error) }

        if (notConnected > 1) {
            OutlinedButton(
                onConnectAll,
                Modifier.fillMaxWidth().padding(horizontal = 4.dp).height(40.dp),
                shape = MaterialTheme.shapes.small,
                border = BorderStroke(1.dp, SidebarColors.cardBorderSelected),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = SidebarColors.link),
            ) { Text(stringResource(Res.string.connection_connect_all, notConnected), style = MaterialTheme.typography.labelLarge) }
        }
    }
}

/** "2 encrypted" in green with a lock: how many secure links are up. */
@Composable
private fun EncryptedBadge(count: Int) {
    Row(
        Modifier.background(SidebarColors.encrypted.container, CircleShape).padding(horizontal = 8.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Outlined.Lock, contentDescription = null, tint = SidebarColors.encrypted.content, modifier = Modifier.size(11.dp))
        Text(stringResource(Res.string.connection_encrypted_count, count), style = MaterialTheme.typography.labelMedium, color = SidebarColors.encrypted.content, maxLines = 1)
    }
}

/** No phones yet: a quiet icon and two short lines in a dashed-looking inset. */
@Composable
private fun EmptyDevices() {
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 4.dp)
            .background(SidebarColors.cardSubtle, RoundedCornerShape(12.dp))
            .padding(vertical = 20.dp, horizontal = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(Modifier.size(36.dp).background(SidebarColors.cardBorder, CircleShape), contentAlignment = Alignment.Center) {
            Icon(Icons.Outlined.Usb, contentDescription = null, tint = SidebarColors.textSubtle, modifier = Modifier.size(18.dp))
        }
        Text(stringResource(Res.string.connection_no_phones), style = MaterialTheme.typography.titleSmall, color = SidebarColors.text)
        Text(stringResource(Res.string.connection_no_phones_hint), style = MaterialTheme.typography.bodySmall, color = SidebarColors.textMuted, textAlign = TextAlign.Center)
    }
}

/**
 * One phone: a phone tile with a status dot, its name, and its status and USB port on one line, with
 * the one action it needs on the right. The whole card selects it as the active phone.
 */
@Composable
private fun DeviceCard(
    device: UsbDevice,
    selected: Boolean,
    onSelect: () -> Unit,
    onConnect: () -> Unit,
    onDisconnect: () -> Unit,
    transfers: DeviceTransferActivity?,
    /** Whether SmartNav sends to this phone, or null when the phone isn't a SmartNav target. */
    ticked: Boolean?,
    onToggleTicked: () -> Unit,
) {
    val (status, statusColor) = when (device.connection) {
        ConnectionState.Connected -> (if (selected) stringResource(Res.string.connection_status_active) else stringResource(Res.string.connection_status_connected)) to SidebarColors.online
        ConnectionState.Connecting -> stringResource(Res.string.connection_status_connecting) to SidebarColors.textSubtle
        is ConnectionState.Failed -> stringResource(Res.string.connection_status_failed) to SidebarColors.error
        ConnectionState.Disconnected -> (if (device.isAccessoryMode) stringResource(Res.string.connection_status_accessory) else stringResource(Res.string.connection_status_not_connected)) to SidebarColors.textMuted
    }
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val background by animateColorAsState(
        when {
            selected -> SidebarColors.card
            hovered -> SidebarColors.cardHover
            else -> SidebarColors.cardSubtle
        },
        label = "deviceCard",
    )
    val border by animateColorAsState(
        when {
            selected -> SidebarColors.cardBorderSelected
            hovered -> SidebarColors.cardBorder
            else -> SidebarColors.cardBorder.copy(alpha = 0.7f)
        },
        label = "deviceBorder",
    )
    val shape = RoundedCornerShape(12.dp)

    Surface(
        color = background,
        shape = shape,
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, border),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)
            .selectable(selected = selected, interactionSource = interaction, indication = LocalIndication.current, role = Role.RadioButton, onClick = onSelect),
    ) {
        // The active phone wears the nav items' look: a flat accent fill and the accent bar.
        Box(
            if (selected) Modifier.background(SidebarColors.selected) else Modifier,
        ) {
        if (selected) {
            Box(
                Modifier.align(Alignment.CenterStart).padding(vertical = 14.dp).width(3.dp).height(28.dp)
                    .background(SidebarColors.activeIcon, RoundedCornerShape(topEnd = 2.dp, bottomEnd = 2.dp)),
            )
        }
        Column {
            Row(
                Modifier.padding(start = 10.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DeviceTile(selected, statusColor)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text(
                        device.label,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (selected) SidebarColors.textStrong else SidebarColors.text,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    // The title is the port, which tells identical phones apart; this line is the status.
                    Text(status, style = MaterialTheme.typography.labelMedium, color = statusColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                when (device.connection) {
                    ConnectionState.Connected -> SidebarAction(stringResource(Res.string.connection_disconnect), onDisconnect, SidebarColors.textMuted)
                    ConnectionState.Connecting -> CircularProgressIndicator(Modifier.padding(10.dp).size(18.dp), strokeWidth = 2.dp, color = SidebarColors.link)
                    else -> ConnectChip(onConnect)
                }
            }
            if (ticked != null || transfers != null) HorizontalDivider(color = SidebarColors.cardBorder)
            ticked?.let { TargetCheckbox(it, onToggleTicked) }
            transfers?.let { TransferProgressStrip(it) }
        }
        }
    }
}

/** A phone in a rounded tile, accent-tinted when active, with a status dot on its corner. */
@Composable
private fun DeviceTile(selected: Boolean, statusColor: Color) {
    Box {
        Box(
            Modifier.size(34.dp).background(
                if (selected) {
                    SolidColor(SidebarColors.logo)
                } else {
                    SolidColor(SidebarColors.cardBorder)
                },
                RoundedCornerShape(9.dp),
            ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Outlined.PhoneAndroid,
                contentDescription = null,
                tint = if (selected) SidebarColors.textStrong else SidebarColors.textSubtle,
                modifier = Modifier.size(18.dp),
            )
        }
        Box(
            Modifier.align(Alignment.BottomEnd).offset(x = 3.dp, y = 3.dp).size(11.dp)
                .background(SidebarColors.surface, CircleShape).padding(2.dp)
                .background(statusColor, CircleShape),
        )
    }
}

/** Connect: a small filled chip in the accent, the one call to action on a card. */
@Composable
private fun ConnectChip(onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.extraSmall,
        color = Color.Transparent,
        modifier = Modifier.padding(end = 6.dp),
    ) {
        Text(
            stringResource(Res.string.connection_connect),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = SidebarColors.textStrong,
            modifier = Modifier
                .background(SidebarColors.logo)
                .padding(horizontal = 12.dp, vertical = 6.dp),
        )
    }
}

/** "Send to this phone": ticked phones get everything SmartNav sends. */
@Composable
private fun TargetCheckbox(ticked: Boolean, onToggle: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().toggleable(ticked, role = Role.Checkbox, onValueChange = { onToggle() }).padding(start = 4.dp, end = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(
            ticked,
            onCheckedChange = null,
            colors = CheckboxDefaults.colors(
                checkedColor = SidebarColors.activeIcon,
                uncheckedColor = SidebarColors.textMuted,
                checkmarkColor = SidebarColors.background,
            ),
            modifier = Modifier.padding(8.dp),
        )
        Text(stringResource(Res.string.connection_send_to_phone), style = MaterialTheme.typography.bodySmall, color = if (ticked) SidebarColors.textStrong else SidebarColors.text)
    }
}

/** How many connected phones are ticked, with a shortcut to tick or untick them all. */
@Composable
private fun TargetSummary(targets: SidebarTargets, connected: List<UsbDevice>) {
    val count = connected.count { it.id in targets.ticked }
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 4.dp).background(SidebarColors.cardSubtle, RoundedCornerShape(8.dp))
            .padding(start = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(6.dp).background(if (count == 0) SidebarColors.error else SidebarColors.activeIcon, CircleShape))
        Text(
            if (count == 0) stringResource(Res.string.connection_no_target) else stringResource(Res.string.connection_target_count, count, connected.size),
            style = MaterialTheme.typography.labelMedium,
            color = if (count == 0) SidebarColors.error else SidebarColors.text,
            modifier = Modifier.padding(start = 8.dp).weight(1f),
        )
        if (connected.size > 1) {
            val all = count == connected.size
            SidebarAction(if (all) stringResource(Res.string.connection_untick_all) else stringResource(Res.string.connection_tick_all), if (all) targets.onUntickAll else targets.onTickAll)
        } else {
            Spacer(Modifier.width(8.dp).height(36.dp))
        }
    }
}

/**
 * The device's transfers while any run: what is on the move now, the batch's progress bar, and
 * how many are still waiting.
 */
@Composable
private fun TransferProgressStrip(activity: DeviceTransferActivity) {
    val running = activity.running
    val fraction = activity.batchFraction
    Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            val isUpload = running?.request?.direction != TransferDirection.Download
            Icon(
                if (isUpload) Icons.Outlined.Upload else Icons.Outlined.Download,
                contentDescription = if (isUpload) stringResource(Res.string.connection_sending) else stringResource(Res.string.connection_fetching),
                tint = SidebarColors.activeIcon,
                modifier = Modifier.size(12.dp),
            )
            Text(
                running?.request?.displayName ?: stringResource(Res.string.connection_waiting_to_start),
                style = MaterialTheme.typography.bodySmall,
                color = SidebarColors.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Text("${(fraction * 100).toInt()}%", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = SidebarColors.textStrong)
        }
        LinearProgressIndicator(
            progress = { fraction },
            modifier = Modifier.fillMaxWidth().height(4.dp),
            color = SidebarColors.activeIcon,
            trackColor = SidebarColors.cardBorder,
            drawStopIndicator = {},
            gapSize = 0.dp,
        )
        val waiting = activity.queued
        val position = activity.batchPosition
        if (position != null || waiting > 0) {
            Text(
                listOfNotNull(
                    position?.let { (at, of) -> stringResource(Res.string.connection_batch_position, at, of) },
                    stringResource(Res.string.connection_queued_count, waiting).takeIf { waiting > 0 },
                ).joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = SidebarColors.textMuted,
            )
        }
    }
}

@Composable
private fun SidebarAction(text: String, onClick: () -> Unit, color: Color = SidebarColors.link) {
    TextButton(onClick, shape = MaterialTheme.shapes.extraSmall, contentPadding = PaddingValues(horizontal = 8.dp)) {
        Text(text, style = MaterialTheme.typography.labelMedium, color = color)
    }
}

@Composable
private fun Hint(text: String, color: Color = SidebarColors.textMuted) {
    Text(text, style = MaterialTheme.typography.bodySmall, color = color, modifier = Modifier.padding(horizontal = 12.dp))
}
