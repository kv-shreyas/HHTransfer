package com.accord.hhtransfer.ui.smartnav.device

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.DriveFileRenameOutline
import androidx.compose.material.icons.outlined.DriveFolderUpload
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.accord.hhtransfer.domain.model.DataSource
import com.accord.hhtransfer.domain.model.FileEntry
import com.accord.hhtransfer.presentation.common.asString
import com.accord.hhtransfer.presentation.common.toUiText
import com.accord.hhtransfer.presentation.devicemanagement.DeviceFilesUiState
import com.accord.hhtransfer.presentation.devicemanagement.DeviceFilesViewModel
import com.accord.hhtransfer.presentation.devicemanagement.FileConfirmation
import com.accord.hhtransfer.presentation.devicemanagement.FileEditor
import com.accord.hhtransfer.presentation.port.DisplayFormatter
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.common_clear
import com.accord.hhtransfer.resources.common_select_all
import com.accord.hhtransfer.resources.count_item
import com.accord.hhtransfer.resources.devices_add_file
import com.accord.hhtransfer.resources.devices_add_folder
import com.accord.hhtransfer.resources.devices_already_has_items_these_names
import com.accord.hhtransfer.resources.devices_cant_undone
import com.accord.hhtransfer.resources.devices_connect_device_send_these
import com.accord.hhtransfer.resources.devices_copy_computer
import com.accord.hhtransfer.resources.devices_copying
import com.accord.hhtransfer.resources.devices_create
import com.accord.hhtransfer.resources.devices_delete
import com.accord.hhtransfer.resources.devices_delete_2
import com.accord.hhtransfer.resources.devices_disconnected_so_files_were_cleared
import com.accord.hhtransfer.resources.devices_folder
import com.accord.hhtransfer.resources.devices_folder_empty
import com.accord.hhtransfer.resources.devices_folders_deleted_everything_them
import com.accord.hhtransfer.resources.devices_name
import com.accord.hhtransfer.resources.devices_new_folder
import com.accord.hhtransfer.resources.devices_refresh
import com.accord.hhtransfer.resources.devices_rename
import com.accord.hhtransfer.resources.devices_rename_2
import com.accord.hhtransfer.resources.devices_replace
import com.accord.hhtransfer.resources.devices_replace_2
import com.accord.hhtransfer.resources.devices_selected
import com.accord.hhtransfer.resources.devices_send
import com.accord.hhtransfer.resources.devices_send_device
import com.accord.hhtransfer.resources.devices_up_one_folder
import com.accord.hhtransfer.resources.devices_work_directory_empty_what_you
import com.accord.hhtransfer.ui.components.TooltipIconButton
import com.accord.hhtransfer.ui.components.dialog.InputDialog
import com.accord.hhtransfer.ui.smartnav.common.ConfirmDialog
import com.accord.hhtransfer.ui.smartnav.common.Muted
import com.accord.hhtransfer.ui.smartnav.common.Pill
import com.accord.hhtransfer.ui.smartnav.common.SecondaryButton
import com.accord.hhtransfer.ui.smartnav.common.TextAction
import com.accord.hhtransfer.ui.smartnav.common.Tile
import com.accord.hhtransfer.ui.smartnav.common.countOf
import com.accord.hhtransfer.ui.smartnav.common.displayPath
import com.accord.hhtransfer.ui.smartnav.navigation.color
import com.accord.hhtransfer.ui.theme.HHTheme
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun FilesTab(state: DeviceFilesUiState, viewModel: DeviceFilesViewModel, formatter: DisplayFormatter) {
    state.editor?.let { FileEditorDialog(it, viewModel) }
    state.confirmation?.let { FileConfirmationDialog(it, viewModel) }

    Column(Modifier.fillMaxSize()) {
        Toolbar(state, viewModel)
        if (state.isLoading || state.isWorking) LinearProgressIndicator(Modifier.fillMaxWidth())
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        if (state.checked.isNotEmpty()) {
            SelectionBar(state, viewModel)
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }
        when {
            state.deviceDisconnected -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Muted(stringResource(Res.string.devices_disconnected_so_files_were_cleared, state.deviceLabel.orEmpty()))
            }
            state.entries.isEmpty() && !state.isLoading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Muted(if (state.source == DataSource.Desktop && state.relativePath.isEmpty()) stringResource(Res.string.devices_work_directory_empty_what_you) else stringResource(Res.string.devices_folder_empty))
            }
            else -> LazyColumn(Modifier.fillMaxWidth().weight(1f)) {
                items(state.entries, key = { it.path }) { entry ->
                    FileRow(entry, entry.path in state.checked, state.isWorking, formatter, viewModel)
                }
            }
        }
    }
}

