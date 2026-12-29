package com.accord.hhtransfer.ui.smartnav.device

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.DriveFileRenameOutline
import androidx.compose.material.icons.outlined.DriveFolderUpload
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import com.accord.hhtransfer.resources.count_item
import com.accord.hhtransfer.resources.devices_add_file
import com.accord.hhtransfer.resources.devices_add_folder
import com.accord.hhtransfer.resources.devices_already_has_items_these_names
import com.accord.hhtransfer.resources.devices_cant_undone
import com.accord.hhtransfer.resources.devices_col_modified
import com.accord.hhtransfer.resources.devices_col_name
import com.accord.hhtransfer.resources.devices_col_size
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
import com.accord.hhtransfer.resources.devices_more_actions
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
import com.accord.hhtransfer.resources.dm_drop
import com.accord.hhtransfer.resources.dm_drop_strong
import com.accord.hhtransfer.ui.components.TooltipIconButton
import com.accord.hhtransfer.ui.components.dialog.InputDialog
import com.accord.hhtransfer.ui.components.fileDropTarget
import com.accord.hhtransfer.ui.smartnav.common.CellText
import com.accord.hhtransfer.ui.smartnav.common.ConfirmDialog
import com.accord.hhtransfer.ui.smartnav.common.DataTable
import com.accord.hhtransfer.ui.smartnav.common.FormButton
import com.accord.hhtransfer.ui.smartnav.common.FormButtonStyle
import com.accord.hhtransfer.ui.smartnav.common.Muted
import com.accord.hhtransfer.ui.smartnav.common.Pill
import com.accord.hhtransfer.ui.smartnav.common.TableColumn
import com.accord.hhtransfer.ui.smartnav.common.TableHeader
import com.accord.hhtransfer.ui.smartnav.common.TableRow
import com.accord.hhtransfer.ui.smartnav.common.TextAction
import com.accord.hhtransfer.ui.smartnav.common.countOf
import com.accord.hhtransfer.ui.smartnav.common.displayPath
import com.accord.hhtransfer.ui.smartnav.navigation.color
import com.accord.hhtransfer.ui.smartnav.updates.dashedBorder
import com.accord.hhtransfer.ui.theme.HHTheme
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun FilesTab(state: DeviceFilesUiState, viewModel: DeviceFilesViewModel, formatter: DisplayFormatter) {
    state.editor?.let { FileEditorDialog(it, viewModel) }
    state.confirmation?.let { FileConfirmationDialog(it, viewModel) }

    // Files and folders dropped anywhere on the list are added to the folder being shown.
    val canDrop = !state.deviceDisconnected && !state.isWorking
    var hovering by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().fileDropTarget(canDrop, onHover = { hovering = it }) { viewModel.addDropped(it) }) {
        Toolbar(state, viewModel)
        if (state.isLoading || state.isWorking) LinearProgressIndicator(Modifier.padding(horizontal = 24.dp).fillMaxWidth().padding(bottom = 8.dp))
        when {
            state.deviceDisconnected -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Muted(stringResource(Res.string.devices_disconnected_so_files_were_cleared, state.deviceLabel.orEmpty()))
            }
            state.entries.isEmpty() && !state.isLoading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Muted(if (state.source == DataSource.Desktop && state.relativePath.isEmpty()) stringResource(Res.string.devices_work_directory_empty_what_you) else stringResource(Res.string.devices_folder_empty))
            }
            else -> {
                val columns = fileColumns()
                val allTicked = state.entries.all { it.path in state.checked }
                DataTable(
                    Modifier.padding(horizontal = 24.dp).fillMaxWidth().weight(1f, fill = false),
                    header = {
                        TableHeader(columns, allTicked = allTicked, partlyTicked = state.checked.isNotEmpty()) {
                            if (allTicked) viewModel.clearChecked() else viewModel.checkAll()
                        }
                    },
                ) {
                    LazyColumn(Modifier.fillMaxWidth().weight(1f, fill = false)) {
                        items(state.entries, key = { it.path }) { entry ->
                            FileRow(entry, columns, entry.path in state.checked, state.isWorking, formatter, viewModel)
                        }
                    }
                }
            }
        }
        if (canDrop) DropStrip(hovering)
        if (state.checked.isNotEmpty()) SelectionBar(state, viewModel)
    }
}

