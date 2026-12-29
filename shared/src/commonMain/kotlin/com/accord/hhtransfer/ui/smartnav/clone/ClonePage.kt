package com.accord.hhtransfer.ui.smartnav.clone

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.accord.hhtransfer.domain.model.LocalFolder
import com.accord.hhtransfer.domain.model.SmartNavDatabase
import com.accord.hhtransfer.domain.model.SmartNavLayout
import com.accord.hhtransfer.domain.model.StorageSpace
import com.accord.hhtransfer.domain.model.UsbDevice
import com.accord.hhtransfer.presentation.common.asString
import com.accord.hhtransfer.presentation.devicemanagement.DeviceInfoViewModel
import com.accord.hhtransfer.presentation.port.DisplayFormatter
import com.accord.hhtransfer.presentation.smartnav.SmartNavTask
import com.accord.hhtransfer.presentation.smartnav.SmartNavUiState
import com.accord.hhtransfer.presentation.smartnav.SmartNavViewModel
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.cl_checked_none
import com.accord.hhtransfer.resources.cl_checked_replacing
import com.accord.hhtransfer.resources.cl_clear_all
import com.accord.hhtransfer.resources.cl_collapse
import com.accord.hhtransfer.resources.cl_drop
import com.accord.hhtransfer.resources.cl_drop_strong
import com.accord.hhtransfer.resources.cl_edit_in_credentials
import com.accord.hhtransfer.resources.cl_expand
import com.accord.hhtransfer.resources.cl_footer_title
import com.accord.hhtransfer.resources.cl_free
import com.accord.hhtransfer.resources.cl_goes_to
import com.accord.hhtransfer.resources.cl_keep_connected
import com.accord.hhtransfer.resources.cl_kept_in_work_directory
import com.accord.hhtransfer.resources.cl_no_conflicts
import com.accord.hhtransfer.resources.cl_no_devices
import com.accord.hhtransfer.resources.cl_not_checked
import com.accord.hhtransfer.resources.cl_not_cloned
import com.accord.hhtransfer.resources.cl_not_enough_room
import com.accord.hhtransfer.resources.cl_reading_space
import com.accord.hhtransfer.resources.cl_select_all
import com.accord.hhtransfer.resources.cl_sent_from_waypoints
import com.accord.hhtransfer.resources.cl_stat_files
import com.accord.hhtransfer.resources.cl_stat_folders
import com.accord.hhtransfer.resources.cl_stat_size
import com.accord.hhtransfer.resources.cl_status_not_checked
import com.accord.hhtransfer.resources.cl_summary
import com.accord.hhtransfer.resources.cl_ticked
import com.accord.hhtransfer.resources.cl_to_replace
import com.accord.hhtransfer.resources.clone_check_device
import com.accord.hhtransfer.resources.clone_files
import com.accord.hhtransfer.resources.clone_folder
import com.accord.hhtransfer.resources.clone_folders_to_clone
import com.accord.hhtransfer.resources.clone_location
import com.accord.hhtransfer.resources.clone_no_folders
import com.accord.hhtransfer.resources.clone_sd_card
import com.accord.hhtransfer.resources.clone_smartnav_root
import com.accord.hhtransfer.resources.clone_tick_folder
import com.accord.hhtransfer.resources.clone_tick_target
import com.accord.hhtransfer.resources.clone_to_devices
import com.accord.hhtransfer.resources.count_device
import com.accord.hhtransfer.resources.count_file
import com.accord.hhtransfer.resources.count_folder
import com.accord.hhtransfer.resources.settings_staging_folder
import com.accord.hhtransfer.resources.smartnav_change
import com.accord.hhtransfer.resources.smartnav_not_chosen
import com.accord.hhtransfer.resources.smartnav_rescan
import com.accord.hhtransfer.resources.td_ticked
import com.accord.hhtransfer.ui.components.ErrorBanner
import com.accord.hhtransfer.ui.components.TooltipIconButton
import com.accord.hhtransfer.ui.components.fileDropTarget
import com.accord.hhtransfer.ui.smartnav.Message
import com.accord.hhtransfer.ui.smartnav.common.BandSummary
import com.accord.hhtransfer.ui.smartnav.common.CellText
import com.accord.hhtransfer.ui.smartnav.common.FormButton
import com.accord.hhtransfer.ui.smartnav.common.FormButtonStyle
import com.accord.hhtransfer.ui.smartnav.common.Pill
import com.accord.hhtransfer.ui.smartnav.common.TableColumn
import com.accord.hhtransfer.ui.smartnav.common.TableHeader
import com.accord.hhtransfer.ui.smartnav.common.TableRow
import com.accord.hhtransfer.ui.smartnav.common.TargetDevicesAside
import com.accord.hhtransfer.ui.smartnav.common.TaskBanner
import com.accord.hhtransfer.ui.smartnav.common.countOf
import com.accord.hhtransfer.ui.smartnav.navigation.LinkText
import com.accord.hhtransfer.ui.smartnav.updates.dashedBorder
import com.accord.hhtransfer.ui.theme.HHTheme
import com.accord.hhtransfer.ui.theme.brandHeadingFont
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** "6 folders · 158 files" in the dark band: what the clone would copy, as ticked now. */
@Composable
internal fun CloneSummary(state: SmartNavUiState) {
    val chosen = state.foldersToClone
    val folders = countOf(Res.plurals.count_folder, chosen.size)
    val files = countOf(Res.plurals.count_file, chosen.sumOf { it.contentFiles.size })
    BandSummary(stringResource(Res.string.cl_summary, folders, files), folders, files)
}

