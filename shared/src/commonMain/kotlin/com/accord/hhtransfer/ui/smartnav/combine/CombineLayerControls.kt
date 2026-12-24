package com.accord.hhtransfer.ui.smartnav.combine

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.accord.hhtransfer.domain.model.LayerVisibility
import com.accord.hhtransfer.domain.model.MapView
import com.accord.hhtransfer.domain.model.OfflineMapFile
import com.accord.hhtransfer.domain.model.OfflineMapInfo
import com.accord.hhtransfer.domain.model.OfflineMapKind
import com.accord.hhtransfer.domain.model.VectorFill
import com.accord.hhtransfer.presentation.common.labelRes
import com.accord.hhtransfer.presentation.maps.CombineViewModel
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.combine_all_levels
import com.accord.hhtransfer.resources.combine_drag_to_reorder
import com.accord.hhtransfer.resources.combine_drawn_but_map_above_covers
import com.accord.hhtransfer.resources.combine_drawn_here
import com.accord.hhtransfer.resources.combine_drawn_only_into_raster_maps
import com.accord.hhtransfer.resources.combine_hidden_level_covers_only_part
import com.accord.hhtransfer.resources.combine_hidden_set_start_level
import com.accord.hhtransfer.resources.combine_hidden_set_stop_level
import com.accord.hhtransfer.resources.combine_hidden_tiles_stop_level_zoom
import com.accord.hhtransfer.resources.combine_hidden_zoom_level_see
import com.accord.hhtransfer.resources.combine_in_full
import com.accord.hhtransfer.resources.combine_just_names_icons_maps_below
import com.accord.hhtransfer.resources.combine_labels_only_2
import com.accord.hhtransfer.resources.combine_levels_without_raster_tiles
import com.accord.hhtransfer.resources.combine_move_down
import com.accord.hhtransfer.resources.combine_move_up_shown_over_maps
import com.accord.hhtransfer.resources.combine_not_view_covers_somewhere_else
import com.accord.hhtransfer.resources.combine_opacity_2
import com.accord.hhtransfer.resources.combine_opacity_of
import com.accord.hhtransfer.resources.combine_raster_2
import com.accord.hhtransfer.resources.combine_raster_maps_levels_move_handle
import com.accord.hhtransfer.resources.combine_reading_zoom_levels
import com.accord.hhtransfer.resources.combine_shows_alone_levels_raster_maps
import com.accord.hhtransfer.resources.combine_shows_alone_levels_raster_maps_2
import com.accord.hhtransfer.resources.combine_take_out
import com.accord.hhtransfer.resources.combine_used_every_level_has
import com.accord.hhtransfer.resources.combine_used_levels
import com.accord.hhtransfer.resources.combine_vector_2
import com.accord.hhtransfer.resources.combine_whole_map_areas_roads_names
import com.accord.hhtransfer.resources.combine_zoom_levels
import com.accord.hhtransfer.resources.combine_zoom_levels_for
import com.accord.hhtransfer.ui.smartnav.common.FlatSlider
import com.accord.hhtransfer.ui.smartnav.common.GreyPill
import com.accord.hhtransfer.ui.smartnav.common.HelpText
import com.accord.hhtransfer.ui.smartnav.common.PillToggle
import com.accord.hhtransfer.ui.smartnav.common.SquareButton
import com.accord.hhtransfer.ui.smartnav.common.StatusLine
import com.accord.hhtransfer.ui.smartnav.common.ZoomLevelStrip
import com.accord.hhtransfer.ui.smartnav.maps.MapsIcons
import com.accord.hhtransfer.ui.theme.HHTheme
import kotlin.math.roundToInt
import org.jetbrains.compose.resources.stringResource

/**
 * A map in the combination, as the design's card: the grip (drag to reorder) and its number in its
 * outline's colour; its name, type, and buttons to move it or take it out; then its opacity, labels
 * only or in full (a vector map), the zoom levels it is used at, filling (a vector map), and whether
 * it is drawn in the view. The top map's card is lit, as it is drawn over the others.
 */
