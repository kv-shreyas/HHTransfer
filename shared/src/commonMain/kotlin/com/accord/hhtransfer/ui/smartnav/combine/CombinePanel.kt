package com.accord.hhtransfer.ui.smartnav.combine

import kotlin.time.TimeSource
import com.accord.hhtransfer.presentation.maps.timeTaken
import com.accord.hhtransfer.domain.model.CombineProgress
import kotlin.time.TimeMark
import kotlinx.coroutines.delay
import androidx.compose.runtime.LaunchedEffect
import com.accord.hhtransfer.ui.navigation.BackHandler
import com.accord.hhtransfer.ui.components.dialog.ConfirmationDialog
import com.accord.hhtransfer.ui.smartnav.generation.NumberField
import com.accord.hhtransfer.domain.model.sizeKm
import com.accord.hhtransfer.domain.model.intersect
import com.accord.hhtransfer.domain.model.cropFrom
import com.accord.hhtransfer.domain.model.GeoBounds
import androidx.compose.material.icons.outlined.CropFree
import androidx.compose.material.icons.outlined.Crop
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.MenuOpen
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Opacity
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.outlined.ZoomIn
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.accord.hhtransfer.domain.model.OfflineMapFile
import com.accord.hhtransfer.domain.model.LayerVisibility
import com.accord.hhtransfer.domain.model.MapView
import com.accord.hhtransfer.domain.model.OfflineMapInfo
import com.accord.hhtransfer.domain.model.OfflineMapKind
import com.accord.hhtransfer.domain.model.TileResolution
import com.accord.hhtransfer.domain.model.VectorFill
import com.accord.hhtransfer.presentation.maps.CombineUiState
import com.accord.hhtransfer.presentation.maps.CombineViewModel
import com.accord.hhtransfer.presentation.port.DisplayFormatter
import com.accord.hhtransfer.ui.components.TooltipIconButton
import com.accord.hhtransfer.ui.smartnav.InfoCallout
import com.accord.hhtransfer.ui.smartnav.Muted
import com.accord.hhtransfer.ui.smartnav.PrimaryButton
import com.accord.hhtransfer.ui.smartnav.SecondaryButton
import com.accord.hhtransfer.ui.smartnav.TextAction
import com.accord.hhtransfer.ui.smartnav.Tile
import com.accord.hhtransfer.ui.smartnav.map.formatLatitude
import com.accord.hhtransfer.ui.smartnav.map.formatLongitude
import com.accord.hhtransfer.ui.smartnav.plural
import com.accord.hhtransfer.ui.theme.CodeTextStyle
import com.accord.hhtransfer.ui.theme.HHTheme
import com.accord.hhtransfer.ui.theme.cardBorder
import kotlin.math.round
import kotlin.math.roundToInt
import com.accord.hhtransfer.domain.model.FileExtensions

/**
 * Combining raster maps, in place of the map list. Tick maps to add them; the list order decides
 * which map shows where they overlap. The map beside it shows the result as it will be saved.
 * [preview] is the info of the map on screen when it is the combination, for the area and zooms.
 */