/**
 * Clone to device: on the left what the clone copies (its totals, the staging folder, the folders to
 * tick, a place to drop more) and the bar that checks and clones; on the right the devices it goes to,
 * each with what checking it found.
 */
@Composable
internal fun ClonePage(
    state: SmartNavUiState,
    viewModel: SmartNavViewModel,
    deviceInfo: DeviceInfoViewModel,
    formatter: DisplayFormatter,
    onOpenTransfers: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenCredentials: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var hovering by remember { mutableStateOf(false) }
    val info by deviceInfo.state.collectAsState()
    // Each connected device's details (its free space among them), read once and again when devices change.
    LaunchedEffect(state.devices.map { it.id }) { state.devices.forEach { deviceInfo.load(it.id) } }
    val spaceOf = { id: String -> info.devices[id]?.info?.storage }
    val readingSpace = { id: String -> info.devices[id]?.isLoading == true }
    Row(modifier.fillMaxSize()) {
        Box(
            Modifier.weight(1f).fillMaxHeight().background(MaterialTheme.colorScheme.surfaceContainerLow)
                .fileDropTarget(enabled = true, onHover = { hovering = it }, onDrop = viewModel::stageDroppedFolders)
                .verticalScroll(rememberScrollState()),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                Modifier.widthIn(max = 1360.dp).fillMaxWidth().padding(start = 40.dp, end = 40.dp, top = 28.dp, bottom = 40.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                state.error?.let { ErrorBanner(it.asString(), onDismiss = viewModel::dismissMessage) }
                state.message?.let { Message(it.asString(), viewModel::dismissMessage) }
                TaskBanner(state, SmartNavTask.Clone, onOpenTransfers)
                Totals(state, formatter, onOpenSettings, onRescan = { viewModel.reloadWorkspace() })
                FoldersCard(state, viewModel, hovering, onOpenCredentials)
                CloneBar(
                    state, viewModel, formatter, spaceOf,
                    // Checking also reads the free space again, so it is current for the clone.
                    onCheck = {
                        viewModel.checkCloneConflicts()
                        state.targets.forEach { deviceInfo.refresh(it.id) }
                    },
                )
            }
        }
        VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        CloneTargets(state, viewModel, formatter, spaceOf, readingSpace, Modifier.width(380.dp).fillMaxHeight())
    }
}

// ---- Totals

