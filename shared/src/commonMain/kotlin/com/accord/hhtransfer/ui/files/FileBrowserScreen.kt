package com.accord.hhtransfer.ui.files

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.DriveFileRenameOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material.icons.outlined.Usb
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.accord.hhtransfer.domain.model.RemoteFile
import com.accord.hhtransfer.domain.model.UsbDevice
import com.accord.hhtransfer.presentation.files.FileBrowserViewModel
import com.accord.hhtransfer.presentation.port.DisplayFormatter
import com.accord.hhtransfer.presentation.transfer.TransferViewModel
import com.accord.hhtransfer.ui.navigation.BackHandler
import com.accord.hhtransfer.ui.components.EmptyState
import com.accord.hhtransfer.ui.components.ErrorBanner
import com.accord.hhtransfer.ui.components.ScreenHeader
import com.accord.hhtransfer.ui.components.SectionCard
import com.accord.hhtransfer.ui.components.TooltipIconButton
import com.accord.hhtransfer.ui.components.dialog.InputDialog
import com.accord.hhtransfer.ui.components.dialog.ConfirmationDialog
import com.accord.hhtransfer.presentation.common.asString
import org.jetbrains.compose.resources.stringResource
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.files_create
import com.accord.hhtransfer.resources.files_delete
import com.accord.hhtransfer.resources.files_delete_2
import com.accord.hhtransfer.resources.files_download
import com.accord.hhtransfer.resources.files_file
import com.accord.hhtransfer.resources.files_files
import com.accord.hhtransfer.resources.files_folder
import com.accord.hhtransfer.resources.files_folder_empty
import com.accord.hhtransfer.resources.files_modified
import com.accord.hhtransfer.resources.files_more_actions
import com.accord.hhtransfer.resources.files_name
import com.accord.hhtransfer.resources.files_new_folder
import com.accord.hhtransfer.resources.files_no_device_connected
import com.accord.hhtransfer.resources.files_parent_folder
import com.accord.hhtransfer.resources.files_permanently_deletes_from_phone_you
import com.accord.hhtransfer.resources.files_phone
import com.accord.hhtransfer.resources.files_refresh
import com.accord.hhtransfer.resources.files_rename
import com.accord.hhtransfer.resources.files_select_phone_sidebar_choose_connect
import com.accord.hhtransfer.resources.files_send_file
import com.accord.hhtransfer.resources.files_send_file_folder_add_here
import com.accord.hhtransfer.resources.files_send_folder
import com.accord.hhtransfer.resources.files_size
import com.accord.hhtransfer.resources.files_type_path

private sealed interface FileDialog {
    data object NewFolder : FileDialog
    data class Rename(val file: RemoteFile) : FileDialog
    data class Delete(val file: RemoteFile) : FileDialog
}

