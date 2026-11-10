package com.accord.hhtransfer.ui.smartnav

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Refresh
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

@Composable
internal fun MapsPage(
    state: SmartNavUiState,
    viewModel: SmartNavViewModel,
    formatter: DisplayFormatter,
    onOverview: () -> Unit,
    onOpenPreview: () -> Unit,
) {
    // What is on the device decides what "missing" means, so look as soon as the screen opens.
    val firstTarget = state.targets.firstOrNull()?.id
    LaunchedEffect(firstTarget) { if (firstTarget != null) viewModel.checkDeviceMaps() }

    PageHeading(
        Icons.Outlined.Map, HHTheme.colors.mapsTile, "Maps",
        "Stage map tile sets in your workspace, compare them with the device, and upload only what is missing.",
        onOverview,
    )

    val sets = state.mapSets
    val deviceMaps = state.deviceMaps
    val onDevice = deviceMaps?.sets
    val missing = if (deviceMaps == null) emptyList() else sets.filter { deviceMaps.presence(it) != MapPresence.OnDevice }
    Columns(minWidth = 240) {
        listOf<@Composable () -> Unit>(
            {
                StatTile(
                    "On ${state.deviceMaps?.deviceName ?: "device"}",
                    onDevice?.let { plural(it.size, "set") } ?: "—",
                    if (onDevice == null) (if (state.targets.isEmpty()) "No target device" else "Not checked yet") else "${plural(onDevice.keys.count { it.startsWith("vector/") }, "vector set")} · ${plural(onDevice.keys.count { it.startsWith("raster/") }, "raster set")}",
                )
            },
            {
                StatTile("Space used by maps", onDevice?.let { formatter.size(it.values.sum()) } ?: "—", "On the checked device")
            },
            {
                StatTile(
                    "Staged, not fully on device",
                    if (onDevice == null) "—" else plural(missing.size, "set"),
                    if (onDevice == null) "Check the device to compare" else "${plural(missing.sumOf { it.fileCount }, "file")} · ${formatter.size(missing.sumOf { it.sizeBytes })}",
                )
            },
        )
    }

    Card(Modifier.fillMaxWidth(), border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline)) {
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Tile(Icons.Outlined.CreateNewFolder, HHTheme.colors.mapsTile, size = 40.dp)
            Column(Modifier.weight(1f)) {
                Text("Add a map set to the workspace", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Muted("Pick a folder. Vector sets go to …/maps/vector, raster sets to …/maps/raster. A map file is listed with the files named after it, such as its theme.")
            }
            SecondaryButton("Add vector set…", { viewModel.addMapSet(MapType.Vector) })
            SecondaryButton("Add raster set…", { viewModel.addMapSet(MapType.Raster) })
        }
    }

    var filter by remember { mutableStateOf<MapType?>(null) }
    Card(Modifier.fillMaxWidth(), padding = PaddingValues(0.dp)) {
        Column {
            Row(Modifier.padding(horizontal = 20.dp, vertical = 14.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Map sets", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                TooltipIconButton(Icons.Outlined.Refresh, "Check the device again", viewModel::checkDeviceMaps, enabled = state.targets.isNotEmpty() && !state.isCheckingMaps)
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
            }
            val shown = sets.filter { filter == null || it.type == filter }
            if (shown.isEmpty()) {
                Muted(
                    if (sets.isEmpty()) "No map sets staged yet. Add a folder of tiles above." else "No ${filter?.title?.lowercase()} sets staged.",
                    Modifier.padding(start = 20.dp, end = 20.dp, bottom = 20.dp),
                )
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
                "Sets already on the device are compared file by file before anything is replaced.",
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

    Card(Modifier.fillMaxWidth()) {
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Tile(Icons.Outlined.TravelExplore, HHTheme.colors.mapsTile, size = 40.dp)
            Column(Modifier.weight(1f)) {
                Text("Preview a map", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                val found = state.offlineMaps
                Muted(
                    if (found.isEmpty()) {
                        "Check that a vector or raster map renders before you upload it. Drawn offline, from the file."
                    } else {
                        "${plural(found.size, "map file")} in the workspace (${found.count { it.kind == OfflineMapKind.Vector }} vector, " +
                            "${found.count { it.kind == OfflineMapKind.Raster }} raster). Check they render before you upload them."
                    },
                )
            }
            SecondaryButton("Open map preview", onOpenPreview, icon = Icons.Outlined.Map)
        }
    }
}

@Composable
private fun StatTile(label: String, value: String, detail: String) {
    Card(Modifier.fillMaxWidth(), padding = PaddingValues(horizontal = 18.dp, vertical = 16.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Muted(label)
            Text(value, style = MaterialTheme.typography.headlineSmall.copy(fontSize = 22.sp, lineHeight = 28.sp))
            Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