/** Three totals for the ticked folders, then the staging folder they come from, with Rescan and Change. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Totals(state: SmartNavUiState, formatter: DisplayFormatter, onOpenSettings: () -> Unit, onRescan: () -> Unit) {
    val chosen = state.foldersToClone
    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        StatTile(chosen.size.toString(), stringResource(Res.string.cl_stat_folders), Modifier.weight(1f).widthIn(min = 160.dp))
        StatTile(chosen.sumOf { it.contentFiles.size }.toString(), stringResource(Res.string.cl_stat_files), Modifier.weight(1f).widthIn(min = 160.dp))
        StatTile(formatter.size(chosen.sumOf { it.sizeBytes }), stringResource(Res.string.cl_stat_size), Modifier.weight(1f).widthIn(min = 160.dp))
        StagingTile(state.workspacePath, onOpenSettings, onRescan, Modifier.weight(2f).widthIn(min = 280.dp))
    }
}

@Composable
private fun Tile(modifier: Modifier, content: @Composable RowScope.() -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier.clip(shape).background(MaterialTheme.colorScheme.surfaceContainerLowest).border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape)
            .padding(horizontal = 18.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

@Composable
private fun StatTile(value: String, label: String, modifier: Modifier) {
    Tile(modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(value, fontFamily = brandHeadingFont(), fontSize = 26.sp, fontWeight = FontWeight.SemiBold, lineHeight = 29.sp, maxLines = 1)
            Text(label, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** The staging folder by name (it is chosen in Settings), Rescan for files added on disk, and Change. */
@Composable
private fun StagingTile(workspacePath: String, onOpenSettings: () -> Unit, onRescan: () -> Unit, modifier: Modifier) {
    val path = workspacePath.trimEnd('/')
    Tile(modifier) {
        IconSquare(Icons.Outlined.FolderOpen, 40)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(stringResource(Res.string.settings_staging_folder), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                path.substringAfterLast('/').ifEmpty { stringResource(Res.string.smartnav_not_chosen) },
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        TooltipIconButton(Icons.Outlined.Refresh, stringResource(Res.string.smartnav_rescan), onRescan)
        FormButton(stringResource(Res.string.smartnav_change), onOpenSettings, height = 34.dp)
    }
}

/** A grey rounded square with an [icon] in it, [size] dp across. */
@Composable
private fun IconSquare(icon: ImageVector, size: Int) {
    Box(
        Modifier.size(size.dp).background(MaterialTheme.colorScheme.surfaceContainer, RoundedCornerShape((size * 0.3f).dp)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size((size * 0.48f).dp))
    }
}

// ---- Folders

/**
 * "Folders to clone": a row per staging folder with its tick, what is in it, and where it goes on the
 * device; a folder with folders in it opens to show them. The database is listed but never ticked,
 * because it is only sent whole, from Waypoints & routes.
 */
@Composable
private fun FoldersCard(state: SmartNavUiState, viewModel: SmartNavViewModel, hovering: Boolean, onOpenCredentials: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val folders = state.cloneableFolders
    // Work-directory folders an older version left in staging: listed, never sent.
    val leftOver = state.folders.filter { it.name in SmartNavLayout.workDirectoryFolders }
    val ticked = folders.count { it.name in state.selectedFolders }
    val expanded = remember { mutableStateMapOf<String, Boolean>() }
    val columns = listOf(
        TableColumn(stringResource(Res.string.clone_folder), weight = 2f),
        TableColumn(stringResource(Res.string.clone_files), width = 90.dp, end = true),
        TableColumn(stringResource(Res.string.clone_location), width = 160.dp),
        TableColumn(stringResource(Res.string.cl_goes_to), weight = 2f),
    )
    val shape = RoundedCornerShape(20.dp)
    Column(Modifier.fillMaxWidth().clip(shape).background(colors.surfaceContainerLowest).border(1.dp, colors.outlineVariant, shape)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(Res.string.clone_folders_to_clone), fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
            if (folders.isNotEmpty()) Text(stringResource(Res.string.cl_ticked, ticked, folders.size), fontSize = 15.sp, color = colors.onSurfaceVariant)
            Spacer(Modifier.weight(1f))
            if (folders.isNotEmpty()) {
                if (ticked > 0) LinkText(stringResource(Res.string.cl_clear_all), fontSize = 15, onClick = viewModel::clearFolderSelection)
                else LinkText(stringResource(Res.string.cl_select_all), fontSize = 15, onClick = viewModel::selectAllFolders)
            }
        }
        if (folders.isEmpty()) {
            Text(stringResource(Res.string.clone_no_folders), fontSize = 13.sp, color = colors.onSurfaceVariant, modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp))
        } else {
            // The card is the frame here, so the table inside it is flat: header band, then rows.
            Box(Modifier.fillMaxWidth().background(colors.surfaceContainerLow)) {
                TableHeader(columns, allTicked = folders.isNotEmpty() && ticked == folders.size, partlyTicked = ticked > 0) {
                    if (ticked == folders.size) viewModel.clearFolderSelection() else viewModel.selectAllFolders()
                }
            }
            Column(Modifier.fillMaxWidth()) {
                folders.forEach { folder ->
                    val open = expanded[folder.name] == true
                    FolderRow(
                        folder, columns,
                        ticked = folder.name in state.selectedFolders,
                        open = open,
                        onTick = { viewModel.toggleFolder(folder.name) },
                        onToggleOpen = { expanded[folder.name] = !open },
                        onOpenCredentials = onOpenCredentials,
                    )
                    if (open) folder.subfolders.forEach { (name, files) -> SubfolderRow(name, files, columns) }
                }
                leftOver.forEach { NotClonedRow(it.name, it.contentFiles.size.toString(), stringResource(Res.string.cl_kept_in_work_directory), columns) }
                NotClonedRow(SmartNavDatabase.WORKSPACE_DIR, NONE, stringResource(Res.string.cl_sent_from_waypoints), columns)
            }
        }
        DropStrip(hovering)
    }
}

