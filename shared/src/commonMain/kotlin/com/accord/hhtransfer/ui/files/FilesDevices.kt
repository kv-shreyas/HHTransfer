package com.accord.hhtransfer.ui.files

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.accord.hhtransfer.domain.model.ConnectionState
import com.accord.hhtransfer.domain.model.UsbDevice
import com.accord.hhtransfer.presentation.connection.ConnectionUiState
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.connection_connect
import com.accord.hhtransfer.resources.connection_connect_all
import com.accord.hhtransfer.resources.connection_disconnect
import com.accord.hhtransfer.resources.fs_connecting
import com.accord.hhtransfer.resources.fs_devices
import com.accord.hhtransfer.resources.fs_encrypted
import com.accord.hhtransfer.resources.fs_failed
import com.accord.hhtransfer.resources.fs_no_device_match
import com.accord.hhtransfer.resources.fs_not_connected
import com.accord.hhtransfer.resources.fs_search_devices
import com.accord.hhtransfer.resources.fs_unlock_hint
import com.accord.hhtransfer.resources.fs_waiting
import com.accord.hhtransfer.ui.smartnav.common.FormButton
import com.accord.hhtransfer.ui.smartnav.common.InfoCallout
import com.accord.hhtransfer.ui.smartnav.common.Pill
import com.accord.hhtransfer.ui.smartnav.navigation.LinkText
import com.accord.hhtransfer.ui.smartnav.navigation.SearchBox
import com.accord.hhtransfer.ui.theme.HHTheme
import com.accord.hhtransfer.ui.theme.Tone
import org.jetbrains.compose.resources.stringResource

/**
 * The devices, on a white aside: "DEVICES" with Connect all, a search, a card per device (its state,
 * and Connect or Disconnect; the chosen one outlined in the accent), and how to get one to connect.
 */
@Composable
internal fun DevicesAside(connection: ConnectionUiState, actions: DeviceActions, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    val line = colors.outlineVariant
    var query by remember { mutableStateOf("") }
    val shown = connection.devices.filter { query.isBlank() || it.label.contains(query.trim(), ignoreCase = true) }
    Column(
        modifier.background(colors.surfaceContainerLowest)
            .drawBehind { drawLine(line, Offset(size.width - 0.5f, 0f), Offset(size.width - 0.5f, size.height), 1.dp.toPx()) }
            .padding(horizontal = 14.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(Res.string.fs_devices).uppercase(),
                fontSize = 11.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.88.sp, color = colors.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            val notConnected = connection.devices.count { it.connection is ConnectionState.Disconnected || it.connection is ConnectionState.Failed }
            if (notConnected > 0) LinkText(stringResource(Res.string.connection_connect_all, notConnected), fontSize = 13, onClick = actions.connectAll)
        }
        if (connection.devices.isNotEmpty()) SearchBox(query, stringResource(Res.string.fs_search_devices, connection.devices.size)) { query = it }
        LazyColumn(Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(shown, key = { it.id }) { device ->
                DeviceCard(device, device.id == connection.selectedDeviceId, actions)
            }
            if (shown.isEmpty() && query.isNotBlank()) {
                item { Text(stringResource(Res.string.fs_no_device_match, query.trim()), fontSize = 13.sp, color = colors.onSurfaceVariant, modifier = Modifier.padding(4.dp)) }
            }
        }
        InfoCallout(stringResource(Res.string.fs_unlock_hint), tone = Tone(colors.primaryContainer.copy(alpha = 0.45f), colors.onSurface))
    }
}

/** One device: its icon, name and state, and what can be done to it. Clicking it chooses it. */
@Composable
private fun DeviceCard(device: UsbDevice, chosen: Boolean, actions: DeviceActions) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(12.dp)
    Column(
        Modifier.fillMaxWidth().clip(shape)
            .background(if (chosen) colors.primaryContainer.copy(alpha = 0.35f) else colors.surfaceContainerLowest)
            .border(1.dp, if (chosen) colors.primary else colors.outlineVariant, shape)
            .clickable(role = Role.Tab) { actions.select(device.id) }
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.PhoneAndroid, contentDescription = null, tint = colors.onSurface, modifier = Modifier.size(17.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(device.label, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                ConnectionPill(device.connection)
            }
            when (device.connection) {
                ConnectionState.Connected -> LinkText(stringResource(Res.string.connection_disconnect), fontSize = 13) { actions.disconnect(device.id) }
                ConnectionState.Connecting -> Text(stringResource(Res.string.fs_connecting), fontSize = 12.sp, color = colors.onSurfaceVariant)
                else -> FormButton(stringResource(Res.string.connection_connect), { actions.connect(device.id) }, height = 36.dp)
            }
        }
        (device.connection as? ConnectionState.Failed)?.error?.message?.let {
            Text(it, fontSize = 12.sp, color = HHTheme.colors.danger.content, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** Encrypted (the link is up), Waiting, Not connected, or Couldn't connect. */
@Composable
private fun ConnectionPill(state: ConnectionState) {
    val colors = MaterialTheme.colorScheme
    when (state) {
        ConnectionState.Connected -> Pill(stringResource(Res.string.fs_encrypted), Tone(colors.primaryContainer, colors.primary), dot = true)
        ConnectionState.Connecting -> Pill(stringResource(Res.string.fs_waiting), HHTheme.colors.neutral, dot = true)
        ConnectionState.Disconnected -> Pill(stringResource(Res.string.fs_not_connected), HHTheme.colors.neutral, dot = true)
        is ConnectionState.Failed -> Pill(stringResource(Res.string.fs_failed), HHTheme.colors.danger, dot = true)
    }
}

/** The devices as a menu, for a window too narrow for the aside: the chosen one's name and state, opening the list. */
@Composable
internal fun DevicesMenu(connection: ConnectionUiState, actions: DeviceActions) {
    val colors = MaterialTheme.colorScheme
    val chosen = connection.devices.firstOrNull { it.id == connection.selectedDeviceId }
    var open by remember { mutableStateOf(false) }
    Box {
        val shape = RoundedCornerShape(11.dp)
        Row(
            Modifier.height(36.dp).clip(shape).background(colors.surfaceContainerLowest).border(1.dp, colors.outlineVariant, shape)
                .clickable(role = Role.DropdownList) { open = true }
                .padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Outlined.PhoneAndroid, contentDescription = null, modifier = Modifier.size(16.dp))
            Text(chosen?.label ?: stringResource(Res.string.fs_devices), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
            Icon(Icons.Outlined.ExpandMore, contentDescription = null, modifier = Modifier.size(16.dp))
        }
        DropdownMenu(open, onDismissRequest = { open = false }) {
            connection.devices.forEach { device ->
                DropdownMenuItem(
                    text = {
                        Row(Modifier.width(260.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(device.label, fontWeight = if (device.id == connection.selectedDeviceId) FontWeight.Bold else FontWeight.Normal, modifier = Modifier.weight(1f), maxLines = 1)
                            ConnectionPill(device.connection)
                        }
                    },
                    onClick = {
                        open = false
                        actions.select(device.id)
                    },
                )
            }
            val notConnected = connection.devices.count { it.connection is ConnectionState.Disconnected || it.connection is ConnectionState.Failed }
            if (notConnected > 0) {
                HorizontalDivider()
                DropdownMenuItem(text = { Text(stringResource(Res.string.connection_connect_all, notConnected)) }, onClick = { open = false; actions.connectAll() })
            }
        }
    }
}
