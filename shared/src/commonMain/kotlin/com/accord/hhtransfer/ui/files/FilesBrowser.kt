package com.accord.hhtransfer.ui.files

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ViewList
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.DriveFolderUpload
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.accord.hhtransfer.domain.model.UsbDevice
import com.accord.hhtransfer.presentation.common.asString
import com.accord.hhtransfer.presentation.common.labelRes
import com.accord.hhtransfer.presentation.files.FileBrowserUiState
import com.accord.hhtransfer.presentation.files.FileBrowserViewModel
import com.accord.hhtransfer.presentation.files.FilePreviewsViewModel
import com.accord.hhtransfer.presentation.files.FileView
import com.accord.hhtransfer.presentation.port.DisplayFormatter
import com.accord.hhtransfer.presentation.transfer.TransferViewModel
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.files_new_folder
import com.accord.hhtransfer.resources.files_parent_folder
import com.accord.hhtransfer.resources.files_refresh
import com.accord.hhtransfer.resources.files_send_file
import com.accord.hhtransfer.resources.files_send_folder
import com.accord.hhtransfer.resources.fs_back
import com.accord.hhtransfer.resources.fs_browsing_all
import com.accord.hhtransfer.resources.fs_forward
import com.accord.hhtransfer.resources.fs_grid_view
import com.accord.hhtransfer.resources.fs_list_view
import com.accord.hhtransfer.resources.fs_search_folder
import com.accord.hhtransfer.ui.auth.LocalSignedIn
import com.accord.hhtransfer.ui.components.ErrorBanner
import com.accord.hhtransfer.ui.smartnav.common.FormButton
import com.accord.hhtransfer.ui.smartnav.common.FormButtonStyle
import com.accord.hhtransfer.ui.smartnav.common.Pill
import com.accord.hhtransfer.ui.smartnav.navigation.SearchBox
import com.accord.hhtransfer.ui.theme.HHTheme
import org.jetbrains.compose.resources.stringResource

/** The chosen device's storage: the toolbar, who is browsing, the folder, and its counts. */
@Composable
internal fun Browser(
    state: FileBrowserUiState,
    device: UsbDevice,
    viewModel: FileBrowserViewModel,
    transfers: TransferViewModel,
    formatter: DisplayFormatter,
    previews: FilePreviewsViewModel,
    /** The devices menu, in place of the aside on a narrow window. */
    devicesMenu: (@Composable () -> Unit)?,
    onDialog: (FileDialog) -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        Toolbar(state, device, viewModel, transfers, onDialog)
        RoleLine(state, device, viewModel, devicesMenu)
        state.message?.let {
            Box(Modifier.padding(start = 24.dp, end = 24.dp, top = 12.dp)) { ErrorBanner(it.asString(), viewModel::dismissMessage) }
        }
        FolderContents(state, device, viewModel, transfers, formatter, previews, onDialog, Modifier.weight(1f))
    }
}

// ---- Toolbar

/**
 * Back, Forward and Up, the path, the folder's search, Refresh, New folder, Send file and Send folder,
 * on white. Narrower, the actions keep only their icons; narrower still, the search and actions move
 * to a second line.
 */
@Composable
private fun Toolbar(state: FileBrowserUiState, device: UsbDevice, viewModel: FileBrowserViewModel, transfers: TransferViewModel, onDialog: (FileDialog) -> Unit) {
    val colors = MaterialTheme.colorScheme
    val line = colors.outlineVariant
    BoxWithConstraints(
        Modifier.fillMaxWidth().background(colors.surfaceContainerLowest)
            .drawBehind { drawLine(line, Offset(0f, size.height - 0.5f), Offset(size.width, size.height - 0.5f), 1.dp.toPx()) }
            .padding(horizontal = 24.dp, vertical = 16.dp),
    ) {
        val labelled = maxWidth >= LABELLED_ACTIONS_MIN_WIDTH
        val oneLine = maxWidth >= ONE_LINE_MIN_WIDTH
        val navigation: @Composable () -> Unit = {
            IconAction(Icons.Outlined.ChevronLeft, stringResource(Res.string.fs_back), enabled = state.canGoBack, bordered = false, onClick = viewModel::back)
            IconAction(Icons.Outlined.ChevronRight, stringResource(Res.string.fs_forward), enabled = state.canGoForward, bordered = false, onClick = viewModel::forward)
            IconAction(Icons.Outlined.ArrowUpward, stringResource(Res.string.files_parent_folder), enabled = state.currentPath != "/", bordered = true, onClick = viewModel::navigateUp)
        }
        val search: @Composable (Modifier) -> Unit = { modifier ->
            Box(modifier) {
                SearchBox(state.query, stringResource(Res.string.fs_search_folder, state.folderName ?: device.label), viewModel::setQuery)
            }
        }
        val actions: @Composable () -> Unit = {
            IconAction(Icons.Outlined.Refresh, stringResource(Res.string.files_refresh), enabled = !state.isLoading, bordered = true, onClick = viewModel::refresh)
            Action(Icons.Outlined.CreateNewFolder, stringResource(Res.string.files_new_folder), labelled, FormButtonStyle.Outline) { onDialog(FileDialog.NewFolder) }
            Action(Icons.Outlined.UploadFile, stringResource(Res.string.files_send_file), labelled, FormButtonStyle.Outline) { transfers.sendFile(device.id, state.currentPath) }
            Action(Icons.Outlined.DriveFolderUpload, stringResource(Res.string.files_send_folder), true, FormButtonStyle.Dark) { transfers.sendDirectory(device.id, state.currentPath) }
        }
        if (oneLine) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                navigation()
                PathBar(state.currentPath, device, viewModel::open, Modifier.weight(1f))
                search(Modifier.width(220.dp))
                actions()
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    navigation()
                    PathBar(state.currentPath, device, viewModel::open, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    search(Modifier.weight(1f))
                    actions()
                }
            }
        }
    }
}

