package com.accord.hhtransfer.ui.connection

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.accord.hhtransfer.domain.model.ConnectionState
import com.accord.hhtransfer.domain.model.UsbDevice
import com.accord.hhtransfer.presentation.connection.ConnectionUiState
import com.accord.hhtransfer.ui.components.ErrorBanner
import com.accord.hhtransfer.ui.components.StatusPill

@Composable
fun ConnectionPanel(
    state: ConnectionUiState,
    onSelectDevice: (String) -> Unit,
    onConnect: (String) -> Unit,
    onConnectAll: () -> Unit,
    onDisconnect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val connected = state.connectedDevices.size
    val notConnected = state.devices.count { !it.isConnected && it.connection != ConnectionState.Connecting }

    Column(modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Devices",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            if (connected > 0) {
                StatusPill(
                    "$connected encrypted",
                    MaterialTheme.colorScheme.tertiaryContainer,
                    MaterialTheme.colorScheme.onTertiaryContainer,
                    Icons.Outlined.Lock,
                )
            }
        }
        if (state.devices.isEmpty()) {
            Hint("No phones found. Connect Android phones with USB cables.")
        } else if (connected > 1) {
            Hint("Files and Commands use the selected phone.")
        }
        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(state.devices, key = { it.id }) { device ->
                DeviceRow(
                    device = device,
                    selected = device.id == state.selectedDeviceId,
                    onSelect = { onSelectDevice(device.id) },
                    onConnect = { onConnect(device.id) },
                    onDisconnect = { onDisconnect(device.id) },
                )
            }
        }
        if (state.devices.any { it.connection == ConnectionState.Connecting }) {
            Hint("Unlock each phone and open the client app…")
        }
        val selected = state.devices.firstOrNull { it.id == state.selectedDeviceId }
        (selected?.connection as? ConnectionState.Failed)?.let { ErrorBanner(it.error.message.orEmpty()) }
        if (notConnected > 1) {
            FilledTonalButton(onConnectAll, Modifier.fillMaxWidth()) { Text("Connect all ($notConnected)") }
        }
    }
}

@Composable
private fun DeviceRow(
    device: UsbDevice,
    selected: Boolean,
    onSelect: () -> Unit,
    onConnect: () -> Unit,
    onDisconnect: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val (status, statusColor) = when (device.connection) {
        ConnectionState.Connected -> "Connected" to colors.tertiary
        ConnectionState.Connecting -> "Connecting…" to colors.onSurfaceVariant
        is ConnectionState.Failed -> "Couldn't connect" to colors.error
        ConnectionState.Disconnected -> (if (device.isAccessoryMode) "Accessory mode" else "Not connected") to colors.onSurfaceVariant
    }
    Surface(
        color = if (selected) colors.surfaceContainerLowest else colors.surfaceContainerLow,
        shape = MaterialTheme.shapes.small,
        border = BorderStroke(1.dp, if (selected) colors.primary else colors.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .selectable(selected = selected, role = Role.RadioButton, onClick = onSelect),
    ) {
        Row(
            Modifier.padding(start = 4.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RadioButton(selected = selected, onClick = null, modifier = Modifier.padding(8.dp))
            Column(Modifier.weight(1f)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.PhoneAndroid, contentDescription = null, tint = colors.onSurfaceVariant, modifier = Modifier.size(16.dp))
                    Text(device.name, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Text(status, style = MaterialTheme.typography.bodySmall, color = statusColor)
            }
            DeviceAction(device.connection, onConnect, onDisconnect)
        }
    }
}

@Composable
private fun DeviceAction(connection: ConnectionState, onConnect: () -> Unit, onDisconnect: () -> Unit) {
    when (connection) {
        ConnectionState.Connected -> TextButton(onDisconnect) { Text("Disconnect") }
        ConnectionState.Connecting -> CircularProgressIndicator(Modifier.padding(12.dp).size(20.dp), strokeWidth = 2.dp)
        else -> TextButton(onConnect) { Text("Connect") }
    }
}

@Composable
private fun Hint(text: String, color: Color = MaterialTheme.colorScheme.onSurfaceVariant) {
    Text(text, style = MaterialTheme.typography.bodyMedium, color = color, modifier = Modifier.padding(horizontal = 8.dp))
}