@Composable
fun FileBrowserScreen(
    viewModel: FileBrowserViewModel,
    transferViewModel: TransferViewModel,
    formatter: DisplayFormatter,
    device: UsbDevice?,
) {
    val state by viewModel.state.collectAsState()
    var dialog by remember { mutableStateOf<FileDialog?>(null) }
    // Back goes up one folder, until the top.
    BackHandler(device != null && state.currentPath != "/") { viewModel.navigateUp() }

    if (device == null) {
        EmptyState(
            Icons.Outlined.Usb,
            stringResource(Res.string.files_no_device_connected),
            stringResource(Res.string.files_select_phone_sidebar_choose_connect),
        )
        return
    }

    Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ScreenHeader(stringResource(Res.string.files_files), device.label) {
            TooltipIconButton(Icons.Outlined.CreateNewFolder, stringResource(Res.string.files_new_folder), { dialog = FileDialog.NewFolder })
            FilledTonalButton({ transferViewModel.sendDirectory(device.id, state.currentPath) }) {
                ButtonIcon(Icons.Outlined.Upload)
                Text(stringResource(Res.string.files_send_folder))
            }
            Button({ transferViewModel.sendFile(device.id, state.currentPath) }) {
                ButtonIcon(Icons.Outlined.UploadFile)
                Text(stringResource(Res.string.files_send_file))
            }
        }
        PathBar(state.currentPath, onOpen = viewModel::open, onUp = viewModel::navigateUp, onRefresh = viewModel::refresh)
        state.message?.let { ErrorBanner(it.asString(), viewModel::dismissMessage) }

        SectionCard(Modifier.weight(1f).fillMaxWidth()) {
            Column {
                val showDates = state.files.any { it.lastModifiedEpochMs > 0 }
                TableHeader(showDates)
                // Fixed height, so the list doesn't jump when loading starts and ends.
                Box(Modifier.fillMaxWidth().height(2.dp)) {
                    if (state.isLoading) {
                        LinearProgressIndicator(Modifier.fillMaxSize())
                    } else {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
                if (state.files.isEmpty() && !state.isLoading && state.message == null) {
                    EmptyState(Icons.Outlined.FolderOpen, stringResource(Res.string.files_folder_empty), stringResource(Res.string.files_send_file_folder_add_here))
                }
                LazyColumn(Modifier.fillMaxSize()) {
                    items(state.files, key = { it.path }) { file ->
                        FileRow(
                            file = file,
                            formatter = formatter,
                            showDates = showDates,
                            onOpen = { viewModel.open(file.path) },
                            onDownload = { transferViewModel.download(device.id, file) },
                            onRename = { dialog = FileDialog.Rename(file) },
                            onDelete = { dialog = FileDialog.Delete(file) },
                        )
                    }
                }
            }
        }
    }

    when (val current = dialog) {
        FileDialog.NewFolder -> InputDialog(
            title = stringResource(Res.string.files_new_folder), label = stringResource(Res.string.files_name), initialValue = "", confirmLabel = stringResource(Res.string.files_create),
            icon = Icons.Outlined.CreateNewFolder,
            onConfirm = {
                viewModel.createFolder(it)
                dialog = null
            },
            onDismiss = { dialog = null },
        )
        is FileDialog.Rename -> InputDialog(
            title = stringResource(Res.string.files_rename), label = stringResource(Res.string.files_name), initialValue = current.file.name, confirmLabel = stringResource(Res.string.files_rename),
            icon = Icons.Outlined.DriveFileRenameOutline,
            onConfirm = {
                viewModel.rename(current.file, it)
                dialog = null
            },
            onDismiss = { dialog = null },
        )
        is FileDialog.Delete -> ConfirmationDialog(
            title = stringResource(Res.string.files_delete, current.file.name),
            message = stringResource(Res.string.files_permanently_deletes_from_phone_you),
            confirmLabel = stringResource(Res.string.files_delete_2),
            destructive = true,
            onResult = { ok ->
                if (ok) viewModel.delete(current.file)
                dialog = null
            },
        )
        null -> Unit
    }
}

@Composable
private fun ButtonIcon(icon: ImageVector) {
    Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
    Spacer(Modifier.width(8.dp))
}

/** Breadcrumbs for moving around, with a text field for jumping straight to a typed path. */
@Composable
private fun PathBar(path: String, onOpen: (String) -> Unit, onUp: () -> Unit, onRefresh: () -> Unit) {
    var editing by remember { mutableStateOf(false) }
    // Back stops typing a path before it goes up a folder.
    BackHandler(editing) { editing = false }
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.heightIn(min = 48.dp)) {
        TooltipIconButton(Icons.Outlined.ArrowUpward, stringResource(Res.string.files_parent_folder), onUp, enabled = path != "/")
        if (editing) {
            PathField(
                path,
                modifier = Modifier.weight(1f),
                onSubmit = {
                    editing = false
                    onOpen(it)
                },
                onCancel = { editing = false },
            )
        } else {
            Breadcrumbs(path, onOpen, Modifier.weight(1f))
            TooltipIconButton(Icons.Outlined.Edit, stringResource(Res.string.files_type_path), { editing = true })
        }
        TooltipIconButton(Icons.Outlined.Refresh, stringResource(Res.string.files_refresh), onRefresh)
    }
}

@Composable
private fun Breadcrumbs(path: String, onOpen: (String) -> Unit, modifier: Modifier = Modifier) {
    val segments = path.split('/').filter { it.isNotEmpty() }
    Row(modifier.horizontalScroll(rememberScrollState()), verticalAlignment = Alignment.CenterVertically) {
        Crumb(stringResource(Res.string.files_phone), isCurrent = segments.isEmpty()) { onOpen("/") }
        segments.forEachIndexed { index, segment ->
            Icon(
                Icons.Outlined.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp),
            )
            Crumb(segment, isCurrent = index == segments.lastIndex) {
                onOpen("/" + segments.take(index + 1).joinToString("/"))
            }
        }
    }
}

