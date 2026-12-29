package com.accord.hhtransfer.ui.files

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.DriveFileRenameOutline
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.ZoomIn
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.accord.hhtransfer.domain.model.RemoteFile
import com.accord.hhtransfer.domain.model.UsbDevice
import com.accord.hhtransfer.presentation.files.FileBrowserUiState
import com.accord.hhtransfer.presentation.files.FileBrowserViewModel
import com.accord.hhtransfer.presentation.files.FilePreviewsUiState
import com.accord.hhtransfer.presentation.files.FilePreviewsViewModel
import com.accord.hhtransfer.presentation.files.FileSortColumn
import com.accord.hhtransfer.presentation.files.FileView
import com.accord.hhtransfer.presentation.port.DisplayFormatter
import com.accord.hhtransfer.presentation.transfer.TransferViewModel
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.count_file
import com.accord.hhtransfer.resources.count_folder
import com.accord.hhtransfer.resources.count_item
import com.accord.hhtransfer.resources.files_delete_2
import com.accord.hhtransfer.resources.files_folder_empty
import com.accord.hhtransfer.resources.files_modified
import com.accord.hhtransfer.resources.files_more_actions
import com.accord.hhtransfer.resources.files_name
import com.accord.hhtransfer.resources.files_rename
import com.accord.hhtransfer.resources.files_send_file_folder_add_here
import com.accord.hhtransfer.resources.files_size
import com.accord.hhtransfer.resources.fs_col_type
import com.accord.hhtransfer.resources.fs_download
import com.accord.hhtransfer.resources.fs_drop_to
import com.accord.hhtransfer.resources.fs_footer_hint
import com.accord.hhtransfer.resources.fs_items
import com.accord.hhtransfer.resources.fs_no_match
import com.accord.hhtransfer.resources.fs_open
import com.accord.hhtransfer.resources.fs_preview
import com.accord.hhtransfer.resources.fs_queued
import com.accord.hhtransfer.resources.fs_selected
import com.accord.hhtransfer.ui.components.fileDropTarget
import com.accord.hhtransfer.ui.smartnav.common.countOf
import com.accord.hhtransfer.ui.smartnav.updates.dashedBorder
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource

/**
 * The open folder, as a table or a grid, taking files dragged in from the computer (they are sent
 * into it), then the line of counts. Clicking an item selects it; double-clicking a folder opens it,
 * and double-clicking a photo shows it large. Photos show as themselves, other files by their kind.
 */
