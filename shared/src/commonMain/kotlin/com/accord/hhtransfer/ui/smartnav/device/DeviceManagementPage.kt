package com.accord.hhtransfer.ui.smartnav.device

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
import com.accord.hhtransfer.presentation.common.asString
import com.accord.hhtransfer.presentation.devicemanagement.DeviceDatabaseUiState
import com.accord.hhtransfer.presentation.devicemanagement.DeviceDatabaseViewModel
import com.accord.hhtransfer.presentation.devicemanagement.DeviceFilesUiState
import com.accord.hhtransfer.presentation.devicemanagement.DeviceFilesViewModel
import com.accord.hhtransfer.presentation.devicemanagement.DeviceInfoViewModel
import com.accord.hhtransfer.presentation.devicemanagement.DeviceStorageViewModel
import com.accord.hhtransfer.presentation.port.DisplayFormatter
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.common_dismiss
import com.accord.hhtransfer.resources.count_device
import com.accord.hhtransfer.resources.devices_choose_device
import com.accord.hhtransfer.resources.devices_computer
import com.accord.hhtransfer.resources.devices_computer_description
import com.accord.hhtransfer.resources.devices_connect_device_usb_cable_data
import com.accord.hhtransfer.resources.devices_connected
import com.accord.hhtransfer.resources.devices_connected_devices
import com.accord.hhtransfer.resources.devices_device_management
import com.accord.hhtransfer.resources.devices_disconnected
import com.accord.hhtransfer.resources.devices_edits_saved_straight_away
import com.accord.hhtransfer.resources.devices_fetch_devices_database_smartnav_folders
import com.accord.hhtransfer.resources.devices_more
import com.accord.hhtransfer.resources.devices_no_devices_connected
import com.accord.hhtransfer.resources.devices_none
import com.accord.hhtransfer.resources.devices_nothing_saved_computer_unless_you
import com.accord.hhtransfer.resources.devices_open
import com.accord.hhtransfer.resources.devices_open_work_directory
import com.accord.hhtransfer.resources.devices_devices_data_cleared_when_unplugged
import com.accord.hhtransfer.resources.devices_pick_one_connected_devices_above
import com.accord.hhtransfer.resources.devices_waiting_device
import com.accord.hhtransfer.ui.components.EmptyState
import com.accord.hhtransfer.ui.components.ErrorBanner
import com.accord.hhtransfer.ui.components.TooltipIconButton
import com.accord.hhtransfer.ui.navigation.BackHandler
import com.accord.hhtransfer.ui.smartnav.common.Card
import com.accord.hhtransfer.ui.smartnav.common.Columns
import com.accord.hhtransfer.ui.smartnav.common.InfoCallout
import com.accord.hhtransfer.ui.smartnav.common.LocalBackLabel
import com.accord.hhtransfer.ui.smartnav.common.Muted
import com.accord.hhtransfer.ui.smartnav.common.PageHeading
import com.accord.hhtransfer.ui.smartnav.common.Pill
import com.accord.hhtransfer.ui.smartnav.common.Tile
import com.accord.hhtransfer.ui.smartnav.common.countOf
import com.accord.hhtransfer.ui.smartnav.navigation.color
import com.accord.hhtransfer.ui.theme.HHTheme
import com.accord.hhtransfer.ui.theme.Tone
import com.accord.hhtransfer.ui.theme.cardBorder
import org.jetbrains.compose.resources.stringResource

/**
 * Device management opens on two cards: This Computer (the work directory) and Connected devices (the
 * devices). Each opens a screen with SmartNav's database and folders, with add, edit and delete; a device
 * also has Info: its versions, serial and battery, and how much of it SmartNav takes.
 */
