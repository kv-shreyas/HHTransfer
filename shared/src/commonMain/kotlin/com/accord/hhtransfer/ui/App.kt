package com.accord.hhtransfer.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.outlined.Usb
import androidx.compose.material3.Badge
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.accord.hhtransfer.presentation.command.CommandViewModel
import com.accord.hhtransfer.presentation.connection.ConnectionViewModel
import com.accord.hhtransfer.presentation.files.FileBrowserViewModel
import com.accord.hhtransfer.presentation.port.DisplayFormatter
import com.accord.hhtransfer.presentation.smartnav.SmartNavViewModel
import com.accord.hhtransfer.presentation.transfer.TransferViewModel
import com.accord.hhtransfer.ui.command.CommandScreen
import com.accord.hhtransfer.ui.components.IconBadge
import com.accord.hhtransfer.ui.connection.ConnectionPanel
import com.accord.hhtransfer.ui.files.FileBrowserScreen
import com.accord.hhtransfer.ui.smartnav.SmartNavScreen
import com.accord.hhtransfer.ui.theme.HHTransferTheme
import com.accord.hhtransfer.ui.transfer.TransferScreen

private enum class Destination(val title: String, val icon: ImageVector) {
    Files("Files", Icons.Outlined.FolderOpen),
    Transfers("Transfers", Icons.Outlined.SwapVert),
    Commands("Commands", Icons.Outlined.Terminal),
    SmartNav("SmartNav", Icons.Outlined.Explore),
}

@Composable
fun App(
    connectionViewModel: ConnectionViewModel,
    fileBrowserViewModel: FileBrowserViewModel,
    transferViewModel: TransferViewModel,
    commandViewModel: CommandViewModel,
    smartNavViewModel: SmartNavViewModel,
    formatter: DisplayFormatter,
) {
    val connection by connectionViewModel.state.collectAsState()
    val transfers by transferViewModel.items.collectAsState()
    // The phone Files and Commands work on. Others may be connected too, for transfers and SmartNav.
    val activeDevice = connection.activeDevice
    val activeTransfers = transfers.count { !it.status.isFinished }
    var destination by remember { mutableStateOf(Destination.Files) }

    LaunchedEffect(activeDevice?.id) {
        fileBrowserViewModel.showDevice(activeDevice?.id)
    }
    LaunchedEffect(Unit) {
        transferViewModel.uploadCompleted.collect { deviceId ->
            if (deviceId == fileBrowserViewModel.state.value.deviceId) fileBrowserViewModel.refresh()
        }
    }

    HHTransferTheme {
        Surface(Modifier.fillMaxSize()) {
            Row {
                Sidebar(destination, activeTransfers, onNavigate = { destination = it }) {
                    ConnectionPanel(
                        state = connection,
                        onSelectDevice = connectionViewModel::selectDevice,
                        onConnect = connectionViewModel::connect,
                        onConnectAll = connectionViewModel::connectAll,
                        onDisconnect = connectionViewModel::disconnect,
                        modifier = Modifier.weight(1f),
                    )
                }
                VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Box(Modifier.weight(1f).fillMaxHeight()) {
                    when (destination) {
                        Destination.Files -> FileBrowserScreen(
                            viewModel = fileBrowserViewModel,
                            transferViewModel = transferViewModel,
                            formatter = formatter,
                            device = activeDevice,
                        )
                        Destination.Transfers -> TransferScreen(transferViewModel, formatter)
                        Destination.Commands -> CommandScreen(commandViewModel, device = activeDevice)
                        Destination.SmartNav -> SmartNavScreen(smartNavViewModel, formatter)
                    }
                }
            }
        }
    }
}

@Composable
private fun Sidebar(
    selected: Destination,
    activeTransfers: Int,
    onNavigate: (Destination) -> Unit,
    devices: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit,
) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, modifier = Modifier.width(272.dp).fillMaxHeight()) {
        Column(Modifier.padding(12.dp)) {
            Row(
                Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconBadge(
                    Icons.Outlined.Usb,
                    size = 32,
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                )
                Text("HHTransfer", style = MaterialTheme.typography.titleMedium)
            }
            Spacer(Modifier.height(12.dp))
            Destination.entries.forEach { item ->
                NavigationDrawerItem(
                    label = { Text(item.title, style = MaterialTheme.typography.titleSmall) },
                    icon = { Icon(item.icon, contentDescription = null) },
                    selected = item == selected,
                    onClick = { onNavigate(item) },
                    badge = {
                        if (item == Destination.Transfers && activeTransfers > 0) Badge { Text("$activeTransfers") }
                    },
                    shape = MaterialTheme.shapes.small,
                    colors = NavigationDrawerItemDefaults.colors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        selectedTextColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        unselectedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    ),
                    modifier = Modifier.height(44.dp),
                )
            }
            HorizontalDivider(Modifier.padding(vertical = 12.dp), color = MaterialTheme.colorScheme.outlineVariant)
            devices()
        }
    }
}
