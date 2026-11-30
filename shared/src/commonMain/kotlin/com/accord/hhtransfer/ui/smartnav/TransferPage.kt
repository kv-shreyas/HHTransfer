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

/**
 * File transfer: Clone, Maps and Credentials, three separate features, each a card that opens its
 * own page and shows what is staged for it. They run independently, in any order.
 */
@Composable
internal fun TransferPage(
    state: SmartNavUiState,
    viewModel: SmartNavViewModel,
    onOverview: () -> Unit,
    onOpenClone: () -> Unit,
    onOpenMaps: () -> Unit,
    onOpenCredentials: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenTransfers: () -> Unit,
) {
    val targets = state.targets.size
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        PageHeading(Icons.Outlined.SwapHoriz, HHTheme.colors.transferTile, "File transfer", null, onOverview)
        // The staging folder on the left and the phones everything writes to on the right.
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) { StagingInfo(state, onOpenSettings, onRescan = { viewModel.reloadWorkspace() }) }
            if (targets == 0) {
                Pill("No target device ticked", HHTheme.colors.warning, icon = Icons.Outlined.WarningAmber)
            } else {
                Pill("Writes to ${plural(targets, "device")}", HHTheme.colors.info, icon = Icons.Outlined.Devices)
            }
        }
    }

    // A banner per feature whose uploads are running; each opens Transfers.
    listOf(SmartNavTask.Clone, SmartNavTask.Maps, SmartNavTask.Credentials).forEach { TaskBanner(state, it, onOpenTransfers) }

    val features = transferFeatures(state, onOpenClone, onOpenMaps, onOpenCredentials)
    Columns(minWidth = 300, balanced = true) {
        features.map<TransferFeature, @Composable () -> Unit> { feature -> { FeatureCard(feature) } }
    }
}

// ---- Features ---------------------------------------------------------------------------------------

/** One feature, as its card shows it. */
private class TransferFeature(
    val icon: ImageVector,
    val tone: Tone,
    val title: String,
    val description: String,
    val openLabel: String,
    val status: @Composable () -> Unit,
    val onOpen: () -> Unit,
)

@Composable
private fun transferFeatures(
    state: SmartNavUiState,
    onOpenClone: () -> Unit,
    onOpenMaps: () -> Unit,
    onOpenCredentials: () -> Unit,
): List<TransferFeature> {
    val c = HHTheme.colors
    val defaults = state.credentialsAreDefaults
    val clone = state.task(SmartNavTask.Clone)
    val maps = state.task(SmartNavTask.Maps)
    val credentials = state.task(SmartNavTask.Credentials)
    return listOf(
        TransferFeature(
            Icons.AutoMirrored.Outlined.DriveFileMove, c.transferTile, "Clone to device",
            "Copy the base folders onto the phone.",
            openLabel = "Choose folders",
            status = {
                if (!state.baseStructureReady && clone == TaskState.NotRun) {
                    Pill("No base structure", c.warning, icon = Icons.Outlined.WarningAmber)
                } else {
                    TaskPill(clone, "Cloned", idle = "Not started" to c.neutral)
                }
            },
            onOpen = onOpenClone,
        ),
        TransferFeature(
            Icons.Outlined.Map, c.mapsTile, "Maps",
            "Upload the map sets the phone is missing.",
            openLabel = "Manage maps",
            status = { TaskPill(maps, "Uploaded", idle = "Not started" to c.neutral) },
            onOpen = onOpenMaps,
        ),
        TransferFeature(
            Icons.Outlined.Key, c.credentialsTile, "Credentials",
            "Replace the default device passwords.",
            openLabel = "Edit passwords",
            status = {
                if (defaults) Pill("Defaults", c.warning, dot = true) else TaskPill(credentials, "Written", idle = "Not written" to c.neutral)
            },
            onOpen = onOpenCredentials,
        ),
    )
}

/**
 * One feature as a card: a strip in its colour along the top, its tile and status, what it does, and
 * the way in. The whole card is the button; it lifts on hover or keyboard focus.
 */
