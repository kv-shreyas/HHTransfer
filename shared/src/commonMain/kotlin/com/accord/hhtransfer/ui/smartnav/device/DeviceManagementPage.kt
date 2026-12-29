package com.accord.hhtransfer.ui.smartnav.device

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Computer
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.accord.hhtransfer.domain.model.DataSource
import com.accord.hhtransfer.presentation.common.asString
import com.accord.hhtransfer.presentation.devicemanagement.DatabaseCategory
import com.accord.hhtransfer.presentation.devicemanagement.DeviceCopyState
import com.accord.hhtransfer.presentation.devicemanagement.DeviceDatabaseUiState
import com.accord.hhtransfer.presentation.devicemanagement.DeviceDatabaseViewModel
import com.accord.hhtransfer.presentation.devicemanagement.DeviceFilesUiState
import com.accord.hhtransfer.presentation.devicemanagement.DeviceFilesViewModel
import com.accord.hhtransfer.presentation.devicemanagement.DeviceInfoViewModel
import com.accord.hhtransfer.presentation.devicemanagement.DeviceStorageViewModel
import com.accord.hhtransfer.presentation.port.DisplayFormatter
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.common_dismiss
import com.accord.hhtransfer.resources.dm_cleared_note
import com.accord.hhtransfer.resources.dm_connected
import com.accord.hhtransfer.resources.dm_connected_devices
import com.accord.hhtransfer.resources.dm_connected_of
import com.accord.hhtransfer.resources.dm_data_cleared
import com.accord.hhtransfer.resources.dm_disconnected
import com.accord.hhtransfer.resources.dm_fetched
import com.accord.hhtransfer.resources.dm_fetched_at
import com.accord.hhtransfer.resources.dm_fetched_temporary
import com.accord.hhtransfer.resources.dm_no_devices
import com.accord.hhtransfer.resources.dm_no_match
import com.accord.hhtransfer.resources.dm_not_fetched
import com.accord.hhtransfer.resources.dm_not_fetched_yet
import com.accord.hhtransfer.resources.dm_summary
import com.accord.hhtransfer.resources.dm_this_computer
import com.accord.hhtransfer.resources.dm_unsaved
import com.accord.hhtransfer.resources.dm_work_directory
import com.accord.hhtransfer.resources.dm_work_directory_detail
import com.accord.hhtransfer.resources.td_search
import com.accord.hhtransfer.ui.components.ErrorBanner
import com.accord.hhtransfer.ui.components.TooltipIconButton
import com.accord.hhtransfer.ui.smartnav.common.BandSummary
import com.accord.hhtransfer.ui.smartnav.common.HeroColors
import com.accord.hhtransfer.ui.smartnav.common.ListCaption
import com.accord.hhtransfer.ui.smartnav.common.Pill
import com.accord.hhtransfer.ui.smartnav.navigation.SearchBox
import com.accord.hhtransfer.ui.theme.CodeTextStyle
import com.accord.hhtransfer.ui.theme.HHTheme
import com.accord.hhtransfer.ui.theme.brandHeadingFont
import org.jetbrains.compose.resources.stringResource

/** From this many devices, the list gets a search box. */
private const val SEARCH_FROM = 5

/** "7 connected" in the dark band. */
@Composable
internal fun DeviceManagementSummary(database: DeviceDatabaseViewModel) {
    val state by database.state.collectAsState()
    val count = state.devices.size
    BandSummary(stringResource(Res.string.dm_summary, count), count.toString())
}

/**
 * Device management: on the left the sources, this computer's work directory and each device seen this
 * session (connected or unplugged); on the right the chosen one, with Info (a device's versions, battery
 * and storage), Database (SmartNav's database, with add, edit and delete) and Files (its SmartNav folders).
 * A device's database and files are a fetched, temporary copy until saved.
 */