@Composable
private fun FolderRow(
    folder: LocalFolder,
    columns: List<TableColumn>,
    ticked: Boolean,
    open: Boolean,
    onTick: () -> Unit,
    onToggleOpen: () -> Unit,
    onOpenCredentials: () -> Unit,
) {
    val hasSubfolders = folder.subfolders.isNotEmpty()
    TableRow(columns, ticked = ticked, onTick = onTick, onClick = onTick) { index, _ ->
        when (index) {
            0 -> {
                Box(Modifier.size(24.dp), contentAlignment = Alignment.Center) {
                    if (hasSubfolders) {
                        TooltipIconButton(
                            if (open) Icons.Outlined.ExpandMore else Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                            stringResource(if (open) Res.string.cl_collapse else Res.string.cl_expand, folder.name),
                            onToggleOpen,
                        )
                    }
                }
                IconSquare(iconFor(folder.name), 34)
                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    FolderName(folder.name)
                    if (folder.name == SmartNavLayout.PASSWORD_DIR) LinkText(stringResource(Res.string.cl_edit_in_credentials), onClick = onOpenCredentials)
                }
            }
            1 -> CellText(folder.contentFiles.size.toString())
            2 -> LocationPill(folder.name)
            else -> GoesTo(destinationOf(folder.name))
        }
    }
}

