package com.accord.hhtransfer.ui.smartnav

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredWidthIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.selection.triStateToggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.DriveFileMove
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TriStateCheckbox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.accord.hhtransfer.domain.model.LocalFolder
import com.accord.hhtransfer.domain.model.SmartNavLayout
import com.accord.hhtransfer.presentation.smartnav.SmartNavTask
import com.accord.hhtransfer.presentation.smartnav.SmartNavUiState
import com.accord.hhtransfer.presentation.smartnav.SmartNavViewModel
import com.accord.hhtransfer.presentation.smartnav.TaskState
import com.accord.hhtransfer.ui.theme.HHTheme
import com.accord.hhtransfer.ui.theme.Tone
import com.accord.hhtransfer.ui.theme.cardBorder
import androidx.compose.foundation.shape.CornerSize
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.clone_check_device
import com.accord.hhtransfer.resources.clone_database_hint
import com.accord.hhtransfer.resources.clone_destination
import com.accord.hhtransfer.resources.clone_files
import com.accord.hhtransfer.resources.clone_folder
import com.accord.hhtransfer.resources.clone_folders_to_clone
import com.accord.hhtransfer.resources.clone_location
import com.accord.hhtransfer.resources.clone_no_folders
import com.accord.hhtransfer.resources.clone_sd_card
import com.accord.hhtransfer.resources.clone_selection_summary
import com.accord.hhtransfer.resources.clone_smartnav_root
import com.accord.hhtransfer.resources.clone_tick_folder
import com.accord.hhtransfer.resources.clone_tick_target
import com.accord.hhtransfer.resources.clone_to_devices
import com.accord.hhtransfer.resources.common_selected_count
import com.accord.hhtransfer.resources.smartnav_page_clone
import org.jetbrains.compose.resources.stringResource
import com.accord.hhtransfer.resources.clone_select_all_folders
import com.accord.hhtransfer.resources.count_device
import com.accord.hhtransfer.resources.count_file
import com.accord.hhtransfer.resources.count_folder

/** Clone to device, opened from the Overview: pick the staging folders and copy them to the phones. */
@Composable
internal fun ClonePage(state: SmartNavUiState, viewModel: SmartNavViewModel, onBack: () -> Unit, onOpenTransfers: () -> Unit, onOpenSettings: () -> Unit) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        PageHeading(Icons.AutoMirrored.Outlined.DriveFileMove, HHTheme.colors.transferTile, stringResource(Res.string.smartnav_page_clone), null, onBack)
        // Which staging folder the folders come from, with Rescan for files added on disk.
        StagingInfo(state, onOpenSettings, onRescan = { viewModel.reloadWorkspace() })
    }
    TaskBanner(state, SmartNavTask.Clone, onOpenTransfers)

    val folders = state.cloneableFolders
    val selected = folders.count { it.name in state.selectedFolders }
    val selection = when {
        selected == 0 -> ToggleableState.Off
        selected == folders.size -> ToggleableState.On
        else -> ToggleableState.Indeterminate
    }

    Card(Modifier.fillMaxWidth(), padding = PaddingValues(0.dp)) {
        Column {
            Row(Modifier.padding(start = 20.dp, end = 12.dp, top = 20.dp, bottom = 16.dp), verticalAlignment = Alignment.Top) {
                Box(Modifier.weight(1f)) {
                    CardHeader(stringResource(Res.string.clone_folders_to_clone))
                }
                if (folders.isNotEmpty()) Pill(stringResource(Res.string.common_selected_count, selected, folders.size), if (selected > 0) HHTheme.colors.info else HHTheme.colors.neutral)
            }
            if (state.folders.isEmpty()) {
                Muted(stringResource(Res.string.clone_no_folders), Modifier.padding(start = 20.dp, end = 20.dp, bottom = 20.dp))
            } else {
                ScrollingTable(minWidth = 640.dp) {
                    FolderHeaderRow(selection) {
                        if (selection == ToggleableState.On) viewModel.clearFolderSelection() else viewModel.selectAllFolders()
                    }
                    folders.forEach { folder ->
                        FolderTableRow(folder, checked = folder.name in state.selectedFolders) { viewModel.toggleFolder(folder.name) }
                    }
                }
                if (folders.size < state.folders.size) {
                    Muted(
                        stringResource(Res.string.clone_database_hint),
                        Modifier.padding(start = 20.dp, end = 20.dp, top = 12.dp),
                    )
                }
            }
            val chosen = state.foldersToClone
            val targets = state.targets.size
            ActionFooter(
                stringResource(Res.string.clone_selection_summary, countOf(Res.plurals.count_folder, chosen.size), countOf(Res.plurals.count_file, chosen.sumOf { it.contentFiles.size })),
                // Say why the buttons are off, rather than leave them grey with no reason.
                when {
                    targets == 0 -> stringResource(Res.string.clone_tick_target)
                    chosen.isEmpty() -> stringResource(Res.string.clone_tick_folder)
                    else -> null
                },
            ) {
                SecondaryButton(stringResource(Res.string.clone_check_device), viewModel::checkCloneConflicts, enabled = targets > 0 && chosen.isNotEmpty() && !state.isWorking)
                PrimaryButton(
                    stringResource(Res.string.clone_to_devices, countOf(Res.plurals.count_device, targets)),
                    viewModel::cloneSelected,
                    enabled = targets > 0 && chosen.isNotEmpty(),
                    icon = Icons.Outlined.Upload,
                    busy = state.isWorking,
                )
            }
        }
    }
}

