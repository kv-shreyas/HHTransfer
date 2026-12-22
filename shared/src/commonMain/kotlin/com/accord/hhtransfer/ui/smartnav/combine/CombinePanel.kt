package com.accord.hhtransfer.ui.smartnav.combine

import com.accord.hhtransfer.ui.navigation.BackHandler
import com.accord.hhtransfer.ui.components.dialog.ConfirmationDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.MenuOpen
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.accord.hhtransfer.domain.model.OfflineMapFile
import com.accord.hhtransfer.domain.model.LayerVisibility
import com.accord.hhtransfer.domain.model.OfflineMapInfo
import com.accord.hhtransfer.domain.model.OfflineMapKind
import com.accord.hhtransfer.domain.model.VectorFill
import com.accord.hhtransfer.presentation.maps.CombineUiState
import com.accord.hhtransfer.presentation.maps.CombineViewModel
import com.accord.hhtransfer.presentation.port.DisplayFormatter
import com.accord.hhtransfer.ui.components.TooltipIconButton
import com.accord.hhtransfer.ui.smartnav.InfoCallout
import com.accord.hhtransfer.ui.smartnav.Muted
import com.accord.hhtransfer.ui.smartnav.PrimaryButton
import com.accord.hhtransfer.ui.smartnav.SecondaryButton
import com.accord.hhtransfer.ui.smartnav.Tile
import com.accord.hhtransfer.ui.smartnav.plural
import com.accord.hhtransfer.ui.theme.CodeTextStyle
import com.accord.hhtransfer.ui.theme.HHTheme
import com.accord.hhtransfer.domain.model.FileExtensions
import com.accord.hhtransfer.presentation.common.asString
import com.accord.hhtransfer.presentation.common.toUiText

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
            state.selectionProblem?.let { InfoCallout(it.toUiText().asString(), tone = HHTheme.colors.warning) }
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
                    supportingText = { Text(state.nameProblem?.toUiText()?.asString() ?: "Saved next to the other raster maps, with its .json, so Clone sends it.") },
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

@Composable
private fun Label(text: String) {
    Text(text.uppercase(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp, start = 4.dp))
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
internal fun FileText(file: OfflineMapFile, formatter: DisplayFormatter, modifier: Modifier, hint: String? = null) {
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
