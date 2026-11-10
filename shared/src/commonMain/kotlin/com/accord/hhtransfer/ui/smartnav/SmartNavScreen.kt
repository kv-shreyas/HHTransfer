package com.accord.hhtransfer.ui.smartnav

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.accord.hhtransfer.domain.model.LocalFolder
import com.accord.hhtransfer.domain.model.SmartNavAsset
import com.accord.hhtransfer.domain.model.SmartNavCredential
import com.accord.hhtransfer.domain.model.SmartNavLayout
import com.accord.hhtransfer.domain.model.SmartNavLog
import com.accord.hhtransfer.domain.model.StorageReport
import com.accord.hhtransfer.presentation.port.DisplayFormatter
import com.accord.hhtransfer.presentation.smartnav.ConflictChoice
import com.accord.hhtransfer.presentation.smartnav.SmartNavConfirmation
import com.accord.hhtransfer.presentation.smartnav.SmartNavUiState
import com.accord.hhtransfer.presentation.smartnav.SmartNavViewModel
import com.accord.hhtransfer.ui.components.ErrorBanner
import com.accord.hhtransfer.ui.components.IconBadge
import com.accord.hhtransfer.ui.components.ScreenHeader
import com.accord.hhtransfer.ui.components.SectionCard
import com.accord.hhtransfer.ui.components.StatusPill
import com.accord.hhtransfer.ui.components.TooltipIconButton
import com.accord.hhtransfer.ui.theme.CodeTextStyle

private enum class SmartNavTab(val title: String) { Provision("Provision"), Credentials("Credentials"), Assets("Assets"), Logs("Logs & storage") }

/** Device actions go to every ticked target device; the workspace tools work with none connected. */
@Composable
fun SmartNavScreen(viewModel: SmartNavViewModel, formatter: DisplayFormatter) {
    val state by viewModel.state.collectAsState()
    var tab by remember { mutableStateOf(SmartNavTab.Provision) }
    val hasTargets = state.targets.isNotEmpty()
    val deviceEnabled = hasTargets && !state.isWorking

    // Folders may have been added on disk while another screen was open.
    LaunchedEffect(Unit) { viewModel.reloadWorkspace() }

    state.confirmation?.let { ConfirmationDialog(it, viewModel) }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp).widthIn(max = 1040.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        ScreenHeader(
            "SmartNav",
            "Set up a SmartNav handheld: copy the base folders, set passwords, upload maps and updates, and pull logs.",
        ) {
            StatusPill(
                "Uploads run in Transfers",
                MaterialTheme.colorScheme.surfaceContainer,
                MaterialTheme.colorScheme.onSurfaceVariant,
                Icons.Outlined.SwapVert,
            )
        }

        TargetDevices(state, viewModel)

        PrimaryTabRow(selectedTabIndex = tab.ordinal, containerColor = MaterialTheme.colorScheme.surface) {
            SmartNavTab.entries.forEach { item ->
                Tab(
                    selected = item == tab,
                    onClick = { tab = item },
                    text = { Text(item.title, style = MaterialTheme.typography.titleSmall) },
                )
            }
        }

        state.error?.let { ErrorBanner(it, onDismiss = viewModel::dismissMessage) }
        state.message?.let { Notice(it, onDismiss = viewModel::dismissMessage) }
        if (state.isWorking) LinearProgressIndicator(Modifier.fillMaxWidth())

        when (tab) {
            SmartNavTab.Provision -> ProvisionTab(state, viewModel, deviceEnabled)
            SmartNavTab.Credentials -> CredentialsTab(state, viewModel, deviceEnabled)
            SmartNavTab.Assets -> AssetsTab(viewModel, deviceEnabled)
            SmartNavTab.Logs -> LogsTab(state, viewModel, formatter, hasTargets)
        }
    }
}

// Provision

