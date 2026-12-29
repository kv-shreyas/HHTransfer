package com.accord.hhtransfer.ui.files

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.DriveFileRenameOutline
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Usb
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.accord.hhtransfer.domain.model.ConnectionState
import com.accord.hhtransfer.domain.model.UsbDevice
import com.accord.hhtransfer.presentation.connection.ConnectionUiState
import com.accord.hhtransfer.presentation.files.FileBrowserViewModel
import com.accord.hhtransfer.presentation.files.FilePreviewsViewModel
import com.accord.hhtransfer.presentation.port.DisplayFormatter
import com.accord.hhtransfer.presentation.transfer.TransferViewModel
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.connection_connect
import com.accord.hhtransfer.resources.files_create
import com.accord.hhtransfer.resources.files_delete
import com.accord.hhtransfer.resources.files_delete_2
import com.accord.hhtransfer.resources.files_name
import com.accord.hhtransfer.resources.files_new_folder
import com.accord.hhtransfer.resources.files_permanently_deletes_from_device_you
import com.accord.hhtransfer.resources.files_rename
import com.accord.hhtransfer.resources.fs_choose_device
import com.accord.hhtransfer.resources.fs_choose_device_hint
import com.accord.hhtransfer.resources.fs_connect_to_browse
import com.accord.hhtransfer.resources.fs_connect_to_browse_hint
import com.accord.hhtransfer.resources.fs_summary_connected
import com.accord.hhtransfer.ui.components.IconBadge
import com.accord.hhtransfer.ui.components.dialog.ConfirmationDialog
import com.accord.hhtransfer.ui.components.dialog.InputDialog
import com.accord.hhtransfer.ui.navigation.BackHandler
import com.accord.hhtransfer.ui.smartnav.common.BandSummary
import com.accord.hhtransfer.ui.smartnav.common.FormButton
import com.accord.hhtransfer.ui.smartnav.common.FormButtonStyle
import org.jetbrains.compose.resources.stringResource

/** "5 connected" in the dark band over Files. */
@Composable
internal fun FilesSummary(connection: ConnectionUiState) {
    val count = connection.connectedDevices.size
    BandSummary(stringResource(Res.string.fs_summary_connected, count.toString()), count.toString())
}

/**
 * Files: the devices on the left (to choose one, and to connect or disconnect them), and the chosen
 * one's storage on the right: a toolbar to move around and send, the folder as a list or a grid, and
 * a line of counts. Files dragged onto the folder are sent into it. Narrow windows put the devices in
 * a menu over the folder instead.
 */
@Composable
fun FileBrowserScreen(
    viewModel: FileBrowserViewModel,
    transferViewModel: TransferViewModel,
    previewsViewModel: FilePreviewsViewModel,
    formatter: DisplayFormatter,
    connection: ConnectionUiState,
    onSelectDevice: (String) -> Unit,
    onConnect: (String) -> Unit,
    onConnectAll: () -> Unit,
    onDisconnect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.state.collectAsState()
    var dialog by remember { mutableStateOf<FileDialog?>(null) }
    val chosen = connection.devices.firstOrNull { it.id == connection.selectedDeviceId }
    val device = connection.activeDevice
    // Back (Alt+Left, the mouse's Back button) goes back through the folders visited.
    BackHandler(device != null && state.canGoBack) { viewModel.back() }

    val actions = DeviceActions(onSelectDevice, onConnect, onConnectAll, onDisconnect)
    BoxWithConstraints(modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceContainerLow)) {
        // Read here: the scopes below can't see BoxWithConstraints' own values.
        val aside = maxWidth >= ASIDE_MIN_WIDTH
        val asideWidth = if (maxWidth >= WIDE_ASIDE_MIN_WIDTH) 300.dp else 252.dp
        // With no aside, the devices are a menu at the start of the role line; typed so the lambda is composable.
        val devicesMenu: (@Composable () -> Unit)? = if (aside) null else ({ DevicesMenu(connection, actions) })
        Row(Modifier.fillMaxSize()) {
            if (aside) DevicesAside(connection, actions, Modifier.width(asideWidth).fillMaxHeight())
            Box(Modifier.weight(1f).fillMaxHeight()) {
                when {
                    device != null -> Browser(
                        state = state,
                        device = device,
                        viewModel = viewModel,
                        transfers = transferViewModel,
                        formatter = formatter,
                        previews = previewsViewModel,
                        devicesMenu = devicesMenu,
                        onDialog = { dialog = it },
                    )
                    else -> NoBrowser(chosen, connection, actions, showMenu = !aside)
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
            message = stringResource(Res.string.files_permanently_deletes_from_device_you),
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

/** What the devices aside (or menu) can do to the devices. */
internal class DeviceActions(
    val select: (String) -> Unit,
    val connect: (String) -> Unit,
    val connectAll: () -> Unit,
    val disconnect: (String) -> Unit,
)

/** No folder to show: none chosen yet, or the chosen device isn't connected (with Connect, unless it is on its way). */
@Composable
private fun NoBrowser(chosen: UsbDevice?, connection: ConnectionUiState, actions: DeviceActions, showMenu: Boolean) {
    Column(Modifier.fillMaxSize()) {
        if (showMenu) Box(Modifier.padding(horizontal = 24.dp, vertical = 14.dp)) { DevicesMenu(connection, actions) }
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            Column(
                Modifier.widthIn(max = 380.dp).padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                IconBadge(
                    if (chosen == null) Icons.Outlined.PhoneAndroid else Icons.Outlined.Usb, size = 56,
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest, borderColor = MaterialTheme.colorScheme.outlineVariant,
                )
                Text(
                    if (chosen == null) stringResource(Res.string.fs_choose_device) else stringResource(Res.string.fs_connect_to_browse, chosen.label),
                    style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center,
                )
                Text(
                    stringResource(if (chosen == null) Res.string.fs_choose_device_hint else Res.string.fs_connect_to_browse_hint),
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center,
                )
                if (chosen != null && chosen.connection !is ConnectionState.Connecting) {
                    FormButton(
                        stringResource(Res.string.connection_connect), { actions.connect(chosen.id) },
                        icon = Icons.Outlined.Link, style = FormButtonStyle.Dark, height = 40.dp,
                        modifier = Modifier.padding(top = 8.dp).widthIn(min = 140.dp),
                    )
                }
            }
        }
    }
}

/** Below this the devices go into a menu, so the folder keeps the room. */
private val ASIDE_MIN_WIDTH = 760.dp

/** From this width the aside is the design's 300 wide; narrower, it gives a little back. */
private val WIDE_ASIDE_MIN_WIDTH = 1100.dp
