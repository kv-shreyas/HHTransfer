package com.accord.hhtransfer.ui.smartnav

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredWidthIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.automirrored.outlined.DriveFileMove
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.accord.hhtransfer.domain.model.LocalFolder
import com.accord.hhtransfer.domain.model.SmartNavLayout
import com.accord.hhtransfer.presentation.port.DisplayFormatter
import com.accord.hhtransfer.presentation.smartnav.SmartNavTask
import com.accord.hhtransfer.presentation.smartnav.SmartNavUiState
import com.accord.hhtransfer.presentation.smartnav.SmartNavViewModel
import com.accord.hhtransfer.ui.components.TooltipIconButton
import com.accord.hhtransfer.ui.theme.CodeTextStyle
import com.accord.hhtransfer.ui.theme.HHTheme

@Composable
internal fun TransferPage(
    state: SmartNavUiState,
    viewModel: SmartNavViewModel,
    formatter: DisplayFormatter,
    onOverview: () -> Unit,
    onOpenClone: () -> Unit,
    onOpenMaps: () -> Unit,
    onOpenCredentials: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    PageHeading(
        Icons.Outlined.SwapHoriz, HHTheme.colors.transferTile, "File transfer",
        "Mirror your workspace onto the device. Base folders go to the SmartNav root; update folders go to ${SmartNavLayout.SDCARD_ROOT}.",
        onOverview,
    )

    Card(Modifier.fillMaxWidth()) {
        StepHeader(done = state.baseStructureReady, number = 1, "Step 1 · Local workspace", "The folder on this computer that mirrors the SmartNav root. Choose it and generate its base structure in Settings, then add maps and updates to it.")
        Column(Modifier.padding(start = 38.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            // The workspace is chosen and generated in Settings only; here it is shown, and can be rescanned.
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = state.workspacePath,
                    onValueChange = {},
                    readOnly = true,
                    singleLine = true,
                    label = { Text("Workspace folder") },
                    textStyle = CodeTextStyle,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.weight(1f),
                )
                TooltipIconButton(Icons.Outlined.Refresh, "Rescan workspace", { viewModel.reloadWorkspace() })
            }
            SecondaryButton("Workspace settings", onOpenSettings, icon = Icons.Outlined.Settings)
            val files = state.folders.sumOf { it.contentFiles.size }
            if (state.baseStructureReady) {
                Text(
                    "Base structure found · ${plural(state.folders.size, "folder")}, ${plural(files, "file")}",
                    style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, color = HHTheme.colors.success.content,
                )
            } else {
                Text(
                    "Base structure incomplete. Generate it to create the folders SmartNav expects.",
                    style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, color = HHTheme.colors.warning.content,
                )
            }
        }
    }

    // What a phone gets from here: its folders first, then maps and passwords. Each card opens its own page.
    Section("Step 2 · Set up the phone", "Clone the base folders first, then add maps and change the passwords. Each opens its own page.") {
        Columns(minWidth = 260, balanced = true) {
            listOf<@Composable () -> Unit>(
                {
                    val folders = state.cloneableFolders
                    ActionCard(
                        Icons.AutoMirrored.Outlined.DriveFileMove, HHTheme.colors.transferTile, "Clone to device",
                        "Copy the base folders from the workspace onto the phone.",
                        summary = "${plural(folders.size, "folder")} · ${plural(folders.sumOf { it.contentFiles.size }, "file")}",
                        status = { TaskPill(state.task(SmartNavTask.Clone), "Cloned") },
                        onClick = onOpenClone,
                    )
                },
                {
                    val sets = state.mapSets
                    ActionCard(
                        Icons.Outlined.Map, HHTheme.colors.mapsTile, "Maps",
                        "Upload vector and raster maps, and see what's already on the phone.",
                        summary = "${plural(sets.size, "map set")} · ${formatter.size(sets.sumOf { it.sizeBytes })}",
                        status = { TaskPill(state.task(SmartNavTask.Maps), "Uploaded") },
                        onClick = onOpenMaps,
                    )
                },
                {
                    val defaults = state.credentialsAreDefaults
                    ActionCard(
                        Icons.Outlined.Key, HHTheme.colors.credentialsTile, "Credentials",
                        "Change the four device passwords and write them to the phone.",
                        summary = if (defaults) "Default passwords in use" else "Passwords changed",
                        status = {
                            if (defaults) Pill("Defaults", HHTheme.colors.warning, dot = true) else TaskPill(state.task(SmartNavTask.Credentials), "Written")
                        },
                        onClick = onOpenCredentials,
                    )
                },
            )
        }
    }
}

