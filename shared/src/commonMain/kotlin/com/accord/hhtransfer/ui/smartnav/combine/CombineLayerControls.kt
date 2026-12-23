package com.accord.hhtransfer.ui.smartnav.combine

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Opacity
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material.icons.outlined.ZoomIn
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.accord.hhtransfer.domain.model.LayerVisibility
import com.accord.hhtransfer.domain.model.MapView
import com.accord.hhtransfer.domain.model.OfflineMapFile
import com.accord.hhtransfer.domain.model.OfflineMapInfo
import com.accord.hhtransfer.domain.model.OfflineMapKind
import com.accord.hhtransfer.domain.model.VectorFill
import com.accord.hhtransfer.presentation.common.labelRes
import com.accord.hhtransfer.presentation.maps.CombineUiState
import com.accord.hhtransfer.presentation.maps.CombineViewModel
import com.accord.hhtransfer.presentation.port.DisplayFormatter
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.combine_all_levels
import com.accord.hhtransfer.resources.combine_bottom_others_go_over
import com.accord.hhtransfer.resources.combine_drawn_but_map_above_covers
import com.accord.hhtransfer.resources.combine_drawn_here
import com.accord.hhtransfer.resources.combine_drawn_only_into_raster_maps
import com.accord.hhtransfer.resources.combine_hidden_level_covers_only_part
import com.accord.hhtransfer.resources.combine_hidden_set_start_level
import com.accord.hhtransfer.resources.combine_hidden_set_stop_level
import com.accord.hhtransfer.resources.combine_hidden_tiles_stop_level_zoom
import com.accord.hhtransfer.resources.combine_hidden_zoom_level_see
import com.accord.hhtransfer.resources.combine_just_names_icons_maps_below
import com.accord.hhtransfer.resources.combine_labels_only_2
import com.accord.hhtransfer.resources.combine_labels_only_for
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
import com.accord.hhtransfer.resources.combine_top_drawn_over_others
import com.accord.hhtransfer.resources.combine_used_every_level_has
import com.accord.hhtransfer.resources.combine_used_levels
import com.accord.hhtransfer.resources.combine_vector_2
import com.accord.hhtransfer.resources.combine_whole_map_areas_roads_names
import com.accord.hhtransfer.resources.combine_zoom_levels
import com.accord.hhtransfer.resources.combine_zoom_levels_for
import com.accord.hhtransfer.resources.combine_zoom_strip
import com.accord.hhtransfer.resources.combine_zoom_strip_viewing
import com.accord.hhtransfer.resources.combine_zoom_tiles_level_drawn_here
import com.accord.hhtransfer.resources.count_map
import com.accord.hhtransfer.ui.components.TooltipIconButton
import com.accord.hhtransfer.ui.components.describedAs
import com.accord.hhtransfer.ui.smartnav.common.TextAction
import com.accord.hhtransfer.ui.smartnav.common.countOf
import com.accord.hhtransfer.ui.theme.CodeTextStyle
import com.accord.hhtransfer.ui.theme.HHTheme
import com.accord.hhtransfer.ui.theme.cardBorder
import kotlin.math.roundToInt
import org.jetbrains.compose.resources.stringResource

