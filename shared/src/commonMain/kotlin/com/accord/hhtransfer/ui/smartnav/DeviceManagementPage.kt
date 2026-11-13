package com.accord.hhtransfer.ui.smartnav

import com.accord.hhtransfer.ui.theme.cardBorder
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Computer
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.PhonelinkErase
import androidx.compose.material.icons.outlined.PhonelinkSetup
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.accord.hhtransfer.domain.model.DataSource
import com.accord.hhtransfer.presentation.devicemanagement.DeviceDatabaseUiState
import com.accord.hhtransfer.presentation.devicemanagement.DeviceDatabaseViewModel
import com.accord.hhtransfer.presentation.devicemanagement.DeviceFilesUiState
import com.accord.hhtransfer.presentation.devicemanagement.DeviceFilesViewModel
import com.accord.hhtransfer.presentation.port.DisplayFormatter
import com.accord.hhtransfer.ui.components.EmptyState
import com.accord.hhtransfer.ui.components.ErrorBanner
import com.accord.hhtransfer.ui.components.TooltipIconButton
import com.accord.hhtransfer.ui.theme.HHTheme
import com.accord.hhtransfer.ui.theme.Tone

/** The two halves of each Device management screen. */
internal enum class DeviceManagementTab(val title: String) { Database("Database"), Files("Files") }

/** Where Device management is: the two cards, or one of the screens they open. */
private enum class DeviceScreen { Home, ThisComputer, ConnectedDevices }

/**
 * Device management opens on two cards: This Computer (the work directory) and Connected devices (the
 * phones). Each opens a screen with SmartNav's database and folders, with add, edit and delete.
 */
@Composable
internal fun DeviceManagementPage(
    database: DeviceDatabaseViewModel,
    files: DeviceFilesViewModel,
    workDirectory: String,
    formatter: DisplayFormatter,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val dbState by database.state.collectAsState()
    val fileState by files.state.collectAsState()
    var screen by remember { mutableStateOf(DeviceScreen.Home) }
    var tab by remember { mutableStateOf(DeviceManagementTab.Database) }

    LaunchedEffect(workDirectory) {
        database.setWorkDirectory(workDirectory)
        files.setWorkDirectory(workDirectory)
    }
    val selectSource: (DataSource) -> Unit = { source ->
        database.selectSource(source)
        files.selectSource(source)
    }
    val open: (DeviceScreen) -> Unit = { next ->
        screen = next
        when (next) {
            DeviceScreen.ThisComputer -> selectSource(DataSource.Desktop)
            // Opening the phones picks the first one, unless one is already chosen.
            DeviceScreen.ConnectedDevices ->
                if (dbState.source !is DataSource.Phone) dbState.devices.firstOrNull()?.let { selectSource(DataSource.Phone(it.id)) }
            DeviceScreen.Home -> Unit
        }
    }

    // A phone plugged in while its screen is open is picked, and so fetched, straight away.
    LaunchedEffect(screen, dbState.devices.firstOrNull()?.id) {
        if (screen == DeviceScreen.ConnectedDevices && dbState.source !is DataSource.Phone) {
            dbState.devices.firstOrNull()?.let { selectSource(DataSource.Phone(it.id)) }
        }
    }

    Box(modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier.widthIn(max = 1280.dp).fillMaxSize().padding(horizontal = 24.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            when (screen) {
                DeviceScreen.Home -> Home(dbState, workDirectory, onBack, open)
                DeviceScreen.ThisComputer -> CompositionLocalProvider(LocalBackLabel provides "Device management") {
                    PageHeading(
                        Icons.Outlined.Computer, HHTheme.colors.info, "This Computer",
                        "The work directory's database and folders. Edits are saved here straight away.",
                    ) { screen = DeviceScreen.Home }
                    ManagementTabs(tab, { tab = it }, dbState, fileState, database, files, formatter)
                }
                DeviceScreen.ConnectedDevices -> CompositionLocalProvider(LocalBackLabel provides "Device management") {
                    PageHeading(
                        Icons.Outlined.PhoneAndroid, HHTheme.colors.info, "Connected devices",
                        "Fetched fresh from the phone and held temporarily. Nothing is saved to this computer unless you choose to.",
                    ) { screen = DeviceScreen.Home }
                    PhonePicker(dbState) { selectSource(DataSource.Phone(it)) }
                    when {
                        dbState.devices.isEmpty() && dbState.source !is DataSource.Phone -> EmptyState(
                            Icons.Outlined.PhonelinkErase, "No phones connected",
                            "Connect a phone with a USB cable. Its data is fetched as soon as it is connected and chosen here.",
                        )
                        dbState.source !is DataSource.Phone -> EmptyState(Icons.Outlined.PhoneAndroid, "Choose a phone", "Pick one of the connected phones above.")
                        else -> ManagementTabs(tab, { tab = it }, dbState, fileState, database, files, formatter)
                    }
                }
            }
        }
    }
}

// ---- The two cards

