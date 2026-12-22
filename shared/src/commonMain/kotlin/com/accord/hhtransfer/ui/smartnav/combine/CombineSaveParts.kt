package com.accord.hhtransfer.ui.smartnav.combine

import kotlin.time.TimeSource
import com.accord.hhtransfer.presentation.maps.timeTaken
import com.accord.hhtransfer.domain.model.CombineProgress
import kotlin.time.TimeMark
import kotlinx.coroutines.delay
import androidx.compose.runtime.LaunchedEffect
import com.accord.hhtransfer.ui.smartnav.generation.NumberField
import com.accord.hhtransfer.domain.model.sizeKm
import com.accord.hhtransfer.domain.model.intersect
import com.accord.hhtransfer.domain.model.cropFrom
import com.accord.hhtransfer.domain.model.GeoBounds
import androidx.compose.material.icons.outlined.CropFree
import androidx.compose.material.icons.outlined.Crop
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
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material3.Icon
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.accord.hhtransfer.domain.model.OfflineMapInfo
import com.accord.hhtransfer.domain.model.OfflineMapKind
import com.accord.hhtransfer.domain.model.TileResolution
import com.accord.hhtransfer.domain.model.VectorFill
import com.accord.hhtransfer.presentation.maps.CombineUiState
import com.accord.hhtransfer.presentation.maps.CombineViewModel
import com.accord.hhtransfer.ui.smartnav.InfoCallout
import com.accord.hhtransfer.ui.smartnav.Muted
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
import com.accord.hhtransfer.presentation.common.asString
import com.accord.hhtransfer.presentation.common.labelRes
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
    if (started == null) return "Starting…"
    val elapsed = remember(tick, started) { started.elapsedNow().inWholeSeconds }
    val inStage = remember(tick, stageStarted) { stageStarted.elapsedNow().inWholeSeconds }
    val left = blending?.takeIf { it.done > 0 && it.total > it.done && inStage >= 5 }?.let { inStage * (it.total - it.done) / it.done }
    val leftText = left?.let { timeTaken(it).asString() }
    return "Saving for ${timeTaken(elapsed).asString()}" + (leftText?.let { " · $stage: about $it left" } ?: "")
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
internal fun ResolutionChoice(resolution: TileResolution, enabled: Boolean, onChoose: (TileResolution) -> Unit) {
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
                ) { Text(stringResource(entry.labelRes), style = MaterialTheme.typography.labelLarge, maxLines = 1) }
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
internal fun SaveSummary(state: CombineUiState) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text("Will be saved as", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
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

internal fun duration(seconds: Long): String = when {
    seconds < 60 -> "under a minute"
    seconds < 3600 -> "about ${(seconds + 30) / 60} minutes"
    else -> "about ${"%.1f".format(seconds / 3600.0)} hours"
}

/** What the combined map will cover, from the preview once it has opened. */
@Composable
internal fun Summary(state: CombineUiState, preview: OfflineMapInfo?) {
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
