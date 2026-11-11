package com.accord.hhtransfer.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.accord.hhtransfer.presentation.command.CommandViewModel
import com.accord.hhtransfer.presentation.connection.ConnectionViewModel
import com.accord.hhtransfer.presentation.files.FileBrowserViewModel
import com.accord.hhtransfer.presentation.maps.MapViewerViewModel
import com.accord.hhtransfer.presentation.navigation.NavigationDataViewModel
import com.accord.hhtransfer.presentation.updates.AppUpdateViewModel
import com.accord.hhtransfer.presentation.port.DisplayFormatter
import com.accord.hhtransfer.presentation.smartnav.SmartNavViewModel
import com.accord.hhtransfer.presentation.transfer.TransferViewModel
import com.accord.hhtransfer.ui.command.CommandScreen
import com.accord.hhtransfer.ui.connection.ConnectionPanel
import com.accord.hhtransfer.ui.files.FileBrowserScreen
import com.accord.hhtransfer.ui.smartnav.SmartNavScreen
import com.accord.hhtransfer.ui.theme.HHTransferTheme
import com.accord.hhtransfer.ui.theme.SidebarColors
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
    mapViewerViewModel: MapViewerViewModel,
    navigationViewModel: NavigationDataViewModel,
    appUpdateViewModel: AppUpdateViewModel,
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
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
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
                        Destination.SmartNav -> SmartNavScreen(
                            smartNavViewModel,
                            mapViewerViewModel,
                            navigationViewModel,
                            appUpdateViewModel,
                            formatter,
                            activeTransfers = activeTransfers,
                            onOpenTransfers = { destination = Destination.Transfers },
                        )
                    }
                }
            }
        }
    }
}

/** The ink sidebar: dark in light and dark mode alike. */
@Composable
private fun Sidebar(
    selected: Destination,
    activeTransfers: Int,
    onNavigate: (Destination) -> Unit,
    devices: @Composable ColumnScope.() -> Unit,
) {
    Column(
        Modifier.width(248.dp).fillMaxHeight().background(SidebarColors.background).padding(horizontal = 12.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Row(
            Modifier.padding(start = 8.dp, end = 8.dp, top = 4.dp, bottom = 18.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(32.dp).background(SidebarColors.logo, RoundedCornerShape(9.dp)), contentAlignment = Alignment.Center) {
                Icon(Icons.Outlined.SwapHoriz, contentDescription = null, tint = SidebarColors.textStrong, modifier = Modifier.size(18.dp))
            }
            Column {
                Text("HHTransfer", style = MaterialTheme.typography.titleMedium, color = SidebarColors.textStrong)
                Text("Handheld provisioning", style = MaterialTheme.typography.bodySmall, color = SidebarColors.textMuted)
            }
        }
        SidebarLabel("Workspace")
        Destination.entries.forEach { item ->
            val isSelected = item == selected
            NavigationDrawerItem(
                label = {
                    Text(item.title, style = MaterialTheme.typography.titleSmall, fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium)
                },
                icon = { Icon(item.icon, contentDescription = null, modifier = Modifier.size(18.dp)) },
                selected = isSelected,
                onClick = { onNavigate(item) },
                badge = {
                    if (item == Destination.Transfers && activeTransfers > 0) {
                        Text(
                            "$activeTransfers",
                            style = MaterialTheme.typography.labelSmall,
                            color = SidebarColors.textStrong,
                            modifier = Modifier.background(SidebarColors.logo, CircleShape).padding(horizontal = 7.dp, vertical = 1.dp),
                        )
                    }
                },
                shape = MaterialTheme.shapes.small,
                colors = NavigationDrawerItemDefaults.colors(
                    selectedContainerColor = SidebarColors.activeItem,
                    unselectedContainerColor = SidebarColors.background,
                    selectedIconColor = SidebarColors.activeIcon,
                    unselectedIconColor = SidebarColors.text,
                    selectedTextColor = SidebarColors.textStrong,
                    unselectedTextColor = SidebarColors.text,
                ),
                modifier = Modifier.height(40.dp),
            )
        }
        HorizontalDivider(Modifier.padding(horizontal = 4.dp, vertical = 14.dp), color = SidebarColors.divider)
        devices()
    }
}

@Composable
internal fun SidebarLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        color = SidebarColors.textMuted,
        modifier = modifier.padding(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 6.dp),
    )
}
