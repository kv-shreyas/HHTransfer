package com.accord.hhtransfer.ui.smartnav.maps

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.accord.hhtransfer.domain.model.MapSet
import com.accord.hhtransfer.domain.model.MapType
import com.accord.hhtransfer.domain.model.OfflineMapFile
import com.accord.hhtransfer.domain.model.OfflineMapKind
import com.accord.hhtransfer.domain.model.themeMapName
import com.accord.hhtransfer.presentation.common.asString
import com.accord.hhtransfer.presentation.common.labelRes
import com.accord.hhtransfer.presentation.maps.MapInfoViewModel
import com.accord.hhtransfer.presentation.maps.MapViewerUiState
import com.accord.hhtransfer.presentation.maps.MapViewerViewModel
import com.accord.hhtransfer.presentation.maps.ThemeEditorUiState
import com.accord.hhtransfer.presentation.maps.ThemeEditorViewModel
import com.accord.hhtransfer.presentation.port.DisplayFormatter
import com.accord.hhtransfer.presentation.smartnav.MapPresence
import com.accord.hhtransfer.presentation.smartnav.SmartNavUiState
import com.accord.hhtransfer.presentation.smartnav.SmartNavViewModel
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.common_select_all
import com.accord.hhtransfer.resources.count_device
import com.accord.hhtransfer.resources.count_file
import com.accord.hhtransfer.resources.count_set
import com.accord.hhtransfer.resources.map_couldnt_open_title
import com.accord.hhtransfer.resources.maps_add_set
import com.accord.hhtransfer.resources.maps_all
import com.accord.hhtransfer.resources.maps_check_device
import com.accord.hhtransfer.resources.maps_checking
import com.accord.hhtransfer.resources.maps_choose_one_from_list_drag
import com.accord.hhtransfer.resources.maps_clear_all
import com.accord.hhtransfer.resources.maps_close_map
import com.accord.hhtransfer.resources.maps_connect_device_to_upload
import com.accord.hhtransfer.resources.maps_details
import com.accord.hhtransfer.resources.maps_device
import com.accord.hhtransfer.resources.maps_edit
import com.accord.hhtransfer.resources.maps_edit_theme
import com.accord.hhtransfer.resources.maps_folder_has_no_map
import com.accord.hhtransfer.resources.maps_large_maps_take_moment
import com.accord.hhtransfer.resources.maps_map_information
import com.accord.hhtransfer.resources.maps_map_sets_panel
import com.accord.hhtransfer.resources.maps_maps_own_theme
import com.accord.hhtransfer.resources.maps_no_map_open
import com.accord.hhtransfer.resources.maps_no_map_sets_staged_yet
import com.accord.hhtransfer.resources.maps_no_sets_match
import com.accord.hhtransfer.resources.maps_no_sets_staged
import com.accord.hhtransfer.resources.maps_none_selected
import com.accord.hhtransfer.resources.maps_north_south
import com.accord.hhtransfer.resources.maps_not_checked
import com.accord.hhtransfer.resources.maps_not_device
import com.accord.hhtransfer.resources.maps_nothing_to_preview
import com.accord.hhtransfer.resources.maps_offline_preview
import com.accord.hhtransfer.resources.maps_open_file
import com.accord.hhtransfer.resources.maps_opening
import com.accord.hhtransfer.resources.maps_partly_device
import com.accord.hhtransfer.resources.maps_pick_map_preview
import com.accord.hhtransfer.resources.maps_raster_set
import com.accord.hhtransfer.resources.maps_saved_themes
import com.accord.hhtransfer.resources.maps_search_sets
import com.accord.hhtransfer.resources.maps_select_for_upload
import com.accord.hhtransfer.resources.maps_selected
import com.accord.hhtransfer.resources.maps_theme
import com.accord.hhtransfer.resources.maps_theme_panel
import com.accord.hhtransfer.resources.maps_tick_sets_upload
import com.accord.hhtransfer.resources.maps_tick_target_device_first
import com.accord.hhtransfer.resources.maps_tiles
import com.accord.hhtransfer.resources.maps_type
import com.accord.hhtransfer.resources.maps_upload
import com.accord.hhtransfer.resources.maps_use_handhelds
import com.accord.hhtransfer.resources.maps_vector_raster
import com.accord.hhtransfer.resources.maps_vector_set
import com.accord.hhtransfer.resources.maps_west_east
import com.accord.hhtransfer.resources.maps_zoom_levels
import com.accord.hhtransfer.ui.components.dialog.DialogAction
import com.accord.hhtransfer.ui.components.dialog.ErrorDialog
import com.accord.hhtransfer.ui.components.dialog.SuccessDialog
import com.accord.hhtransfer.ui.smartnav.common.Tile
import com.accord.hhtransfer.ui.smartnav.common.countOf
import com.accord.hhtransfer.ui.smartnav.info.MapInfoDialog
import com.accord.hhtransfer.ui.smartnav.map.MapMarker
import com.accord.hhtransfer.ui.smartnav.map.MapViewport
import com.accord.hhtransfer.ui.smartnav.map.formatLatitude
import com.accord.hhtransfer.ui.smartnav.map.formatLongitude
import com.accord.hhtransfer.ui.smartnav.overview.OverviewIcons
import com.accord.hhtransfer.ui.smartnav.theme.SavedThemeRow
import com.accord.hhtransfer.ui.smartnav.theme.ThemeEditorPanel
import com.accord.hhtransfer.ui.theme.CodeTextStyle
import com.accord.hhtransfer.ui.theme.HHTheme
import com.accord.hhtransfer.ui.theme.Tone
import com.accord.hhtransfer.ui.smartnav.common.BandSummary
import org.jetbrains.compose.resources.stringResource