@Composable
internal fun DeviceManagementPage(
    database: DeviceDatabaseViewModel,
    files: DeviceFilesViewModel,
    deviceInfo: DeviceInfoViewModel,
    deviceStorage: DeviceStorageViewModel,
    workDirectory: String,
    formatter: DisplayFormatter,
    modifier: Modifier = Modifier,
) {
    val dbState by database.state.collectAsState()
    val fileState by files.state.collectAsState()
    val infoState by deviceInfo.state.collectAsState()
    val storageState by deviceStorage.state.collectAsState()
    var tab by remember { mutableStateOf(DeviceManagementTab.Info) }

    LaunchedEffect(workDirectory) {
        database.setWorkDirectory(workDirectory)
        files.setWorkDirectory(workDirectory)
    }
    val selectSource: (DataSource) -> Unit = { source ->
        database.selectSource(source)
        files.selectSource(source)
    }

    Row(modifier.fillMaxSize()) {
        Sources(dbState, formatter, selectSource, Modifier.width(340.dp).fillMaxHeight())
        VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Column(Modifier.weight(1f).fillMaxHeight().background(MaterialTheme.colorScheme.surfaceContainerLow)) {
            when (val source = dbState.source) {
                DataSource.Desktop -> {
                    // The work directory has no Info tab; coming from a device's, show its database.
                    val shown = if (tab.deviceOnly) DeviceManagementTab.Database else tab
                    SourceHeader(
                        title = stringResource(Res.string.dm_work_directory),
                        status = null,
                        detail = { Text(workDirectory, style = CodeTextStyle.copy(fontSize = 12.sp), color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        tabs = DeviceManagementTab.entries.filter { !it.deviceOnly },
                        tab = shown,
                        onTab = { tab = it },
                        state = dbState,
                    )
                    TabContent(shown, dbState, fileState, database, files, formatter, storage = null, info = null)
                }
                is DataSource.Device -> {
                    val id = source.deviceId
                    val label = dbState.devices.firstOrNull { it.id == id }?.label ?: dbState.deviceLabel.orEmpty()
                    // A device that has been unplugged can't be read.
                    val connected = dbState.devices.any { it.id == id }
                    val copy = dbState.deviceCopies[id]
                    SourceHeader(
                        title = label,
                        status = {
                            if (connected) Pill(stringResource(Res.string.dm_connected), HHTheme.colors.success, dot = true)
                            else Pill(stringResource(Res.string.dm_disconnected), HHTheme.colors.warning, dot = true)
                        },
                        detail = {
                            Text(
                                when {
                                    !connected -> stringResource(Res.string.dm_cleared_note)
                                    copy == null -> stringResource(Res.string.dm_not_fetched_yet)
                                    else -> stringResource(Res.string.dm_fetched_temporary, formatter.date(copy.fetchedAtEpochMs))
                                },
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        },
                        tabs = DeviceManagementTab.entries,
                        tab = tab,
                        onTab = { tab = it },
                        state = dbState,
                    )
                    val storage = DeviceStorage(label, storageState.devices[id], onCalculate = if (connected) ({ deviceStorage.calculate(id) }) else null)
                    val info = ChosenDeviceInfo(label, infoState.devices[id], onRefresh = if (connected) ({ deviceInfo.refresh(id) }) else null)
                    // Read the first time the Info tab shows this device.
                    if (tab == DeviceManagementTab.Info && connected) LaunchedEffect(id) { deviceInfo.load(id) }
                    // Storage is read as soon as a device is chosen, whichever tab is open, so it is ready by the time it's looked at.
                    if (connected) LaunchedEffect(id) { deviceStorage.load(id) }
                    TabContent(tab, dbState, fileState, database, files, formatter, storage, info)
                }
            }
        }
    }
}

// ---- Sources

/**
 * This computer's work directory, then every device seen this session: fetched, not fetched yet, or
 * unplugged (its data cleared). A search box once there are several.
 */
@Composable
private fun Sources(state: DeviceDatabaseUiState, formatter: DisplayFormatter, onSelect: (DataSource) -> Unit, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    var query by remember { mutableStateOf("") }
    val connectedIds = state.devices.map { it.id }.toSet()
    // Connected devices first, in the order they were plugged in, then the unplugged ones still remembered.
    val all: List<Pair<String, String>> = state.devices.map { it.id to it.label } +
        state.labels.filterKeys { it !in connectedIds }.map { (id, label) -> id to label }
    val chosen = (state.source as? DataSource.Device)?.deviceId
    Column(modifier.background(colors.surfaceContainerLowest)) {
        Box(Modifier.padding(start = 16.dp, end = 16.dp, top = 18.dp, bottom = 8.dp)) { ListCaption(stringResource(Res.string.dm_this_computer)) }
        Box(Modifier.padding(horizontal = 10.dp)) {
            SourceRow(
                icon = Icons.Outlined.Computer,
                dark = true,
                title = stringResource(Res.string.dm_work_directory),
                detail = stringResource(Res.string.dm_work_directory_detail),
                selected = state.source == DataSource.Desktop,
                status = null,
            ) { onSelect(DataSource.Desktop) }
        }
        Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) { ListCaption(stringResource(Res.string.dm_connected_devices)) }
            if (all.isNotEmpty()) ListCaption(stringResource(Res.string.dm_connected_of, connectedIds.size, all.size))
        }
        if (all.size >= SEARCH_FROM) {
            Box(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 8.dp)) { SearchBox(query, stringResource(Res.string.td_search, all.size)) { query = it } }
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            val shown = all.filter { it.second.contains(query.trim(), ignoreCase = true) }
            when {
                all.isEmpty() -> Text(stringResource(Res.string.dm_no_devices), fontSize = 13.sp, color = colors.onSurfaceVariant, modifier = Modifier.padding(6.dp))
                shown.isEmpty() -> Text(stringResource(Res.string.dm_no_match, query.trim()), fontSize = 13.sp, color = colors.onSurfaceVariant, modifier = Modifier.padding(6.dp))
            }
            shown.forEach { (id, label) ->
                val connected = id in connectedIds
                val copy = state.deviceCopies[id]
                SourceRow(
                    icon = Icons.Outlined.PhoneAndroid,
                    dark = false,
                    title = label,
                    detail = when {
                        !connected -> stringResource(Res.string.dm_data_cleared)
                        copy == null -> stringResource(Res.string.dm_not_fetched_yet)
                        else -> stringResource(Res.string.dm_fetched_at, formatter.date(copy.fetchedAtEpochMs))
                    },
                    selected = id == chosen,
                    status = { DeviceStatus(connected, copy) },
                ) { onSelect(DataSource.Device(id)) }
            }
        }
        Row(
            Modifier.padding(16.dp).fillMaxWidth().background(colors.surfaceContainerLow, RoundedCornerShape(14.dp)).padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(Icons.Outlined.Info, contentDescription = null, tint = colors.onSurfaceVariant, modifier = Modifier.size(16.dp))
            Text(stringResource(Res.string.dm_cleared_note), fontSize = 12.sp, lineHeight = 18.sp, color = colors.onSurfaceVariant)
        }
    }
}

