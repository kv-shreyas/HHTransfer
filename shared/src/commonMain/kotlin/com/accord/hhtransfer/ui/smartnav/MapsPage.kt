package com.accord.hhtransfer.ui.smartnav

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.TravelExplore
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.accord.hhtransfer.domain.model.MapSet
import com.accord.hhtransfer.domain.model.MapType
import com.accord.hhtransfer.domain.model.OfflineMapKind
import com.accord.hhtransfer.presentation.port.DisplayFormatter
import com.accord.hhtransfer.presentation.smartnav.MapPresence
import com.accord.hhtransfer.presentation.smartnav.SmartNavUiState
import com.accord.hhtransfer.presentation.smartnav.SmartNavViewModel
import com.accord.hhtransfer.ui.components.TooltipIconButton
import com.accord.hhtransfer.ui.theme.CodeTextStyle
import com.accord.hhtransfer.ui.theme.HHTheme
import com.accord.hhtransfer.ui.theme.Tone
import com.accord.hhtransfer.presentation.smartnav.SmartNavTask

/**
 * Maps, opened from the Overview: a small hub with three cards. Map file transfer stages map sets,
 * compares them with the phone and uploads what is missing; Map preview checks a map renders first;
 * Map generation builds new maps and merges them.
 */
@Composable
internal fun MapsPage(
    state: SmartNavUiState,
    formatter: DisplayFormatter,
    onBack: () -> Unit,
    onOpenTransfers: () -> Unit,
    onOpenTransfer: () -> Unit,
    onOpenPreview: () -> Unit,
    onOpenGeneration: () -> Unit,
) {
    PageHeading(Icons.Outlined.Map, HHTheme.colors.mapsTile, "Maps", null, onBack)
    TaskBanner(state, SmartNavTask.Maps, onOpenTransfers)

    val sets = state.mapSets
    val found = state.offlineMaps
    CardGrid(
        listOf(
            DashCardData(
                Icons.Outlined.Upload, HHTheme.colors.mapsTile, "Map file transfer",
                "${plural(sets.size, "map set")} · ${formatter.size(sets.sumOf { it.sizeBytes })}",
                { TaskPill(state.task(SmartNavTask.Maps), "Uploaded", idle = "Not started" to HHTheme.colors.neutral) },
                onClick = onOpenTransfer,
            ),
            DashCardData(
                Icons.Outlined.TravelExplore, HHTheme.colors.mapsTile, "Map preview",
                if (found.isEmpty()) "No map files" else
                    "${found.count { it.kind == OfflineMapKind.Vector }} vector · ${found.count { it.kind == OfflineMapKind.Raster }} raster",
                onClick = onOpenPreview,
            ),
            DashCardData(
                Icons.Outlined.Build, HHTheme.colors.mapsTile, "Map generation",
                "Build vector and raster maps, and merge them",
                onClick = onOpenGeneration,
            ),
        ),
    )
}

/**
 * Map file transfer, opened from Maps. Three numbers up top (what the phone has, the space it uses,
 * what is still missing), then the staged sets as a table to tick and upload.
 */
@Composable
internal fun MapTransferPage(
    state: SmartNavUiState,
    viewModel: SmartNavViewModel,
    formatter: DisplayFormatter,
    onBack: () -> Unit,
    onOpenTransfers: () -> Unit,
) {
    PageHeading(Icons.Outlined.Upload, HHTheme.colors.mapsTile, "Map file transfer", null, onBack)
    TaskBanner(state, SmartNavTask.Maps, onOpenTransfers)
    MapsSection(state, viewModel, formatter, onOpenPreview = {})
}

