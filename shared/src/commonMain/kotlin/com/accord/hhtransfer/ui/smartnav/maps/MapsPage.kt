package com.accord.hhtransfer.ui.smartnav.maps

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
import androidx.compose.foundation.selection.triStateToggleable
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
import androidx.compose.material3.TriStateCheckbox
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.accord.hhtransfer.domain.model.MapSet
import com.accord.hhtransfer.domain.model.MapType
import com.accord.hhtransfer.domain.model.OfflineMapKind
import com.accord.hhtransfer.presentation.common.labelRes
import com.accord.hhtransfer.presentation.port.DisplayFormatter
import com.accord.hhtransfer.presentation.smartnav.MapPresence
import com.accord.hhtransfer.presentation.smartnav.SmartNavTask
import com.accord.hhtransfer.presentation.smartnav.SmartNavUiState
import com.accord.hhtransfer.presentation.smartnav.SmartNavViewModel
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.common_selected_count
import com.accord.hhtransfer.resources.count_device
import com.accord.hhtransfer.resources.count_file
import com.accord.hhtransfer.resources.count_map_set
import com.accord.hhtransfer.resources.count_set
import com.accord.hhtransfer.resources.maps_all
import com.accord.hhtransfer.resources.maps_build_vector_raster_maps_merge
import com.accord.hhtransfer.resources.maps_check_device_again
import com.accord.hhtransfer.resources.maps_checking
import com.accord.hhtransfer.resources.maps_device
import com.accord.hhtransfer.resources.maps_files
import com.accord.hhtransfer.resources.maps_map_file_transfer
import com.accord.hhtransfer.resources.maps_map_folder
import com.accord.hhtransfer.resources.maps_map_generation
import com.accord.hhtransfer.resources.maps_map_preview
import com.accord.hhtransfer.resources.maps_map_sets
import com.accord.hhtransfer.resources.maps_maps
import com.accord.hhtransfer.resources.maps_missing_device
import com.accord.hhtransfer.resources.maps_no_map_files
import com.accord.hhtransfer.resources.maps_no_map_sets_staged_yet
import com.accord.hhtransfer.resources.maps_no_sets_staged
import com.accord.hhtransfer.resources.maps_not_checked
import com.accord.hhtransfer.resources.maps_not_device
import com.accord.hhtransfer.resources.maps_on
import com.accord.hhtransfer.resources.maps_on_device
import com.accord.hhtransfer.resources.maps_on_named_device
import com.accord.hhtransfer.resources.maps_partly_device
import com.accord.hhtransfer.resources.maps_raster_set
import com.accord.hhtransfer.resources.maps_select_all_sets
import com.accord.hhtransfer.resources.maps_selected
import com.accord.hhtransfer.resources.maps_size
import com.accord.hhtransfer.resources.maps_space_used
import com.accord.hhtransfer.resources.maps_task_not_started
import com.accord.hhtransfer.resources.maps_task_uploaded
import com.accord.hhtransfer.resources.maps_tick_sets_upload
import com.accord.hhtransfer.resources.maps_tick_target_device_first
import com.accord.hhtransfer.resources.maps_type
import com.accord.hhtransfer.resources.maps_upload
import com.accord.hhtransfer.resources.maps_vector_raster
import com.accord.hhtransfer.resources.maps_vector_set
import com.accord.hhtransfer.ui.components.TooltipIconButton
import com.accord.hhtransfer.ui.components.describedAs
import com.accord.hhtransfer.ui.smartnav.common.ActionFooter
import com.accord.hhtransfer.ui.smartnav.common.Card
import com.accord.hhtransfer.ui.smartnav.common.CardGrid
import com.accord.hhtransfer.ui.smartnav.common.Columns
import com.accord.hhtransfer.ui.smartnav.common.DashCardData
import com.accord.hhtransfer.ui.smartnav.common.HeaderCell
import com.accord.hhtransfer.ui.smartnav.common.Muted
import com.accord.hhtransfer.ui.smartnav.common.PageHeading
import com.accord.hhtransfer.ui.smartnav.common.Pill
import com.accord.hhtransfer.ui.smartnav.common.PrimaryButton
import com.accord.hhtransfer.ui.smartnav.common.ScrollingTable
import com.accord.hhtransfer.ui.smartnav.common.SecondaryButton
import com.accord.hhtransfer.ui.smartnav.common.TaskBanner
import com.accord.hhtransfer.ui.smartnav.common.TaskPill
import com.accord.hhtransfer.ui.smartnav.common.Tile
import com.accord.hhtransfer.ui.smartnav.common.countOf
import com.accord.hhtransfer.ui.smartnav.navigation.color
import com.accord.hhtransfer.ui.smartnav.navigation.icon
import com.accord.hhtransfer.ui.theme.CodeTextStyle
import com.accord.hhtransfer.ui.theme.HHTheme
import com.accord.hhtransfer.ui.theme.Tone
import org.jetbrains.compose.resources.stringResource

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
    PageHeading(Icons.Outlined.Map, HHTheme.colors.mapsTile, stringResource(Res.string.maps_maps), null, onBack)
    TaskBanner(state, SmartNavTask.Maps, onOpenTransfers)

    val sets = state.mapSets
    val found = state.offlineMaps
    CardGrid(
        listOf(
            DashCardData(
                Icons.Outlined.Upload, HHTheme.colors.mapsTile, stringResource(Res.string.maps_map_file_transfer),
                "${countOf(Res.plurals.count_map_set, sets.size)} · ${formatter.size(sets.sumOf { it.sizeBytes })}",
                { TaskPill(state.task(SmartNavTask.Maps), stringResource(Res.string.maps_task_uploaded), idle = stringResource(Res.string.maps_task_not_started) to HHTheme.colors.neutral) },
                onClick = onOpenTransfer,
            ),
            DashCardData(
                Icons.Outlined.TravelExplore, HHTheme.colors.mapsTile, stringResource(Res.string.maps_map_preview),
                if (found.isEmpty()) stringResource(Res.string.maps_no_map_files) else
                    stringResource(Res.string.maps_vector_raster, found.count { it.kind == OfflineMapKind.Vector }, found.count { it.kind == OfflineMapKind.Raster }),
                onClick = onOpenPreview,
            ),
            DashCardData(
                Icons.Outlined.Build, HHTheme.colors.mapsTile, stringResource(Res.string.maps_map_generation),
                stringResource(Res.string.maps_build_vector_raster_maps_merge),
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
    PageHeading(Icons.Outlined.Upload, HHTheme.colors.mapsTile, stringResource(Res.string.maps_map_file_transfer), null, onBack)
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
            { StatTile(Icons.Outlined.PhoneAndroid, HHTheme.colors.mapsTile, deviceMaps?.deviceName?.let { stringResource(Res.string.maps_on_named_device, it) } ?: stringResource(Res.string.maps_on_device), onDevice?.let { countOf(Res.plurals.count_set, it.size) } ?: "—") },
            { StatTile(Icons.Outlined.Storage, HHTheme.colors.neutral, stringResource(Res.string.maps_space_used), onDevice?.let { formatter.size(it.values.sum()) } ?: "—") },
            {
                StatTile(
                    Icons.Outlined.CloudUpload, if (missing.isEmpty()) HHTheme.colors.success else HHTheme.colors.info,
                    stringResource(Res.string.maps_missing_device), if (onDevice == null) "—" else countOf(Res.plurals.count_set, missing.size),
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
                Text(stringResource(Res.string.maps_map_sets), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                val tickedCount = sets.count { it.key in state.selectedMapSets }
                Pill(
                    if (sets.isEmpty()) "0" else stringResource(Res.string.common_selected_count, tickedCount, sets.size),
                    if (tickedCount > 0) HHTheme.colors.info else HHTheme.colors.neutral,
                )
                Spacer(Modifier.weight(1f))
                SingleChoiceSegmentedButtonRow {
                    val options = listOf<MapType?>(null) + MapType.entries
                    options.forEachIndexed { index, type ->
                        SegmentedButton(
                            selected = filter == type,
                            onClick = { filter = type },
                            shape = SegmentedButtonDefaults.itemShape(index, options.size),
                            icon = {},
                        ) { Text(type?.let { stringResource(it.labelRes) } ?: stringResource(Res.string.maps_all), style = MaterialTheme.typography.labelLarge) }
                    }
                }
                TooltipIconButton(Icons.Outlined.Refresh, stringResource(Res.string.maps_check_device_again), viewModel::checkDeviceMaps, enabled = state.targets.isNotEmpty() && !state.isCheckingMaps)
                SecondaryButton(stringResource(Res.string.maps_vector_set), { viewModel.addMapSet(MapType.Vector) }, icon = Icons.Outlined.Add)
                SecondaryButton(stringResource(Res.string.maps_raster_set), { viewModel.addMapSet(MapType.Raster) }, icon = Icons.Outlined.Add)
            }

            val shown = sets.filter { filter == null || it.type == filter }
            if (shown.isEmpty()) {
                EmptyMaps(if (sets.isEmpty()) stringResource(Res.string.maps_no_map_sets_staged_yet) else stringResource(Res.string.maps_no_sets_staged, filter?.let { stringResource(it.labelRes) }?.lowercase().orEmpty()))
            } else {
                ScrollingTable(minWidth = 680.dp) {
                    // The header box ticks or unticks every set the filter shows.
                    val shownKeys = shown.map { it.key }
                    val tickedShown = shownKeys.count { it in state.selectedMapSets }
                    val allState = when (tickedShown) {
                        0 -> ToggleableState.Off
                        shownKeys.size -> ToggleableState.On
                        else -> ToggleableState.Indeterminate
                    }
                    MapHeaderRow(allState, state.deviceMaps?.deviceName) {
                        viewModel.setMapSetsSelected(shownKeys, selected = allState != ToggleableState.On)
                    }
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
                stringResource(Res.string.maps_selected, countOf(Res.plurals.count_set, picked.size), countOf(Res.plurals.count_file, picked.sumOf { it.fileCount }), formatter.size(picked.sumOf { it.sizeBytes })),
                // Only say something when it explains why the button is off.
                when {
                    state.targets.isEmpty() -> stringResource(Res.string.maps_tick_target_device_first)
                    picked.isEmpty() -> stringResource(Res.string.maps_tick_sets_upload)
                    else -> null
                },
            ) {
                PrimaryButton(
                    stringResource(Res.string.maps_upload, countOf(Res.plurals.count_device, state.targets.size)),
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

// Column widths shared by the header and the rows, so they always line up.
private val CheckColumn = 36.dp
private val TypeColumn = 80.dp
private val FilesColumn = 60.dp
private val SizeColumn = 90.dp
private val PresenceColumn = 150.dp

/**
 * The header row. Its checkbox selects or clears every set the filter shows, and shows a dash when
 * only some are ticked; the same pattern as the Clone page's table.
 */
@Composable
private fun MapHeaderRow(selection: ToggleableState, deviceLabel: String?, onToggleAll: () -> Unit) {
    Column {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Row(
            Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainerLow).heightIn(min = 40.dp).padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier.width(CheckColumn).triStateToggleable(selection, role = Role.Checkbox, onClick = onToggleAll)
                    .describedAs(stringResource(Res.string.maps_select_all_sets)),
                contentAlignment = Alignment.CenterStart,
            ) {
                TriStateCheckbox(selection, onClick = null)
            }
            HeaderCell(stringResource(Res.string.maps_map_folder), Modifier.weight(1f))
            HeaderCell(stringResource(Res.string.maps_type), Modifier.width(TypeColumn))
            HeaderCell(stringResource(Res.string.maps_files), Modifier.width(FilesColumn), TextAlign.End)
            HeaderCell(stringResource(Res.string.maps_size), Modifier.width(SizeColumn), TextAlign.End)
            HeaderCell(deviceLabel?.let { stringResource(Res.string.maps_on, it) } ?: stringResource(Res.string.maps_device), Modifier.width(PresenceColumn))
        }
    }
}

@Composable
private fun MapRow(
    set: MapSet,
    formatter: DisplayFormatter,
    checked: Boolean,
    presence: MapPresence?,
    checking: Boolean,
    onToggle: () -> Unit,
) {
    Column {
        HorizontalDivider(color = MaterialTheme.colorScheme.surfaceContainer)
        Row(
            Modifier.fillMaxWidth()
                .background(if (checked) HHTheme.colors.info.container.copy(alpha = 0.35f) else MaterialTheme.colorScheme.surfaceContainerLowest)
                .toggleable(checked, role = Role.Checkbox) { onToggle() }
                .heightIn(min = 52.dp)
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.width(CheckColumn)) { Checkbox(checked, onCheckedChange = null) }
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
            Box(Modifier.width(TypeColumn)) { Pill(stringResource(set.type.labelRes), if (set.type == MapType.Vector) HHTheme.colors.mapsTile else HHTheme.colors.updatesTile) }
            Text("${set.fileCount}", style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.End, modifier = Modifier.width(FilesColumn))
            Text(formatter.size(set.sizeBytes), style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.End, modifier = Modifier.width(SizeColumn))
            Box(Modifier.width(PresenceColumn).padding(start = 12.dp)) {
                when {
                    checking -> Pill(stringResource(Res.string.maps_checking), HHTheme.colors.neutral)
                    presence == null -> Pill(stringResource(Res.string.maps_not_checked), HHTheme.colors.neutral)
                    presence == MapPresence.OnDevice -> Pill(stringResource(Res.string.maps_device), HHTheme.colors.success)
                    presence == MapPresence.Partly -> Pill(stringResource(Res.string.maps_partly_device), HHTheme.colors.warning)
                    else -> Pill(stringResource(Res.string.maps_not_device), HHTheme.colors.info)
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
