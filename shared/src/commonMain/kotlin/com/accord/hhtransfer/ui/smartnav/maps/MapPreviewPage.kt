package com.accord.hhtransfer.ui.smartnav.maps

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuOpen
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.SatelliteAlt
import androidx.compose.material.icons.outlined.TravelExplore
import androidx.compose.material.icons.outlined.ViewSidebar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.accord.hhtransfer.domain.model.OfflineMap
import com.accord.hhtransfer.domain.model.OfflineMapFile
import com.accord.hhtransfer.domain.model.OfflineMapKind
import com.accord.hhtransfer.domain.model.themeMapName
import com.accord.hhtransfer.presentation.common.asString
import com.accord.hhtransfer.presentation.common.labelRes
import com.accord.hhtransfer.presentation.maps.CombineViewModel
import com.accord.hhtransfer.presentation.maps.MapInfoViewModel
import com.accord.hhtransfer.presentation.maps.MapViewerUiState
import com.accord.hhtransfer.presentation.maps.MapViewerViewModel
import com.accord.hhtransfer.presentation.maps.ThemeEditorUiState
import com.accord.hhtransfer.presentation.maps.ThemeEditorViewModel
import com.accord.hhtransfer.presentation.port.DisplayFormatter
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.map_couldnt_open_title
import com.accord.hhtransfer.resources.maps_choose_one_from_list_drag
import com.accord.hhtransfer.resources.maps_close_map
import com.accord.hhtransfer.resources.maps_combine
import com.accord.hhtransfer.resources.maps_edit
import com.accord.hhtransfer.resources.maps_edit_theme
import com.accord.hhtransfer.resources.maps_hide_list_so_map_fills
import com.accord.hhtransfer.resources.maps_large_maps_take_moment
import com.accord.hhtransfer.resources.maps_map_information
import com.accord.hhtransfer.resources.maps_map_preview
import com.accord.hhtransfer.resources.maps_maps_own_theme
import com.accord.hhtransfer.resources.maps_no_map_files_staged_use
import com.accord.hhtransfer.resources.maps_north_south
import com.accord.hhtransfer.resources.maps_open_file
import com.accord.hhtransfer.resources.maps_opened_from_disk
import com.accord.hhtransfer.resources.maps_opening
import com.accord.hhtransfer.resources.maps_pick_map_preview
import com.accord.hhtransfer.resources.maps_saved_themes
import com.accord.hhtransfer.resources.maps_show_list_maps
import com.accord.hhtransfer.resources.maps_show_list_maps_choose_one
import com.accord.hhtransfer.resources.maps_show_theme_editor
import com.accord.hhtransfer.resources.maps_theme
import com.accord.hhtransfer.resources.maps_tiles
import com.accord.hhtransfer.resources.maps_use_handhelds
import com.accord.hhtransfer.resources.maps_west_east
import com.accord.hhtransfer.resources.maps_zoom_levels
import com.accord.hhtransfer.ui.components.TooltipIconButton
import com.accord.hhtransfer.ui.components.dialog.DialogAction
import com.accord.hhtransfer.ui.components.dialog.ErrorDialog
import com.accord.hhtransfer.ui.components.dialog.SuccessDialog
import com.accord.hhtransfer.ui.smartnav.combine.CombinePanel
import com.accord.hhtransfer.ui.smartnav.combine.combineOutlines
import com.accord.hhtransfer.ui.smartnav.common.InfoCallout
import com.accord.hhtransfer.ui.smartnav.common.Muted
import com.accord.hhtransfer.ui.smartnav.common.Pill
import com.accord.hhtransfer.ui.smartnav.common.SecondaryButton
import com.accord.hhtransfer.ui.smartnav.common.TextAction
import com.accord.hhtransfer.ui.smartnav.common.Tile
import com.accord.hhtransfer.ui.smartnav.info.MapInfoDialog
import com.accord.hhtransfer.ui.smartnav.map.MapMarker
import com.accord.hhtransfer.ui.smartnav.map.MapViewport
import com.accord.hhtransfer.ui.smartnav.map.formatLatitude
import com.accord.hhtransfer.ui.smartnav.map.formatLongitude
import com.accord.hhtransfer.ui.smartnav.navigation.color
import com.accord.hhtransfer.ui.smartnav.navigation.icon
import com.accord.hhtransfer.ui.smartnav.theme.SavedThemeRow
import com.accord.hhtransfer.ui.smartnav.theme.ThemeEditorPanel
import com.accord.hhtransfer.ui.theme.CodeTextStyle
import com.accord.hhtransfer.ui.theme.HHTheme
import com.accord.hhtransfer.ui.theme.Tone
import com.accord.hhtransfer.ui.theme.cardBorder
import org.jetbrains.compose.resources.stringResource

