package com.accord.hhtransfer.ui.smartnav.combine

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Crop
import androidx.compose.material.icons.outlined.CropFree
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.accord.hhtransfer.domain.model.CombineProgress
import com.accord.hhtransfer.domain.model.GeoBounds
import com.accord.hhtransfer.domain.model.OfflineMapInfo
import com.accord.hhtransfer.domain.model.OfflineMapKind
import com.accord.hhtransfer.domain.model.TileResolution
import com.accord.hhtransfer.domain.model.VectorFill
import com.accord.hhtransfer.domain.model.cropFrom
import com.accord.hhtransfer.domain.model.intersect
import com.accord.hhtransfer.domain.model.sizeKm
import com.accord.hhtransfer.presentation.common.asString
import com.accord.hhtransfer.presentation.common.labelRes
import com.accord.hhtransfer.presentation.common.toUiText
import com.accord.hhtransfer.presentation.maps.CombineUiState
import com.accord.hhtransfer.presentation.maps.CombineViewModel
import com.accord.hhtransfer.presentation.maps.timeTaken
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.combine_about_km_only_tiles_touching
import com.accord.hhtransfer.resources.combine_about_left
import com.accord.hhtransfer.resources.combine_all_maps_area_saved
import com.accord.hhtransfer.resources.combine_apply
import com.accord.hhtransfer.resources.combine_area_outside_maps_nothing_would
import com.accord.hhtransfer.resources.combine_area_save
import com.accord.hhtransfer.resources.combine_combined_map_2
import com.accord.hhtransfer.resources.combine_drag_rectangle_map_over_part
import com.accord.hhtransfer.resources.combine_draw_map
import com.accord.hhtransfer.resources.combine_duration_hours
import com.accord.hhtransfer.resources.combine_duration_minutes
import com.accord.hhtransfer.resources.combine_duration_under_minute
import com.accord.hhtransfer.resources.combine_east
import com.accord.hhtransfer.resources.combine_filling_makes_tiles_past_warning
import com.accord.hhtransfer.resources.combine_json_lets_handhelds_zoom_from
import com.accord.hhtransfer.resources.combine_maps_cover
import com.accord.hhtransfer.resources.combine_north
import com.accord.hhtransfer.resources.combine_north_south
import com.accord.hhtransfer.resources.combine_not_applied_yet
import com.accord.hhtransfer.resources.combine_only_where_raster_maps_have
import com.accord.hhtransfer.resources.combine_opening_preview
import com.accord.hhtransfer.resources.combine_save_all
import com.accord.hhtransfer.resources.combine_saving
import com.accord.hhtransfer.resources.combine_saving_draws_into_tiles_px
import com.accord.hhtransfer.resources.combine_sharp_text_lines_handhelds_screens
import com.accord.hhtransfer.resources.combine_smaller_files_quicker_saves_but
import com.accord.hhtransfer.resources.combine_south
import com.accord.hhtransfer.resources.combine_starting
import com.accord.hhtransfer.resources.combine_stop_drawing
import com.accord.hhtransfer.resources.combine_thats_large_job_fewer_smaller
import com.accord.hhtransfer.resources.combine_tile_resolution
import com.accord.hhtransfer.resources.combine_use_view
import com.accord.hhtransfer.resources.combine_west
import com.accord.hhtransfer.resources.combine_west_east
import com.accord.hhtransfer.resources.combine_will_saved
import com.accord.hhtransfer.resources.combine_working_out_size
import com.accord.hhtransfer.resources.combine_zoom_levels_2
import com.accord.hhtransfer.resources.count_map
import com.accord.hhtransfer.ui.smartnav.common.InfoCallout
import com.accord.hhtransfer.ui.smartnav.common.Muted
import com.accord.hhtransfer.ui.smartnav.common.SecondaryButton
import com.accord.hhtransfer.ui.smartnav.common.TextAction
import com.accord.hhtransfer.ui.smartnav.common.Tile
import com.accord.hhtransfer.ui.smartnav.common.countOf
import com.accord.hhtransfer.ui.smartnav.generation.NumberField
import com.accord.hhtransfer.ui.smartnav.map.formatLatitude
import com.accord.hhtransfer.ui.smartnav.map.formatLongitude
import com.accord.hhtransfer.ui.theme.CodeTextStyle
import com.accord.hhtransfer.ui.theme.HHTheme
import com.accord.hhtransfer.ui.theme.cardBorder
import kotlin.math.round
import kotlin.time.TimeMark
import kotlin.time.TimeSource
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource

/**
 * How long the save has run, moving on every second, and once tiles are being drawn, about how long
 * is left at the speed so far.
 */