@Composable
internal fun MapsSection(
    state: SmartNavUiState,
    viewModel: SmartNavViewModel,
    formatter: DisplayFormatter,
    onOpenPreview: () -> Unit,
) {
    // What is on the device decides what "missing" means, so look as soon as the screen opens.
    val firstTarget = state.targets.firstOrNull()?.id
    LaunchedEffect(firstTarget) { if (firstTarget != null) viewModel.checkDeviceMaps() }

    val sets = state.mapSets
    val deviceMaps = state.deviceMaps
    val onDevice = deviceMaps?.sets
    val missing = if (deviceMaps == null) emptyList() else sets.filter { deviceMaps.presence(it) != MapPresence.OnDevice }

    Columns(minWidth = 220) {
        listOf<@Composable () -> Unit>(
            { StatTile(Icons.Outlined.PhoneAndroid, HHTheme.colors.mapsTile, "On ${deviceMaps?.deviceName ?: "device"}", onDevice?.let { plural(it.size, "set") } ?: "—") },
            { StatTile(Icons.Outlined.Storage, HHTheme.colors.neutral, "Space used", onDevice?.let { formatter.size(it.values.sum()) } ?: "—") },
            {
                StatTile(
                    Icons.Outlined.CloudUpload, if (missing.isEmpty()) HHTheme.colors.success else HHTheme.colors.info,
                    "Missing on device", if (onDevice == null) "—" else plural(missing.size, "set"),
                )
            },
        )
    }

    var filter by remember { mutableStateOf<MapType?>(null) }
    Card(Modifier.fillMaxWidth(), padding = PaddingValues(0.dp)) {
        Column {
            // One toolbar: the title and count, the filter, re-check, and the two ways to add a set.
            Row(
                Modifier.fillMaxWidth().padding(start = 20.dp, end = 16.dp, top = 16.dp, bottom = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Map sets", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Pill("${sets.size}", HHTheme.colors.neutral)
                Spacer(Modifier.weight(1f))
                SingleChoiceSegmentedButtonRow {
                    val options = listOf<MapType?>(null) + MapType.entries
                    options.forEachIndexed { index, type ->
                        SegmentedButton(
                            selected = filter == type,
                            onClick = { filter = type },
                            shape = SegmentedButtonDefaults.itemShape(index, options.size),
                            icon = {},
                        ) { Text(type?.title ?: "All", style = MaterialTheme.typography.labelLarge) }
                    }
                }
                TooltipIconButton(Icons.Outlined.Refresh, "Check the device again", viewModel::checkDeviceMaps, enabled = state.targets.isNotEmpty() && !state.isCheckingMaps)
                SecondaryButton("Vector set", { viewModel.addMapSet(MapType.Vector) }, icon = Icons.Outlined.Add)
                SecondaryButton("Raster set", { viewModel.addMapSet(MapType.Raster) }, icon = Icons.Outlined.Add)
            }

            val shown = sets.filter { filter == null || it.type == filter }
            if (shown.isEmpty()) {
                EmptyMaps(if (sets.isEmpty()) "No map sets staged yet" else "No ${filter?.title?.lowercase()} sets staged")
            } else {
                ScrollingTable(minWidth = 680.dp) {
                    MapRow(null, header = true, deviceLabel = state.deviceMaps?.deviceName, formatter = formatter)
                    shown.forEach { set ->
                        MapRow(
                            set,
                            checked = set.key in state.selectedMapSets,
                            presence = deviceMaps?.presence(set),
                            checking = state.isCheckingMaps,
                            formatter = formatter,
                        ) { viewModel.toggleMapSet(set.key) }
                    }
                }
            }
            val picked = sets.filter { it.key in state.selectedMapSets }
            ActionFooter(
                "${plural(picked.size, "set")} selected · ${plural(picked.sumOf { it.fileCount }, "file")} · ${formatter.size(picked.sumOf { it.sizeBytes })}",
                // Only say something when it explains why the button is off.
                when {
                    state.targets.isEmpty() -> "Tick a target device first."
                    picked.isEmpty() -> "Tick the sets to upload."
                    else -> null
                },
            ) {
                PrimaryButton(
                    "Upload to ${plural(state.targets.size, "device")}",
                    viewModel::uploadMapSets,
                    enabled = picked.isNotEmpty() && state.targets.isNotEmpty(),
                    icon = Icons.Outlined.Upload,
                    busy = state.isWorking,
                )
            }
        }
    }
}

/** Shown in place of the table: a quiet icon and one line, since the add buttons sit right above. */
@Composable
private fun EmptyMaps(text: String) {
    Column(
        Modifier.fillMaxWidth().padding(vertical = 36.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Tile(Icons.Outlined.CreateNewFolder, HHTheme.colors.neutral, size = 48.dp)
        Muted(text)
    }
}

/** One number with its label and a tinted icon. */
@Composable
private fun StatTile(icon: ImageVector, tone: Tone, label: String, value: String) {
    Card(Modifier.fillMaxWidth(), padding = PaddingValues(horizontal = 18.dp, vertical = 16.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Tile(icon, tone, size = 40.dp)
            Column {
                Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, maxLines = 1)
            }
        }
    }
}

@Composable
private fun MapRow(
    set: MapSet?,
    formatter: DisplayFormatter,
    header: Boolean = false,
    deviceLabel: String? = null,
    checked: Boolean = false,
    presence: MapPresence? = null,
    checking: Boolean = false,
    onToggle: () -> Unit = {},
) {
    Column {
        HorizontalDivider(color = MaterialTheme.colorScheme.surfaceContainer)
        Row(
            Modifier.fillMaxWidth()
                .then(if (header) Modifier.background(MaterialTheme.colorScheme.surfaceContainerLow) else Modifier.toggleable(checked, role = Role.Checkbox) { onToggle() })
                .heightIn(min = if (header) 36.dp else 52.dp)
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.width(36.dp)) { if (!header) Checkbox(checked, onCheckedChange = null) }
            if (set == null) {
                HeaderCell("Map or folder", Modifier.weight(1f))
                HeaderCell("Type", Modifier.width(80.dp))
                HeaderCell("Files", Modifier.width(60.dp), TextAlign.End)
                HeaderCell("Size", Modifier.width(90.dp), TextAlign.End)
                HeaderCell(deviceLabel?.let { "On $it" } ?: "On device", Modifier.width(150.dp))
                return@Row
            }
            Column(Modifier.weight(1f)) {
                Text(set.name, style = MaterialTheme.typography.titleSmall)
                Text(
                    contentsOf(set),
                    style = CodeTextStyle.copy(fontSize = 12.sp, lineHeight = 16.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Box(Modifier.width(80.dp)) { Pill(set.type.title, if (set.type == MapType.Vector) HHTheme.colors.mapsTile else HHTheme.colors.updatesTile) }
            Text("${set.fileCount}", style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.End, modifier = Modifier.width(60.dp))
            Text(formatter.size(set.sizeBytes), style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.End, modifier = Modifier.width(90.dp))
            Box(Modifier.width(150.dp).padding(start = 12.dp)) {
                when {
                    checking -> Pill("Checking…", HHTheme.colors.neutral)
                    presence == null -> Pill("Not checked", HHTheme.colors.neutral)
                    presence == MapPresence.OnDevice -> Pill("On device", HHTheme.colors.success)
                    presence == MapPresence.Partly -> Pill("Partly on device", HHTheme.colors.warning)
                    else -> Pill("Not on device", HHTheme.colors.info)
                }
            }
        }
    }
}

/**
 * What a set holds, in one line: `India_latest.map + .xml · .sqlite · -gh/` for a map and the files
 * named after it, or the folder's path for a folder of its own.
 */
private fun contentsOf(set: MapSet): String {
    val map = set.mapFile
    val only = set.entries.singleOrNull()
    return when {
        map != null -> {
            val base = map.dropLast(set.type.extension.length)
            val others = set.entries.filter { it.name != map }.map { it.name.removePrefix(base) + if (it.isFolder) "/" else "" }
            if (others.isEmpty()) map else "$map + ${others.joinToString(" · ")}"
        }
        only != null -> "…/maps/${set.type.folderName}/${only.name}${if (only.isFolder) "/" else ""}"
        else -> "…/maps/${set.type.folderName}/${set.name}"
    }
}