/**
 * A full-screen preview of a vector or raster map from the workspace (or anywhere on disk), drawn here
 * from the file with no internet. The list of maps can be hidden so the map fills the screen.
 */
@Composable
internal fun MapPreviewPage(
    maps: List<OfflineMapFile>,
    viewer: MapViewerUiState,
    viewModel: MapViewerViewModel,
    themes: ThemeEditorViewModel,
    combine: CombineViewModel,
    info: MapInfoViewModel,
    /** Where the theme library is kept. */
    workDirectory: String,
    formatter: DisplayFormatter,
    /** Reads the staging folder again, after a new map was saved into it. */
    onMapsChanged: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var panelOpen by rememberSaveable { mutableStateOf(true) }
    val editor by themes.state.collectAsState()
    val combining by combine.state.collectAsState()
    val mapInfo by info.state.collectAsState()
    LaunchedEffect(workDirectory, maps) { themes.refresh(workDirectory, maps) }
    LaunchedEffect(maps) { combine.setMaps(maps) }
    val session = editor.session

    Row(modifier.fillMaxSize()) {
        if (panelOpen) {
            if (combining.isActive) {
                // The preview's area and zooms, once the maps are drawn as one.
                val preview = viewer.map?.takeIf { viewer.file?.path?.startsWith("combined:") == true }?.info
                CombinePanel(combining, combine, preview, formatter, onSaved = onMapsChanged, onHide = { panelOpen = false }, Modifier.width(380.dp).fillMaxHeight())
            } else if (session != null) {
                ThemeEditorPanel(session, editor, themes, onHide = { panelOpen = false }, Modifier.width(420.dp).fillMaxHeight())
            } else {
                MapPanel(maps, viewer, viewModel, editor, themes, onCombine = combine::start, onInfo = info::show, formatter, onHide = { panelOpen = false }, Modifier.width(340.dp).fillMaxHeight())
            }
            VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }
        Box(Modifier.weight(1f).fillMaxHeight().background(MaterialTheme.colorScheme.surfaceContainer), contentAlignment = Alignment.Center) {
            val map = viewer.map
            when {
                // Keyed by file, so a new style keeps the view where it is.
                map != null -> MapViewport(
                    map,
                    Modifier.fillMaxSize(),
                    // While combining, ticking maps changes the map but not where you're looking.
                    viewKey = if (combining.isActive) "combine" else viewer.file?.path,
                    // While a theme is edited, a click finds what is there and opens its styles.
                    markers = editor.pick?.takeIf { session != null }?.let { listOf(MapMarker("picked", it.point, MaterialTheme.colorScheme.primary, selected = true)) }.orEmpty(),
                    onMapTap = if (session != null) themes::pickAt else null,
                    // While combining, the panel says which maps are drawn at this zoom and place.
                    onViewChange = if (combining.isActive) combine::setView else null,
                    // Each map's area in its own colour, dashed when it isn't drawn here.
                    lines = if (combining.isActive) combineOutlines(combining) else emptyList(),
                    showMapArea = !combining.isActive,
                    // While combining, the part to save, and drawing it when asked.
                    focusArea = combining.crop.takeIf { combining.isActive },
                    onAreaDrawn = if (combining.isActive && combining.drawingCrop) combine::setCrop else null,
                )
                viewer.isOpening -> ViewportMessage(null, stringResource(Res.string.maps_opening, viewer.file?.name.orEmpty()), stringResource(Res.string.maps_large_maps_take_moment), busy = true)
                viewer.file != null && viewer.error != null ->
                    ViewportMessage(Icons.Outlined.ErrorOutline, stringResource(Res.string.map_couldnt_open_title, viewer.file.name), viewer.error.asString(), HHTheme.colors.danger)
                else -> ViewportMessage(
                    Icons.Outlined.Map, stringResource(Res.string.maps_pick_map_preview),
                    if (panelOpen) stringResource(Res.string.maps_choose_one_from_list_drag) else stringResource(Res.string.maps_show_list_maps_choose_one),
                    HHTheme.colors.mapsTile,
                )
            }
            // Which theme the map is drawn with, when it isn't the map's own.
            if (map != null && viewer.style != null) {
                Surface(
                    modifier = Modifier.align(Alignment.TopCenter).padding(12.dp),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = cardBorder(),
                    shadowElevation = 2.dp,
                ) {
                    Row(Modifier.padding(horizontal = 12.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (viewer.isOpening) CircularProgressIndicator(Modifier.size(14.dp), strokeWidth = 2.dp)
                        else Icon(Icons.Outlined.Palette, contentDescription = null, modifier = Modifier.size(16.dp), tint = HHTheme.colors.mapsTile.content)
                        Text(viewer.style, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
            if (!panelOpen) {
                Surface(
                    modifier = Modifier.align(Alignment.TopStart).padding(12.dp),
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = cardBorder(),
                    shadowElevation = 2.dp,
                ) {
                    TooltipIconButton(Icons.Outlined.ViewSidebar, if (session != null) stringResource(Res.string.maps_show_theme_editor) else stringResource(Res.string.maps_show_list_maps), { panelOpen = true })
                }
            }
        }
    }

    MapInfoDialog(mapInfo, onClose = info::close)

    combining.notice?.let { notice ->
        // A save's result stays until Done (or OK) is clicked, so a stray click doesn't lose it.
        if (notice.isError) ErrorDialog(notice.title.asString(), notice.message.asString(), onDismiss = combine::dismissNotice, buttonsOnly = true)
        else SuccessDialog(notice.title.asString(), notice.message.asString(), onDismiss = combine::dismissNotice, buttonsOnly = true)
    }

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

@Composable
private fun MapPanel(
    maps: List<OfflineMapFile>,
    viewer: MapViewerUiState,
    viewModel: MapViewerViewModel,
    editor: ThemeEditorUiState,
    themes: ThemeEditorViewModel,
    onCombine: () -> Unit,
    onInfo: (OfflineMapFile) -> Unit,
    formatter: DisplayFormatter,
    onHide: () -> Unit,
    modifier: Modifier,
) {
    Column(modifier.background(MaterialTheme.colorScheme.surfaceContainerLowest)) {
        Column(Modifier.padding(start = 20.dp, end = 12.dp, top = 20.dp, bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Tile(Icons.Outlined.TravelExplore, HHTheme.colors.mapsTile, size = 40.dp)
                Text(stringResource(Res.string.maps_map_preview), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                TooltipIconButton(Icons.AutoMirrored.Outlined.MenuOpen, stringResource(Res.string.maps_hide_list_so_map_fills), onHide)
            }
            Row(Modifier.padding(end = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SecondaryButton(stringResource(Res.string.maps_open_file), viewModel::openFromDisk, icon = Icons.Outlined.FolderOpen)
                // Raster maps can be joined with each other or with vector maps drawn into them.
                SecondaryButton(stringResource(Res.string.maps_combine), onCombine, enabled = maps.any { it.kind == OfflineMapKind.Raster } && maps.size >= 2, icon = Icons.Outlined.Layers)
            }
            // A failed map shows its reason in the map area; this is for a file that isn't a map at all.
            viewer.error?.takeIf { viewer.file == null }?.let {
                Box(Modifier.padding(end = 8.dp)) { InfoCallout(it.asString(), tone = HHTheme.colors.danger, icon = Icons.Outlined.ErrorOutline) }
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        MapFileList(maps, viewer, editor, themes, formatter, { viewModel.open(it) }, Modifier.weight(1f).fillMaxWidth())
        viewer.map?.let { map ->
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            MapDetails(map, viewer, editor, viewModel, themes, onInfo)
        }
    }
}

@Composable
private fun MapDetails(
    map: OfflineMap,
    viewer: MapViewerUiState,
    editor: ThemeEditorUiState,
    viewModel: MapViewerViewModel,
    themes: ThemeEditorViewModel,
    onInfo: (OfflineMapFile) -> Unit,
) {
    val info = map.info
    Column(
        Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainerLow).padding(start = 20.dp, end = 12.dp, top = 14.dp, bottom = 10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                map.file.name,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            Pill(stringResource(map.file.kind.labelRes), if (map.file.kind == OfflineMapKind.Vector) HHTheme.colors.mapsTile else HHTheme.colors.updatesTile)
        }
        Detail(if (map.file.kind == OfflineMapKind.Vector) stringResource(Res.string.maps_theme) else stringResource(Res.string.maps_tiles), info.style)
        Detail(stringResource(Res.string.maps_zoom_levels), "${info.minZoom} to ${info.maxZoom}")
        info.bounds?.let {
            Detail(stringResource(Res.string.maps_north_south), "${formatLatitude(it.north)}\n${formatLatitude(it.south)}", code = true)
            Detail(stringResource(Res.string.maps_west_east), "${formatLongitude(it.west)}\n${formatLongitude(it.east)}", code = true)
        }
        if (map.file.kind == OfflineMapKind.Vector) {
            // The saved theme on screen, so editing carries on from it rather than from the map's own.
            val shownTheme = editor.library.firstOrNull { it.name == viewer.style && it.mapName == map.file.themeMapName }
            Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                SecondaryButton(
                    if (shownTheme != null) stringResource(Res.string.maps_edit, shownTheme.name) else stringResource(Res.string.maps_edit_theme),
                    { if (shownTheme != null) themes.editSaved(shownTheme, map.file) else themes.startEditing(map.file, info.themePath) },
                    enabled = !editor.isOpening,
                    icon = Icons.Outlined.Palette,
                )
                if (viewer.style != null) TextAction(stringResource(Res.string.maps_maps_own_theme), { viewModel.restyle(null) })
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            // Several maps drawn together aren't one file, so they have no information of their own.
            if (!map.file.path.startsWith("combined:")) TextAction(stringResource(Res.string.maps_map_information), { onInfo(map.file) }) else Spacer(Modifier.width(1.dp))
            TextAction(stringResource(Res.string.maps_close_map), viewModel::close)
        }
    }
}

@Composable
private fun Detail(label: String, value: String, code: Boolean = false) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(96.dp))
        Text(
            value,
            style = if (code) CodeTextStyle.copy(fontSize = 12.sp, lineHeight = 17.sp) else MaterialTheme.typography.bodySmall,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun MapFileList(
    maps: List<OfflineMapFile>,
    viewer: MapViewerUiState,
    editor: ThemeEditorUiState,
    themes: ThemeEditorViewModel,
    formatter: DisplayFormatter,
    onOpen: (OfflineMapFile) -> Unit,
    modifier: Modifier,
) {
    // A map drawn with a saved theme highlights that theme, not the map row.
    val selected = viewer.file?.takeIf { viewer.style == null }
    Column(modifier.verticalScroll(rememberScrollState()).padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        if (maps.isEmpty()) {
            Muted(stringResource(Res.string.maps_no_map_files_staged_use), Modifier.padding(8.dp))
        }
        OfflineMapKind.entries.forEach { kind ->
            val ofKind = maps.filter { it.kind == kind }
            if (ofKind.isNotEmpty()) {
                ListLabel("${stringResource(kind.labelRes)} · ${ofKind.size}")
                ofKind.forEach { MapFileRow(it, it.path == selected?.path, formatter) { onOpen(it) } }
            }
        }
        // A map opened from elsewhere on disk is listed too, so it is clear what is showing.
        if (selected != null && maps.none { it.path == selected.path }) {
            ListLabel(stringResource(Res.string.maps_opened_from_disk))
            MapFileRow(selected, selected = true, formatter) { onOpen(selected) }
        }
        if (editor.library.isNotEmpty()) {
            ListLabel(stringResource(Res.string.maps_saved_themes, editor.library.size))
            editor.library.forEach { theme ->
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

@Composable
private fun ListLabel(text: String) {
    Text(
        text.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 8.dp, top = 10.dp, bottom = 4.dp),
    )
}

@Composable
private fun MapFileRow(file: OfflineMapFile, selected: Boolean, formatter: DisplayFormatter, onClick: () -> Unit) {
    val highlight = HHTheme.colors.info
    Row(
        Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) highlight.container else Color.Transparent)
            .selectable(selected, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Tile(
            if (file.kind == OfflineMapKind.Vector) Icons.Outlined.Layers else Icons.Outlined.SatelliteAlt,
            if (file.kind == OfflineMapKind.Vector) HHTheme.colors.mapsTile else HHTheme.colors.updatesTile,
            size = 32.dp,
        )
        Column(Modifier.weight(1f)) {
            Text(
                file.name,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = if (selected) highlight.content else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                listOfNotNull(file.location.takeIf { it.isNotEmpty() }, file.sizeBytes.takeIf { it > 0 }?.let(formatter::size)).joinToString(" · "),
                style = CodeTextStyle.copy(fontSize = 11.sp, lineHeight = 15.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ViewportMessage(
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