/** Fetched, Unsaved, Not fetched, or Disconnected. */
@Composable
private fun DeviceStatus(connected: Boolean, copy: DeviceCopyState?) = when {
    !connected -> Pill(stringResource(Res.string.dm_disconnected), HHTheme.colors.warning, dot = true)
    copy == null -> Pill(stringResource(Res.string.dm_not_fetched), HHTheme.colors.neutral, dot = true)
    copy.unsaved -> Pill(stringResource(Res.string.dm_unsaved), HHTheme.colors.warning, dot = true)
    else -> Pill(stringResource(Res.string.dm_fetched), HHTheme.colors.success, dot = true)
}

@Composable
private fun SourceRow(
    icon: ImageVector,
    dark: Boolean,
    title: String,
    detail: String,
    selected: Boolean,
    status: (@Composable () -> Unit)?,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(14.dp)
    Row(
        Modifier.fillMaxWidth().clip(shape)
            .background(if (selected) colors.surfaceContainer else colors.surfaceContainerLowest)
            .border(1.dp, if (selected) colors.outlineVariant else Color.Transparent, shape)
            .selectable(selected, role = Role.Tab, onClick = onClick)
            .padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(38.dp).background(if (dark) HeroColors.Ink else colors.surfaceContainer, RoundedCornerShape(11.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = if (dark) Color.White else colors.onSurface, modifier = Modifier.size(18.dp))
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(detail, fontSize = 12.sp, color = colors.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        status?.invoke()
    }
}

// ---- The chosen source

/** Its name with Connected or Disconnected, what is shown (a fetched copy, the work directory), and the tabs. */
@Composable
private fun SourceHeader(
    title: String,
    status: (@Composable () -> Unit)?,
    detail: @Composable () -> Unit,
    tabs: List<DeviceManagementTab>,
    tab: DeviceManagementTab,
    onTab: (DeviceManagementTab) -> Unit,
    state: DeviceDatabaseUiState,
) {
    val colors = MaterialTheme.colorScheme
    val line = colors.outlineVariant
    Column(
        Modifier.fillMaxWidth().background(colors.surfaceContainerLowest)
            .drawBehind { drawLine(line, Offset(0f, size.height - 0.5f), Offset(size.width, size.height - 0.5f), 1.dp.toPx()) }
            .padding(start = 24.dp, end = 24.dp, top = 18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(title, fontFamily = brandHeadingFont(), fontSize = 24.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            status?.invoke()
            Box(Modifier.weight(1f, fill = false)) { detail() }
        }
        Row {
            tabs.forEach { item ->
                // Database carries how many records it holds, once read.
                val count = if (item == DeviceManagementTab.Database && state.hasDatabase) DatabaseCategory.entries.sumOf(state::count) else null
                UnderlineTab(stringResource(item.title), count, tab == item) { onTab(item) }
            }
        }
    }
}

@Composable
private fun UnderlineTab(title: String, count: Int?, selected: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val accent = colors.primary
    Row(
        Modifier.padding(end = 20.dp).height(44.dp)
            .selectable(selected, role = Role.Tab, onClick = onClick)
            .drawBehind { if (selected) drawLine(accent, Offset(0f, size.height - 1.dp.toPx()), Offset(size.width, size.height - 1.dp.toPx()), 2.dp.toPx()) }
            .padding(horizontal = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = if (selected) colors.onSurface else colors.onSurfaceVariant)
        if (count != null) {
            Text(
                count.toString(),
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.onSurfaceVariant,
                modifier = Modifier.background(colors.surfaceContainer, RoundedCornerShape(50)).padding(horizontal = 8.dp, vertical = 1.dp),
            )
        }
    }
}

/**
 * The open tab, with the banners of whichever is showing (Info has none of its own). Each lays out its
 * own white cards and tables on the page's background.
 */
@Composable
private fun ColumnScope.TabContent(
    tab: DeviceManagementTab,
    dbState: DeviceDatabaseUiState,
    fileState: DeviceFilesUiState,
    database: DeviceDatabaseViewModel,
    files: DeviceFilesViewModel,
    formatter: DisplayFormatter,
    storage: DeviceStorage?,
    info: ChosenDeviceInfo?,
) {
    if (tab == DeviceManagementTab.Database || tab == DeviceManagementTab.Files) {
        val onDatabase = tab == DeviceManagementTab.Database
        val dismiss = if (onDatabase) database::dismissMessage else files::dismissMessage
        val error = if (onDatabase) dbState.error else fileState.error
        val message = if (onDatabase) dbState.message else fileState.message
        if (error != null || message != null) {
            Column(Modifier.padding(start = 24.dp, end = 24.dp, top = 14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                error?.let { ErrorBanner(it.asString(), onDismiss = dismiss) }
                message?.let { NoticeBanner(it.asString(), dismiss) }
            }
        }
    }
    Box(Modifier.weight(1f).fillMaxWidth()) {
        when (tab) {
            DeviceManagementTab.Info -> if (info != null && storage != null) DeviceInfoTab(info, storage, formatter)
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
        TooltipIconButton(Icons.Outlined.Close, stringResource(Res.string.common_dismiss), onDismiss, tint = HHTheme.colors.success.content)
    }
}
