package com.accord.hhtransfer.ui.smartnav.combine

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.accord.hhtransfer.domain.model.CombineProgress
import com.accord.hhtransfer.domain.model.GeoBounds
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
import com.accord.hhtransfer.resources.combine_draw_map
import com.accord.hhtransfer.resources.combine_duration_hours
import com.accord.hhtransfer.resources.combine_duration_minutes
import com.accord.hhtransfer.resources.combine_duration_under_minute
import com.accord.hhtransfer.resources.combine_east
import com.accord.hhtransfer.resources.combine_filling_makes_tiles_past_warning
import com.accord.hhtransfer.resources.combine_north
import com.accord.hhtransfer.resources.combine_not_applied_yet
import com.accord.hhtransfer.resources.combine_only_where_raster_maps_have
import com.accord.hhtransfer.resources.combine_save_all
import com.accord.hhtransfer.resources.combine_saving
import com.accord.hhtransfer.resources.combine_saving_draws_into_tiles_px
import com.accord.hhtransfer.resources.combine_sharp_text_lines_handhelds_screens
import com.accord.hhtransfer.resources.combine_smaller_files_quicker_saves_but
import com.accord.hhtransfer.resources.combine_south
import com.accord.hhtransfer.resources.combine_starting
import com.accord.hhtransfer.resources.combine_thats_large_job_fewer_smaller
import com.accord.hhtransfer.resources.combine_tile_resolution
import com.accord.hhtransfer.resources.combine_use_view
import com.accord.hhtransfer.resources.combine_west
import com.accord.hhtransfer.resources.combine_working_out_size
import com.accord.hhtransfer.ui.smartnav.common.FormButton
import com.accord.hhtransfer.ui.smartnav.common.FormField
import com.accord.hhtransfer.ui.smartnav.common.HelpText
import com.accord.hhtransfer.ui.smartnav.common.PillToggle
import com.accord.hhtransfer.ui.smartnav.common.SectionHeading
import com.accord.hhtransfer.ui.theme.HHTheme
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
 * What saving will take, as a note with a clock: vector maps are drawn into each tile, which is far
 * slower than copying. A large job turns it amber, before it is started.
 */