@Composable
private fun FeatureCard(feature: TransferFeature) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val focused by interaction.collectIsFocusedAsState()
    val raised = hovered || focused
    val elevation by animateDpAsState(if (raised) 6.dp else 1.dp, label = "elevation")
    val primary = MaterialTheme.colorScheme.primary
    val borderColor by animateColorAsState(
        when {
            focused -> primary
            hovered -> MaterialTheme.colorScheme.outline
            else -> MaterialTheme.colorScheme.outlineVariant
        },
        label = "border",
    )

    Surface(
        onClick = feature.onOpen,
        interactionSource = interaction,
        // Square on top, where the colour strip runs edge to edge; rounded at the bottom.
        shape = MaterialTheme.shapes.medium.copy(topStart = CornerSize(0.dp), topEnd = CornerSize(0.dp)),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(if (focused) 1.5.dp else cardBorder().width, borderColor),
        shadowElevation = elevation,
        modifier = Modifier.fillMaxWidth().fillMaxHeight(),
    ) {
        Column {
            Box(Modifier.fillMaxWidth().height(4.dp).background(feature.tone.content))
            Column(Modifier.padding(20.dp)) {
                Row(verticalAlignment = Alignment.Top) {
                    Tile(feature.icon, feature.tone, size = 46.dp)
                    Spacer(Modifier.weight(1f))
                    feature.status()
                }
                Text(feature.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 18.dp))
                Text(
                    feature.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
            Spacer(Modifier.weight(1f))
            HorizontalDivider(color = MaterialTheme.colorScheme.surfaceContainer)
            Row(
                Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.5f)).padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Spacer(Modifier.weight(1f))
                Text(feature.openLabel, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = primary, maxLines = 1)
                Icon(Icons.AutoMirrored.Outlined.ArrowForward, contentDescription = null, tint = primary, modifier = Modifier.size(18.dp))
            }
        }
    }
}

/** Clone, opened from File transfer: pick the staging folders and copy them to the phones. */
@Composable
internal fun ClonePage(state: SmartNavUiState, viewModel: SmartNavViewModel, onBack: () -> Unit, onOpenTransfers: () -> Unit) {
    PageHeading(Icons.AutoMirrored.Outlined.DriveFileMove, HHTheme.colors.transferTile, "Clone to device", null, onBack)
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
                    CardHeader("Folders to clone")
                }
                if (folders.isNotEmpty()) Pill("$selected of ${folders.size} selected", if (selected > 0) HHTheme.colors.info else HHTheme.colors.neutral)
            }
            if (state.folders.isEmpty()) {
                Muted("No folders staged yet.", Modifier.padding(start = 20.dp, end = 20.dp, bottom = 20.dp))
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
                        "The database is sent from Waypoints & routes.",
                        Modifier.padding(start = 20.dp, end = 20.dp, top = 12.dp),
                    )
                }
            }
            val chosen = state.foldersToClone
            val targets = state.targets.size
            ActionFooter(
                "${plural(chosen.size, "folder")} · ${plural(chosen.sumOf { it.contentFiles.size }, "file")} selected",
                // Say why the buttons are off, rather than leave them grey with no reason.
                when {
                    targets == 0 -> "Tick a target device on the overview first."
                    chosen.isEmpty() -> "Tick at least one folder to clone."
                    else -> null
                },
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

// Column widths shared by the header and the rows, so they always line up.
private val CheckColumn = 36.dp
private val FolderColumn = 200.dp
private val LocationColumn = 120.dp
private val FilesColumn = 80.dp

/** The header row. Its checkbox selects or clears every folder, and shows a dash when only some are ticked. */
@Composable
private fun FolderHeaderRow(selection: ToggleableState, onToggleAll: () -> Unit) {
    Column {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Row(
            Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainerLow).heightIn(min = 40.dp).padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier.width(CheckColumn).triStateToggleable(selection, role = Role.Checkbox, onClick = onToggleAll)
                    .semantics { contentDescription = "Select all folders" },
                contentAlignment = Alignment.CenterStart,
            ) {
                TriStateCheckbox(selection, onClick = null)
            }
            HeaderCell("Folder", Modifier.width(FolderColumn))
            HeaderCell("Destination", Modifier.weight(1f))
            HeaderCell("Location", Modifier.width(LocationColumn))
            HeaderCell("Files", Modifier.width(FilesColumn), TextAlign.End)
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
                if (parent == SmartNavLayout.SDCARD_ROOT) Pill("SD card", HHTheme.colors.updatesTile) else Pill("SmartNav root", HHTheme.colors.neutral)
            }
            Text(plural(folder.contentFiles.size, "file"), style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.End, modifier = Modifier.width(FilesColumn))
        }
    }
}

@Composable
internal fun RowScope.HeaderCell(text: String, modifier: Modifier, align: TextAlign = TextAlign.Start) {
    Text(text, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = align, modifier = modifier)
}