@Composable
private fun ProvisionTab(state: SmartNavUiState, viewModel: SmartNavViewModel, deviceEnabled: Boolean) {
    Card("1 · Local workspace", "The folder on this computer that mirrors the SmartNav root. Generate it once, then add maps and updates to it.") {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = state.workspacePath,
                onValueChange = {},
                readOnly = true,
                singleLine = true,
                label = { Text("Workspace folder") },
                textStyle = CodeTextStyle,
                modifier = Modifier.weight(1f),
            )
            OutlinedButton(viewModel::chooseWorkspace) { Text("Choose…") }
            FilledTonalButton(viewModel::generateBaseStructure, enabled = !state.isWorking) { Text("Generate base structure") }
            TooltipIconButton(Icons.Outlined.Refresh, "Reload folders", { viewModel.reloadWorkspace() })
        }
    }

    Card(
        "2 · Clone to device",
        "Each folder goes to the SmartNav root, except update folders, which go to ${SmartNavLayout.SDCARD_ROOT}.",
        actions = {
            TextButton(viewModel::selectAllFolders, enabled = state.folders.isNotEmpty()) { Text("Select all") }
            TextButton(viewModel::clearFolderSelection, enabled = state.selectedFolders.isNotEmpty()) { Text("Clear") }
        },
    ) {
        if (state.folders.isEmpty()) {
            Text(
                "This workspace has no folders yet. Generate the base structure, or choose another folder.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            Surface(shape = MaterialTheme.shapes.small, border = outline()) {
                Column {
                    state.folders.forEachIndexed { index, folder ->
                        if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.surfaceContainer)
                        FolderRow(folder, folder.name in state.selectedFolders) { viewModel.toggleFolder(folder.name) }
                    }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Existing files are checked first. If any are found, you choose to skip or replace them.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            val count = state.foldersToClone.size
            val devices = state.targets.size
            Button(viewModel::cloneSelected, enabled = deviceEnabled && count > 0) {
                if (state.isWorking) {
                    CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                    Spacer(Modifier.width(8.dp))
                    Text("Working…")
                } else {
                    ButtonIcon(Icons.Outlined.Upload)
                    Text("Clone $count ${if (count == 1) "folder" else "folders"} to ${if (devices == 1) "1 device" else "$devices devices"}")
                }
            }
        }
    }
}

@Composable
private fun FolderRow(folder: LocalFolder, checked: Boolean, onToggle: () -> Unit) {
    Row(
        Modifier.fillMaxWidth()
            .toggleable(value = checked, role = Role.Checkbox, onValueChange = { onToggle() })
            .heightIn(min = 48.dp)
            .padding(horizontal = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked, onCheckedChange = null)
        Icon(Icons.Outlined.Folder, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
        Text(folder.name, style = MaterialTheme.typography.titleSmall, modifier = Modifier.width(160.dp))
        Text(
            "→ ${displayPath(SmartNavLayout.remoteParentFor(folder.name) + "/" + folder.name)}",
            style = CodeTextStyle.copy(fontSize = MaterialTheme.typography.bodySmall.fontSize),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Text(
            if (folder.files.size == 1) "1 file" else "${folder.files.size} files",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(end = 12.dp),
        )
    }
}

// Credentials

@Composable
private fun CredentialsTab(state: SmartNavUiState, viewModel: SmartNavViewModel, deviceEnabled: Boolean) {
    Card(
        "Device passwords",
        "Each value is written as a text file in ${displayPath(SmartNavCredential.REMOTE_DIRECTORY)}. Fields start with the SmartNav defaults.",
        actions = { OutlinedButton({ viewModel.uploadCredentials() }, enabled = deviceEnabled) { Text("Upload all") } },
    ) {
        SmartNavCredential.entries.forEach { credential ->
            CredentialRow(
                credential = credential,
                value = state.credentials.getValue(credential),
                onValueChange = { viewModel.updateCredential(credential, it) },
                onUpload = { viewModel.uploadCredentials(listOf(credential)) },
                enabled = deviceEnabled,
            )
        }
        Notice("If a password file already exists on the device, you are asked before it is replaced.")
    }
}

@Composable
private fun CredentialRow(
    credential: SmartNavCredential,
    value: String,
    onValueChange: (String) -> Unit,
    onUpload: () -> Unit,
    enabled: Boolean,
) {
    var visible by remember { mutableStateOf(false) }
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            label = { Text(credential.label) },
            singleLine = true,
            textStyle = CodeTextStyle,
            visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = {
                TooltipIconButton(
                    if (visible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                    if (visible) "Hide ${credential.label}" else "Show ${credential.label}",
                    { visible = !visible },
                )
            },
            modifier = Modifier.weight(1f),
        )
        Text(
            credential.fileName,
            style = CodeTextStyle.copy(fontSize = MaterialTheme.typography.bodySmall.fontSize),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(200.dp),
        )
        Button(onUpload, enabled = enabled && value.isNotEmpty()) {
            ButtonIcon(Icons.Outlined.Upload)
            Text("Upload")
        }
    }
}

// Assets

@Composable
private fun AssetsTab(viewModel: SmartNavViewModel, deviceEnabled: Boolean) {
    Text(
        "Pick a file or a folder on this computer. It is uploaded straight into the matching SmartNav folder on the device.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    AdaptiveGrid(SmartNavAsset.entries, minCellWidth = 300) { asset ->
        SectionCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconBadge(asset.icon(), contentColor = MaterialTheme.colorScheme.onSecondaryContainer)
                    Column {
                        Text(asset.title, style = MaterialTheme.typography.titleMedium)
                        Text(asset.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                PathChip(asset.remoteDirectory)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton({ viewModel.uploadAssetFile(asset) }, enabled = deviceEnabled, modifier = Modifier.weight(1f)) {
                        Text("Upload file")
                    }
                    OutlinedButton({ viewModel.uploadAssetFolder(asset) }, enabled = deviceEnabled, modifier = Modifier.weight(1f)) {
                        Text("Upload folder")
                    }
                }
            }
        }
    }
}