@Composable
internal fun EstimateCard(state: CombineUiState) {
    val estimate = state.estimate
    val large = estimate != null && estimate.tiles > LARGE_JOB_TILES
    val colors = MaterialTheme.colorScheme
    val warning = HHTheme.colors.warning
    Row(
        Modifier.fillMaxWidth()
            .background(if (large) warning.container else colors.surfaceContainerLowest, RoundedCornerShape(10.dp))
            .border(1.dp, colors.outlineVariant, RoundedCornerShape(10.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(Icons.Outlined.Schedule, contentDescription = null, modifier = Modifier.size(16.dp), tint = if (large) warning.content else colors.primary)
        val text = if (estimate == null) {
            stringResource(Res.string.combine_working_out_size)
        } else {
            val vectors = state.selected.filter { it.kind == OfflineMapKind.Vector }.joinToString(", ") { it.name }
            stringResource(Res.string.combine_saving_draws_into_tiles_px, vectors, "%,d".format(estimate.tiles), state.tileSize, duration(estimate.seconds)) + " " +
                when {
                    estimate.isOverLimit ->
                        stringResource(Res.string.combine_filling_makes_tiles_past_warning, "%,d".format(estimate.filledTiles), "%,d".format(VectorFill.MAX_TILES), gigabytes(estimate.approxBytes(state.tileSize)))
                    large -> stringResource(Res.string.combine_thats_large_job_fewer_smaller)
                    else -> stringResource(Res.string.combine_only_where_raster_maps_have)
                }
        }
        Text(text, fontSize = 12.5.sp, lineHeight = 18.sp, color = if (large) warning.content else colors.secondary, modifier = Modifier.weight(1f))
    }
}

/**
 * Tile resolution, High or Standard. The handhelds' dense screens stretch a 256-pixel tile, which blurs
 * the vector map's text; 512 pixels keeps it sharp, at the cost of a larger file and a longer save.
 */
@Composable
internal fun ResolutionChoice(resolution: TileResolution, enabled: Boolean, onChoose: (TileResolution) -> Unit) {
    PanelSection(stringResource(Res.string.combine_tile_resolution)) {
        PillToggle(TileResolution.entries.map { it to stringResource(it.labelRes) }, resolution, onChoose, enabled = enabled)
        HelpText(
            when (resolution) {
                TileResolution.High -> stringResource(Res.string.combine_sharp_text_lines_handhelds_screens)
                TileResolution.Standard -> stringResource(Res.string.combine_smaller_files_quicker_saves_but)
            },
        )
    }
}

/** One of the panel's sections: a hairline above, its heading, then [content]. */
@Composable
internal fun PanelSection(title: String, content: @Composable () -> Unit) {
    Column {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Column(Modifier.fillMaxWidth().padding(vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionHeading(title)
            content()
        }
    }
}

/** How the area to save was last chosen, so the toggle stays on it while the area is set. */
private enum class AreaMode { All, Draw, View }

/**
 * Area to save: all of it, drawn on the map, or the view; then the four edges in degrees to type, how
 * big it is, and Apply while what is typed isn't applied yet.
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
    var mode by remember { mutableStateOf(if (crop == null) AreaMode.All else AreaMode.Draw) }

    PanelSection(stringResource(Res.string.combine_area_save)) {
        PillToggle(
            listOf(
                AreaMode.All to stringResource(Res.string.combine_save_all),
                AreaMode.Draw to stringResource(Res.string.combine_draw_map),
                AreaMode.View to stringResource(Res.string.combine_use_view),
            ),
            selected = when {
                state.drawingCrop -> AreaMode.Draw
                crop == null -> AreaMode.All
                else -> mode
            },
            onSelect = { chosen ->
                mode = chosen
                when (chosen) {
                    AreaMode.All -> { viewModel.drawCrop(false); viewModel.setCrop(null) }
                    AreaMode.Draw -> viewModel.drawCrop(true)
                    AreaMode.View -> { viewModel.drawCrop(false); viewModel.cropToView() }
                }
            },
            enabled = !busy,
        )
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FormField(stringResource(Res.string.combine_north), north, { north = it }, Modifier.weight(1f), mono = true, numeric = true, enabled = !busy)
                FormField(stringResource(Res.string.combine_south), south, { south = it }, Modifier.weight(1f), mono = true, numeric = true, enabled = !busy)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FormField(stringResource(Res.string.combine_west), west, { west = it }, Modifier.weight(1f), mono = true, numeric = true, enabled = !busy)
                FormField(stringResource(Res.string.combine_east), east, { east = it }, Modifier.weight(1f), mono = true, numeric = true, enabled = !busy)
            }
        }
        val outside = crop != null && mapsArea != null && crop.intersect(mapsArea) == null
        HelpText(
            when {
                crop == null -> stringResource(Res.string.combine_all_maps_area_saved)
                outside -> stringResource(Res.string.combine_area_outside_maps_nothing_would)
                else -> {
                    val (width, height) = crop.sizeKm()
                    stringResource(Res.string.combine_about_km_only_tiles_touching, oneDecimal(width), oneDecimal(height))
                }
            },
            color = if (outside) HHTheme.colors.warning.content else MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (changed && parsed != null) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    parsed.exceptionOrNull()?.toUiText()?.asString() ?: stringResource(Res.string.combine_not_applied_yet),
                    fontSize = 12.sp,
                    color = if (parsed.isFailure) HHTheme.colors.danger.content else HHTheme.colors.warning.content,
                    modifier = Modifier.weight(1f),
                )
                FormButton(stringResource(Res.string.combine_apply), { parsed.getOrNull()?.let(viewModel::setCrop) }, enabled = parsed.isSuccess && !busy)
            }
        }
    }
}

/** Degrees to five places (about a metre), as typed. */
private fun degrees(value: Double): String = (round(value * 100_000) / 100_000).toString()

private fun union(bounds: List<GeoBounds>): GeoBounds? = bounds.reduceOrNull { a, b ->
    GeoBounds(minOf(a.south, b.south), minOf(a.west, b.west), maxOf(a.north, b.north), maxOf(a.east, b.east))
}

private const val LARGE_JOB_TILES = 20_000L

@Composable
internal fun duration(seconds: Long): String = when {
    seconds < 60 -> stringResource(Res.string.combine_duration_under_minute)
    seconds < 3600 -> stringResource(Res.string.combine_duration_minutes, (seconds + 30) / 60)
    else -> stringResource(Res.string.combine_duration_hours, "%.1f".format(seconds / 3600.0))
}