/** A map in the combination: its place in the order, and buttons to move it or take it out. */
@Composable
internal fun SelectedRow(
    index: Int,
    count: Int,
    file: OfflineMapFile,
    opacity: Float,
    formatter: DisplayFormatter,
    enabled: Boolean,
    viewModel: CombineViewModel,
    info: OfflineMapInfo?,
    view: MapView?,
    visibility: LayerVisibility?,
    coveredBy: Int?,
    labelsOnly: Boolean,
    zoomRange: IntRange?,
    /** The levels its zoom slider runs over; for a vector map, the raster maps' levels unless it fills. */
    bounds: IntRange?,
    fill: VectorFill,
    /** What its zoom slider shows with no range, when that isn't [bounds]. */
    unsetLevels: IntRange?,
) {
    Surface(shape = RoundedCornerShape(10.dp), color = HHTheme.colors.info.container.copy(alpha = 0.5f), border = cardBorder()) {
        Column {
            Row(Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, top = 4.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = true, onCheckedChange = { viewModel.toggle(file) }, enabled = enabled)
                // In the colour of its outline on the map, so the two are easy to match.
                Box(Modifier.size(22.dp).background(layerColor(index), CircleShape), contentAlignment = Alignment.Center) {
                    Text("${index + 1}", style = MaterialTheme.typography.labelSmall, color = Color.White, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.width(10.dp))
                FileText(file, formatter, Modifier.weight(1f), hint = listOfNotNull(
                    if (file.kind == OfflineMapKind.Vector) stringResource(Res.string.combine_vector_2) else stringResource(Res.string.combine_raster_2),
                    when (index) {
                        0 -> stringResource(Res.string.combine_top_drawn_over_others)
                        count - 1 -> stringResource(Res.string.combine_bottom_others_go_over)
                        else -> null
                    },
                ).joinToString(" · "))
                TooltipIconButton(Icons.Outlined.ArrowUpward, stringResource(Res.string.combine_move_up_shown_over_maps), { viewModel.move(file, -1) }, enabled = enabled && index > 0)
                TooltipIconButton(Icons.Outlined.ArrowDownward, stringResource(Res.string.combine_move_down), { viewModel.move(file, 1) }, enabled = enabled && index < count - 1)
            }
            Visibility(index, info, view, visibility, coveredBy, zoomRange)
            bounds?.let { ZoomRangeControl(file, it, zoomRange, unsetLevels ?: it, enabled, viewModel) }
            if (file.kind == OfflineMapKind.Vector) {
                LabelsOnlySwitch(file, labelsOnly, enabled, viewModel)
                FillChoice(file, fill, enabled, viewModel)
            }
            // The bottom map has nothing under it to show through, so its opacity would change nothing.
            if (index < count - 1) OpacitySlider(file, opacity, enabled, viewModel)
        }
    }
}

/** The zoom the map beside the panel is at, and which tile level it draws. */
@Composable
internal fun ViewLine(view: MapView, state: CombineUiState) {
    val showing = state.selected.count { state.visibilityOf(it) == LayerVisibility.Showing }
    Text(
        stringResource(Res.string.combine_zoom_tiles_level_drawn_here, oneDecimal(view.zoom), view.tileZoom, showing, countOf(Res.plurals.count_map, state.selected.size)),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 4.dp, bottom = 2.dp),
    )
}

/**
 * Whether this map is drawn in the view, and why not: each map has its own zoom levels and area, so
 * zooming in or out brings maps in and out of sight. A strip shows its zoom levels with the current
 * one marked.
 */
@Composable
private fun Visibility(index: Int, info: OfflineMapInfo?, view: MapView?, visibility: LayerVisibility?, coveredBy: Int?, range: IntRange?) {
    Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 14.dp, bottom = 6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        val (tone, text) = when {
            info == null -> HHTheme.colors.neutral to stringResource(Res.string.combine_reading_zoom_levels)
            view == null || visibility == null -> HHTheme.colors.neutral to stringResource(Res.string.combine_zoom_levels, info.minZoom, info.maxZoom)
            visibility == LayerVisibility.OutOfView -> HHTheme.colors.neutral to stringResource(Res.string.combine_not_view_covers_somewhere_else)
            // Hidden by the levels chosen for it, or by the levels the file has.
            visibility == LayerVisibility.ZoomInToSee && range != null && range.first > info.minZoom ->
                HHTheme.colors.warning to stringResource(Res.string.combine_hidden_set_start_level, range.first)
            visibility == LayerVisibility.ZoomOutToSee && range != null && range.last < info.maxZoom ->
                HHTheme.colors.warning to stringResource(Res.string.combine_hidden_set_stop_level, range.last)
            visibility == LayerVisibility.ZoomInToSee -> HHTheme.colors.warning to stringResource(Res.string.combine_hidden_zoom_level_see, info.minZoom)
            visibility == LayerVisibility.ZoomOutToSee -> HHTheme.colors.warning to stringResource(Res.string.combine_hidden_tiles_stop_level_zoom, info.maxZoom)
            visibility == LayerVisibility.NoTilesHere -> HHTheme.colors.warning to stringResource(Res.string.combine_hidden_level_covers_only_part, view.tileZoom)
            coveredBy != null -> HHTheme.colors.info to stringResource(Res.string.combine_drawn_but_map_above_covers, coveredBy + 1)
            else -> HHTheme.colors.success to stringResource(Res.string.combine_drawn_here)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(8.dp).background(tone.content, CircleShape))
            Text(text, style = MaterialTheme.typography.bodySmall, color = tone.content, maxLines = 2)
        }
        if (info != null) ZoomStrip(info.minZoom..info.maxZoom, range ?: (info.minZoom..info.maxZoom), view, layerColor(index))
    }
}