private fun SmartNavAsset.icon(): ImageVector = when (this) {
    SmartNavAsset.VectorMaps, SmartNavAsset.RasterMaps -> Icons.Outlined.Map
    SmartNavAsset.Firmware -> Icons.Outlined.Memory
    SmartNavAsset.OsUpdate -> Icons.Outlined.SystemUpdate
    SmartNavAsset.AppUpdate -> Icons.Outlined.Apps
}

// Logs and storage

@Composable
private fun LogsTab(state: SmartNavUiState, viewModel: SmartNavViewModel, formatter: DisplayFormatter, connected: Boolean) {
    if (state.targets.size > 1) {
        Notice("Logs from each device are saved in a folder named after that device.")
    }
    AdaptiveGrid(SmartNavLog.entries, minCellWidth = 300) { log ->
        SectionCard(Modifier.fillMaxWidth()) {
            Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(log.title, style = MaterialTheme.typography.titleMedium)
                    Text(displayPath(log.remotePath), style = CodeTextStyle, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Button({ viewModel.downloadLogs(log) }, enabled = connected) {
                    ButtonIcon(Icons.Outlined.Download)
                    Text("Download to…")
                }
            }
        }
    }

    val storage = state.storage
    Card(
        "Device storage",
        "How much each folder under the SmartNav root takes up on each target device. Check before cloning large maps.",
        actions = {
            FilledTonalButton(viewModel::calculateStorage, enabled = connected && !state.isCalculatingStorage) {
                if (state.isCalculatingStorage) {
                    CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                    Text("Calculating…")
                } else {
                    ButtonIcon(Icons.Outlined.Refresh)
                    Text(if (storage.isEmpty()) "Calculate" else "Recalculate")
                }
            }
        },
    ) {
        if (storage.isEmpty()) {
            Text(
                "Not calculated yet. This lists every folder on the device, so it can take a while for large maps.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        storage.values.forEach { device ->
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.PhoneAndroid, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                    Text(device.deviceName, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                    device.report?.let { Text("Total ${formatter.size(it.totalBytes)}", style = MaterialTheme.typography.titleSmall) }
                }
                val report = device.report
                when {
                    report == null -> Text(
                        "Couldn't read this device: ${device.error}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                    )
                    report.folders.isEmpty() -> Text("The SmartNav root has no folders.", style = MaterialTheme.typography.bodyMedium)
                    else -> StorageList(report, formatter)
                }
            }
        }
    }
}

@Composable
private fun StorageList(storage: StorageReport, formatter: DisplayFormatter) {
    Column {
        storage.folders.forEachIndexed { index, folder ->
            if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.surfaceContainer)
            Row(
                Modifier.fillMaxWidth().heightIn(min = 36.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(Modifier.width(180.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Folder, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(16.dp))
                    Text(folder.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                val fraction = if (storage.totalBytes > 0) folder.sizeBytes.toFloat() / storage.totalBytes else 0f
                LinearProgressIndicator(
                    progress = { fraction },
                    modifier = Modifier.weight(1f),
                    trackColor = MaterialTheme.colorScheme.surfaceContainer,
                    drawStopIndicator = {},
                )
                Text(formatter.size(folder.sizeBytes), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.width(80.dp))
            }
        }
    }
}

// Dialogs

@Composable
private fun ConfirmationDialog(confirmation: SmartNavConfirmation, viewModel: SmartNavViewModel) {
    when (confirmation) {
        is SmartNavConfirmation.ReplaceDeviceFiles -> ConflictDialog(
            title = if (confirmation.count == 1) "1 file already exists" else "${confirmation.count} files already exist",
            intro = "${confirmation.summary} These files have the same name in the destination folder.",
            sections = confirmation.conflicts.mapValues { (_, folders) -> folders.mapKeys { displayPath(it.key) } },
            skipLabel = "Skip existing",
            skipHint = "Skip keeps what is on each device and uploads only new files.",
            onChoice = viewModel::resolveDeviceConflict,
        )
        is SmartNavConfirmation.ReplaceLocalFiles -> ConflictDialog(
            title = "Base files already exist",
            intro = "The workspace already has these files.",
            sections = mapOf("" to mapOf("Workspace" to confirmation.existing)),
            skipLabel = "Keep existing",
            skipHint = "Keep existing only adds the files that are missing.",
            onChoice = viewModel::resolveLocalConflict,
        )
    }
}

@Composable
private fun ConflictDialog(
    title: String,
    intro: String,
    /** Section header (a device name, or empty for none), then folder, then files. */
    sections: Map<String, Map<String, List<String>>>,
    skipLabel: String,
    skipHint: String,
    onChoice: (ConflictChoice) -> Unit,
) {
    AlertDialog(
        onDismissRequest = { onChoice(ConflictChoice.Cancel) },
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(intro, style = MaterialTheme.typography.bodyMedium)
                Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, shape = MaterialTheme.shapes.small) {
                    SelectionContainer {
                        Column(
                            Modifier.fillMaxWidth().heightIn(max = 220.dp).verticalScroll(rememberScrollState()).padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            sections.forEach { (header, folders) ->
                                if (header.isNotEmpty()) Text(header, style = MaterialTheme.typography.titleSmall)
                                folders.forEach { (folder, files) ->
                                    Column {
                                        Text(folder, style = CodeTextStyle, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        files.forEach { Text(it, style = CodeTextStyle, modifier = Modifier.padding(start = 16.dp)) }
                                    }
                                }
                            }
                        }
                    }
                }
                Text(skipHint, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        dismissButton = { TextButton({ onChoice(ConflictChoice.Cancel) }) { Text("Cancel") } },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton({ onChoice(ConflictChoice.Skip) }) { Text(skipLabel) }
                Button(
                    { onChoice(ConflictChoice.Replace) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError,
                    ),
                ) { Text("Replace") }
            }
        },
    )
}

// Target devices

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TargetDevices(state: SmartNavUiState, viewModel: SmartNavViewModel) {
    val devices = state.devices
    SectionCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("Target devices", style = MaterialTheme.typography.titleMedium)
                        if (devices.isNotEmpty()) {
                            val none = state.targets.isEmpty()
                            StatusPill(
                                "${state.targets.size} of ${devices.size} selected",
                                if (none) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer,
                                if (none) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                    }
                    Text(
                        if (devices.isEmpty()) {
                            "Connect phones in the sidebar to upload or download. You can still prepare the local workspace."
                        } else {
                            "Uploads, logs and storage checks go to every selected device in parallel."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (devices.size > 1) {
                    TextButton(viewModel::selectAllTargets, enabled = state.targets.size < devices.size) { Text("Select all") }
                    TextButton(viewModel::clearTargets, enabled = state.targets.isNotEmpty()) { Text("Clear") }
                }
            }
            if (devices.isNotEmpty()) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    devices.forEach { device ->
                        val selected = device.id in state.targetDeviceIds
                        FilterChip(
                            selected = selected,
                            onClick = { viewModel.toggleTarget(device.id) },
                            label = { Text(device.name) },
                            leadingIcon = {
                                Icon(
                                    if (selected) Icons.Outlined.Check else Icons.Outlined.PhoneAndroid,
                                    contentDescription = null,
                                    modifier = Modifier.size(FilterChipDefaults.IconSize),
                                )
                            },
                        )
                    }
                }
            }
        }
    }
}

