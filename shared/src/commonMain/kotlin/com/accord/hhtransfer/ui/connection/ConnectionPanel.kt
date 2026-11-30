package com.accord.hhtransfer.ui.connection

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.accord.hhtransfer.domain.model.ConnectionState
import com.accord.hhtransfer.domain.model.TransferDirection
import com.accord.hhtransfer.presentation.transfer.DeviceTransferActivity
import com.accord.hhtransfer.domain.model.UsbDevice
import com.accord.hhtransfer.presentation.connection.ConnectionUiState
import com.accord.hhtransfer.ui.SidebarLabel
import com.accord.hhtransfer.ui.theme.SidebarColors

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

/** The sidebar's device list. It sits on the ink sidebar, so it uses [SidebarColors]. */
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

    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SidebarLabel("Devices", Modifier.weight(1f))
            if (connected > 0) {
                Row(
                    Modifier.padding(end = 12.dp).background(SidebarColors.encrypted.container, CircleShape).padding(horizontal = 8.dp, vertical = 1.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Outlined.Lock, contentDescription = null, tint = SidebarColors.encrypted.content, modifier = Modifier.size(11.dp))
                    Text("$connected encrypted", style = MaterialTheme.typography.labelMedium, color = SidebarColors.encrypted.content)
                }
            }
        }
        when {
            state.devices.isEmpty() -> Hint("No phones found. Connect Android phones with USB cables.")
            connected > 1 -> Hint("Files and Commands use the active phone.")
        }
        if (targets != null && connected > 0) TargetSummary(targets, state.connectedDevices)
        LazyColumn(Modifier.weight(1f, fill = false), verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
        if (state.devices.any { it.connection == ConnectionState.Connecting }) {
            Hint("Unlock each phone and open the client app…")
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
            ) { Text("Connect all ($notConnected)", style = MaterialTheme.typography.labelLarge) }
        }
    }
}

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
    val (status, dot) = when (device.connection) {
        ConnectionState.Connected -> (if (selected) "Active" else "Connected") to SidebarColors.online
        ConnectionState.Connecting -> "Connecting…" to SidebarColors.textMuted
        is ConnectionState.Failed -> "Couldn't connect" to SidebarColors.error
        ConnectionState.Disconnected -> (if (device.isAccessoryMode) "Accessory mode" else "Not connected") to SidebarColors.textMuted
    }
    Surface(
        color = if (selected) SidebarColors.card else SidebarColors.background,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, if (selected) SidebarColors.cardBorderSelected else SidebarColors.cardBorder),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp).selectable(selected = selected, role = Role.RadioButton, onClick = onSelect),
    ) {
        Column {
            Row(
                Modifier.padding(start = 4.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RadioButton(
                    selected = selected,
                    onClick = null,
                    colors = RadioButtonDefaults.colors(selectedColor = SidebarColors.activeIcon, unselectedColor = SidebarColors.textMuted),
                    modifier = Modifier.padding(8.dp),
                )
                Column(Modifier.weight(1f)) {
                    Text(
                        device.name,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (selected) SidebarColors.textStrong else SidebarColors.text,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    // Where it is plugged in, always: it is what tells two phones of the same model apart.
                    if (device.usbPosition.isNotEmpty()) {
                        Text(device.usbPosition, style = MaterialTheme.typography.bodySmall, color = SidebarColors.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(6.dp).background(dot, CircleShape))
                        Text(status, style = MaterialTheme.typography.bodySmall, color = SidebarColors.textSubtle, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                when (device.connection) {
                    ConnectionState.Connected -> SidebarAction("Disconnect", onDisconnect)
                    ConnectionState.Connecting -> CircularProgressIndicator(Modifier.padding(10.dp).size(18.dp), strokeWidth = 2.dp, color = SidebarColors.link)
                    else -> SidebarAction("Connect", onConnect)
                }
            }
            ticked?.let { TargetCheckbox(it, onToggleTicked) }
            transfers?.let { TransferProgressStrip(it) }
        }
    }
}

/** "Send to this phone": ticked phones get everything SmartNav sends. */
@Composable
private fun TargetCheckbox(ticked: Boolean, onToggle: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().toggleable(ticked, role = Role.Checkbox, onValueChange = { onToggle() }).padding(start = 8.dp, end = 12.dp, bottom = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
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
        Text("Send to this phone", style = MaterialTheme.typography.bodySmall, color = if (ticked) SidebarColors.textStrong else SidebarColors.text)
    }
}

/** How many connected phones are ticked, with a shortcut to tick or untick them all. */
@Composable
private fun TargetSummary(targets: SidebarTargets, connected: List<UsbDevice>) {
    val count = connected.count { it.id in targets.ticked }
    Row(Modifier.padding(start = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(
            if (count == 0) "None ticked" else "$count of ${connected.size} ticked",
            style = MaterialTheme.typography.bodySmall,
            color = if (count == 0) SidebarColors.error else SidebarColors.textMuted,
            modifier = Modifier.weight(1f),
        )
        if (connected.size > 1) {
            val all = count == connected.size
            SidebarAction(if (all) "Untick all" else "Tick all", if (all) targets.onUntickAll else targets.onTickAll)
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
    Column(Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, bottom = 10.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            val isUpload = running?.request?.direction != TransferDirection.Download
            Icon(
                if (isUpload) Icons.Outlined.Upload else Icons.Outlined.Download,
                contentDescription = if (isUpload) "Sending" else "Fetching",
                tint = SidebarColors.activeIcon,
                modifier = Modifier.size(12.dp),
            )
            Text(
                running?.request?.displayName ?: "Waiting to start",
                style = MaterialTheme.typography.bodySmall,
                color = SidebarColors.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Text("${(fraction * 100).toInt()}%", style = MaterialTheme.typography.labelMedium, color = SidebarColors.textStrong)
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
                    position?.let { (at, of) -> "$at of $of" },
                    "$waiting queued".takeIf { waiting > 0 },
                ).joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = SidebarColors.textMuted,
            )
        }
    }
}

@Composable
private fun SidebarAction(text: String, onClick: () -> Unit) {
    TextButton(onClick, shape = MaterialTheme.shapes.extraSmall, contentPadding = PaddingValues(horizontal = 8.dp)) {
        Text(text, style = MaterialTheme.typography.labelMedium, color = SidebarColors.link)
    }
}

@Composable
private fun Hint(text: String, color: Color = SidebarColors.textMuted) {
    Text(text, style = MaterialTheme.typography.bodySmall, color = color, modifier = Modifier.padding(horizontal = 12.dp))
}