/**
 * Maps › Map preview, as in the design: the staged map sets in a side panel, to tick and upload to the
 * target devices, and the set picked from them drawn offline beside it, with its details. The panel
 * docks left or right, floats over the map, or collapses ([dock]). Editing a vector map's theme takes
 * the panel's place while it lasts; saved themes are listed under the sets.
 */
@Composable
internal fun MapsPage(
    state: SmartNavUiState,
    viewModel: SmartNavViewModel,
    viewer: MapViewerUiState,
    mapViewer: MapViewerViewModel,
    themes: ThemeEditorViewModel,
    info: MapInfoViewModel,
    dock: DockState,
    /** Where the theme library is kept. */
    workDirectory: String,
    formatter: DisplayFormatter,
    modifier: Modifier = Modifier,
) {
    // What is on the device decides what "missing" means, so look as soon as the page opens.
    val firstTarget = state.targets.firstOrNull()?.id
    LaunchedEffect(firstTarget) { if (firstTarget != null) viewModel.checkDeviceMaps() }

    val sets = state.mapSets
    val maps = state.offlineMaps
    val editor by themes.state.collectAsState()
    val mapInfo by info.state.collectAsState()
    LaunchedEffect(workDirectory, maps) { themes.refresh(workDirectory, maps) }
    val session = editor.session

    // The set picked for the preview. A set with a map file opens it; a folder of its own has none.
    var activeKey by rememberSaveable { mutableStateOf<String?>(null) }
    val active = sets.firstOrNull { it.key == activeKey }
        ?: sets.firstOrNull { set -> viewer.file != null && previewFileOf(set, maps)?.path == viewer.file.path }
    val pick: (MapSet) -> Unit = { set ->
        activeKey = set.key
        val file = previewFileOf(set, maps)
        if (file != null) {
            if (viewer.file?.path != file.path || viewer.style != null) mapViewer.open(file)
        } else {
            mapViewer.close()
        }
    }
    // As in the design, a set is already showing when the page opens: the first one with a map.
    LaunchedEffect(sets.isEmpty()) {
        if (viewer.file == null && activeKey == null) sets.firstOrNull { previewFileOf(it, maps) != null }?.let(pick)
    }

    DockedLayout(
        dock,
        title = if (session != null) stringResource(Res.string.maps_theme_panel) else stringResource(Res.string.maps_map_sets_panel),
        count = sets.size.takeIf { session == null },
        badge = sets.count { it.key in state.selectedMapSets },
        modifier = modifier,
        panel = { panelModifier ->
            if (session != null) {
                ThemeEditorPanel(session, editor, themes, onHide = dock::collapse, panelModifier)
            } else {
                MapSetList(state, sets, active?.key, viewModel, viewer, editor, themes, formatter, pick, panelModifier)
            }
        },
    ) {
        PreviewPane(state, active, viewer, mapViewer, editor, themes, onInfo = info::show)
    }

    MapInfoDialog(mapInfo, onClose = info::close)
    editor.notice?.let { notice ->
        if (notice.isError) {
            ErrorDialog(notice.title.asString(), notice.message.asString(), onDismiss = themes::dismissNotice)
        } else {
            SuccessDialog(
                notice.title.asString(),
                notice.message.asString(),
                onDismiss = themes::dismissNotice,
                action = notice.offerHandhelds?.let { saved ->
                    DialogAction(stringResource(Res.string.maps_use_handhelds), icon = Icons.Outlined.PhoneAndroid) { themes.useOnHandhelds(saved) }
                },
            )
        }
    }
}