@Composable
internal fun SelectedRow(
    index: Int,
    count: Int,
    file: OfflineMapFile,
    opacity: Float,
    enabled: Boolean,
    viewModel: CombineViewModel,
    info: OfflineMapInfo?,
    view: MapView?,
    visibility: LayerVisibility?,
    coveredBy: Int?,
    labelsOnly: Boolean,
    zoomRange: IntRange?,
    /** The levels its zoom handles run over; for a vector map, the raster maps' levels unless it fills. */
    bounds: IntRange?,
    fill: VectorFill,
    /** What its zoom strip shows with no range, when that isn't [bounds]. */
    unsetLevels: IntRange?,
) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(14.dp)
    val top = index == 0
    val vector = file.kind == OfflineMapKind.Vector
    Row(
        Modifier.fillMaxWidth()
            .then(if (top) Modifier.border(3.dp, colors.primary.copy(alpha = 0.08f), RoundedCornerShape(17.dp)).padding(3.dp) else Modifier)
            .background(colors.surfaceContainerLowest, shape)
            .border(1.dp, if (top) colors.primary.copy(alpha = 0.3f) else colors.outlineVariant, shape)
            .padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column(Modifier.padding(top = 2.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            ReorderGrip(enabled, canUp = index > 0, canDown = index < count - 1) { by -> viewModel.move(file, by) }
            Box(Modifier.size(22.dp).background(layerColor(index), RoundedCornerShape(6.dp)), contentAlignment = Alignment.Center) {
                Text("${index + 1}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
            }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    file.name,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                GreyPill(if (vector) stringResource(Res.string.combine_vector_2) else stringResource(Res.string.combine_raster_2))
                if (index > 0) SquareButton(Icons.Outlined.ExpandLess, stringResource(Res.string.combine_move_up_shown_over_maps), { viewModel.move(file, -1) }, enabled)
                if (index < count - 1) SquareButton(Icons.Outlined.ExpandMore, stringResource(Res.string.combine_move_down), { viewModel.move(file, 1) }, enabled)
                SquareButton(Icons.Outlined.Close, stringResource(Res.string.combine_take_out, file.name), { viewModel.toggle(file) }, enabled)
            }
            // The bottom map has nothing under it to show through, and labels alone are drawn as they are.
            if (index < count - 1 && !(vector && labelsOnly)) OpacityRow(file, opacity, enabled, viewModel)
            if (vector) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    PillToggle(
                        listOf(true to stringResource(Res.string.combine_labels_only_2), false to stringResource(Res.string.combine_in_full)),
                        selected = labelsOnly,
                        onSelect = { viewModel.setLabelsOnly(file, it) },
                        enabled = enabled,
                        fontSize = 12.sp,
                    )
                    Text(
                        if (labelsOnly) stringResource(Res.string.combine_just_names_icons_maps_below) else stringResource(Res.string.combine_whole_map_areas_roads_names),
                        fontSize = 12.sp,
                        color = colors.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            ZoomLevels(file, info, view, zoomRange, bounds, unsetLevels ?: bounds, striped = vector, enabled, viewModel)
            if (vector) FillChoice(file, fill, enabled, viewModel)
            Visibility(info, view, visibility, coveredBy, zoomRange)
        }
    }
}

/**
 * The six dots: a drag up or down moves the map a place for every card's height dragged. Move up and
 * Move down beside the name do the same from the keyboard.
 */
@Composable
private fun ReorderGrip(enabled: Boolean, canUp: Boolean, canDown: Boolean, onMove: (Int) -> Unit) {
    val step = with(LocalDensity.current) { 90.dp.toPx() }
    val move by rememberUpdatedState(onMove)
    val up by rememberUpdatedState(canUp)
    val down by rememberUpdatedState(canDown)
    var dragged by remember { mutableFloatStateOf(0f) }
    val label = stringResource(Res.string.combine_drag_to_reorder)
    Icon(
        MapsIcons.Grip,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.outline,
        modifier = Modifier.size(16.dp).semantics { contentDescription = label }
            .then(
                if (!enabled) Modifier else Modifier.pointerHoverIcon(PointerIcon.Hand).pointerInput(Unit) {
                    detectVerticalDragGestures(onDragEnd = { dragged = 0f }, onDragCancel = { dragged = 0f }) { change, dy ->
                        change.consume()
                        dragged += dy
                        when {
                            dragged >= step && down -> { move(1); dragged -= step }
                            dragged <= -step && up -> { move(-1); dragged += step }
                        }
                    }
                },
            ),
    )
}

/** Opacity, its slider, and the value. Set on letting go, so the preview redraws once. */
@Composable
private fun OpacityRow(file: OfflineMapFile, opacity: Float, enabled: Boolean, viewModel: CombineViewModel) {
    var value by remember(file.path, opacity) { mutableFloatStateOf(opacity) }
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(stringResource(Res.string.combine_opacity_2), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(54.dp))
        FlatSlider(
            value,
            onChange = { value = it },
            onChangeFinished = { viewModel.setOpacity(file, value) },
            label = stringResource(Res.string.combine_opacity_of, file.name),
            modifier = Modifier.weight(1f),
            enabled = enabled,
        )
        Text("${(value * 100).roundToInt()}%", fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(36.dp), textAlign = androidx.compose.ui.text.style.TextAlign.End)
    }
}