/** Step 2 of File transfer on its own page: pick the workspace folders and copy them to the phones. */
@Composable
internal fun ClonePage(state: SmartNavUiState, viewModel: SmartNavViewModel, onBack: () -> Unit) {
    PageHeading(
        Icons.AutoMirrored.Outlined.DriveFileMove, HHTheme.colors.transferTile, "Clone to device",
        "Copy the base folders from your workspace. SmartNav folders go to its root; update folders go to ${SmartNavLayout.SDCARD_ROOT}.",
        onBack,
    )

    Card(Modifier.fillMaxWidth(), padding = PaddingValues(0.dp)) {
        Column {
            Row(Modifier.padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 16.dp), verticalAlignment = Alignment.Top) {
                Box(Modifier.weight(1f)) {
                    CardHeader("Folders to clone", "Existing files on the phone are checked first, and you decide whether to skip or replace them.")
                }
                TextAction("Select all", viewModel::selectAllFolders, enabled = state.cloneableFolders.isNotEmpty())
                TextAction("Clear", viewModel::clearFolderSelection, enabled = state.selectedFolders.isNotEmpty())
            }
            if (state.folders.isEmpty()) {
                Muted("This workspace has no folders yet. Generate the base structure, or choose another folder.", Modifier.padding(start = 20.dp, end = 20.dp, bottom = 20.dp))
            } else {
                ScrollingTable(minWidth = 640.dp) {
                    FolderTableRow(header = true)
                    state.cloneableFolders.forEach { folder ->
                        FolderTableRow(folder, checked = folder.name in state.selectedFolders) { viewModel.toggleFolder(folder.name) }
                    }
                }
                if (state.cloneableFolders.size < state.folders.size) {
                    Muted(
                        "The database folder isn't cloned here. Waypoints & routes pushes smartnav.db, swapping it in while SmartNav is running.",
                        Modifier.padding(start = 20.dp, end = 20.dp, top = 12.dp),
                    )
                }
            }
            val chosen = state.foldersToClone
            val targets = state.targets.size
            ActionFooter(
                "${plural(chosen.size, "folder")} · ${plural(chosen.sumOf { it.contentFiles.size }, "file")} selected",
                if (targets == 0) "Tick a target device on the overview first." else "Runs in Transfers. You can keep working while it copies.",
            ) {
                SecondaryButton("Check device first", viewModel::checkCloneConflicts, enabled = targets > 0 && chosen.isNotEmpty() && !state.isWorking)
                PrimaryButton(
                    "Clone to ${plural(targets, "device")}",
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

/** A numbered step, which shows a tick once it is done. */
@Composable
internal fun StepHeader(done: Boolean, number: Int, title: String, description: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
        val tone = if (done) HHTheme.colors.success else null
        Box(
            Modifier.size(26.dp).background(tone?.container ?: MaterialTheme.colorScheme.primary, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            if (done) {
                Icon(Icons.Outlined.Check, contentDescription = "Done", tint = HHTheme.colors.success.content, modifier = Modifier.size(15.dp))
            } else {
                Text("$number", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onPrimary)
            }
        }
        Column {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Muted(description)
        }
    }
}

@Composable
private fun FolderTableRow(folder: LocalFolder? = null, checked: Boolean = false, header: Boolean = false, onToggle: () -> Unit = {}) {
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Column {
        HorizontalDivider(color = MaterialTheme.colorScheme.surfaceContainer)
        Row(
            Modifier.fillMaxWidth()
                .then(if (header) Modifier.background(MaterialTheme.colorScheme.surfaceContainerLow) else Modifier.toggleable(checked, role = Role.Checkbox) { onToggle() })
                .heightIn(min = if (header) 36.dp else 48.dp)
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.width(36.dp)) { if (!header) Checkbox(checked, onCheckedChange = null) }
            if (header || folder == null) {
                HeaderCell("Folder", Modifier.width(200.dp))
                HeaderCell("Destination", Modifier.weight(1f))
                HeaderCell("Location", Modifier.width(110.dp))
                HeaderCell("Files", Modifier.width(80.dp), TextAlign.End)
                return@Row
            }
            val parent = SmartNavLayout.remoteParentFor(folder.name)
            Row(Modifier.width(200.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Folder, contentDescription = null, tint = muted, modifier = Modifier.size(18.dp))
                Text(folder.name, style = MaterialTheme.typography.titleSmall)
            }
            PathText("$parent/${folder.name}", Modifier.weight(1f))
            Box(Modifier.width(110.dp)) {
                if (parent == SmartNavLayout.SDCARD_ROOT) Pill("SD card", HHTheme.colors.updatesTile) else Pill("SmartNav root", HHTheme.colors.neutral)
            }
            Text(plural(folder.contentFiles.size, "file"), style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.End, modifier = Modifier.width(80.dp))
        }
    }
}

@Composable
internal fun RowScope.HeaderCell(text: String, modifier: Modifier, align: TextAlign = TextAlign.Start) {
    Text(text, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = align, modifier = modifier)
}