@Composable
internal fun FolderContents(
    state: FileBrowserUiState,
    device: UsbDevice,
    viewModel: FileBrowserViewModel,
    transfers: TransferViewModel,
    formatter: DisplayFormatter,
    previewsViewModel: FilePreviewsViewModel,
    onDialog: (FileDialog) -> Unit,
    modifier: Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val previewState by previewsViewModel.state.collectAsState()
    val previews = Previews(previewsViewModel, previewState)
    var hovering by remember { mutableStateOf(false) }
    // The names last dropped, said in the status line for a few seconds.
    var queued by remember { mutableStateOf<List<String>?>(null) }
    LaunchedEffect(queued) {
        if (queued != null) {
            delay(QUEUED_NOTE_MS)
            queued = null
        }
    }
    val folder = state.folderName ?: device.label
    val itemActions = ItemActions(
        open = { file -> if (file.isDirectory) viewModel.open(file.path) else previewsViewModel.openViewer(file) },
        canOpen = { file -> file.isDirectory || previewsViewModel.canPreview(file) },
        download = { transfers.download(device.id, it) },
        rename = { onDialog(FileDialog.Rename(it)) },
        delete = { onDialog(FileDialog.Delete(it)) },
    )
    Column(modifier.fillMaxWidth()) {
        Box(
            Modifier.weight(1f).fillMaxWidth()
                .fileDropTarget(onHover = { hovering = it }) { items ->
                    if (items.isNotEmpty()) {
                        transfers.sendDropped(device.id, state.currentPath, items)
                        queued = items.map { it.name }
                    }
                }
                .padding(start = 24.dp, end = 24.dp, top = 14.dp, bottom = 24.dp),
        ) {
            when (state.view) {
                FileView.List -> FileTable(state, formatter, viewModel, itemActions, previews)
                FileView.Grid -> FileGrid(state, formatter, viewModel, itemActions, previews)
            }
            if (hovering) {
                Box(
                    Modifier.fillMaxSize().clip(RoundedCornerShape(14.dp))
                        .background(colors.primaryContainer.copy(alpha = 0.55f))
                        .dashedBorder(colors.primary, 14.dp, 2.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(stringResource(Res.string.fs_drop_to, folder), fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = colors.primary)
                }
            }
        }
        // Worded here, in composition: the drop itself can't read string resources.
        val note = queued?.let { names ->
            stringResource(Res.string.fs_queued, names.singleOrNull() ?: countOf(Res.plurals.count_item, names.size))
        }
        StatusBar(state, formatter, note)
    }

    previewState.viewer?.let { viewer ->
        FileViewerDialog(
            viewer = viewer,
            photos = state.shown.filter(previewsViewModel::canPreview),
            formatter = formatter,
            onOpen = previewsViewModel::openViewer,
            onDownload = { transfers.download(device.id, it) },
            onClose = previewsViewModel::closeViewer,
        )
    }
}

/** Where the thumbnails come from, and those made so far. */
private class Previews(val viewModel: FilePreviewsViewModel, val state: FilePreviewsUiState)

/** What an item's ⋯ menu (and a double-click) can do to it. */
private class ItemActions(
    /** Opens a folder, or shows a photo large. */
    val open: (RemoteFile) -> Unit,
    /** Whether [open] does anything for it: a folder, or a photo that can be previewed. */
    val canOpen: (RemoteFile) -> Boolean,
    val download: (RemoteFile) -> Unit,
    val rename: (RemoteFile) -> Unit,
    val delete: (RemoteFile) -> Unit,
)

// ---- List

/**
 * The folder as a white table: Name, Type, Size and Modified, each a header that orders by it, and a
 * ⋯ per row. A narrow table drops Type, then Modified.
 */
@Composable
private fun FileTable(state: FileBrowserUiState, formatter: DisplayFormatter, viewModel: FileBrowserViewModel, actions: ItemActions, previews: Previews) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(14.dp)
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val columns = TableColumns(showType = maxWidth >= TYPE_COLUMN_MIN_WIDTH, showModified = maxWidth >= MODIFIED_COLUMN_MIN_WIDTH)
        Column(Modifier.fillMaxWidth().clip(shape).background(colors.surfaceContainerLowest).border(1.dp, colors.outlineVariant, shape)) {
            Header(state, columns, viewModel::sortBy)
            // Fixed height, so the rows don't jump as loading starts and ends.
            Box(Modifier.fillMaxWidth().height(2.dp)) {
                if (state.isLoading) LinearProgressIndicator(Modifier.fillMaxSize()) else Box(Modifier.fillMaxSize().background(colors.outlineVariant.copy(alpha = 0.5f)))
            }
            val shown = state.shown
            if (shown.isEmpty() && !state.isLoading) {
                EmptyFolder(state)
            } else {
                LazyColumn(Modifier.weight(1f, fill = false)) {
                    items(shown, key = { it.path }) { file ->
                        FileRow(file, file.path == state.selectedPath, columns, formatter, viewModel, actions, previews)
                    }
                }
            }
        }
    }
}

private class TableColumns(val showType: Boolean, val showModified: Boolean)

@Composable
private fun Header(state: FileBrowserUiState, columns: TableColumns, onSort: (FileSortColumn) -> Unit) {
    Row(
        Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainerLow).padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        HeaderCell(stringResource(Res.string.files_name), FileSortColumn.Name, state, onSort, Modifier.weight(1f))
        if (columns.showType) HeaderCell(stringResource(Res.string.fs_col_type), FileSortColumn.Type, state, onSort, Modifier.width(TYPE_WIDTH))
        HeaderCell(stringResource(Res.string.files_size), FileSortColumn.Size, state, onSort, Modifier.width(SIZE_WIDTH))
        if (columns.showModified) HeaderCell(stringResource(Res.string.files_modified), FileSortColumn.Modified, state, onSort, Modifier.width(MODIFIED_WIDTH))
        Spacer(Modifier.width(ACTIONS_WIDTH))
    }
}