// Building blocks

@Composable
private fun Card(
    title: String,
    description: String,
    actions: @Composable RowScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    SectionCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.titleMedium)
                    Text(description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                actions()
            }
            content()
        }
    }
}

@Composable
private fun Notice(text: String, onDismiss: (() -> Unit)? = null) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainer, shape = MaterialTheme.shapes.small, modifier = Modifier.fillMaxWidth()) {
        Row(
            Modifier.padding(start = 12.dp, end = 4.dp).heightIn(min = 40.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Outlined.Info, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
            Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
            onDismiss?.let { TooltipIconButton(Icons.Outlined.Close, "Dismiss", it) }
        }
    }
}

@Composable
private fun PathChip(path: String) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainer, shape = MaterialTheme.shapes.small, modifier = Modifier.fillMaxWidth()) {
        Text(
            displayPath(path),
            style = CodeTextStyle.copy(fontSize = MaterialTheme.typography.bodySmall.fontSize),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
        )
    }
}

@Composable
private fun ButtonIcon(icon: ImageVector) {
    Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
    Spacer(Modifier.width(8.dp))
}

@Composable
private fun outline() = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)

/** As many equal columns of at least [minCellWidth] dp as fit. */
@Composable
private fun <T> AdaptiveGrid(items: List<T>, minCellWidth: Int, cell: @Composable (T) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val columns = (maxWidth.value / minCellWidth).toInt().coerceIn(1, items.size.coerceAtLeast(1))
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items.chunked(columns).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    row.forEach { Box(Modifier.weight(1f)) { cell(it) } }
                    repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

/** Shortens the long SmartNav app folder so paths stay readable. */
private fun displayPath(path: String): String =
    if (path.startsWith(SmartNavLayout.APP_ROOT)) "…/SmartNavV3" + path.removePrefix(SmartNavLayout.APP_ROOT) else path