@Composable
internal fun saveTimeText(started: TimeMark?, blending: CombineProgress.Blending?, stage: String): String {
    // Each stage is timed from its own start, so copying's pace doesn't skew drawing's.
    val stageStarted = remember(started, stage) { TimeSource.Monotonic.markNow() }
    var tick by remember { mutableStateOf(0) }
    LaunchedEffect(started) {
        while (started != null) {
            delay(1_000)
            tick++
        }
    }
    if (started == null) return stringResource(Res.string.combine_starting)
    val elapsed = remember(tick, started) { started.elapsedNow().inWholeSeconds }
    val inStage = remember(tick, stageStarted) { stageStarted.elapsedNow().inWholeSeconds }
    val left = blending?.takeIf { it.done > 0 && it.total > it.done && inStage >= 5 }?.let { inStage * (it.total - it.done) / it.done }
    val leftText = left?.let { timeTaken(it).asString() }
    return stringResource(Res.string.combine_saving, timeTaken(elapsed).asString()) + (leftText?.let { " · " + stringResource(Res.string.combine_about_left, stage, it) } ?: "")
}

/** A size in bytes as gigabytes, or megabytes when under one. */
internal fun gigabytes(bytes: Long): String =
    if (bytes >= 1_000_000_000L) "${(bytes + 500_000_000L) / 1_000_000_000L} GB" else "${(bytes + 500_000L) / 1_000_000L} MB"

/**
 * What saving will take: vector maps are drawn into each tile, which is far slower than copying.
 * A large job says so before it is started.
 */