/** Where we are, and what can be made here. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Toolbar(state: DeviceFilesUiState, viewModel: DeviceFilesViewModel) {
    Column(
        Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainerLow).padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        FlowRow(itemVerticalAlignment = Alignment.CenterVertically) {
            TooltipIconButton(Icons.Outlined.ArrowUpward, stringResource(Res.string.devices_up_one_folder), viewModel::up, enabled = state.canGoUp)
            state.breadcrumb.forEachIndexed { index, (label, path) ->
                if (index > 0) Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                val last = index == state.breadcrumb.lastIndex
                Text(
                    label.asString(),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (last) FontWeight.SemiBold else FontWeight.Medium,
                    color = if (last) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.clip(RoundedCornerShape(6.dp)).clickable(enabled = !last) { viewModel.goTo(path) }.padding(horizontal = 6.dp, vertical = 4.dp),
                )
            }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp), itemVerticalAlignment = Alignment.CenterVertically) {
            SecondaryButton(stringResource(Res.string.devices_new_folder), viewModel::newFolder, enabled = !state.isWorking, icon = Icons.Outlined.CreateNewFolder)
            SecondaryButton(stringResource(Res.string.devices_add_file), { viewModel.add(folder = false) }, enabled = !state.isWorking, icon = Icons.Outlined.UploadFile)
            SecondaryButton(stringResource(Res.string.devices_add_folder), { viewModel.add(folder = true) }, enabled = !state.isWorking, icon = Icons.Outlined.DriveFolderUpload)
            TooltipIconButton(Icons.Outlined.Refresh, stringResource(Res.string.devices_refresh), viewModel::refresh)
            if (state.entries.isNotEmpty()) TextAction(stringResource(Res.string.common_select_all), viewModel::checkAll)
            if (state.pending.isNotEmpty()) Pill(stringResource(Res.string.devices_copying, state.pending.size), HHTheme.colors.info, dot = true)
        }
    }
}

/** What can be done with the ticked items: copy them to the other side, or delete them. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SelectionBar(state: DeviceFilesUiState, viewModel: DeviceFilesViewModel) {
    FlowRow(
        Modifier.fillMaxWidth().background(HHTheme.colors.info.container).padding(horizontal = 14.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        Text(stringResource(Res.string.devices_selected, state.checked.size), style = MaterialTheme.typography.labelLarge, color = HHTheme.colors.info.content)
        if (state.source == DataSource.Desktop) {
            SendToDeviceButton(state, viewModel)
        } else {
            SecondaryButton(stringResource(Res.string.devices_copy_computer), viewModel::fetchCheckedToDesktop, enabled = !state.isWorking, icon = Icons.Outlined.Download)
        }
        SecondaryButton(stringResource(Res.string.devices_delete), { viewModel.askDelete() }, enabled = !state.isWorking, icon = Icons.Outlined.DeleteOutline)
        TextAction(stringResource(Res.string.common_clear), viewModel::clearChecked)
    }
}

/** One device: a button. Several: a menu to pick which. */
@Composable
private fun SendToDeviceButton(state: DeviceFilesUiState, viewModel: DeviceFilesViewModel) {
    val devices = state.devices
    when (devices.size) {
        0 -> Muted(stringResource(Res.string.devices_connect_device_send_these))
        1 -> SecondaryButton(stringResource(Res.string.devices_send, devices.single().label), { viewModel.sendCheckedToDevice(devices.single().id) }, enabled = !state.isWorking, icon = Icons.Outlined.CloudUpload)
        else -> Box {
            var open by remember { mutableStateOf(false) }
            SecondaryButton(stringResource(Res.string.devices_send_device), { open = true }, enabled = !state.isWorking, icon = Icons.Outlined.CloudUpload)
            DropdownMenu(open, onDismissRequest = { open = false }) {
                devices.forEach { device ->
                    DropdownMenuItem(text = { Text(device.label) }, onClick = {
                        open = false
                        viewModel.sendCheckedToDevice(device.id)
                    })
                }
            }
        }
    }
}