/** A column's name in capitals; the one ordering the list is darker, with an arrow for the direction. */
@Composable
private fun HeaderCell(label: String, column: FileSortColumn, state: FileBrowserUiState, onSort: (FileSortColumn) -> Unit, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    val active = state.sort.column == column
    Box(modifier) {
        Row(
            Modifier.clip(RoundedCornerShape(6.dp)).clickable(role = Role.Button) { onSort(column) }.padding(vertical = 2.dp, horizontal = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(label.uppercase(), fontSize = 11.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.88.sp, color = if (active) colors.onSurface else colors.onSurfaceVariant)
            if (active) {
                Icon(
                    if (state.sort.ascending) Icons.Outlined.ArrowUpward else Icons.Outlined.ArrowDownward,
                    contentDescription = null, tint = colors.onSurface, modifier = Modifier.size(12.dp),
                )
            }
        }
    }
}

/** One item: its icon and name, type, size, date and ⋯. Selected, it is tinted and outlined in the accent. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FileRow(
    file: RemoteFile,
    selected: Boolean,
    columns: TableColumns,
    formatter: DisplayFormatter,
    viewModel: FileBrowserViewModel,
    actions: ItemActions,
    previews: Previews,
) {
    val colors = MaterialTheme.colorScheme
    val line = colors.outlineVariant
    val detail = colors.onSurfaceVariant
    Row(
        Modifier.fillMaxWidth()
            .background(if (selected) colors.primaryContainer.copy(alpha = 0.55f) else colors.surfaceContainerLowest)
            // The line between rows, over the row's own colour.
            .drawBehind { drawLine(line, Offset(0f, 0f), Offset(size.width, 0f), 1.dp.toPx()) }
            .then(if (selected) Modifier.border(1.dp, colors.primary) else Modifier)
            .combinedClickable(
                onClick = { viewModel.select(file.path) },
                onDoubleClick = { if (actions.canOpen(file)) actions.open(file) },
            )
            .padding(horizontal = 12.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            FileBadge(file, thumbnailOf(file, previews.viewModel, previews.state), 30.dp)
            Text(file.name, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (columns.showType) {
            Text(typeLabel(file), fontSize = 13.sp, color = detail, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.width(TYPE_WIDTH))
        }
        Text(if (file.isDirectory) "—" else formatter.size(file.sizeBytes), fontSize = 13.sp, color = detail, modifier = Modifier.width(SIZE_WIDTH))
        if (columns.showModified) {
            Text(
                if (file.lastModifiedEpochMs > 0) formatter.date(file.lastModifiedEpochMs) else "—",
                fontSize = 13.sp, color = detail, maxLines = 1, modifier = Modifier.width(MODIFIED_WIDTH),
            )
        }
        Box(Modifier.width(ACTIONS_WIDTH), contentAlignment = Alignment.CenterEnd) { MoreMenu(file, actions) }
    }
}

/** The ⋯ for an item: Open (a folder) or Preview (a photo), Download, Rename and Delete. */
@Composable
private fun MoreMenu(file: RemoteFile, actions: ItemActions) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconAction(Icons.Outlined.MoreHoriz, stringResource(Res.string.files_more_actions, file.name), enabled = true, bordered = false, size = 30.dp) { open = true }
        DropdownMenu(open, onDismissRequest = { open = false }) {
            if (actions.canOpen(file)) {
                DropdownMenuItem(
                    text = { Text(stringResource(if (file.isDirectory) Res.string.fs_open else Res.string.fs_preview)) },
                    leadingIcon = { Icon(if (file.isDirectory) Icons.Outlined.FolderOpen else Icons.Outlined.ZoomIn, contentDescription = null) },
                    onClick = { open = false; actions.open(file) },
                )
            }
            DropdownMenuItem(
                text = { Text(stringResource(Res.string.fs_download)) },
                leadingIcon = { Icon(Icons.Outlined.Download, contentDescription = null) },
                onClick = { open = false; actions.download(file) },
            )
            DropdownMenuItem(
                text = { Text(stringResource(Res.string.files_rename)) },
                leadingIcon = { Icon(Icons.Outlined.DriveFileRenameOutline, contentDescription = null) },
                onClick = { open = false; actions.rename(file) },
            )
            DropdownMenuItem(
                text = { Text(stringResource(Res.string.files_delete_2), color = MaterialTheme.colorScheme.error) },
                leadingIcon = { Icon(Icons.Outlined.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                onClick = { open = false; actions.delete(file) },
            )
        }
    }
}

/** An empty folder, or one where nothing matches the search. */
@Composable
private fun EmptyFolder(state: FileBrowserUiState) {
    val colors = MaterialTheme.colorScheme
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (state.files.isNotEmpty()) {
            Text(stringResource(Res.string.fs_no_match, state.query.trim()), fontSize = 14.sp, color = colors.onSurfaceVariant, textAlign = TextAlign.Center)
        } else {
            Icon(Icons.Outlined.FolderOpen, contentDescription = null, tint = colors.onSurfaceVariant, modifier = Modifier.size(28.dp))
            Text(stringResource(Res.string.files_folder_empty), fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Text(stringResource(Res.string.files_send_file_folder_add_here), fontSize = 13.sp, color = colors.onSurfaceVariant, textAlign = TextAlign.Center)
        }
    }
}

// ---- Grid

/**
 * The folder as tiles: the photo itself (or the kind's picture, with its extension), then the name,
 * and the kind and size; as many across as fit.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FileGrid(state: FileBrowserUiState, formatter: DisplayFormatter, viewModel: FileBrowserViewModel, actions: ItemActions, previews: Previews) {
    val colors = MaterialTheme.colorScheme
    val shown = state.shown
    Column(Modifier.fillMaxSize()) {
        if (state.isLoading) LinearProgressIndicator(Modifier.fillMaxWidth().height(2.dp))
        if (shown.isEmpty() && !state.isLoading) {
            val shape = RoundedCornerShape(14.dp)
            Box(Modifier.fillMaxWidth().clip(shape).background(colors.surfaceContainerLowest).border(1.dp, colors.outlineVariant, shape)) { EmptyFolder(state) }
            return@Column
        }
        LazyVerticalGrid(
            GridCells.Adaptive(GRID_TILE_MIN_WIDTH),
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 2.dp, bottom = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(shown, key = { it.path }) { file ->
                val selected = file.path == state.selectedPath
                val shape = RoundedCornerShape(14.dp)
                Column(
                    Modifier.fillMaxWidth().clip(shape)
                        .background(if (selected) colors.primaryContainer.copy(alpha = 0.55f) else colors.surfaceContainerLowest)
                        .border(if (selected) 1.5.dp else 1.dp, if (selected) colors.primary else colors.outlineVariant, shape)
                        .combinedClickable(onClick = { viewModel.select(file.path) }, onDoubleClick = { if (actions.canOpen(file)) actions.open(file) })
                        .padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilePreviewArea(file, thumbnailOf(file, previews.viewModel, previews.state), Modifier.fillMaxWidth().aspectRatio(4f / 3f))
                    Row(verticalAlignment = Alignment.Top) {
                        Column(Modifier.weight(1f).padding(start = 4.dp, top = 2.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(file.name, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text(
                                if (file.isDirectory) typeLabel(file) else "${typeLabel(file)} · ${formatter.size(file.sizeBytes)}",
                                fontSize = 12.sp, color = colors.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis,
                            )
                        }
                        MoreMenu(file, actions)
                    }
                }
            }
        }
    }
}

// ---- Status

/** "5 items · 2 folders · 3 files", what is selected, and the hint (or what was just queued), on white. */
@Composable
private fun StatusBar(state: FileBrowserUiState, formatter: DisplayFormatter, note: String?) {
    val colors = MaterialTheme.colorScheme
    val line = colors.outlineVariant
    val strong = SpanStyle(fontWeight = FontWeight.SemiBold, color = colors.onSurface)
    val folders = state.files.count { it.isDirectory }
    val files = state.files.size - folders
    Row(
        Modifier.fillMaxWidth().background(colors.surfaceContainerLowest)
            .drawBehind { drawLine(line, Offset(0f, 0f), Offset(size.width, 0f), 1.dp.toPx()) }
            .padding(horizontal = 24.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val items = countOf(Res.plurals.count_item, state.files.size)
        val counts = stringResource(Res.string.fs_items, items, countOf(Res.plurals.count_folder, folders), countOf(Res.plurals.count_file, files))
        Text(boldLeadingNumber(counts, state.files.size, strong), fontSize = 12.sp, color = colors.onSurfaceVariant, maxLines = 1)
        state.selected?.let { file ->
            val selected = stringResource(Res.string.fs_selected, 1, if (file.isDirectory) "—" else formatter.size(file.sizeBytes))
            Text(boldLeadingNumber(selected, 1, strong), fontSize = 12.sp, color = colors.onSurfaceVariant, maxLines = 1)
        }
        Spacer(Modifier.weight(1f))
        Text(
            note ?: stringResource(Res.string.fs_footer_hint),
            fontSize = 12.sp,
            color = if (note != null) colors.primary else colors.onSurfaceVariant,
            fontWeight = if (note != null) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
    }
}

/** [text] with its first [number] in bold, as the design shows the counts. */
private fun boldLeadingNumber(text: String, number: Int, strong: SpanStyle) = buildAnnotatedString {
    val digits = number.toString()
    val at = text.indexOf(digits)
    if (at < 0) {
        append(text)
    } else {
        append(text.substring(0, at))
        withStyle(strong) { append(digits) }
        append(text.substring(at + digits.length))
    }
}

private val TYPE_WIDTH = 150.dp
private val SIZE_WIDTH = 100.dp
private val MODIFIED_WIDTH = 170.dp
private val ACTIONS_WIDTH = 44.dp

/** A table narrower than this leaves out Type, then (narrower still) Modified. */
private val TYPE_COLUMN_MIN_WIDTH = 640.dp
private val MODIFIED_COLUMN_MIN_WIDTH = 480.dp

private val GRID_TILE_MIN_WIDTH = 170.dp

private const val QUEUED_NOTE_MS = 4_000L