/**
 * The zoom levels a map is used at: what they are, then the strip with a handle at each end to drag,
 * within [limits]: a raster map's own levels, or for a vector map the raster maps' levels, since it is
 * only ever drawn there (striped, as its other levels can be filled). Set on letting go.
 */
@Composable
private fun ZoomLevels(
    file: OfflineMapFile,
    info: OfflineMapInfo?,
    view: MapView?,
    range: IntRange?,
    limits: IntRange?,
    /** What no range means: every level it has, or for a filling vector map, the raster maps' levels. */
    unset: IntRange?,
    striped: Boolean,
    enabled: Boolean,
    viewModel: CombineViewModel,
) {
    if (info == null) return
    val has = info.minZoom..info.maxZoom
    val all = limits ?: has
    // A range set before the raster maps' levels changed is shown within them.
    val current = range?.let { maxOf(it.first, all.first)..minOf(it.last, all.last) }?.takeIf { !it.isEmpty() } ?: unset ?: all
    var chosen by remember(file.path, current) { mutableStateOf(current) }
    val colors = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                when {
                    range == null && chosen == unset && unset != all -> stringResource(Res.string.combine_raster_maps_levels_move_handle, unset.first, unset.last)
                    chosen == all -> stringResource(Res.string.combine_used_every_level_has, all.first, all.last)
                    else -> stringResource(Res.string.combine_used_levels, chosen.first, chosen.last)
                },
                fontSize = 12.sp,
                color = colors.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            if (range != null && enabled) {
                Text(
                    stringResource(Res.string.combine_all_levels),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.primary,
                    modifier = Modifier.clip(RoundedCornerShape(6.dp)).clickable(role = Role.Button) { viewModel.setZoomRange(file, null) }.padding(horizontal = 4.dp),
                )
            }
        }
        ZoomLevelStrip(
            has = if (striped) has else all,
            used = chosen,
            viewing = view?.tileZoom,
            label = stringResource(Res.string.combine_zoom_levels_for, file.name),
            striped = striped,
            limits = all,
            onChange = if (enabled && all.first < all.last) { r -> chosen = r } else null,
            onChangeFinished = { viewModel.setZoomRange(file, chosen) },
        )
    }
}

/**
 * Levels without raster tiles: whether a vector map draws tiles of its own at levels no raster map has
 * (say, 0 to 10, with a raster map from 11), and over which area. A small menu, each choice explained.
 */