/**
 * Zoom levels 0 to 22 as a track: the levels the map [has] faintly in its colour, the levels it is
 * [used] at solidly, and a tick at the view's level.
 */
@Composable
private fun ZoomStrip(has: IntRange, used: IntRange, view: MapView?, color: Color) {
    val track = MaterialTheme.colorScheme.surfaceContainerHighest
    val tick = MaterialTheme.colorScheme.onSurface
    val shown = maxOf(has.first, used.first)..minOf(has.last, used.last)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text("${shown.first}", style = CodeTextStyle.copy(fontSize = 10.sp, lineHeight = 12.sp), color = MaterialTheme.colorScheme.onSurfaceVariant)
        Canvas(
            Modifier.weight(1f).height(12.dp).describedAs(
                if (view == null) stringResource(Res.string.combine_zoom_strip, shown.first, shown.last, has.first, has.last)
                else stringResource(Res.string.combine_zoom_strip_viewing, shown.first, shown.last, has.first, has.last, view.tileZoom),
            ),
        ) {
            fun x(level: Float) = size.width * (level / MAX_LEVEL).coerceIn(0f, 1f)
            val bar = 6.dp.toPx()
            val top = (size.height - bar) / 2
            drawRoundRect(track, Offset(0f, top), Size(size.width, bar), CornerRadius(bar / 2))
            val hasFrom = x(has.first.toFloat())
            drawRoundRect(color.copy(alpha = 0.3f), Offset(hasFrom, top), Size((x(has.last + 1f) - hasFrom).coerceAtLeast(bar), bar), CornerRadius(bar / 2))
            if (!shown.isEmpty()) {
                val from = x(shown.first.toFloat())
                drawRoundRect(color, Offset(from, top), Size((x(shown.last + 1f) - from).coerceAtLeast(bar), bar), CornerRadius(bar / 2))
            }
            view?.let {
                val at = x(it.tileZoom + 0.5f)
                drawLine(tick, Offset(at, 0f), Offset(at, size.height), strokeWidth = 2.dp.toPx())
            }
        }
        Text("${shown.last}", style = CodeTextStyle.copy(fontSize = 10.sp, lineHeight = 12.sp), color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/**
 * Chooses the zoom levels a map is used at, within [all]: a raster map's own levels, or for a vector
 * map the raster maps' levels, since it is only ever drawn there. Set on letting go, so the preview
 * redraws once.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ZoomRangeControl(
    file: OfflineMapFile,
    all: IntRange,
    range: IntRange?,
    /** What no range means: every level it has, or for a filling vector map, the raster maps' levels. */
    unset: IntRange,
    enabled: Boolean,
    viewModel: CombineViewModel,
) {
    if (all.first >= all.last) return
    // A range set before the raster maps' levels changed is shown within them.
    val current = range?.let { maxOf(it.first, all.first)..minOf(it.last, all.last) }?.takeIf { !it.isEmpty() } ?: unset
    var value by remember(file.path, current) { mutableStateOf(current.first.toFloat()..current.last.toFloat()) }
    val chosen = value.start.roundToInt()..value.endInclusive.roundToInt()
    Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 14.dp, bottom = 2.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.ZoomIn, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                when {
                    range == null && chosen == unset && unset != all -> stringResource(Res.string.combine_raster_maps_levels_move_handle, unset.first, unset.last)
                    chosen == all -> stringResource(Res.string.combine_used_every_level_has, all.first, all.last)
                    else -> stringResource(Res.string.combine_used_levels, chosen.first, chosen.last)
                },
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.weight(1f),
            )
            if (range != null) TextAction(stringResource(Res.string.combine_all_levels), { viewModel.setZoomRange(file, null) }, enabled = enabled)
        }
        RangeSlider(
            value = value,
            onValueChange = { value = it },
            onValueChangeFinished = { viewModel.setZoomRange(file, value.start.roundToInt()..value.endInclusive.roundToInt()) },
            valueRange = all.first.toFloat()..all.last.toFloat(),
            steps = (all.last - all.first - 1).coerceAtLeast(0),
            enabled = enabled,
            modifier = Modifier.describedAs(stringResource(Res.string.combine_zoom_levels_for, file.name)),
        )
    }
}

