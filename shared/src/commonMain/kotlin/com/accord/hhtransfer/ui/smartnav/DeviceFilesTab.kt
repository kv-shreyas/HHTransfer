package com.accord.hhtransfer.ui.smartnav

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
import androidx.compose.material.icons.outlined.DriveFolderUpload
import androidx.compose.material.icons.outlined.DriveFileRenameOutline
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
import com.accord.hhtransfer.presentation.devicemanagement.DeviceFilesUiState
import com.accord.hhtransfer.presentation.devicemanagement.DeviceFilesViewModel
import com.accord.hhtransfer.presentation.devicemanagement.FileConfirmation
import com.accord.hhtransfer.presentation.devicemanagement.FileEditor
import com.accord.hhtransfer.presentation.port.DisplayFormatter
import com.accord.hhtransfer.ui.components.TooltipIconButton
import com.accord.hhtransfer.ui.theme.HHTheme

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
            state.phoneDisconnected -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Muted("${state.phoneLabel} is disconnected, so its files were cleared. They are listed again when it reconnects.")
            }
            state.entries.isEmpty() && !state.isLoading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Muted(if (state.source == DataSource.Desktop && state.relativePath.isEmpty()) "The work directory is empty. What you save to this computer appears here." else "This folder is empty.")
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
            TooltipIconButton(Icons.Outlined.ArrowUpward, "Up one folder", viewModel::up, enabled = state.canGoUp)
            state.breadcrumb.forEachIndexed { index, (label, path) ->
                if (index > 0) Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                val last = index == state.breadcrumb.lastIndex
                Text(
                    label,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (last) FontWeight.SemiBold else FontWeight.Medium,
                    color = if (last) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.clip(RoundedCornerShape(6.dp)).clickable(enabled = !last) { viewModel.goTo(path) }.padding(horizontal = 6.dp, vertical = 4.dp),
                )
            }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp), itemVerticalAlignment = Alignment.CenterVertically) {
            SecondaryButton("New folder", viewModel::newFolder, enabled = !state.isWorking, icon = Icons.Outlined.CreateNewFolder)
            SecondaryButton("Add file", { viewModel.add(folder = false) }, enabled = !state.isWorking, icon = Icons.Outlined.UploadFile)
            SecondaryButton("Add folder", { viewModel.add(folder = true) }, enabled = !state.isWorking, icon = Icons.Outlined.DriveFolderUpload)
            TooltipIconButton(Icons.Outlined.Refresh, "Refresh", viewModel::refresh)
            if (state.entries.isNotEmpty()) TextAction("Select all", viewModel::checkAll)
            if (state.pending.isNotEmpty()) Pill("${state.pending.size} copying", HHTheme.colors.info, dot = true)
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
        Text("${state.checked.size} selected", style = MaterialTheme.typography.labelLarge, color = HHTheme.colors.info.content)
        if (state.source == DataSource.Desktop) {
            SendToPhoneButton(state, viewModel)
        } else {
            SecondaryButton("Copy to this computer", viewModel::fetchCheckedToDesktop, enabled = !state.isWorking, icon = Icons.Outlined.Download)
        }
        SecondaryButton("Delete", { viewModel.askDelete() }, enabled = !state.isWorking, icon = Icons.Outlined.DeleteOutline)
        TextAction("Clear", viewModel::clearChecked)
    }
}

/** One phone: a button. Several: a menu to pick which. */
@Composable
private fun SendToPhoneButton(state: DeviceFilesUiState, viewModel: DeviceFilesViewModel) {
    val phones = state.devices
    when (phones.size) {
        0 -> Muted("Connect a phone to send these to it.")
        1 -> SecondaryButton("Send to ${phones.single().label}", { viewModel.sendCheckedToPhone(phones.single().id) }, enabled = !state.isWorking, icon = Icons.Outlined.CloudUpload)
        else -> Box {
            var open by remember { mutableStateOf(false) }
            SecondaryButton("Send to phone…", { open = true }, enabled = !state.isWorking, icon = Icons.Outlined.CloudUpload)
            DropdownMenu(open, onDismissRequest = { open = false }) {
                phones.forEach { phone ->
                    DropdownMenuItem(text = { Text(phone.label) }, onClick = {
                        open = false
                        viewModel.sendCheckedToPhone(phone.id)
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
                    if (entry.isDirectory) "Folder" else formatter.size(entry.sizeBytes),
                    entry.lastModifiedEpochMs.takeIf { it > 0 }?.let(formatter::date),
                ).joinToString(" · ")
                Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            }
            TooltipIconButton(Icons.Outlined.DriveFileRenameOutline, "Rename", { viewModel.rename(entry) }, enabled = !busy)
            TooltipIconButton(Icons.Outlined.DeleteOutline, "Delete", { viewModel.askDelete(listOf(entry)) }, enabled = !busy, tint = HHTheme.colors.danger.content)
            if (entry.isDirectory) Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.padding(start = 60.dp))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FileEditorDialog(editor: FileEditor, viewModel: DeviceFilesViewModel) {
    val problem = viewModel.editorProblem(editor)
    BasicAlertDialog(onDismissRequest = viewModel::closeEditor, modifier = Modifier.widthIn(max = 460.dp)) {
        Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceContainerLowest, shadowElevation = 12.dp) {
            Column {
                Row(Modifier.padding(start = 22.dp, end = 10.dp, top = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(if (editor is FileEditor.Rename) "Rename ${editor.entry.name}" else "New folder", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    TooltipIconButton(Icons.Outlined.Close, "Close", viewModel::closeEditor)
                }
                Column(Modifier.padding(horizontal = 22.dp, vertical = 8.dp)) {
                    Field("Name", editor.name, viewModel::updateEditorName, error = problem.takeIf { editor.name.isNotEmpty() })
                }
                Row(
                    Modifier.padding(top = 8.dp).fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainerLow).padding(horizontal = 22.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                ) {
                    TextButton(viewModel::closeEditor, shape = MaterialTheme.shapes.small) { Text("Cancel", color = MaterialTheme.colorScheme.secondary) }
                    Button(viewModel::saveEditor, enabled = problem == null, shape = MaterialTheme.shapes.small) {
                        Text(if (editor is FileEditor.Rename) "Rename" else "Create", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun FileConfirmationDialog(confirmation: FileConfirmation, viewModel: DeviceFilesViewModel) {
    when (confirmation) {
        is FileConfirmation.Delete -> ConfirmDialog(
            title = "Delete ${plural(confirmation.entries.size, "item")}?",
            body = listOfNotNull(
                confirmation.warning,
                if (confirmation.entries.any { it.isDirectory }) "Folders are deleted with everything in them." else null,
                "This can't be undone.",
            ).joinToString(" "),
            confirmLabel = "Delete",
            onResult = viewModel::resolveConfirmation,
            details = confirmation.entries.map { if (it.isDirectory) "${it.name}/" else it.name },
            destructive = true,
        )
        is FileConfirmation.Replace -> ConfirmDialog(
            title = "Replace ${plural(confirmation.names.size, "item")}?",
            body = "${displayPath(confirmation.destination)} already has items with these names. Copying replaces them.",
            confirmLabel = "Replace",
            onResult = viewModel::resolveConfirmation,
            details = confirmation.names,
        )
    }
}