/** A table that fills the card, and scrolls sideways when the card is narrower than [minWidth]. */
@Composable
internal fun ScrollingTable(minWidth: Dp, content: @Composable () -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val width = if (maxWidth < minWidth) minWidth else maxWidth
        Column(Modifier.horizontalScroll(rememberScrollState()).requiredWidthIn(min = width).width(width)) { content() }
    }
}

// Column widths shared by the header and the rows, so they always line up.
private val CheckColumn = 36.dp
private val FolderColumn = 200.dp
private val LocationColumn = 120.dp
private val FilesColumn = 80.dp

/** The header row. Its checkbox selects or clears every folder, and shows a dash when only some are ticked. */
@Composable
private fun FolderHeaderRow(selection: ToggleableState, onToggleAll: () -> Unit) {
    val selectAllDescription = stringResource(Res.string.clone_select_all_folders)
    Column {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Row(
            Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainerLow).heightIn(min = 40.dp).padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier.width(CheckColumn).triStateToggleable(selection, role = Role.Checkbox, onClick = onToggleAll)
                    .semantics { contentDescription = selectAllDescription },
                contentAlignment = Alignment.CenterStart,
            ) {
                TriStateCheckbox(selection, onClick = null)
            }
            HeaderCell(stringResource(Res.string.clone_folder), Modifier.width(FolderColumn))
            HeaderCell(stringResource(Res.string.clone_destination), Modifier.weight(1f))
            HeaderCell(stringResource(Res.string.clone_location), Modifier.width(LocationColumn))
            HeaderCell(stringResource(Res.string.clone_files), Modifier.width(FilesColumn), TextAlign.End)
        }
    }
}

@Composable
private fun FolderTableRow(folder: LocalFolder, checked: Boolean, onToggle: () -> Unit) {
    val parent = SmartNavLayout.remoteParentFor(folder.name)
    Column {
        HorizontalDivider(color = MaterialTheme.colorScheme.surfaceContainer)
        Row(
            Modifier.fillMaxWidth()
                .background(if (checked) HHTheme.colors.info.container.copy(alpha = 0.35f) else MaterialTheme.colorScheme.surfaceContainerLowest)
                .toggleable(checked, role = Role.Checkbox) { onToggle() }
                .heightIn(min = 48.dp)
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.width(CheckColumn)) { Checkbox(checked, onCheckedChange = null) }
            Row(Modifier.width(FolderColumn), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Folder, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                Text(folder.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            PathText("$parent/${folder.name}", Modifier.weight(1f))
            Box(Modifier.width(LocationColumn)) {
                if (parent == SmartNavLayout.SDCARD_ROOT) Pill(stringResource(Res.string.clone_sd_card), HHTheme.colors.updatesTile) else Pill(stringResource(Res.string.clone_smartnav_root), HHTheme.colors.neutral)
            }
            Text(countOf(Res.plurals.count_file, folder.contentFiles.size), style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.End, modifier = Modifier.width(FilesColumn))
        }
    }
}

@Composable
internal fun RowScope.HeaderCell(text: String, modifier: Modifier, align: TextAlign = TextAlign.Start) {
    Text(text, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = align, modifier = modifier)
}