private const val MAX_LEVEL = 23f

/** The colour each map's number and outline share, by its place in the list. */
internal fun layerColor(index: Int): Color = LAYER_COLORS[index % LAYER_COLORS.size]

private val LAYER_COLORS = listOf(
    Color(0xFF1E88E5), Color(0xFFE53935), Color(0xFF43A047), Color(0xFFFB8C00),
    Color(0xFF8E24AA), Color(0xFF00897B), Color(0xFFD81B60), Color(0xFF6D4C41),
)

internal fun oneDecimal(value: Double): String = ((value * 10).roundToInt() / 10.0).toString()

/**
 * A vector map in full (its areas, roads and labels, covering what is below at full opacity) or as
 * names and icons only, over the maps below.
 */
@Composable
private fun LabelsOnlySwitch(file: OfflineMapFile, labelsOnly: Boolean, enabled: Boolean, viewModel: CombineViewModel) {
    Row(
        Modifier.fillMaxWidth().padding(start = 16.dp, end = 14.dp, bottom = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Outlined.TextFields, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Column(Modifier.weight(1f)) {
            Text(stringResource(Res.string.combine_labels_only_2), style = MaterialTheme.typography.bodySmall)
            Text(
                if (labelsOnly) stringResource(Res.string.combine_just_names_icons_maps_below) else stringResource(Res.string.combine_whole_map_areas_roads_names),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(
            checked = labelsOnly,
            onCheckedChange = { viewModel.setLabelsOnly(file, it) },
            enabled = enabled,
            modifier = Modifier.describedAs(stringResource(Res.string.combine_labels_only_for, file.name)),
        )
    }
}

/**
 * Whether a vector map draws tiles of its own at its levels that no raster map has (say, 0 to 10, with
 * a raster map from 11), and over which area. Filling lets its zoom slider reach any level.
 */
@Composable
private fun FillChoice(file: OfflineMapFile, fill: VectorFill, enabled: Boolean, viewModel: CombineViewModel) {
    Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 14.dp, bottom = 4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(stringResource(Res.string.combine_levels_without_raster_tiles), style = MaterialTheme.typography.bodySmall)
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            VectorFill.entries.forEachIndexed { index, entry ->
                SegmentedButton(
                    selected = fill == entry,
                    onClick = { viewModel.setFill(file, entry) },
                    enabled = enabled,
                    shape = SegmentedButtonDefaults.itemShape(index, VectorFill.entries.size),
                    modifier = Modifier.height(32.dp),
                ) { Text(stringResource(entry.labelRes), style = MaterialTheme.typography.labelSmall, maxLines = 1) }
            }
        }
        Text(
            when (fill) {
                VectorFill.None -> stringResource(Res.string.combine_drawn_only_into_raster_maps)
                VectorFill.RasterArea -> stringResource(Res.string.combine_shows_alone_levels_raster_maps)
                VectorFill.VectorArea -> stringResource(Res.string.combine_shows_alone_levels_raster_maps_2)
            },
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** How much of the maps below show through this one. Set on letting go, so the preview redraws once. */
@Composable
private fun OpacitySlider(file: OfflineMapFile, opacity: Float, enabled: Boolean, viewModel: CombineViewModel) {
    var value by remember(file.path, opacity) { mutableFloatStateOf(opacity) }
    Row(
        Modifier.fillMaxWidth().padding(start = 16.dp, end = 14.dp, bottom = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Outlined.Opacity, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(stringResource(Res.string.combine_opacity_2), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Slider(
            value = value,
            onValueChange = { value = it },
            onValueChangeFinished = { viewModel.setOpacity(file, value) },
            valueRange = 0f..1f,
            steps = 19,
            enabled = enabled,
            modifier = Modifier.weight(1f).describedAs(stringResource(Res.string.combine_opacity_of, file.name)),
        )
        Text("${(value * 100).roundToInt()}%", style = CodeTextStyle.copy(fontSize = 12.sp, lineHeight = 16.sp), modifier = Modifier.width(40.dp))
    }
}