/** "Drop files or folders to add them here", ringed in the accent while something is dragged over. */
@Composable
private fun DropStrip(hovering: Boolean) {
    val colors = MaterialTheme.colorScheme
    val text = stringResource(Res.string.dm_drop)
    val strong = stringResource(Res.string.dm_drop_strong)
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 14.dp).height(64.dp)
            .background(if (hovering) colors.primaryContainer.copy(alpha = 0.5f) else colors.surfaceContainerLowest, RoundedCornerShape(14.dp))
            .dashedBorder(if (hovering) colors.primary else colors.outlineVariant, 14.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Outlined.UploadFile, contentDescription = null, tint = colors.onSurfaceVariant, modifier = Modifier.size(16.dp))
        Text(
            buildAnnotatedString {
                val at = text.indexOf(strong)
                append(text)
                if (at >= 0) addStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = colors.onSurface), at, at + strong.length)
            },
            fontSize = 13.sp,
            color = colors.onSurfaceVariant,
        )
    }
}

/** Where we are, and what can be made here. */
/** Up, where the list is (each folder in it goes there), Refresh, and adding: a new folder, a file or a folder. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Toolbar(state: DeviceFilesUiState, viewModel: DeviceFilesViewModel) {
    val colors = MaterialTheme.colorScheme
    FlowRow(
        Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        SquareButton(Icons.Outlined.ArrowUpward, stringResource(Res.string.devices_up_one_folder), viewModel::up, enabled = state.canGoUp)
        Row(Modifier.weight(1f).padding(horizontal = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            state.breadcrumb.forEachIndexed { index, (label, path) ->
                if (index > 0) Text("/", fontSize = 14.sp, color = colors.onSurfaceVariant)
                val last = index == state.breadcrumb.lastIndex
                Text(
                    label.asString(),
                    fontSize = 14.sp,
                    fontWeight = if (last) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (last) colors.onSurface else colors.onSurfaceVariant,
                    maxLines = 1,
                    modifier = Modifier.clip(RoundedCornerShape(6.dp)).clickable(enabled = !last) { viewModel.goTo(path) }.padding(horizontal = 2.dp, vertical = 4.dp),
                )
            }
        }
        if (state.pending.isNotEmpty()) Pill(stringResource(Res.string.devices_copying, state.pending.size), HHTheme.colors.info, dot = true)
        SquareButton(Icons.Outlined.Refresh, stringResource(Res.string.devices_refresh), viewModel::refresh)
        FormButton(stringResource(Res.string.devices_new_folder), viewModel::newFolder, icon = Icons.Outlined.CreateNewFolder, enabled = !state.isWorking, height = 40.dp)
        FormButton(stringResource(Res.string.devices_add_file), { viewModel.add(folder = false) }, icon = Icons.Outlined.UploadFile, enabled = !state.isWorking, height = 40.dp)
        FormButton(stringResource(Res.string.devices_add_folder), { viewModel.add(folder = true) }, icon = Icons.Outlined.DriveFolderUpload, enabled = !state.isWorking, height = 40.dp)
    }
}

/** A 36 dp outlined icon button, as the toolbar's Up and Refresh. */
@Composable
private fun SquareButton(icon: ImageVector, label: String, onClick: () -> Unit, enabled: Boolean = true) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(10.dp)
    Box(
        Modifier.size(36.dp).clip(shape).background(colors.surfaceContainerLowest, shape).border(1.dp, colors.outlineVariant, shape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = if (enabled) colors.onSurface else colors.onSurface.copy(alpha = 0.38f), modifier = Modifier.size(16.dp))
    }
}