@Composable
internal fun CombinePanel(
    state: CombineUiState,
    viewModel: CombineViewModel,
    preview: OfflineMapInfo?,
    formatter: DisplayFormatter,
    onSaved: () -> Unit,
    onHide: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // Back does what the arrow does: stops a save in progress, or leaves combining.
    BackHandler(!state.isSaving) { viewModel.cancel() }
    Column(modifier.background(MaterialTheme.colorScheme.surfaceContainerLowest)) {
        Row(Modifier.padding(start = 8.dp, end = 8.dp, top = 14.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            TooltipIconButton(Icons.AutoMirrored.Outlined.ArrowBack, "Stop combining", viewModel::cancel, enabled = !state.isSaving)
            Tile(Icons.Outlined.Layers, HHTheme.colors.updatesTile, size = 36.dp)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text("Combine maps", style = MaterialTheme.typography.titleMedium)
                Text("Raster maps, and vector maps drawn into them, as one .mbtiles", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            TooltipIconButton(Icons.AutoMirrored.Outlined.MenuOpen, "Hide the panel so the map fills the screen", onHide)
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Muted("Tick two or more maps, at least one of them raster. Where they overlap, the map higher in the list is drawn over the ones below; lower its opacity to let them show through. Vector maps are drawn where the raster maps have tiles, at their zoom levels.")

            if (state.selected.isNotEmpty()) {
                Label("In the combined map · ${state.selected.size}")
                val view = state.view
                view?.let { ViewLine(it, state) }
                state.selected.forEachIndexed { index, file ->
                    val visibility = state.visibilityOf(file)
                    // A fully opaque map above that also shows here covers this one where they overlap.
                    val coveredBy = state.selected.take(index).withIndex().firstOrNull { (_, above) ->
                        state.layers.first { it.file.path == above.path }.covers && state.visibilityOf(above) == LayerVisibility.Showing
                    }?.index
                    SelectedRow(
                        index, state.selected.size, file, state.opacityOf(file), formatter, enabled = !state.isSaving, viewModel,
                        info = state.coverage[file.path], view = view, visibility = visibility, coveredBy = coveredBy,
                        labelsOnly = file.path in state.labelsOnly, zoomRange = state.zoomRanges[file.path], bounds = state.rangeBoundsOf(file), fill = state.fillOf(file),
                        unsetLevels = state.rasterLevels.takeIf { state.fillOf(file) != VectorFill.None },
                    )
                }
            }
            state.selectionProblem?.let { InfoCallout(it, tone = HHTheme.colors.warning) }
            OfflineMapKind.entries.forEach { kind ->
                val choices = state.unselected.filter { it.kind == kind }
                if (choices.isNotEmpty()) {
                    Label(if (kind == OfflineMapKind.Raster) "Raster maps" else "Vector maps")
                    choices.forEach { file -> AvailableRow(file, formatter, enabled = !state.isSaving) { viewModel.toggle(file) } }
                }
            }
            if (state.available.none { it.kind == OfflineMapKind.Raster }) {
                Muted("Combining needs at least one raster map in the staging folder's maps/raster.")
            }

            if (state.selected.size >= 2) {
                Spacer(Modifier.size(4.dp))
                Summary(state, preview)
                if (state.selectionProblem == null) CropSection(state, viewModel)
                if (state.hasVector && state.selectionProblem == null) {
                    ResolutionChoice(state.resolution, enabled = !state.isSaving, onChoose = viewModel::setResolution)
                    EstimateCard(state)
                }
                OutlinedTextField(
                    value = state.name,
                    onValueChange = viewModel::rename,
                    label = { Text("Name of the new map") },
                    suffix = { Text(FileExtensions.RASTER_MAP_SUFFIX, style = CodeTextStyle) },
                    singleLine = true,
                    enabled = !state.isSaving,
                    isError = state.nameProblem != null,
                    supportingText = { Text(state.nameProblem ?: "Saved next to the other raster maps, with its .json, so Clone sends it.") },
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Column(
            Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainerLow).padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            val progress = state.progress
            if (state.isSaving && progress != null) {
                val blending = progress.blending
                val copying = progress.copying
                if (blending == null) {
                    Text(
                        "Copying tiles from ${progress.sourceName} (${progress.index} of ${progress.count})" +
                            (copying?.let { ": ${"%,d".format(it.done)} of ${plural(it.total, "tile")}" } ?: ""),
                        style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                    LinearProgressIndicator(
                        progress = { copying?.let { if (it.total == 0) 1f else it.done.toFloat() / it.total } ?: ((progress.index - 1f) / progress.count) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                } else {
                    Text(
                        if (state.hasVector) "Drawing ${progress.sourceName} into the tiles: ${"%,d".format(blending.done)} of ${plural(blending.total, "tile")}"
                        else "Mixing ${progress.sourceName} with the maps below: ${blending.done} of ${plural(blending.total, "tile")}",
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    LinearProgressIndicator(progress = { if (blending.total == 0) 1f else blending.done.toFloat() / blending.total }, modifier = Modifier.fillMaxWidth())
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Muted(saveTimeText(state.saveStartedAt, blending ?: progress.copying, stage = if (blending != null) "drawing" else "copying"), Modifier.weight(1f))
                    SecondaryButton("Cancel", viewModel::cancel, icon = Icons.Outlined.Close)
                }
            } else {
                // How each map will be used, so nothing set by accident goes unnoticed.
                if (state.selected.size >= 2 && state.selectionProblem == null) SaveSummary(state)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            if (state.selected.size >= 2) "${state.name.trim()}${FileExtensions.RASTER_MAP_SUFFIX}" else "Choose at least two maps",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Muted(plural(state.selected.size, "map") + " selected" + if (state.blends) " · overlaps are mixed, so saving takes longer" else "")
                    }
                    PrimaryButton("Save", { viewModel.save(onSaved) }, enabled = state.canSave, icon = Icons.Outlined.Save)
                }
            }
        }
    }

    // Past the fill warning size: saving is still possible, once agreed to.
    state.largeSave?.let { estimate ->
        ConfirmationDialog(
            title = "Save a very large map?",
            message = "Filling makes ${"%,d".format(estimate.filledTiles)} tiles, past the ${"%,d".format(VectorFill.MAX_TILES)} this is meant for. " +
                "It can be stopped at any time, and nothing is left behind if it is.",
            confirmLabel = "Save anyway",
            details = listOf(
                "Takes ${duration(estimate.seconds)}, roughly, with this computer busy all the while.",
                "Needs about ${gigabytes(estimate.approxBytes(state.tileSize))} of space in the staging folder, and as much again to send to each handheld.",
                "To make it smaller: lower the vector map's top zoom level, fill over the raster maps' area, or save a smaller area.",
            ),
            icon = Icons.Outlined.WarningAmber,
            onResult = { save -> if (save) viewModel.save(onSaved, confirmed = true) else viewModel.dismissLargeSave() },
        )
    }
}

/**
 * How long the save has run, moving on every second, and once tiles are being drawn, about how long
 * is left at the speed so far.
 */
@Composable
private fun saveTimeText(started: TimeMark?, blending: CombineProgress.Blending?, stage: String): String {
    // Each stage is timed from its own start, so copying's pace doesn't skew drawing's.
    val stageStarted = remember(started, stage) { TimeSource.Monotonic.markNow() }
    var tick by remember { mutableStateOf(0) }
    LaunchedEffect(started) {
        while (started != null) {
            delay(1_000)
            tick++
        }
    }
    if (started == null) return "Starting…"
    val elapsed = remember(tick, started) { started.elapsedNow().inWholeSeconds }
    val inStage = remember(tick, stageStarted) { stageStarted.elapsedNow().inWholeSeconds }
    val left = blending?.takeIf { it.done > 0 && it.total > it.done && inStage >= 5 }?.let { inStage * (it.total - it.done) / it.done }
    return "Saving for ${timeTaken(elapsed)}" + (left?.let { " · $stage: about ${timeTaken(it)} left" } ?: "")
}

/** A size in bytes as gigabytes, or megabytes when under one. */
private fun gigabytes(bytes: Long): String =
    if (bytes >= 1_000_000_000L) "${(bytes + 500_000_000L) / 1_000_000_000L} GB" else "${(bytes + 500_000L) / 1_000_000L} MB"

@Composable
private fun Label(text: String) {
    Text(text.uppercase(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp, start = 4.dp))
}

/** A map in the combination: its place in the order, and buttons to move it or take it out. */
@Composable
private fun SelectedRow(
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
                    if (file.kind == OfflineMapKind.Vector) "Vector" else "Raster",
                    when (index) {
                        0 -> "Top: drawn over the others"
                        count - 1 -> "Bottom: the others go over it"
                        else -> null
                    },
                ).joinToString(" · "))
                TooltipIconButton(Icons.Outlined.ArrowUpward, "Move up: shown over the maps below", { viewModel.move(file, -1) }, enabled = enabled && index > 0)
                TooltipIconButton(Icons.Outlined.ArrowDownward, "Move down", { viewModel.move(file, 1) }, enabled = enabled && index < count - 1)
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
private fun ViewLine(view: MapView, state: CombineUiState) {
    val showing = state.selected.count { state.visibilityOf(it) == LayerVisibility.Showing }
    Text(
        "At zoom ${oneDecimal(view.zoom)} (tiles of level ${view.tileZoom}): ${showing} of ${plural(state.selected.size, "map")} drawn here",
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
            info == null -> HHTheme.colors.neutral to "Reading its zoom levels…"
            view == null || visibility == null -> HHTheme.colors.neutral to "Zoom levels ${info.minZoom} to ${info.maxZoom}"
            visibility == LayerVisibility.OutOfView -> HHTheme.colors.neutral to "Not in view: it covers somewhere else"
            // Hidden by the levels chosen for it, or by the levels the file has.
            visibility == LayerVisibility.ZoomInToSee && range != null && range.first > info.minZoom ->
                HHTheme.colors.warning to "Hidden: set to start at level ${range.first}"
            visibility == LayerVisibility.ZoomOutToSee && range != null && range.last < info.maxZoom ->
                HHTheme.colors.warning to "Hidden: set to stop at level ${range.last}"
            visibility == LayerVisibility.ZoomInToSee -> HHTheme.colors.warning to "Hidden: zoom in to level ${info.minZoom} to see it"
            visibility == LayerVisibility.ZoomOutToSee -> HHTheme.colors.warning to "Hidden: its tiles stop at level ${info.maxZoom}, zoom out to see it"
            visibility == LayerVisibility.NoTilesHere -> HHTheme.colors.warning to "Hidden: its level ${view.tileZoom} covers only part of its area, not this part"
            coveredBy != null -> HHTheme.colors.info to "Drawn, but map ${coveredBy + 1} above covers it where they overlap"
            else -> HHTheme.colors.success to "Drawn here"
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
            Modifier.weight(1f).height(12.dp).semantics {
                contentDescription = "Used at zoom levels ${shown.first} to ${shown.last} of ${has.first} to ${has.last}" + (view?.let { ", viewing level ${it.tileZoom}" } ?: "")
            },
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
                    range == null && chosen == unset && unset != all -> "At the raster maps' levels (${unset.first} to ${unset.last}); move a handle past them to fill"
                    chosen == all -> "Used at every level it has (${all.first} to ${all.last})"
                    else -> "Used at levels ${chosen.first} to ${chosen.last}"
                },
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.weight(1f),
            )
            if (range != null) TextAction("All levels", { viewModel.setZoomRange(file, null) }, enabled = enabled)
        }
        RangeSlider(
            value = value,
            onValueChange = { value = it },
            onValueChangeFinished = { viewModel.setZoomRange(file, value.start.roundToInt()..value.endInclusive.roundToInt()) },
            valueRange = all.first.toFloat()..all.last.toFloat(),
            steps = (all.last - all.first - 1).coerceAtLeast(0),
            enabled = enabled,
            modifier = Modifier.semantics { contentDescription = "Zoom levels for ${file.name}" },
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

private fun oneDecimal(value: Double): String = ((value * 10).roundToInt() / 10.0).toString()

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
            Text("Labels only", style = MaterialTheme.typography.bodySmall)
            Text(
                if (labelsOnly) "Just names and icons; the maps below show around them" else "The whole map: areas, roads and names",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(
            checked = labelsOnly,
            onCheckedChange = { viewModel.setLabelsOnly(file, it) },
            enabled = enabled,
            modifier = Modifier.semantics { contentDescription = "Labels only for ${file.name}" },
        )
    }
}

/**
 * What saving will take: vector maps are drawn into each tile, which is far slower than copying.
 * A large job says so before it is started.
 */
@Composable
private fun EstimateCard(state: CombineUiState) {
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
                    Text("Working out the size…", style = MaterialTheme.typography.bodySmall)
                } else {
                    val vectors = state.selected.filter { it.kind == OfflineMapKind.Vector }.joinToString(", ") { it.name }
                    Text(
                        "Saving draws $vectors into ${"%,d".format(estimate.tiles)} tiles at ${state.tileSize} px: ${duration(estimate.seconds)}.",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        when {
                            estimate.isOverLimit ->
                                "Filling makes ${"%,d".format(estimate.filledTiles)} tiles, past the ${"%,d".format(VectorFill.MAX_TILES)} warning size: " +
                                    "about ${gigabytes(estimate.approxBytes(state.tileSize))}. You'll be asked before it saves."
                            large -> "That's a large job. Fewer or smaller raster maps, or ones with fewer zoom levels, make it quicker."
                            else -> "Only where the raster maps have tiles, at their zoom levels."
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
private fun ResolutionChoice(resolution: TileResolution, enabled: Boolean, onChoose: (TileResolution) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Tile resolution", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            TileResolution.entries.forEachIndexed { index, entry ->
                SegmentedButton(
                    selected = resolution == entry,
                    onClick = { onChoose(entry) },
                    enabled = enabled,
                    shape = SegmentedButtonDefaults.itemShape(index, TileResolution.entries.size),
                    modifier = Modifier.height(36.dp),
                ) { Text(entry.title, style = MaterialTheme.typography.labelLarge, maxLines = 1) }
            }
        }
        Text(
            when (resolution) {
                TileResolution.High -> "Sharp text and lines on the handhelds' screens. Files are about three to four times larger, and saving takes longer."
                TileResolution.Standard -> "Smaller files and quicker saves, but text looks soft on the handhelds' dense screens."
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
private fun CropSection(state: CombineUiState, viewModel: CombineViewModel) {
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
            Text("Area to save", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            if (crop != null) TextAction("Save all of it", { viewModel.setCrop(null) }, enabled = !busy)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (state.drawingCrop) {
                SecondaryButton("Stop drawing", { viewModel.drawCrop(false) }, icon = Icons.Outlined.Close, modifier = Modifier.weight(1f))
            } else {
                SecondaryButton("Draw on map", { viewModel.drawCrop(true) }, enabled = !busy, icon = Icons.Outlined.Crop, modifier = Modifier.weight(1f))
            }
            SecondaryButton("Use the view", viewModel::cropToView, enabled = !busy && state.view != null, icon = Icons.Outlined.CropFree, modifier = Modifier.weight(1f))
        }
        if (state.drawingCrop) InfoCallout("Drag a rectangle on the map over the part to keep. The map doesn't move while you draw.", tone = HHTheme.colors.info)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NumberField("North", north, Modifier.weight(1f)) { north = it }
            NumberField("South", south, Modifier.weight(1f)) { south = it }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NumberField("West", west, Modifier.weight(1f)) { west = it }
            NumberField("East", east, Modifier.weight(1f)) { east = it }
        }
        if (changed && parsed != null) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    parsed.exceptionOrNull()?.message ?: "Not applied yet.",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (parsed.isFailure) HHTheme.colors.danger.content else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                TextAction("Apply", { parsed.getOrNull()?.let(viewModel::setCrop) }, enabled = parsed.isSuccess && !busy)
            }
        }
        val outside = crop != null && mapsArea != null && crop.intersect(mapsArea) == null
        Muted(
            when {
                crop == null -> "All of the maps' area is saved."
                outside -> "This area is outside the maps: nothing would be saved."
                else -> {
                    val (width, height) = crop.sizeKm()
                    "About ${oneDecimal(width)} × ${oneDecimal(height)} km. Only tiles touching it are saved; those on its edge are kept whole."
                }
            },
        )
        mapsArea?.let { Muted("The maps cover ${formatLatitude(it.south)} to ${formatLatitude(it.north)}, ${formatLongitude(it.west)} to ${formatLongitude(it.east)}.") }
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
private fun SaveSummary(state: CombineUiState) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text("Will be saved as", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        state.summary.forEachIndexed { index, line ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(16.dp).background(layerColor(index), CircleShape), contentAlignment = Alignment.Center) {
                    Text("${index + 1}", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = Color.White, fontWeight = FontWeight.Bold)
                }
                Text(line, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
        state.gapWarning?.let { InfoCallout(it, tone = HHTheme.colors.warning, icon = Icons.Outlined.WarningAmber) }
    }
}

private const val LARGE_JOB_TILES = 20_000L

private fun duration(seconds: Long): String = when {
    seconds < 60 -> "under a minute"
    seconds < 3600 -> "about ${(seconds + 30) / 60} minutes"
    else -> "about ${"%.1f".format(seconds / 3600.0)} hours"
}

/**
 * Whether a vector map draws tiles of its own at its levels that no raster map has (say, 0 to 10, with
 * a raster map from 11), and over which area. Filling lets its zoom slider reach any level.
 */
@Composable
private fun FillChoice(file: OfflineMapFile, fill: VectorFill, enabled: Boolean, viewModel: CombineViewModel) {
    Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 14.dp, bottom = 4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text("Levels without raster tiles", style = MaterialTheme.typography.bodySmall)
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            VectorFill.entries.forEachIndexed { index, entry ->
                SegmentedButton(
                    selected = fill == entry,
                    onClick = { viewModel.setFill(file, entry) },
                    enabled = enabled,
                    shape = SegmentedButtonDefaults.itemShape(index, VectorFill.entries.size),
                    modifier = Modifier.height(32.dp),
                ) { Text(entry.title, style = MaterialTheme.typography.labelSmall, maxLines = 1) }
            }
        }
        Text(
            when (fill) {
                VectorFill.None -> "Drawn only into the raster maps' tiles, at their levels."
                VectorFill.RasterArea -> "Shows alone at its levels the raster maps don't have, over their area. Set its levels below."
                VectorFill.VectorArea -> "Shows alone at its levels the raster maps don't have, over all of its own area. Large areas at deep levels make many tiles."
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
        Text("Opacity", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Slider(
            value = value,
            onValueChange = { value = it },
            onValueChangeFinished = { viewModel.setOpacity(file, value) },
            valueRange = 0f..1f,
            steps = 19,
            enabled = enabled,
            modifier = Modifier.weight(1f).semantics { contentDescription = "Opacity of ${file.name}" },
        )
        Text("${(value * 100).roundToInt()}%", style = CodeTextStyle.copy(fontSize = 12.sp, lineHeight = 16.sp), modifier = Modifier.width(40.dp))
    }
}

@Composable
private fun AvailableRow(file: OfflineMapFile, formatter: DisplayFormatter, enabled: Boolean, onToggle: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).toggleable(false, enabled = enabled, role = Role.Checkbox) { onToggle() }.padding(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked = false, onCheckedChange = null, enabled = enabled)
        Spacer(Modifier.width(8.dp))
        FileText(file, formatter, Modifier.weight(1f))
    }
}

@Composable
private fun FileText(file: OfflineMapFile, formatter: DisplayFormatter, modifier: Modifier, hint: String? = null) {
    Column(modifier) {
        Text(file.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(
            listOfNotNull(hint, file.sizeBytes.takeIf { it > 0 }?.let(formatter::size)).joinToString(" · "),
            style = CodeTextStyle.copy(fontSize = 11.sp, lineHeight = 15.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** What the combined map will cover, from the preview once it has opened. */
@Composable
private fun Summary(state: CombineUiState, preview: OfflineMapInfo?) {
    Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceContainerLow, border = cardBorder()) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("The combined map", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            if (preview == null) {
                Muted("Opening the preview…")
            } else {
                SummaryLine("Zoom levels", "${preview.minZoom} to ${preview.maxZoom}")
                preview.bounds?.let {
                    SummaryLine("North / south", "${formatLatitude(it.north)}\n${formatLatitude(it.south)}")
                    SummaryLine("West / east", "${formatLongitude(it.west)}\n${formatLongitude(it.east)}")
                }
            }
            Muted("Its .json lets the handhelds zoom from the lowest to the highest level any of the ${plural(state.selected.size, "map")} allows.")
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