@Composable
private fun Home(dbState: DeviceDatabaseUiState, workDirectory: String, onBack: () -> Unit, open: (DeviceScreen) -> Unit) {
    Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(20.dp)) {
        PageHeading(
            Icons.Outlined.PhonelinkSetup, HHTheme.colors.info, "Device management",
            "SmartNav's database and folders: this computer's work directory, or what is on a connected phone.",
            onBack,
        )
        Columns(minWidth = 320, balanced = true) {
            listOf<@Composable () -> Unit>(
                {
                    ManagementCard(
                        icon = Icons.Outlined.Computer,
                        tone = HHTheme.colors.transferTile,
                        title = "This Computer",
                        description = "The work directory on this computer: its smartnav.db with waypoints, routes and zones, fetched tracks, and files saved from phones.",
                        lines = listOf(workDirectory),
                        action = "Open the work directory",
                    ) { open(DeviceScreen.ThisComputer) }
                },
                {
                    val devices = dbState.devices
                    ManagementCard(
                        icon = Icons.Outlined.PhoneAndroid,
                        tone = HHTheme.colors.updatesTile,
                        title = "Connected devices",
                        description = "Fetch a phone's database and SmartNav folders to look at and edit. Fetched data stays off this computer unless you save it here.",
                        lines = if (devices.isEmpty()) listOf("No phones connected") else devices.map { it.label },
                        action = if (devices.isEmpty()) "Waiting for a phone" else "Open ${plural(devices.size, "phone")}",
                        badge = {
                            if (devices.isEmpty()) Pill("None", HHTheme.colors.neutral) else Pill("${devices.size} connected", HHTheme.colors.success, dot = true)
                        },
                    ) { open(DeviceScreen.ConnectedDevices) }
                },
            )
        }
        InfoCallout(
            "A phone's data is fetched fresh each time it connects and is cleared when it is unplugged. " +
                "To keep it, use Save to this computer on the phone's Database tab, or Copy to this computer on its Files tab.",
        )
    }
}

/** A big card: what it holds, a line or two of status, and what clicking it does. */
@Composable
private fun ManagementCard(
    icon: ImageVector,
    tone: Tone,
    title: String,
    description: String,
    lines: List<String>,
    action: String,
    badge: @Composable () -> Unit = {},
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = cardBorder(),
        shadowElevation = 1.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(22.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Tile(icon, tone, size = 52.dp)
                Spacer(Modifier.weight(1f))
                badge()
            }
            Text(title, style = MaterialTheme.typography.titleLarge.copy(fontSize = 19.sp), modifier = Modifier.padding(top = 18.dp))
            Text(
                description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                minLines = 3,
                modifier = Modifier.padding(top = 4.dp),
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.padding(vertical = 14.dp))
            Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.height(64.dp)) {
                lines.take(2).forEach {
                    Text(it, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                if (lines.size > 2) Muted("and ${lines.size - 2} more")
            }
            Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(action, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, modifier = Modifier.weight(1f))
                Icon(Icons.AutoMirrored.Outlined.ArrowForward, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
            }
        }
    }
}

// ---- Inside a screen

/** One chip per connected phone, plus the chosen one while it is unplugged. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PhonePicker(state: DeviceDatabaseUiState, onSelect: (String) -> Unit) {
    val chosen = (state.source as? DataSource.Phone)?.deviceId
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp), itemVerticalAlignment = Alignment.CenterVertically) {
        state.devices.forEach { device -> PhoneChip(device.label, connected = true, selected = device.id == chosen) { onSelect(device.id) } }
        if (state.phoneDisconnected) PhoneChip(state.phoneLabel.orEmpty(), connected = false, selected = true) {}
    }
}

@Composable
private fun PhoneChip(label: String, connected: Boolean, selected: Boolean, onClick: () -> Unit) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(if (connected) label else "$label · disconnected") },
        leadingIcon = {
            Box {
                Icon(Icons.Outlined.PhoneAndroid, contentDescription = null, modifier = Modifier.size(16.dp))
                Box(
                    Modifier.align(Alignment.BottomEnd).size(7.dp)
                        .background(if (connected) HHTheme.colors.success.content else MaterialTheme.colorScheme.outline, CircleShape),
                )
            }
        },
    )
}

/** Database and Files, with the banners of whichever is showing. */
@Composable
private fun ColumnScope.ManagementTabs(
    tab: DeviceManagementTab,
    onTab: (DeviceManagementTab) -> Unit,
    dbState: DeviceDatabaseUiState,
    fileState: DeviceFilesUiState,
    database: DeviceDatabaseViewModel,
    files: DeviceFilesViewModel,
    formatter: DisplayFormatter,
) {
    SingleChoiceSegmentedButtonRow {
        DeviceManagementTab.entries.forEachIndexed { i, item ->
            SegmentedButton(
                selected = tab == item,
                onClick = { onTab(item) },
                shape = SegmentedButtonDefaults.itemShape(i, DeviceManagementTab.entries.size),
                modifier = Modifier.height(38.dp),
            ) { Text(item.title, style = MaterialTheme.typography.labelLarge) }
        }
    }
    val onDatabase = tab == DeviceManagementTab.Database
    val dismiss = if (onDatabase) database::dismissMessage else files::dismissMessage
    (if (onDatabase) dbState.error else fileState.error)?.let { ErrorBanner(it, onDismiss = dismiss) }
    (if (onDatabase) dbState.message else fileState.message)?.let { NoticeBanner(it, dismiss) }

    Card(Modifier.fillMaxWidth().weight(1f), padding = PaddingValues(0.dp)) {
        when (tab) {
            DeviceManagementTab.Database -> DatabaseTab(dbState, database, formatter)
            DeviceManagementTab.Files -> FilesTab(fileState, files, formatter)
        }
    }
}

@Composable
internal fun NoticeBanner(text: String, onDismiss: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().background(HHTheme.colors.success.container, MaterialTheme.shapes.small).padding(start = 14.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text, style = MaterialTheme.typography.bodyMedium, color = HHTheme.colors.success.content, modifier = Modifier.weight(1f).padding(vertical = 10.dp))
        TooltipIconButton(Icons.Outlined.Close, "Dismiss", onDismiss, tint = HHTheme.colors.success.content)
    }
}