@Composable
private fun Crumb(label: String, isCurrent: Boolean, onClick: () -> Unit) {
    TextButton(onClick, enabled = !isCurrent, contentPadding = ButtonDefaults.TextButtonWithIconContentPadding) {
        Text(
            label,
            style = MaterialTheme.typography.labelLarge,
            color = if (isCurrent) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun PathField(path: String, modifier: Modifier, onSubmit: (String) -> Unit, onCancel: () -> Unit) {
    var value by remember { mutableStateOf(TextFieldValue(path, TextRange(0, path.length))) }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    OutlinedTextField(
        value = value,
        onValueChange = { value = it },
        singleLine = true,
        textStyle = MaterialTheme.typography.bodyMedium,
        modifier = modifier.focusRequester(focus).onEnterOrEscape(
            onEnter = { if (value.text.isNotBlank()) onSubmit(value.text.trim()) },
            onEscape = onCancel,
        ),
    )
}

@Composable
private fun TableHeader(showDates: Boolean) {
    val style = MaterialTheme.typography.labelMedium
    val color = MaterialTheme.colorScheme.onSurfaceVariant
    Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp, top = 10.dp, bottom = 10.dp)) {
        Text(stringResource(Res.string.files_name), style = style, color = color, modifier = Modifier.weight(1f))
        if (showDates) Text(stringResource(Res.string.files_modified), style = style, color = color, modifier = Modifier.width(DateColumnWidth))
        Text(stringResource(Res.string.files_size), style = style, color = color, modifier = Modifier.width(SizeColumnWidth))
        Spacer(Modifier.width(ActionsColumnWidth))
    }
}

@Composable
private fun FileRow(
    file: RemoteFile,
    formatter: DisplayFormatter,
    showDates: Boolean,
    onOpen: () -> Unit,
    onDownload: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(enabled = file.isDirectory, onClick = onOpen)
            .padding(start = 16.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                if (file.isDirectory) Icons.Outlined.Folder else Icons.Outlined.Description,
                contentDescription = if (file.isDirectory) stringResource(Res.string.files_folder) else stringResource(Res.string.files_file),
                tint = if (file.isDirectory) colors.primary else colors.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
            Text(file.name, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (showDates) {
            Text(
                formatter.date(file.lastModifiedEpochMs),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
                modifier = Modifier.width(DateColumnWidth),
            )
        }
        Text(
            if (file.isDirectory) "—" else formatter.size(file.sizeBytes),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onSurfaceVariant,
            modifier = Modifier.width(SizeColumnWidth),
        )
        Row(Modifier.width(ActionsColumnWidth), horizontalArrangement = Arrangement.End) {
            TooltipIconButton(Icons.Outlined.Download, stringResource(Res.string.files_download, file.name), onDownload)
            MoreMenu(file.name, onRename, onDelete)
        }
    }
}

@Composable
private fun MoreMenu(name: String, onRename: () -> Unit, onDelete: () -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        TooltipIconButton(Icons.Outlined.MoreVert, stringResource(Res.string.files_more_actions, name), { open = true })
        DropdownMenu(open, onDismissRequest = { open = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(Res.string.files_rename)) },
                leadingIcon = { Icon(Icons.Outlined.DriveFileRenameOutline, contentDescription = null) },
                onClick = {
                    open = false
                    onRename()
                },
            )
            DropdownMenuItem(
                text = { Text(stringResource(Res.string.files_delete_2), color = MaterialTheme.colorScheme.error) },
                leadingIcon = {
                    Icon(Icons.Outlined.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                },
                onClick = {
                    open = false
                    onDelete()
                },
            )
        }
    }
}

private fun Modifier.onEnterOrEscape(onEnter: () -> Unit, onEscape: () -> Unit) = onPreviewKeyEvent { event ->
    if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
    when (event.key) {
        Key.Enter, Key.NumPadEnter -> { onEnter(); true }
        Key.Escape -> { onEscape(); true }
        else -> false
    }
}

private val SizeColumnWidth = 96.dp
private val DateColumnWidth = 150.dp
private val ActionsColumnWidth = 92.dp