@Composable
private fun FillChoice(file: OfflineMapFile, fill: VectorFill, enabled: Boolean, viewModel: CombineViewModel) {
    var open by remember { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(stringResource(Res.string.combine_levels_without_raster_tiles), fontSize = 12.sp, color = colors.onSurfaceVariant, modifier = Modifier.weight(1f))
        Box {
            Row(
                Modifier.height(30.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .border(1.dp, colors.surfaceContainerHighest, RoundedCornerShape(8.dp))
                    .clickable(enabled = enabled, role = Role.DropdownList) { open = true }
                    .padding(horizontal = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(stringResource(fill.labelRes), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Icon(Icons.Outlined.ExpandMore, contentDescription = null, modifier = Modifier.size(12.dp))
            }
            DropdownMenu(open, onDismissRequest = { open = false }) {
                VectorFill.entries.forEach { entry ->
                    DropdownMenuItem(
                        text = {
                            Column(Modifier.width(300.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(stringResource(entry.labelRes), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                HelpText(fillDetail(entry))
                            }
                        },
                        onClick = { open = false; viewModel.setFill(file, entry) },
                    )
                }
            }
        }
    }
}

@Composable
private fun fillDetail(fill: VectorFill): String = when (fill) {
    VectorFill.None -> stringResource(Res.string.combine_drawn_only_into_raster_maps)
    VectorFill.RasterArea -> stringResource(Res.string.combine_shows_alone_levels_raster_maps)
    VectorFill.VectorArea -> stringResource(Res.string.combine_shows_alone_levels_raster_maps_2)
}

/**
 * Whether this map is drawn in the view, and why not: each map has its own zoom levels and area, so
 * zooming in or out brings maps in and out of sight. In the accent while drawn, amber while not.
 */
@Composable
private fun Visibility(info: OfflineMapInfo?, view: MapView?, visibility: LayerVisibility?, coveredBy: Int?, range: IntRange?) {
    val colors = MaterialTheme.colorScheme
    val amber = HHTheme.colors.warning.content
    val (color, text) = when {
        info == null -> colors.onSurfaceVariant to stringResource(Res.string.combine_reading_zoom_levels)
        view == null || visibility == null -> colors.onSurfaceVariant to stringResource(Res.string.combine_zoom_levels, info.minZoom, info.maxZoom)
        visibility == LayerVisibility.OutOfView -> colors.onSurfaceVariant to stringResource(Res.string.combine_not_view_covers_somewhere_else)
        // Hidden by the levels chosen for it, or by the levels the file has.
        visibility == LayerVisibility.ZoomInToSee && range != null && range.first > info.minZoom -> amber to stringResource(Res.string.combine_hidden_set_start_level, range.first)
        visibility == LayerVisibility.ZoomOutToSee && range != null && range.last < info.maxZoom -> amber to stringResource(Res.string.combine_hidden_set_stop_level, range.last)
        visibility == LayerVisibility.ZoomInToSee -> amber to stringResource(Res.string.combine_hidden_zoom_level_see, info.minZoom)
        visibility == LayerVisibility.ZoomOutToSee -> amber to stringResource(Res.string.combine_hidden_tiles_stop_level_zoom, info.maxZoom)
        visibility == LayerVisibility.NoTilesHere -> amber to stringResource(Res.string.combine_hidden_level_covers_only_part, view.tileZoom)
        coveredBy != null -> amber to stringResource(Res.string.combine_drawn_but_map_above_covers, coveredBy + 1)
        else -> colors.primary to stringResource(Res.string.combine_drawn_here)
    }
    StatusLine(text, color)
}

/** The colour each map's number and outline share, by its place in the list: the design's, then more. */
internal fun layerColor(index: Int): Color = LAYER_COLORS[index % LAYER_COLORS.size]

private val LAYER_COLORS = listOf(
    Color(0xFF0E7C6B), Color(0xFF3B82A0), Color(0xFFB5651D), Color(0xFF7A4FA0),
    Color(0xFFA23B5E), Color(0xFF4F7A2B), Color(0xFF2F5D9E), Color(0xFF8A6A1F),
)

internal fun oneDecimal(value: Double): String = ((value * 10).roundToInt() / 10.0).toString()
