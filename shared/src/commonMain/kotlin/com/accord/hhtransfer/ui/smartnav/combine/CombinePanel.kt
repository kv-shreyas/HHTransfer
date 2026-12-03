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
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import com.accord.hhtransfer.domain.model.visibilityIn
import com.accord.hhtransfer.presentation.maps.CombineUiState
import com.accord.hhtransfer.presentation.maps.RasterCombineViewModel
import com.accord.hhtransfer.presentation.port.DisplayFormatter
import com.accord.hhtransfer.ui.components.TooltipIconButton
import com.accord.hhtransfer.ui.smartnav.Muted
import com.accord.hhtransfer.ui.smartnav.PrimaryButton
import com.accord.hhtransfer.ui.smartnav.SecondaryButton
import com.accord.hhtransfer.ui.smartnav.Tile
import com.accord.hhtransfer.ui.smartnav.map.formatLatitude
import com.accord.hhtransfer.ui.smartnav.map.formatLongitude
import com.accord.hhtransfer.ui.smartnav.plural
import com.accord.hhtransfer.ui.theme.CodeTextStyle
import com.accord.hhtransfer.ui.theme.HHTheme
import com.accord.hhtransfer.ui.theme.cardBorder
import kotlin.math.roundToInt

/**
 * Combining raster maps, in place of the map list. Tick maps to add them; the list order decides
 * which map shows where they overlap. The map beside it shows the result as it will be saved.
 * [preview] is the info of the map on screen when it is the combination, for the area and zooms.
 */