/** The band's summary on Map preview: "12 sets · 22.3 GB · 8 vector · 4 raster". */
@Composable
internal fun StagedSummary(state: SmartNavUiState, formatter: DisplayFormatter) {
    val sets = state.mapSets
    val count = countOf(Res.plurals.count_set, sets.size)
    val size = formatter.size(sets.sumOf { it.sizeBytes })
    val types = stringResource(Res.string.maps_vector_raster, sets.count { it.type == MapType.Vector }, sets.count { it.type == MapType.Raster })
    BandSummary("$count · $size · $types", count, size)
}

/** The file to draw for a set: its map file, when it has one and the staging folder holds it. */
private fun previewFileOf(set: MapSet, maps: List<OfflineMapFile>): OfflineMapFile? =
    set.mapFile?.let { name -> maps.firstOrNull { it.name == name } }

// ---------------------------------------------------------------------------------------------
// The map sets
// ---------------------------------------------------------------------------------------------

/**
 * Search and add, the type filter and Select all; the sets, each with a box to tick it for upload and
 * the rest of the row to preview it; the saved themes; and the upload at the foot.
 */
@Composable
private fun MapSetList(
    state: SmartNavUiState,
    sets: List<MapSet>,
    activeKey: String?,
    viewModel: SmartNavViewModel,
    viewer: MapViewerUiState,
    editor: ThemeEditorUiState,
    themes: ThemeEditorViewModel,
    formatter: DisplayFormatter,
    onPick: (MapSet) -> Unit,
    modifier: Modifier,
) {
    var query by rememberSaveable { mutableStateOf("") }
    var filter by remember { mutableStateOf<MapType?>(null) }
    val shown = sets.filter { (filter == null || it.type == filter) && (query.isBlank() || it.name.contains(query.trim(), ignoreCase = true)) }
    val line = MaterialTheme.colorScheme.outlineVariant

    Column(modifier.background(MaterialTheme.colorScheme.surfaceContainerLowest)) {
        Column(Modifier.padding(horizontal = 20.dp, vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                SearchField(query, { query = it }, Modifier.weight(1f))
                AddSetButton(viewModel)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                TypeFilter(filter) { filter = it }
                val keys = shown.map { it.key }
                val allOn = keys.isNotEmpty() && keys.all { it in state.selectedMapSets }
                QuietAction(
                    if (allOn) stringResource(Res.string.maps_clear_all) else stringResource(Res.string.common_select_all),
                    { viewModel.setMapSetsSelected(keys, selected = !allOn) },
                    enabled = keys.isNotEmpty(),
                )
            }
        }
        HorizontalDivider(color = line)

        if (shown.isEmpty() && editor.library.isEmpty()) {
            Box(Modifier.weight(1f).fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                Text(
                    emptyText(sets, query, filter),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        } else {
            val empty = emptyText(sets, query, filter)
            LazyColumn(Modifier.weight(1f).fillMaxWidth(), contentPadding = PaddingValues(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                if (shown.isEmpty()) {
                    item { Text(empty, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(12.dp)) }
                }
                items(shown, key = { it.key }) { set ->
                    MapSetRow(
                        set,
                        checked = set.key in state.selectedMapSets,
                        active = set.key == activeKey && viewer.style == null,
                        presence = presenceLabel(state, set),
                        formatter = formatter,
                        onToggle = { viewModel.toggleMapSet(set.key) },
                        onPick = { onPick(set) },
                    )
                }
                // Saved themes: preview one on the map showing, edit it, or send it to the handhelds.
                if (editor.library.isNotEmpty()) {
                    item(key = "themes") { ListLabel(stringResource(Res.string.maps_saved_themes, editor.library.size)) }
                    items(editor.library, key = { "theme/${it.mapName}/${it.name}" }) { theme ->
                        SavedThemeRow(
                            theme = theme,
                            selected = viewer.style == theme.name && viewer.file?.themeMapName == theme.mapName,
                            staged = editor.stagedMapFor(theme) != null,
                            onPreview = { themes.preview(theme, viewer.file) },
                            onEdit = { themes.editSaved(theme, viewer.file) },
                            onUseOnHandhelds = { themes.useOnHandhelds(theme) },
                            onDelete = { themes.delete(theme) },
                        )
                    }
                }
            }
        }

        HorizontalDivider(color = line)
        UploadFooter(state, sets, viewModel, formatter)
    }
}

/** What the list says when it shows no sets: none staged, none matching the search, or none of a type. */
@Composable
private fun emptyText(sets: List<MapSet>, query: String, filter: MapType?): String = when {
    sets.isEmpty() -> stringResource(Res.string.maps_no_map_sets_staged_yet)
    query.isNotBlank() -> stringResource(Res.string.maps_no_sets_match, query.trim())
    else -> stringResource(Res.string.maps_no_sets_staged, filter?.let { stringResource(it.labelRes) }?.lowercase().orEmpty())
}

@Composable
private fun ListLabel(text: String) {
    Text(
        text.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 12.dp, top = 14.dp, bottom = 4.dp),
    )
}

/** The search box: an outlined field with a magnifier, 40 high. */
@Composable
private fun SearchField(query: String, onChange: (String) -> Unit, modifier: Modifier) {
    val placeholder = stringResource(Res.string.maps_search_sets)
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    BasicTextField(
        query,
        onChange,
        modifier.semantics { contentDescription = placeholder },
        singleLine = true,
        textStyle = TextStyle(fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface),
        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
        decorationBox = { field ->
            Row(
                Modifier.height(40.dp)
                    .border(1.dp, MaterialTheme.colorScheme.surfaceContainerHighest, RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Outlined.Search, contentDescription = null, tint = muted, modifier = Modifier.size(16.dp))
                Box(Modifier.weight(1f)) {
                    if (query.isEmpty()) Text(placeholder, fontSize = 14.sp, color = muted, maxLines = 1)
                    field()
                }
            }
        },
    )
}

/** Add set, with a choice of a vector or a raster set. */
@Composable
private fun AddSetButton(viewModel: SmartNavViewModel) {
    var open by remember { mutableStateOf(false) }
    Box {
        Surface(
            onClick = { open = true },
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.surfaceContainerHighest),
        ) {
            Row(Modifier.height(40.dp).padding(horizontal = 14.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Text(stringResource(Res.string.maps_add_set), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
        }
        DropdownMenu(open, onDismissRequest = { open = false }) {
            DropdownMenuItem(text = { Text(stringResource(Res.string.maps_vector_set)) }, onClick = { open = false; viewModel.addMapSet(MapType.Vector) })
            DropdownMenuItem(text = { Text(stringResource(Res.string.maps_raster_set)) }, onClick = { open = false; viewModel.addMapSet(MapType.Raster) })
        }
    }
}

/** All · Vector · Raster, as one grey track with the chosen one raised in white. */
@Composable
private fun TypeFilter(selected: MapType?, onSelect: (MapType?) -> Unit) {
    Row(
        Modifier.clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.surfaceContainer).padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        (listOf<MapType?>(null) + MapType.entries).forEach { type ->
            val on = type == selected
            Surface(
                selected = on,
                onClick = { onSelect(type) },
                shape = RoundedCornerShape(9.dp),
                color = if (on) MaterialTheme.colorScheme.surfaceContainerLowest else Color.Transparent,
                shadowElevation = if (on) 1.dp else 0.dp,
            ) {
                Box(Modifier.height(32.dp).padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
                    Text(
                        type?.let { stringResource(it.labelRes) } ?: stringResource(Res.string.maps_all),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (on) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

/** A text button in the accent: Select all, Check device, Map information. */
@Composable
private fun QuietAction(label: String, onClick: () -> Unit, enabled: Boolean = true, icon: ImageVector? = null) {
    val color = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
    Row(
        Modifier.heightIn(min = 36.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        icon?.let { Icon(it, contentDescription = null, tint = color, modifier = Modifier.size(14.dp)) }
        Text(label, color = color, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
    }
}

/** Where a set stands on the target device, as a dot and a word. */
private data class PresenceLabel(val text: String, val dot: Color, val dashed: Boolean)

@Composable
private fun presenceLabel(state: SmartNavUiState, set: MapSet): PresenceLabel {
    val unknown = MaterialTheme.colorScheme.outline
    val presence = state.deviceMaps?.presence(set)
    return when {
        state.isCheckingMaps -> PresenceLabel(stringResource(Res.string.maps_checking), unknown, dashed = true)
        presence == null -> PresenceLabel(stringResource(Res.string.maps_not_checked), unknown, dashed = true)
        presence == MapPresence.OnDevice -> PresenceLabel(stringResource(Res.string.maps_device), HHTheme.colors.success.content, dashed = false)
        presence == MapPresence.Partly -> PresenceLabel(stringResource(Res.string.maps_partly_device), HHTheme.colors.warning.content, dashed = false)
        else -> PresenceLabel(stringResource(Res.string.maps_not_device), HHTheme.colors.info.content, dashed = false)
    }
}

/**
 * One set: its box (ticks it for upload), then its icon, name, type and what it holds, its size and
 * whether it is on the device (picks it for the preview). The picked set is raised on a grey ground.
 */
@Composable
private fun MapSetRow(
    set: MapSet,
    checked: Boolean,
    active: Boolean,
    presence: PresenceLabel,
    formatter: DisplayFormatter,
    onToggle: () -> Unit,
    onPick: () -> Unit,
) {
    val shape = RoundedCornerShape(12.dp)
    val colors = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth()
            .clip(shape)
            .background(if (active) colors.surfaceContainer else Color.Transparent)
            .border(1.dp, if (active) colors.outlineVariant else Color.Transparent, shape)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TickBox(checked, stringResource(Res.string.maps_select_for_upload, set.name), onToggle)
        Row(
            Modifier.weight(1f).clip(RoundedCornerShape(8.dp)).selectable(active, role = Role.Button, onClick = onPick),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier.size(36.dp).background(if (active) colors.surfaceContainerLowest else colors.surfaceContainer, RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(OverviewIcons.Maps, contentDescription = null, tint = colors.secondary, modifier = Modifier.size(18.dp))
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(set.name, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    "${stringResource(set.type.labelRes)} · ${contentsOf(set)}",
                    fontSize = 12.sp,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(formatter.size(set.sizeBytes), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, style = TextStyle(fontFeatureSettings = "tnum"))
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                    PresenceDot(presence)
                    Text(presence.text, fontSize = 11.sp, color = colors.onSurfaceVariant, maxLines = 1)
                }
            }
        }
    }
}

/** The design's 20 dp box: outlined when off, filled in the accent with a white tick when on. */
@Composable
private fun TickBox(checked: Boolean, label: String, onToggle: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(6.dp)
    Box(
        Modifier.size(20.dp)
            .clip(shape)
            .background(if (checked) colors.primary else colors.surfaceContainerLowest)
            .border(1.5.dp, if (checked) colors.primary else colors.outline, shape)
            .toggleable(checked, role = Role.Checkbox, onValueChange = { onToggle() })
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        if (checked) Icon(Icons.Outlined.Check, contentDescription = null, tint = colors.onPrimary, modifier = Modifier.size(14.dp))
    }
}

/** A 7 dp dot: dashed and hollow while the device hasn't been checked, filled once it has. */
@Composable
private fun PresenceDot(presence: PresenceLabel) {
    Canvas(Modifier.size(7.dp)) {
        val stroke = 1.5.dp.toPx()
        if (presence.dashed) {
            drawCircle(presence.dot, radius = size.minDimension / 2 - stroke / 2, style = Stroke(stroke, pathEffect = PathEffect.dashPathEffect(floatArrayOf(2f, 2f))))
        } else {
            drawCircle(presence.dot)
        }
    }
}

/** The foot of the list: what is ticked and Check device; the upload; and, while it can't run, why. */
@Composable
private fun UploadFooter(state: SmartNavUiState, sets: List<MapSet>, viewModel: SmartNavViewModel, formatter: DisplayFormatter) {
    val picked = sets.filter { it.key in state.selectedMapSets }
    val canUpload = picked.isNotEmpty() && state.targets.isNotEmpty()
    Column(
        Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainerLow).padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(
                if (picked.isEmpty()) stringResource(Res.string.maps_none_selected)
                else stringResource(Res.string.maps_selected, countOf(Res.plurals.count_set, picked.size), countOf(Res.plurals.count_file, picked.sumOf { it.fileCount }), formatter.size(picked.sumOf { it.sizeBytes })),
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            QuietAction(
                stringResource(Res.string.maps_check_device),
                viewModel::checkDeviceMaps,
                enabled = state.targets.isNotEmpty() && !state.isCheckingMaps,
                icon = Icons.Outlined.Refresh,
            )
        }
        UploadButton(
            stringResource(Res.string.maps_upload, countOf(Res.plurals.count_device, state.targets.size)),
            enabled = canUpload && !state.isWorking,
            busy = state.isWorking,
            onClick = viewModel::uploadMapSets,
        )
        // Only said while it explains why the button is off.
        val why = when {
            state.devices.isEmpty() -> stringResource(Res.string.maps_connect_device_to_upload)
            state.targets.isEmpty() -> stringResource(Res.string.maps_tick_target_device_first)
            picked.isEmpty() -> stringResource(Res.string.maps_tick_sets_upload)
            else -> null
        }
        why?.let {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.PhoneAndroid, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(14.dp))
                Text(it, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

/** The full-width, 44 dp upload: the accent when it can run, a quiet grey when it can't. */
@Composable
private fun UploadButton(label: String, enabled: Boolean, busy: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val content = if (enabled) colors.onPrimary else colors.onSurfaceVariant
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(12.dp),
        color = if (enabled) colors.primary else colors.surfaceContainerHighest,
        modifier = Modifier.fillMaxWidth().height(44.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) {
            if (busy) CircularProgressIndicator(Modifier.size(16.dp), color = content, strokeWidth = 2.dp)
            else Icon(Icons.Outlined.Upload, contentDescription = null, tint = content, modifier = Modifier.size(18.dp))
            Text(label, color = content, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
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

// ---------------------------------------------------------------------------------------------
// The preview
// ---------------------------------------------------------------------------------------------

/**
 * The picked set's map, drawn offline and filling the area, with its name and Open file… at the top
 * left, its details at the top right, and the zoom buttons at the bottom right. While a theme is
 * edited, a click on the map finds what is there and opens its styles.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PreviewPane(
    state: SmartNavUiState,
    active: MapSet?,
    viewer: MapViewerUiState,
    mapViewer: MapViewerViewModel,
    editor: ThemeEditorUiState,
    themes: ThemeEditorViewModel,
    onInfo: (OfflineMapFile) -> Unit,
) {
    val session = editor.session
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceContainer), contentAlignment = Alignment.Center) {
        val map = viewer.map
        when {
            // Keyed by file, so a new style keeps the view where it is.
            map != null -> MapViewport(
                map,
                Modifier.fillMaxSize(),
                viewKey = viewer.file?.path,
                markers = editor.pick?.takeIf { session != null }?.let { listOf(MapMarker("picked", it.point, MaterialTheme.colorScheme.primary, selected = true)) }.orEmpty(),
                onMapTap = if (session != null) themes::pickAt else null,
                controlsAtBottom = true,
            )
            viewer.isOpening -> ViewportMessage(null, stringResource(Res.string.maps_opening, viewer.file?.name.orEmpty()), stringResource(Res.string.maps_large_maps_take_moment), busy = true)
            viewer.file != null && viewer.error != null ->
                ViewportMessage(Icons.Outlined.ErrorOutline, stringResource(Res.string.map_couldnt_open_title, viewer.file.name), viewer.error.asString(), HHTheme.colors.danger)
            active != null && active.mapFile == null ->
                ViewportMessage(OverviewIcons.Folder, stringResource(Res.string.maps_nothing_to_preview), stringResource(Res.string.maps_folder_has_no_map, active.name), HHTheme.colors.neutral)
            else -> ViewportMessage(OverviewIcons.Maps, stringResource(Res.string.maps_pick_map_preview), stringResource(Res.string.maps_choose_one_from_list_drag), HHTheme.colors.mapsTile)
        }

        FlowRow(
            Modifier.align(Alignment.TopStart).fillMaxWidth().padding(20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            PreviewTitle(viewer, mapViewer)
            if (map != null) {
                // Whether the set is on the device, when the map showing is the picked set's.
                Details(viewer, active?.takeIf { it.mapFile == viewer.file?.name }?.let { presenceLabel(state, it) }, mapViewer, editor, themes, onInfo)
            }
        }
    }
}

/** A white card: what is showing, Offline preview, and Open file…. */
@Composable
private fun PreviewTitle(viewer: MapViewerUiState, mapViewer: MapViewerViewModel) {
    val colors = MaterialTheme.colorScheme
    FloatingCard(RoundedCornerShape(14.dp)) {
        Row(Modifier.padding(start = 14.dp, top = 8.dp, end = 8.dp, bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(MapsIcons.Preview, contentDescription = null, tint = colors.secondary, modifier = Modifier.size(18.dp))
            Text(
                viewer.file?.name ?: stringResource(Res.string.maps_no_map_open),
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 260.dp),
            )
            if (viewer.map != null) {
                Text(
                    viewer.style ?: stringResource(Res.string.maps_offline_preview),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.primary,
                    maxLines = 1,
                    modifier = Modifier.background(colors.primaryContainer, RoundedCornerShape(8.dp)).padding(horizontal = 8.dp, vertical = 3.dp),
                )
            }
            Box(Modifier.width(1.dp).height(20.dp).background(colors.outlineVariant))
            Row(
                Modifier.height(32.dp).clip(RoundedCornerShape(8.dp)).clickable(role = Role.Button, onClick = mapViewer::openFromDisk).padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Outlined.FolderOpen, contentDescription = null, modifier = Modifier.size(14.dp))
                Text(stringResource(Res.string.maps_open_file), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

/**
 * The map's details, as the design lists them, with whether its set is on the device; then what can be
 * done with it: edit its theme (a vector map), go back to its own theme, its full information, close it.
 */
@Composable
private fun Details(
    viewer: MapViewerUiState,
    presence: PresenceLabel?,
    mapViewer: MapViewerViewModel,
    editor: ThemeEditorUiState,
    themes: ThemeEditorViewModel,
    onInfo: (OfflineMapFile) -> Unit,
) {
    val map = viewer.map ?: return
    val info = map.info
    FloatingCard(RoundedCornerShape(16.dp), Modifier.width(280.dp)) {
        Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 8.dp)) {
            Text(
                stringResource(Res.string.maps_details).uppercase(),
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.08.em,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 8.dp),
            )
            DetailRow(stringResource(Res.string.maps_type), stringResource(map.file.kind.labelRes))
            DetailRow(if (map.file.kind == OfflineMapKind.Vector) stringResource(Res.string.maps_theme) else stringResource(Res.string.maps_tiles), viewer.style ?: info.style)
            DetailRow(stringResource(Res.string.maps_zoom_levels), "${info.minZoom}–${info.maxZoom}")
            info.bounds?.let {
                DetailRow(stringResource(Res.string.maps_north_south), "${formatLatitude(it.north)}\n${formatLatitude(it.south)}", code = true)
                DetailRow(stringResource(Res.string.maps_west_east), "${formatLongitude(it.west)}\n${formatLongitude(it.east)}", code = true)
            }
            presence?.let { DetailRow(stringResource(Res.string.maps_device), it.text) }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Column(Modifier.padding(top = 4.dp)) {
                if (map.file.kind == OfflineMapKind.Vector && editor.session == null) {
                    // The saved theme on screen, so editing carries on from it rather than from the map's own.
                    val shownTheme = editor.library.firstOrNull { it.name == viewer.style && it.mapName == map.file.themeMapName }
                    QuietAction(
                        if (shownTheme != null) stringResource(Res.string.maps_edit, shownTheme.name) else stringResource(Res.string.maps_edit_theme),
                        { if (shownTheme != null) themes.editSaved(shownTheme, map.file) else themes.startEditing(map.file, info.themePath) },
                        enabled = !editor.isOpening,
                        icon = Icons.Outlined.Palette,
                    )
                    if (viewer.style != null) QuietAction(stringResource(Res.string.maps_maps_own_theme), { mapViewer.restyle(null) })
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    // Several maps drawn together aren't one file, so they have no information of their own.
                    if (!map.file.path.startsWith("combined:")) QuietAction(stringResource(Res.string.maps_map_information), { onInfo(map.file) }) else Spacer(Modifier.width(1.dp))
                    QuietAction(stringResource(Res.string.maps_close_map), mapViewer::close)
                }
            }
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String, code: Boolean = false) {
    Column {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Text(label, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                value,
                style = if (code) CodeTextStyle.copy(fontSize = 12.sp, lineHeight = 17.sp) else TextStyle(fontSize = 13.sp),
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.End,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

/** A card floating over the map: white, with the design's soft shadow. */
@Composable
internal fun FloatingCard(shape: RoundedCornerShape, modifier: Modifier = Modifier, elevation: Dp = 4.dp, content: @Composable () -> Unit) {
    Surface(modifier, shape = shape, color = MaterialTheme.colorScheme.surfaceContainerLowest, shadowElevation = elevation, content = content)
}

/** A message in the middle of the map area: a tile or a spinner, a title, and a line of detail. */
@Composable
internal fun ViewportMessage(
    icon: ImageVector?,
    title: String,
    detail: String,
    tone: Tone = HHTheme.colors.neutral,
    busy: Boolean = false,
) {
    Column(
        Modifier.width(420.dp).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (busy) CircularProgressIndicator(Modifier.size(32.dp), strokeWidth = 3.dp) else if (icon != null) Tile(icon, tone, size = 48.dp)
        Text(title, style = MaterialTheme.typography.titleSmall, textAlign = TextAlign.Center)
        Text(detail, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
    }
}