/** A folder inside a staging folder: shown to say what is in it, cloned with its parent. */
@Composable
private fun SubfolderRow(name: String, files: Int, columns: List<TableColumn>) {
    TableRow(columns, reserveTick = true) { index, _ ->
        when (index) {
            0 -> {
                Spacer(Modifier.width(52.dp))
                Icon(Icons.Outlined.Folder, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                FolderName(name, size = 13)
            }
            1 -> CellText(files.toString())
            else -> Unit
        }
    }
}

/**
 * A folder Clone never sends, listed so it isn't missed, with where it goes instead ([note]): the
 * database, which is only swapped in whole from Waypoints & routes, and work-directory leftovers.
 */
@Composable
private fun NotClonedRow(name: String, files: String, note: String, columns: List<TableColumn>) {
    TableRow(columns, reserveTick = true) { index, _ ->
        when (index) {
            0 -> {
                Spacer(Modifier.width(24.dp))
                IconSquare(Icons.Outlined.Storage, 34)
                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    FolderName(name)
                    Text(stringResource(Res.string.cl_not_cloned), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            1 -> CellText(files)
            2 -> Unit
            else -> CellText(note)
        }
    }
}

@Composable
private fun FolderName(name: String, size: Int = 14) {
    Text(name, fontSize = size.sp, fontWeight = FontWeight.SemiBold, fontFamily = FontFamily.Monospace, maxLines = 1, overflow = TextOverflow.Ellipsis)
}

@Composable
private fun LocationPill(folder: String) {
    if (SmartNavLayout.remoteParentFor(folder) == SmartNavLayout.SDCARD_ROOT) Pill(stringResource(Res.string.clone_sd_card), HHTheme.colors.updatesTile, dot = true)
    else Pill(stringResource(Res.string.clone_smartnav_root), HHTheme.colors.success, dot = true)
}

@Composable
private fun GoesTo(path: String) {
    Text(path, fontSize = 12.sp, fontFamily = FontFamily.Monospace, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
}

/** Where a folder lands: the SmartNav folder shortened to "…/SmartNavV3/name", an SD card path in full. */
private fun destinationOf(folder: String): String {
    val parent = SmartNavLayout.remoteParentFor(folder)
    return if (parent == SmartNavLayout.APP_ROOT) "…/${SmartNavLayout.APP_DIR_NAME}/$folder" else "$parent/$folder"
}

private fun iconFor(folder: String): ImageVector = when (folder) {
    SmartNavLayout.PASSWORD_DIR -> Icons.Outlined.Lock
    SmartNavLayout.APP_UPDATE_DIR, SmartNavLayout.OS_UPDATE_DIR, SmartNavLayout.FIRMWARE_DIR -> Icons.Outlined.Upload
    else -> Icons.Outlined.Folder
}

private const val NONE = "—"

/** "Drop a folder to add it to the staging folder", ringed in the accent while something is dragged over. */
@Composable
private fun DropStrip(hovering: Boolean) {
    val colors = MaterialTheme.colorScheme
    val text = stringResource(Res.string.cl_drop)
    val strong = stringResource(Res.string.cl_drop_strong)
    Row(
        Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 18.dp).height(56.dp)
            .background(if (hovering) colors.primaryContainer.copy(alpha = 0.5f) else colors.surfaceContainerLow, RoundedCornerShape(14.dp))
            .dashedBorder(if (hovering) colors.primary else colors.outlineVariant, 14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Outlined.UploadFile, contentDescription = null, tint = colors.onSurfaceVariant, modifier = Modifier.size(16.dp))
        Text(
            buildAnnotatedString {
                val at = text.indexOf(strong)
                append(text)
                if (at >= 0) addStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = colors.onSurface), at, at + strong.length)
            },
            fontSize = 14.sp,
            color = colors.onSurfaceVariant,
        )
    }
}

// ---- Check and clone

/**
 * "Clone 6 folders to 2 devices", with what checking the devices found (or why the buttons are off),
 * Check devices first, and Clone.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CloneBar(
    state: SmartNavUiState,
    viewModel: SmartNavViewModel,
    formatter: DisplayFormatter,
    spaceOf: (String) -> StorageSpace?,
    onCheck: () -> Unit,
) {
    val chosen = state.foldersToClone
    val targets = state.targets
    val needed = chosen.sumOf { it.sizeBytes }
    // Devices whose free space is known and too small. Files the clone replaces free some room, so this errs on the safe side.
    val tooFull = targets.filter { device -> spaceOf(device.id)?.fits(needed) == false }
    val canRun = targets.isNotEmpty() && chosen.isNotEmpty()
    val shape = RoundedCornerShape(18.dp)
    FlowRow(
        Modifier.fillMaxWidth().clip(shape).background(MaterialTheme.colorScheme.surfaceContainerLowest).border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape)
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).widthIn(min = 260.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                stringResource(Res.string.cl_footer_title, countOf(Res.plurals.count_folder, chosen.size), countOf(Res.plurals.count_device, targets.size)),
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                when {
                    targets.isEmpty() -> stringResource(Res.string.clone_tick_target)
                    chosen.isEmpty() -> stringResource(Res.string.clone_tick_folder)
                    else -> checkNote(state, targets)
                },
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (chosen.isNotEmpty() && tooFull.isNotEmpty()) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.WarningAmber, contentDescription = null, tint = HHTheme.colors.warning.content, modifier = Modifier.size(14.dp))
                    Text(
                        stringResource(Res.string.cl_not_enough_room, tooFull.joinToString { it.label }, formatter.size(needed)),
                        fontSize = 12.sp,
                        color = HHTheme.colors.warning.content,
                    )
                }
            }
        }
        FormButton(
            stringResource(Res.string.clone_check_device),
            onCheck,
            icon = Icons.Outlined.Search,
            enabled = canRun && !state.isWorking,
            height = 44.dp,
        )
        FormButton(
            stringResource(Res.string.clone_to_devices, countOf(Res.plurals.count_device, targets.size)),
            viewModel::cloneSelected,
            icon = Icons.Outlined.Upload,
            enabled = canRun,
            busy = state.isWorking,
            style = FormButtonStyle.Dark,
            height = 44.dp,
        )
    }
}

/** What checking the ticked devices found: the files it would replace and where, or that none would be. */
@Composable
private fun checkNote(state: SmartNavUiState, targets: List<UsbDevice>): String {
    val checks = targets.associateWith { state.cloneCheckFor(it.id) }
    val replacing = checks.filterValues { it != null && it.replacing > 0 }
    return when {
        replacing.isNotEmpty() -> {
            val count = replacing.values.sumOf { it!!.replacing }
            pluralStringResource(Res.plurals.cl_checked_replacing, count, count, replacing.keys.joinToString { it.label })
        }
        checks.values.any { it == null } -> stringResource(Res.string.cl_not_checked)
        else -> stringResource(Res.string.cl_checked_none, targets.joinToString { it.label })
    }
}

// ---- Target devices

/**
 * The devices the clone goes to, each with its free space (in amber when the clone won't fit) and what
 * checking it found, and a reminder to keep them connected.
 */
@Composable
private fun CloneTargets(
    state: SmartNavUiState,
    viewModel: SmartNavViewModel,
    formatter: DisplayFormatter,
    spaceOf: (String) -> StorageSpace?,
    readingSpace: (String) -> Boolean,
    modifier: Modifier,
) {
    val needed = state.foldersToClone.sumOf { it.sizeBytes }
    TargetDevicesAside(
        devices = state.devices,
        ticked = state.targetDeviceIds,
        onToggle = viewModel::toggleTarget,
        onSelectAll = viewModel::selectAllTargets,
        onClear = viewModel::clearTargets,
        emptyText = stringResource(Res.string.cl_no_devices),
        modifier = modifier,
        footer = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(stringResource(Res.string.td_ticked, state.targets.size, state.devices.size), fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.WarningAmber, contentDescription = null, tint = HHTheme.colors.warning.content, modifier = Modifier.size(14.dp))
                    Text(stringResource(Res.string.cl_keep_connected), fontSize = 12.sp, color = HHTheme.colors.warning.content)
                }
            }
        },
    ) { device ->
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(device.label, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            // Free space; while it is read, or from a device app too old to send it, the device's id instead.
            val space = spaceOf(device.id)
            val short = space != null && needed > 0 && !space.fits(needed)
            Text(
                when {
                    space != null -> stringResource(Res.string.cl_free, formatter.size(space.freeBytes))
                    readingSpace(device.id) -> stringResource(Res.string.cl_reading_space)
                    else -> device.id
                },
                fontSize = 12.sp,
                fontWeight = if (short) FontWeight.SemiBold else FontWeight.Normal,
                color = if (short) HHTheme.colors.warning.content else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        val check = state.cloneCheckFor(device.id)
        when {
            check == null -> Pill(stringResource(Res.string.cl_status_not_checked), HHTheme.colors.neutral, dot = true)
            check.replacing == 0 -> Pill(stringResource(Res.string.cl_no_conflicts), HHTheme.colors.success, dot = true)
            else -> Pill(stringResource(Res.string.cl_to_replace, check.replacing), HHTheme.colors.warning, dot = true)
        }
    }
}