@Composable
internal fun CombinePanel(
    state: CombineUiState,
    viewModel: RasterCombineViewModel,
    preview: OfflineMapInfo?,
    /** What the map beside the panel shows now, to say which maps are drawn there. */
    view: MapView?,
    formatter: DisplayFormatter,
    onSaved: () -> Unit,
    onHide: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.background(MaterialTheme.colorScheme.surfaceContainerLowest)) {
        Row(Modifier.padding(start = 8.dp, end = 8.dp, top = 14.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            TooltipIconButton(Icons.AutoMirrored.Outlined.ArrowBack, "Stop combining", viewModel::cancel, enabled = !state.isSaving)
            Tile(Icons.Outlined.Layers, HHTheme.colors.updatesTile, size = 36.dp)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text("Combine raster maps", style = MaterialTheme.typography.titleMedium)
                Text("Join them into one .mbtiles for the handhelds", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            TooltipIconButton(Icons.AutoMirrored.Outlined.MenuOpen, "Hide the panel so the map fills the screen", onHide)
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Muted("Tick two or more maps. Where they overlap, the map higher in the list is drawn over the ones below; lower its opacity to let them show through.")

            if (state.selected.isNotEmpty()) {
                Label("In the combined map · ${state.selected.size}")
                view?.let { ViewLine(it, state) }
                state.selected.forEachIndexed { index, file ->
                    val visibility = state.coverage[file.path]?.let { info -> view?.let { info.visibilityIn(it) } }
                    // A fully opaque map above that also shows here covers this one where they overlap.
                    val coveredBy = state.selected.take(index).withIndex().firstOrNull { (_, above) ->
                        state.opacityOf(above) >= 1f && view != null && state.coverage[above.path]?.visibilityIn(view) == LayerVisibility.Showing
                    }?.index
                    SelectedRow(
                        index, state.selected.size, file, state.opacityOf(file), formatter, enabled = !state.isSaving, viewModel,
                        info = state.coverage[file.path], view = view, visibility = visibility, coveredBy = coveredBy,
                    )
                }
            }
            if (state.unselected.isNotEmpty()) {
                Label(if (state.selected.isEmpty()) "Raster maps in the staging folder" else "Add more")
                state.unselected.forEach { file -> AvailableRow(file, formatter, enabled = !state.isSaving) { viewModel.toggle(file) } }
            }
            if (state.available.size < 2) {
                Muted("Combining needs at least two raster maps in the staging folder's maps/raster.")
            }

            if (state.selected.size >= 2) {
                Spacer(Modifier.size(4.dp))
                Summary(state, preview)
                OutlinedTextField(
                    value = state.name,
                    onValueChange = viewModel::rename,
                    label = { Text("Name of the new map") },
                    suffix = { Text(".mbtiles", style = CodeTextStyle) },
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
                if (blending == null) {
                    Text("Copying tiles from ${progress.sourceName} (${progress.index} of ${progress.count})", style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    LinearProgressIndicator(progress = { (progress.index - 1f) / progress.count }, modifier = Modifier.fillMaxWidth())
                } else {
                    Text(
                        "Mixing ${progress.sourceName} with the maps below: ${blending.done} of ${plural(blending.total, "tile")}",
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    LinearProgressIndicator(progress = { if (blending.total == 0) 1f else blending.done.toFloat() / blending.total }, modifier = Modifier.fillMaxWidth())
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Muted("Large maps take a few minutes.", Modifier.weight(1f))
                    SecondaryButton("Cancel", viewModel::cancel, icon = Icons.Outlined.Close)
                }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            if (state.selected.size >= 2) "${state.name.trim()}.mbtiles" else "Choose at least two maps",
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
}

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
    viewModel: RasterCombineViewModel,
    info: OfflineMapInfo?,
    view: MapView?,
    visibility: LayerVisibility?,
    coveredBy: Int?,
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
                FileText(file, formatter, Modifier.weight(1f), hint = when (index) {
                    0 -> "Top: drawn over the others"
                    count - 1 -> "Bottom: the others go over it"
                    else -> null
                })
                TooltipIconButton(Icons.Outlined.ArrowUpward, "Move up: shown over the maps below", { viewModel.move(file, -1) }, enabled = enabled && index > 0)
                TooltipIconButton(Icons.Outlined.ArrowDownward, "Move down", { viewModel.move(file, 1) }, enabled = enabled && index < count - 1)
            }
            Visibility(index, info, view, visibility, coveredBy)
            // The bottom map has nothing under it to show through, so its opacity would change nothing.
            if (index < count - 1) OpacitySlider(file, opacity, enabled, viewModel)
        }
    }
}

/** The zoom the map beside the panel is at, and which tile level it draws. */
@Composable
private fun ViewLine(view: MapView, state: CombineUiState) {
    val showing = state.selected.count { state.coverage[it.path]?.visibilityIn(view) == LayerVisibility.Showing }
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
private fun Visibility(index: Int, info: OfflineMapInfo?, view: MapView?, visibility: LayerVisibility?, coveredBy: Int?) {
    Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 14.dp, bottom = 6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        val (tone, text) = when {
            info == null -> HHTheme.colors.neutral to "Reading its zoom levels…"
            view == null || visibility == null -> HHTheme.colors.neutral to "Zoom levels ${info.minZoom} to ${info.maxZoom}"
            visibility == LayerVisibility.OutOfView -> HHTheme.colors.neutral to "Not in view: it covers somewhere else"
            visibility == LayerVisibility.ZoomInToSee -> HHTheme.colors.warning to "Hidden: zoom in to level ${info.minZoom} to see it"
            visibility == LayerVisibility.ZoomOutToSee -> HHTheme.colors.warning to "Hidden: its tiles stop at level ${info.maxZoom}, zoom out to see it"
            coveredBy != null -> HHTheme.colors.info to "Drawn, but map ${coveredBy + 1} above covers it where they overlap"
            else -> HHTheme.colors.success to "Drawn here"
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(8.dp).background(tone.content, CircleShape))
            Text(text, style = MaterialTheme.typography.bodySmall, color = tone.content, maxLines = 2)
        }
        if (info != null) ZoomStrip(info.minZoom, info.maxZoom, view, layerColor(index))
    }
}

/** Zoom levels 0 to 22 as a track, this map's levels filled in its colour, and a tick at the view's level. */
@Composable
private fun ZoomStrip(minZoom: Int, maxZoom: Int, view: MapView?, color: Color) {
    val track = MaterialTheme.colorScheme.surfaceContainerHighest
    val tick = MaterialTheme.colorScheme.onSurface
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text("$minZoom", style = CodeTextStyle.copy(fontSize = 10.sp, lineHeight = 12.sp), color = MaterialTheme.colorScheme.onSurfaceVariant)
        Canvas(
            Modifier.weight(1f).height(12.dp).semantics { contentDescription = "Zoom levels $minZoom to $maxZoom" + (view?.let { ", viewing level ${it.tileZoom}" } ?: "") },
        ) {
            fun x(level: Float) = size.width * (level / MAX_LEVEL).coerceIn(0f, 1f)
            val bar = 6.dp.toPx()
            val top = (size.height - bar) / 2
            drawRoundRect(track, Offset(0f, top), Size(size.width, bar), CornerRadius(bar / 2))
            val from = x(minZoom.toFloat())
            drawRoundRect(color, Offset(from, top), Size((x(maxZoom + 1f) - from).coerceAtLeast(bar), bar), CornerRadius(bar / 2))
            view?.let {
                val at = x(it.tileZoom + 0.5f)
                drawLine(tick, Offset(at, 0f), Offset(at, size.height), strokeWidth = 2.dp.toPx())
            }
        }
        Text("$maxZoom", style = CodeTextStyle.copy(fontSize = 10.sp, lineHeight = 12.sp), color = MaterialTheme.colorScheme.onSurfaceVariant)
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

/** How much of the maps below show through this one. Set on letting go, so the preview redraws once. */
@Composable
private fun OpacitySlider(file: OfflineMapFile, opacity: Float, enabled: Boolean, viewModel: RasterCombineViewModel) {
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