@Composable
internal fun DeviceManagementPage(
    database: DeviceDatabaseViewModel,
    files: DeviceFilesViewModel,
    deviceInfo: DeviceInfoViewModel,
    deviceStorage: DeviceStorageViewModel,
    workDirectory: String,
    formatter: DisplayFormatter,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val dbState by database.state.collectAsState()
    val fileState by files.state.collectAsState()
    val infoState by deviceInfo.state.collectAsState()
    val storageState by deviceStorage.state.collectAsState()
    var screen by remember { mutableStateOf(DeviceScreen.Home) }
    var tab by remember { mutableStateOf(DeviceManagementTab.Database) }
    // Back leaves This Computer or Connected devices for the two cards; from the cards the page goes back.
    BackHandler(screen != DeviceScreen.Home) { screen = DeviceScreen.Home }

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
            // Opening the devices picks the first one, unless one is already chosen.
            DeviceScreen.ConnectedDevices ->
                if (dbState.source !is DataSource.Device) dbState.devices.firstOrNull()?.let { selectSource(DataSource.Device(it.id)) }
            DeviceScreen.Home -> Unit
        }
    }

    // A device plugged in while its screen is open is picked, and so fetched, straight away.
    LaunchedEffect(screen, dbState.devices.firstOrNull()?.id) {
        if (screen == DeviceScreen.ConnectedDevices && dbState.source !is DataSource.Device) {
            dbState.devices.firstOrNull()?.let { selectSource(DataSource.Device(it.id)) }
        }
    }

    Box(modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier.widthIn(max = 1280.dp).fillMaxSize().padding(horizontal = 24.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            when (screen) {
                DeviceScreen.Home -> Home(dbState, workDirectory, onBack, open)
                DeviceScreen.ThisComputer -> CompositionLocalProvider(LocalBackLabel provides stringResource(Res.string.devices_device_management)) {
                    PageHeading(
                        Icons.Outlined.Computer, HHTheme.colors.info, stringResource(Res.string.devices_computer),
                        stringResource(Res.string.devices_edits_saved_straight_away),
                    ) { screen = DeviceScreen.Home }
                    // This Computer has no Info tab; coming back from a device's, show its database.
                    val shown = if (tab.deviceOnly) DeviceManagementTab.Database else tab
                    ManagementTabs(shown, { tab = it }, dbState, fileState, database, files, formatter, storage = null, info = null)
                }
                DeviceScreen.ConnectedDevices -> CompositionLocalProvider(LocalBackLabel provides stringResource(Res.string.devices_device_management)) {
                    PageHeading(
                        Icons.Outlined.PhoneAndroid, HHTheme.colors.info, stringResource(Res.string.devices_connected_devices),
                        stringResource(Res.string.devices_nothing_saved_computer_unless_you),
                    ) { screen = DeviceScreen.Home }
                    DevicePicker(dbState) { selectSource(DataSource.Device(it)) }
                    when {
                        dbState.devices.isEmpty() && dbState.source !is DataSource.Device -> EmptyState(
                            Icons.Outlined.PhonelinkErase, stringResource(Res.string.devices_no_devices_connected),
                            stringResource(Res.string.devices_connect_device_usb_cable_data),
                        )
                        dbState.source !is DataSource.Device -> EmptyState(Icons.Outlined.PhoneAndroid, stringResource(Res.string.devices_choose_device), stringResource(Res.string.devices_pick_one_connected_devices_above))
                        else -> {
                            val id = (dbState.source as DataSource.Device).deviceId
                            val label = dbState.devices.firstOrNull { it.id == id }?.label ?: dbState.deviceLabel.orEmpty()
                            // A device that has been unplugged can't be read.
                            val connected = dbState.devices.any { it.id == id }
                            val storage = DeviceStorage(label, storageState.devices[id], onCalculate = if (connected) ({ deviceStorage.calculate(id) }) else null)
                            val info = ChosenDeviceInfo(label, infoState.devices[id], onRefresh = if (connected) ({ deviceInfo.refresh(id) }) else null)
                            // Read the first time the Info tab shows this device.
                            if (tab == DeviceManagementTab.Info && connected) LaunchedEffect(id) { deviceInfo.load(id) }
                            // Storage is read as soon as a device is shown here, whichever tab is open, so it is ready by the time it's looked at.
                            if (connected) LaunchedEffect(id) { deviceStorage.load(id) }
                            ManagementTabs(tab, { tab = it }, dbState, fileState, database, files, formatter, storage, info)
                        }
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
            Icons.Outlined.PhonelinkSetup, HHTheme.colors.info, stringResource(Res.string.devices_device_management),
            null,
            onBack,
        )
        Columns(minWidth = 320, balanced = true) {
            listOf<@Composable () -> Unit>(
                {
                    ManagementCard(
                        icon = Icons.Outlined.Computer,
                        tone = HHTheme.colors.transferTile,
                        title = stringResource(Res.string.devices_computer),
                        description = stringResource(Res.string.devices_computer_description),
                        lines = listOf(workDirectory),
                        action = stringResource(Res.string.devices_open_work_directory),
                    ) { open(DeviceScreen.ThisComputer) }
                },
                {
                    val devices = dbState.devices
                    ManagementCard(
                        icon = Icons.Outlined.PhoneAndroid,
                        tone = HHTheme.colors.updatesTile,
                        title = stringResource(Res.string.devices_connected_devices),
                        description = stringResource(Res.string.devices_fetch_devices_database_smartnav_folders),
                        lines = if (devices.isEmpty()) listOf(stringResource(Res.string.devices_no_devices_connected)) else devices.map { it.label },
                        action = if (devices.isEmpty()) stringResource(Res.string.devices_waiting_device) else stringResource(Res.string.devices_open, countOf(Res.plurals.count_device, devices.size)),
                        badge = {
                            if (devices.isEmpty()) Pill(stringResource(Res.string.devices_none), HHTheme.colors.neutral) else Pill(stringResource(Res.string.devices_connected, devices.size), HHTheme.colors.success, dot = true)
                        },
                    ) { open(DeviceScreen.ConnectedDevices) }
                },
            )
        }
        InfoCallout(
            stringResource(Res.string.devices_devices_data_cleared_when_unplugged),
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
                if (lines.size > 2) Muted(stringResource(Res.string.devices_more, lines.size - 2))
            }
            Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(action, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, modifier = Modifier.weight(1f))
                Icon(Icons.AutoMirrored.Outlined.ArrowForward, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
            }
        }
    }
}

// ---- Inside a screen

/** One chip per connected device, plus the chosen one while it is unplugged. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DevicePicker(state: DeviceDatabaseUiState, onSelect: (String) -> Unit) {
    val chosen = (state.source as? DataSource.Device)?.deviceId
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp), itemVerticalAlignment = Alignment.CenterVertically) {
        state.devices.forEach { device -> DeviceChip(device.label, connected = true, selected = device.id == chosen) { onSelect(device.id) } }
        if (state.deviceDisconnected) DeviceChip(state.deviceLabel.orEmpty(), connected = false, selected = true) {}
    }
}

@Composable
private fun DeviceChip(label: String, connected: Boolean, selected: Boolean, onClick: () -> Unit) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(if (connected) label else stringResource(Res.string.devices_disconnected, label)) },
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

/**
 * Database and Files (and Info, for a device), with the banners of whichever is showing. Info has no
 * banners of its own.
 */
@Composable
private fun ColumnScope.ManagementTabs(
    tab: DeviceManagementTab,
    onTab: (DeviceManagementTab) -> Unit,
    dbState: DeviceDatabaseUiState,
    fileState: DeviceFilesUiState,
    database: DeviceDatabaseViewModel,
    files: DeviceFilesViewModel,
    formatter: DisplayFormatter,
    storage: DeviceStorage?,
    info: ChosenDeviceInfo?,
) {
    val tabs = DeviceManagementTab.entries.filter { info != null || !it.deviceOnly }
    SingleChoiceSegmentedButtonRow {
        tabs.forEachIndexed { i, item ->
            SegmentedButton(
                selected = tab == item,
                onClick = { onTab(item) },
                shape = SegmentedButtonDefaults.itemShape(i, tabs.size),
                modifier = Modifier.height(38.dp),
            ) { Text(stringResource(item.title), style = MaterialTheme.typography.labelLarge) }
        }
    }
    if (tab == DeviceManagementTab.Database || tab == DeviceManagementTab.Files) {
        val onDatabase = tab == DeviceManagementTab.Database
        val dismiss = if (onDatabase) database::dismissMessage else files::dismissMessage
        (if (onDatabase) dbState.error else fileState.error)?.let { ErrorBanner(it.asString(), onDismiss = dismiss) }
        (if (onDatabase) dbState.message else fileState.message)?.let { NoticeBanner(it.asString(), dismiss) }
    }

    Card(Modifier.fillMaxWidth().weight(1f), padding = PaddingValues(0.dp)) {
        when (tab) {
            DeviceManagementTab.Database -> DatabaseTab(dbState, database, formatter)
            DeviceManagementTab.Files -> FilesTab(fileState, files, formatter)
            DeviceManagementTab.Info -> if (info != null && storage != null) DeviceInfoTab(info, storage, formatter)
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
        TooltipIconButton(Icons.Outlined.Close, stringResource(Res.string.common_dismiss), onDismiss, tint = HHTheme.colors.success.content)
    }
}