/** A toolbar button with its label, or only its icon (with the label as a tooltip) when room is short. */
@Composable
private fun Action(icon: ImageVector, label: String, labelled: Boolean, style: FormButtonStyle, onClick: () -> Unit) {
    if (labelled) {
        FormButton(label, onClick, icon = icon, style = style, height = 40.dp)
    } else {
        IconAction(icon, label, enabled = true, bordered = true, size = 40.dp, onClick = onClick)
    }
}

/** A square icon button with its name as a tooltip: outlined, or bare as Back and Forward are. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun IconAction(icon: ImageVector, label: String, enabled: Boolean, bordered: Boolean, size: Dp = 36.dp, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(10.dp)
    TooltipBox(
        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Above),
        tooltip = { PlainTooltip { Text(label) } },
        state = rememberTooltipState(),
    ) {
        Box(
            Modifier.size(size).clip(shape)
                .then(if (bordered) Modifier.background(colors.surfaceContainerLowest).border(1.dp, colors.outlineVariant, shape) else Modifier)
                .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
                .semantics { contentDescription = label },
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = if (enabled) colors.onSurface else colors.outline, modifier = Modifier.size(16.dp))
        }
    }
}

/**
 * Where the folder is: the device, then each folder down to this one, in a pale bar. The open folder
 * is a raised white chip; the others open their folder. It scrolls to keep the open folder in view.
 */
@Composable
private fun PathBar(path: String, device: UsbDevice, onOpen: (String) -> Unit, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    val segments = path.split('/').filter { it.isNotEmpty() }
    val scroll = rememberScrollState()
    LaunchedEffect(path) { scroll.scrollTo(scroll.maxValue) }
    Row(
        modifier.height(40.dp).clip(RoundedCornerShape(11.dp))
            .background(colors.surfaceContainerLow)
            .border(1.dp, colors.outlineVariant, RoundedCornerShape(11.dp))
            .horizontalScroll(scroll)
            .padding(horizontal = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Crumb(device.label, Icons.Outlined.PhoneAndroid, current = segments.isEmpty(), bold = true) { onOpen("/") }
        segments.forEachIndexed { index, segment ->
            Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = colors.outline, modifier = Modifier.size(14.dp))
            Crumb(segment, null, current = index == segments.lastIndex, bold = false) { onOpen("/" + segments.take(index + 1).joinToString("/")) }
        }
    }
}

@Composable
private fun Crumb(label: String, icon: ImageVector?, current: Boolean, bold: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(8.dp)
    Row(
        Modifier.height(30.dp)
            .then(if (current) Modifier.shadow(1.dp, shape).background(colors.surfaceContainerLowest, shape) else Modifier.clip(shape).clickable(role = Role.Button, onClick = onClick))
            .padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        icon?.let { Icon(it, contentDescription = null, modifier = Modifier.size(15.dp)) }
        Text(label, fontSize = 13.sp, fontWeight = if (current || bold) FontWeight.SemiBold else FontWeight.Normal, maxLines = 1)
    }
}

// ---- Who is browsing

/** The role, "Browsing all of X's storage.", and List or Grid. With no aside, the devices menu leads the line. */
@Composable
private fun RoleLine(state: FileBrowserUiState, device: UsbDevice, viewModel: FileBrowserViewModel, devicesMenu: (@Composable () -> Unit)?) {
    val colors = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        devicesMenu?.invoke()
        LocalSignedIn.current?.session?.role?.let { Pill(stringResource(it.labelRes), HHTheme.colors.neutral, dot = true) }
        val text = stringResource(Res.string.fs_browsing_all, device.label)
        val at = text.indexOf(device.label)
        Text(
            buildAnnotatedString {
                if (at < 0) {
                    append(text)
                } else {
                    // The device's name in bold, as the design writes it.
                    append(text.substring(0, at))
                    withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = colors.onSurface)) { append(device.label) }
                    append(text.substring(at + device.label.length))
                }
            },
            fontSize = 13.sp, color = colors.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        ViewSwitch(state.view, viewModel::setView)
    }
}

/** List or Grid, as two icons on a pale track; the chosen one is a raised white chip. */
@Composable
private fun ViewSwitch(view: FileView, onView: (FileView) -> Unit) {
    val colors = MaterialTheme.colorScheme
    Row(
        Modifier.background(colors.surfaceContainer, RoundedCornerShape(10.dp)).padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        FileView.entries.forEach { option ->
            val selected = option == view
            val shape = RoundedCornerShape(8.dp)
            val label = stringResource(if (option == FileView.List) Res.string.fs_list_view else Res.string.fs_grid_view)
            Box(
                Modifier.size(width = 32.dp, height = 30.dp)
                    .then(if (selected) Modifier.shadow(1.dp, shape).background(colors.surfaceContainerLowest, shape) else Modifier)
                    .clip(shape)
                    .clickable(role = Role.RadioButton) { onView(option) }
                    .semantics { contentDescription = label },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    if (option == FileView.List) Icons.AutoMirrored.Outlined.ViewList else Icons.Outlined.GridView,
                    contentDescription = null,
                    tint = if (selected) colors.onSurface else colors.onSurfaceVariant,
                    modifier = Modifier.size(15.dp),
                )
            }
        }
    }
}

/** From this width every toolbar action shows its label. */
private val LABELLED_ACTIONS_MIN_WIDTH = 1040.dp

/** Below this the search and actions go to a second line. */
private val ONE_LINE_MIN_WIDTH = 720.dp