@Composable
internal fun EstimateCard(state: CombineUiState) {
    val estimate = state.estimate
    val large = estimate != null && estimate.tiles > LARGE_JOB_TILES
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (large) HHTheme.colors.warning.container else MaterialTheme.colorScheme.surfaceContainerLow,
        border = cardBorder(),
    ) {
        Row(Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(Icons.Outlined.Schedule, contentDescription = null, modifier = Modifier.size(18.dp), tint = if (large) HHTheme.colors.warning.content else MaterialTheme.colorScheme.secondary)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                if (estimate == null) {
                    Text(stringResource(Res.string.combine_working_out_size), style = MaterialTheme.typography.bodySmall)
                } else {
                    val vectors = state.selected.filter { it.kind == OfflineMapKind.Vector }.joinToString(", ") { it.name }
                    Text(
                        stringResource(Res.string.combine_saving_draws_into_tiles_px, vectors, "%,d".format(estimate.tiles), state.tileSize, duration(estimate.seconds)),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        when {
                            estimate.isOverLimit ->
                                stringResource(Res.string.combine_filling_makes_tiles_past_warning, "%,d".format(estimate.filledTiles), "%,d".format(VectorFill.MAX_TILES), gigabytes(estimate.approxBytes(state.tileSize)))
                            large -> stringResource(Res.string.combine_thats_large_job_fewer_smaller)
                            else -> stringResource(Res.string.combine_only_where_raster_maps_have)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (estimate.isOverLimit) HHTheme.colors.warning.content else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

/**
 * How big the saved tiles are. The handhelds' dense screens stretch a 256-pixel tile, which blurs the
 * vector map's text; 512 pixels keeps it sharp, at the cost of a larger file and a longer save.
 */
@Composable
internal fun ResolutionChoice(resolution: TileResolution, enabled: Boolean, onChoose: (TileResolution) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(stringResource(Res.string.combine_tile_resolution), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            TileResolution.entries.forEachIndexed { index, entry ->
                SegmentedButton(
                    selected = resolution == entry,
                    onClick = { onChoose(entry) },
                    enabled = enabled,
                    shape = SegmentedButtonDefaults.itemShape(index, TileResolution.entries.size),
                    modifier = Modifier.height(36.dp),
                ) { Text(stringResource(entry.labelRes), style = MaterialTheme.typography.labelLarge, maxLines = 1) }
            }
        }
        Text(
            when (resolution) {
                TileResolution.High -> stringResource(Res.string.combine_sharp_text_lines_handhelds_screens)
                TileResolution.Standard -> stringResource(Res.string.combine_smaller_files_quicker_saves_but)
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/**
 * The part of the maps to save: drawn on the map, taken from the view, or typed in degrees, with the
 * maps' own area beside it for reference.
 */
@Composable
internal fun CropSection(state: CombineUiState, viewModel: CombineViewModel) {
    val crop = state.crop
    // What is typed, until it is applied; set again when the area changes another way.
    var north by remember(crop) { mutableStateOf(crop?.north?.let(::degrees).orEmpty()) }
    var south by remember(crop) { mutableStateOf(crop?.south?.let(::degrees).orEmpty()) }
    var west by remember(crop) { mutableStateOf(crop?.west?.let(::degrees).orEmpty()) }
    var east by remember(crop) { mutableStateOf(crop?.east?.let(::degrees).orEmpty()) }
    val typed = listOf(north, south, west, east)
    val changed = typed != listOf(crop?.north, crop?.south, crop?.west, crop?.east).map { it?.let(::degrees).orEmpty() }
    val parsed = if (typed.all { it.isBlank() }) null else cropFrom(north, south, west, east)
    val mapsArea = union(state.selected.mapNotNull { state.coverage[it.path]?.bounds })
    val busy = state.isSaving

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(Res.string.combine_area_save), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            if (crop != null) TextAction(stringResource(Res.string.combine_save_all), { viewModel.setCrop(null) }, enabled = !busy)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (state.drawingCrop) {
                SecondaryButton(stringResource(Res.string.combine_stop_drawing), { viewModel.drawCrop(false) }, icon = Icons.Outlined.Close, modifier = Modifier.weight(1f))
            } else {
                SecondaryButton(stringResource(Res.string.combine_draw_map), { viewModel.drawCrop(true) }, enabled = !busy, icon = Icons.Outlined.Crop, modifier = Modifier.weight(1f))
            }
            SecondaryButton(stringResource(Res.string.combine_use_view), viewModel::cropToView, enabled = !busy && state.view != null, icon = Icons.Outlined.CropFree, modifier = Modifier.weight(1f))
        }
        if (state.drawingCrop) InfoCallout(stringResource(Res.string.combine_drag_rectangle_map_over_part), tone = HHTheme.colors.info)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NumberField(stringResource(Res.string.combine_north), north, Modifier.weight(1f)) { north = it }
            NumberField(stringResource(Res.string.combine_south), south, Modifier.weight(1f)) { south = it }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NumberField(stringResource(Res.string.combine_west), west, Modifier.weight(1f)) { west = it }
            NumberField(stringResource(Res.string.combine_east), east, Modifier.weight(1f)) { east = it }
        }
        if (changed && parsed != null) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    parsed.exceptionOrNull()?.toUiText()?.asString() ?: stringResource(Res.string.combine_not_applied_yet),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (parsed.isFailure) HHTheme.colors.danger.content else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                TextAction(stringResource(Res.string.combine_apply), { parsed.getOrNull()?.let(viewModel::setCrop) }, enabled = parsed.isSuccess && !busy)
            }
        }
        val outside = crop != null && mapsArea != null && crop.intersect(mapsArea) == null
        Muted(
            when {
                crop == null -> stringResource(Res.string.combine_all_maps_area_saved)
                outside -> stringResource(Res.string.combine_area_outside_maps_nothing_would)
                else -> {
                    val (width, height) = crop.sizeKm()
                    stringResource(Res.string.combine_about_km_only_tiles_touching, oneDecimal(width), oneDecimal(height))
                }
            },
        )
        mapsArea?.let { Muted(stringResource(Res.string.combine_maps_cover, formatLatitude(it.south), formatLatitude(it.north), formatLongitude(it.west), formatLongitude(it.east))) }
    }
}

/** Degrees to five places (about a metre), as typed. */
private fun degrees(value: Double): String = (round(value * 100_000) / 100_000).toString()

private fun union(bounds: List<GeoBounds>): GeoBounds? = bounds.reduceOrNull { a, b ->
    GeoBounds(minOf(a.south, b.south), minOf(a.west, b.west), maxOf(a.north, b.north), maxOf(a.east, b.east))
}

/**
 * Each map's settings, top first, as they will be saved and recorded in the map, with a warning when a
 * vector map is left out of some of the raster maps' levels.
 */
@Composable
internal fun SaveSummary(state: CombineUiState) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(stringResource(Res.string.combine_will_saved), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        state.summary.forEachIndexed { index, line ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(16.dp).background(layerColor(index), CircleShape), contentAlignment = Alignment.Center) {
                    Text("${index + 1}", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = Color.White, fontWeight = FontWeight.Bold)
                }
                Text(line.asString(), style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
        state.gapWarning?.let { InfoCallout(it.asString(), tone = HHTheme.colors.warning, icon = Icons.Outlined.WarningAmber) }
    }
}

private const val LARGE_JOB_TILES = 20_000L

@Composable
internal fun duration(seconds: Long): String = when {
    seconds < 60 -> stringResource(Res.string.combine_duration_under_minute)
    seconds < 3600 -> stringResource(Res.string.combine_duration_minutes, (seconds + 30) / 60)
    else -> stringResource(Res.string.combine_duration_hours, "%.1f".format(seconds / 3600.0))
}

/** What the combined map will cover, from the preview once it has opened. */
@Composable
internal fun Summary(state: CombineUiState, preview: OfflineMapInfo?) {
    Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceContainerLow, border = cardBorder()) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(stringResource(Res.string.combine_combined_map_2), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            if (preview == null) {
                Muted(stringResource(Res.string.combine_opening_preview))
            } else {
                SummaryLine(stringResource(Res.string.combine_zoom_levels_2), "${preview.minZoom} to ${preview.maxZoom}")
                preview.bounds?.let {
                    SummaryLine(stringResource(Res.string.combine_north_south), "${formatLatitude(it.north)}\n${formatLatitude(it.south)}")
                    SummaryLine(stringResource(Res.string.combine_west_east), "${formatLongitude(it.west)}\n${formatLongitude(it.east)}")
                }
            }
            Muted(stringResource(Res.string.combine_json_lets_handhelds_zoom_from, countOf(Res.plurals.count_map, state.selected.size)))
        }
    }
}

@Composable
private fun SummaryLine(label: String, value: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(96.dp))
        Text(value, style = CodeTextStyle.copy(fontSize = 12.sp, lineHeight = 17.sp), modifier = Modifier.weight(1f))
    }
}