/** At the bottom while items are ticked: how many, Clear, Delete, and copying them to the other side. */
@Composable
private fun SelectionBar(state: DeviceFilesUiState, viewModel: DeviceFilesViewModel) {
    val colors = MaterialTheme.colorScheme
    val line = colors.outlineVariant
    Row(
        Modifier.fillMaxWidth().background(colors.surfaceContainerLowest)
            .drawBehind { drawLine(line, Offset(0f, 0.5f), Offset(size.width, 0.5f), 1.dp.toPx()) }
            .padding(horizontal = 24.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(stringResource(Res.string.devices_selected, state.checked.size), fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        TextAction(stringResource(Res.string.common_clear), viewModel::clearChecked)
        Spacer(Modifier.weight(1f))
        FormButton(stringResource(Res.string.devices_delete), { viewModel.askDelete() }, icon = Icons.Outlined.DeleteOutline, enabled = !state.isWorking, height = 40.dp)
        if (state.source == DataSource.Desktop) {
            SendToDeviceButton(state, viewModel)
        } else {
            FormButton(stringResource(Res.string.devices_copy_computer), viewModel::fetchCheckedToDesktop, icon = Icons.Outlined.Download, enabled = !state.isWorking, style = FormButtonStyle.Dark, height = 40.dp)
        }
    }
}

/** One device: a button. Several: a menu to pick which. */
@Composable
private fun SendToDeviceButton(state: DeviceFilesUiState, viewModel: DeviceFilesViewModel) {
    val devices = state.devices
    when (devices.size) {
        0 -> Muted(stringResource(Res.string.devices_connect_device_send_these))
        1 -> FormButton(stringResource(Res.string.devices_send, devices.single().label), { viewModel.sendCheckedToDevice(devices.single().id) }, icon = Icons.Outlined.CloudUpload, enabled = !state.isWorking, style = FormButtonStyle.Dark, height = 40.dp)
        else -> Box {
            var open by remember { mutableStateOf(false) }
            FormButton(stringResource(Res.string.devices_send_device), { open = true }, icon = Icons.Outlined.CloudUpload, enabled = !state.isWorking, style = FormButtonStyle.Dark, height = 40.dp)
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

/** Name, Size and Modified, then a menu for the row's own actions. */
@Composable
private fun fileColumns(): List<TableColumn> = listOf(
    TableColumn(stringResource(Res.string.devices_col_name), 3f),
    TableColumn(stringResource(Res.string.devices_col_size), 1f),
    TableColumn(stringResource(Res.string.devices_col_modified), 1.4f),
    TableColumn("", width = 44.dp, end = true),
)

/** A file or folder: clicking a folder opens it, clicking a file ticks it. Rename and Delete are in its menu. */
@Composable
private fun FileRow(entry: FileEntry, columns: List<TableColumn>, ticked: Boolean, busy: Boolean, formatter: DisplayFormatter, viewModel: DeviceFilesViewModel) {
    TableRow(
        columns,
        ticked,
        onTick = { viewModel.toggleChecked(entry.path) },
        onClick = { if (entry.isDirectory) viewModel.open(entry) else viewModel.toggleChecked(entry.path) },
    ) { index, _ ->
        when (index) {
            0 -> {
                Icon(
                    if (entry.isDirectory) Icons.Outlined.Folder else Icons.Outlined.Description,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(17.dp),
                )
                CellText(entry.name, strong = true)
            }
            1 -> CellText(if (entry.isDirectory) stringResource(Res.string.devices_folder) else formatter.size(entry.sizeBytes))
            2 -> CellText(entry.lastModifiedEpochMs.takeIf { it > 0 }?.let(formatter::date) ?: "—")
            else -> RowMenu(entry, busy, viewModel)
        }
    }
}

/** "⋯": Rename and Delete for one item. */
@Composable
private fun RowMenu(entry: FileEntry, busy: Boolean, viewModel: DeviceFilesViewModel) {
    var open by remember { mutableStateOf(false) }
    Box {
        TooltipIconButton(Icons.Outlined.MoreHoriz, stringResource(Res.string.devices_more_actions, entry.name), { open = true }, enabled = !busy)
        DropdownMenu(open, onDismissRequest = { open = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(Res.string.devices_rename)) },
                leadingIcon = { Icon(Icons.Outlined.DriveFileRenameOutline, contentDescription = null) },
                onClick = {
                    open = false
                    viewModel.rename(entry)
                },
            )
            DropdownMenuItem(
                text = { Text(stringResource(Res.string.devices_delete), color = HHTheme.colors.danger.content) },
                leadingIcon = { Icon(Icons.Outlined.DeleteOutline, contentDescription = null, tint = HHTheme.colors.danger.content) },
                onClick = {
                    open = false
                    viewModel.askDelete(listOf(entry))
                },
            )
        }
    }
}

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