@Composable
private fun FileRow(entry: FileEntry, checked: Boolean, busy: Boolean, formatter: DisplayFormatter, viewModel: DeviceFilesViewModel) {
    Column {
        Row(
            Modifier.fillMaxWidth()
                .clickable { if (entry.isDirectory) viewModel.open(entry) else viewModel.toggleChecked(entry.path) }
                .padding(start = 8.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Checkbox(checked, onCheckedChange = { viewModel.toggleChecked(entry.path) })
            Tile(
                if (entry.isDirectory) Icons.Outlined.Folder else Icons.Outlined.Description,
                if (entry.isDirectory) HHTheme.colors.info else HHTheme.colors.neutral,
                size = 32.dp,
            )
            Column(Modifier.weight(1f)) {
                Text(entry.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                val detail = listOfNotNull(
                    if (entry.isDirectory) stringResource(Res.string.devices_folder) else formatter.size(entry.sizeBytes),
                    entry.lastModifiedEpochMs.takeIf { it > 0 }?.let(formatter::date),
                ).joinToString(" · ")
                Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            }
            TooltipIconButton(Icons.Outlined.DriveFileRenameOutline, stringResource(Res.string.devices_rename), { viewModel.rename(entry) }, enabled = !busy)
            TooltipIconButton(Icons.Outlined.DeleteOutline, stringResource(Res.string.devices_delete), { viewModel.askDelete(listOf(entry)) }, enabled = !busy, tint = HHTheme.colors.danger.content)
            if (entry.isDirectory) Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.padding(start = 60.dp))
    }
}

/** Rename an item or name a new folder, with the name checked as it is typed. Built on [InputDialog]. */
@Composable
private fun FileEditorDialog(editor: FileEditor, viewModel: DeviceFilesViewModel) {
    val problem = viewModel.editorProblem(editor)?.toUiText()?.asString()
    val rename = editor is FileEditor.Rename
    InputDialog(
        title = if (editor is FileEditor.Rename) stringResource(Res.string.devices_rename_2, editor.entry.name) else stringResource(Res.string.devices_new_folder),
        label = stringResource(Res.string.devices_name),
        value = editor.name,
        onValueChange = viewModel::updateEditorName,
        confirmLabel = if (rename) stringResource(Res.string.devices_rename) else stringResource(Res.string.devices_create),
        onConfirm = viewModel::saveEditor,
        onDismiss = viewModel::closeEditor,
        error = problem.takeIf { editor.name.isNotEmpty() },
        icon = if (rename) Icons.Outlined.DriveFileRenameOutline else Icons.Outlined.CreateNewFolder,
    )
}

@Composable
private fun FileConfirmationDialog(confirmation: FileConfirmation, viewModel: DeviceFilesViewModel) {
    when (confirmation) {
        is FileConfirmation.Delete -> ConfirmDialog(
            title = stringResource(Res.string.devices_delete_2, countOf(Res.plurals.count_item, confirmation.entries.size)),
            body = listOfNotNull(
                confirmation.warning?.asString(),
                if (confirmation.entries.any { it.isDirectory }) stringResource(Res.string.devices_folders_deleted_everything_them) else null,
                stringResource(Res.string.devices_cant_undone),
            ).joinToString(" "),
            confirmLabel = stringResource(Res.string.devices_delete),
            onResult = viewModel::resolveConfirmation,
            details = confirmation.entries.map { if (it.isDirectory) "${it.name}/" else it.name },
            destructive = true,
        )
        is FileConfirmation.Replace -> ConfirmDialog(
            title = stringResource(Res.string.devices_replace, countOf(Res.plurals.count_item, confirmation.names.size)),
            body = stringResource(Res.string.devices_already_has_items_these_names, displayPath(confirmation.destination)),
            confirmLabel = stringResource(Res.string.devices_replace_2),
            onResult = viewModel::resolveConfirmation,
            details = confirmation.names,
        )
    }
}
