package com.accord.hhtransfer.ui.smartnav.combine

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.accord.hhtransfer.domain.model.CombineProgress
import com.accord.hhtransfer.domain.model.FileExtensions
import com.accord.hhtransfer.domain.model.LayerVisibility
import com.accord.hhtransfer.domain.model.OfflineMapFile
import com.accord.hhtransfer.domain.model.OfflineMapInfo
import com.accord.hhtransfer.domain.model.OfflineMapKind
import com.accord.hhtransfer.domain.model.SmartNavLayout
import com.accord.hhtransfer.domain.model.VectorFill
import com.accord.hhtransfer.presentation.common.asString
import com.accord.hhtransfer.presentation.common.toUiText
import com.accord.hhtransfer.presentation.maps.CombineUiState
import com.accord.hhtransfer.presentation.maps.CombineViewModel
import com.accord.hhtransfer.presentation.port.DisplayFormatter
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.combine_choose_least_two_maps
import com.accord.hhtransfer.resources.combine_combine_maps
import com.accord.hhtransfer.resources.combine_combined_map
import com.accord.hhtransfer.resources.combine_combining_needs_least_one_raster
import com.accord.hhtransfer.resources.combine_copying_tiles_from
import com.accord.hhtransfer.resources.combine_drawing_into_tiles
import com.accord.hhtransfer.resources.combine_filling_makes_tiles_past_meant
import com.accord.hhtransfer.resources.combine_make_smaller_lower_vector_maps
import com.accord.hhtransfer.resources.combine_maps_selected
import com.accord.hhtransfer.resources.combine_mixing_maps_below
import com.accord.hhtransfer.resources.combine_needs_about_space_staging_folder
import com.accord.hhtransfer.resources.combine_of
import com.accord.hhtransfer.resources.combine_overlaps_mixed_so_saving_takes
import com.accord.hhtransfer.resources.combine_raster_maps
import com.accord.hhtransfer.resources.combine_raster_maps_vector_maps_drawn
import com.accord.hhtransfer.resources.combine_save
import com.accord.hhtransfer.resources.combine_save_anyway
import com.accord.hhtransfer.resources.combine_save_very_large_map
import com.accord.hhtransfer.resources.combine_stage_copying
import com.accord.hhtransfer.resources.combine_stage_drawing
import com.accord.hhtransfer.resources.combine_stop_combining
import com.accord.hhtransfer.resources.combine_takes_roughly_computer_busy_all
import com.accord.hhtransfer.resources.combine_tick_two_more_maps_least
import com.accord.hhtransfer.resources.combine_top_is_drawn_over
import com.accord.hhtransfer.resources.combine_vector_maps
import com.accord.hhtransfer.resources.combine_will_saved
import com.accord.hhtransfer.resources.common_cancel
import com.accord.hhtransfer.resources.count_tile
import com.accord.hhtransfer.ui.components.dialog.ConfirmationDialog
import com.accord.hhtransfer.ui.navigation.BackHandler
import com.accord.hhtransfer.ui.smartnav.common.FormButton
import com.accord.hhtransfer.ui.smartnav.common.FormButtonStyle
import com.accord.hhtransfer.ui.smartnav.common.FormField
import com.accord.hhtransfer.ui.smartnav.common.HelpText
import com.accord.hhtransfer.ui.smartnav.common.ListCaption
import com.accord.hhtransfer.ui.smartnav.common.SmallTickBox
import com.accord.hhtransfer.ui.smartnav.common.WarningNote
import com.accord.hhtransfer.ui.smartnav.common.countOf
import com.accord.hhtransfer.ui.theme.brandHeadingFont
import org.jetbrains.compose.resources.stringResource

/**
 * Combine maps, as the design's panel: its title, the maps in the combination top first (each a card),
 * the maps to add, Tile resolution and Area to save; and at its foot the name it will be saved as, what
 * saving takes, Stop combining and Save. The map beside it shows the result as it will be saved.
 */
@Composable
internal fun CombinePanel(
    state: CombineUiState,
    viewModel: CombineViewModel,
    formatter: DisplayFormatter,
    onSaved: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // Back does what Stop combining does: stops a save in progress, or leaves combining.
    BackHandler(!state.isSaving) { viewModel.cancel() }
    val colors = MaterialTheme.colorScheme
    Column(modifier.background(colors.surfaceContainerLowest)) {
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(start = 20.dp, end = 20.dp, top = 18.dp)) {
            Text(stringResource(Res.string.combine_combine_maps), fontFamily = brandHeadingFont(), fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
            HelpText(stringResource(Res.string.combine_raster_maps_vector_maps_drawn))

            if (state.selected.isEmpty()) {
                HelpText(stringResource(Res.string.combine_tick_two_more_maps_least), Modifier.padding(top = 14.dp))
            } else {
                Row(Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    ListCaption(stringResource(Res.string.combine_combined_map, stringResource(Res.string.combine_maps_selected, state.selected.size)), Modifier.weight(1f))
                    Text(stringResource(Res.string.combine_top_is_drawn_over), fontSize = 12.sp, color = colors.onSurfaceVariant)
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    state.selected.forEachIndexed { index, file ->
                        key(file.path) {
                            val visibility = state.visibilityOf(file)
                            // A fully opaque map above that also shows here covers this one where they overlap.
                            val coveredBy = state.selected.take(index).withIndex().firstOrNull { (_, above) ->
                                state.layers.first { it.file.path == above.path }.covers && state.visibilityOf(above) == LayerVisibility.Showing
                            }?.index
                            SelectedRow(
                                index, state.selected.size, file, state.opacityOf(file), enabled = !state.isSaving, viewModel,
                                info = state.coverage[file.path], view = state.view, visibility = visibility, coveredBy = coveredBy,
                                labelsOnly = file.path in state.labelsOnly, zoomRange = state.zoomRanges[file.path], bounds = state.rangeBoundsOf(file), fill = state.fillOf(file),
                                unsetLevels = state.rasterLevels.takeIf { state.fillOf(file) != VectorFill.None },
                            )
                        }
                    }
                }
            }
            state.selectionProblem?.let { WarningNote(it.toUiText().asString(), Modifier.padding(top = 10.dp)) }

            // The maps to add: raster first, then vector.
            Column(Modifier.padding(top = 16.dp, bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                OfflineMapKind.entries.forEach { kind ->
                    val choices = state.unselected.filter { it.kind == kind }
                    if (choices.isNotEmpty()) {
                        ListCaption(if (kind == OfflineMapKind.Raster) stringResource(Res.string.combine_raster_maps) else stringResource(Res.string.combine_vector_maps), Modifier.padding(top = 6.dp))
                        choices.forEach { file -> AvailableRow(file, state.coverage[file.path], formatter, enabled = !state.isSaving) { viewModel.toggle(file) } }
                    }
                }
                if (state.available.none { it.kind == OfflineMapKind.Raster }) {
                    HelpText(stringResource(Res.string.combine_combining_needs_least_one_raster))
                }
            }

            if (state.selected.size >= 2 && state.selectionProblem == null) {
                if (state.hasVector) ResolutionChoice(state.resolution, enabled = !state.isSaving, onChoose = viewModel::setResolution)
                CropSection(state, viewModel)
            }
        }

        HorizontalDivider(color = colors.outlineVariant)
        Column(
            Modifier.fillMaxWidth().background(colors.surfaceContainerLow).padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            val progress = state.progress
            if (state.isSaving && progress != null) {
                SavingProgress(state, progress, viewModel)
            } else {
                if (state.selected.size >= 2) {
                    FormField(
                        stringResource(Res.string.combine_will_saved),
                        state.name,
                        viewModel::rename,
                        error = state.nameProblem?.toUiText()?.asString(),
                    )
                    Text(
                        "${SmartNavLayout.MAPS_DIR}/raster/${state.name.trim()}${FileExtensions.RASTER_MAP_SUFFIX} + .json",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.5.sp,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (state.hasVector && state.selectionProblem == null) EstimateCard(state)
                    if (state.blends) HelpText(stringResource(Res.string.combine_overlaps_mixed_so_saving_takes))
                    state.gapWarning?.let { WarningNote(it.asString()) }
                } else {
                    Text(stringResource(Res.string.combine_choose_least_two_maps), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    FormButton(stringResource(Res.string.combine_stop_combining), viewModel::cancel, height = 36.dp)
                    Spacer(Modifier.weight(1f))
                    FormButton(
                        stringResource(Res.string.combine_save),
                        { viewModel.save(onSaved) },
                        icon = Icons.Outlined.Save,
                        enabled = state.canSave,
                        style = FormButtonStyle.Dark,
                        height = 40.dp,
                    )
                }
            }
        }
    }

    // Past the fill warning size: saving is still possible, once agreed to.
    state.largeSave?.let { estimate ->
        ConfirmationDialog(
            title = stringResource(Res.string.combine_save_very_large_map),
            message = stringResource(Res.string.combine_filling_makes_tiles_past_meant, "%,d".format(estimate.filledTiles), "%,d".format(VectorFill.MAX_TILES)),
            confirmLabel = stringResource(Res.string.combine_save_anyway),
            details = listOf(
                stringResource(Res.string.combine_takes_roughly_computer_busy_all, duration(estimate.seconds)),
                stringResource(Res.string.combine_needs_about_space_staging_folder, gigabytes(estimate.approxBytes(state.tileSize))),
                stringResource(Res.string.combine_make_smaller_lower_vector_maps),
            ),
            icon = Icons.Outlined.WarningAmber,
            onResult = { save -> if (save) viewModel.save(onSaved, confirmed = true) else viewModel.dismissLargeSave() },
        )
    }
}

/** A save in progress: what it is doing, how far it is, the time it has run and has left, and Cancel. */
@Composable
private fun SavingProgress(state: CombineUiState, progress: CombineProgress, viewModel: CombineViewModel) {
    val blending = progress.blending
    val copying = progress.copying
    Text(
        if (blending == null) {
            stringResource(Res.string.combine_copying_tiles_from, progress.sourceName, progress.index, progress.count) +
                (copying?.let { stringResource(Res.string.combine_of, "%,d".format(it.done), countOf(Res.plurals.count_tile, it.total)) } ?: "")
        } else if (state.hasVector) {
            stringResource(Res.string.combine_drawing_into_tiles, progress.sourceName, "%,d".format(blending.done), countOf(Res.plurals.count_tile, blending.total))
        } else {
            stringResource(Res.string.combine_mixing_maps_below, progress.sourceName, blending.done, countOf(Res.plurals.count_tile, blending.total))
        },
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
    val fraction = when {
        blending != null -> if (blending.total == 0) 1f else blending.done.toFloat() / blending.total
        copying != null -> if (copying.total == 0) 1f else copying.done.toFloat() / copying.total
        else -> (progress.index - 1f) / progress.count
    }
    Box(Modifier.fillMaxWidth().height(6.dp).background(MaterialTheme.colorScheme.surfaceContainer, RoundedCornerShape(3.dp))) {
        Box(Modifier.fillMaxWidth(fraction.coerceIn(0f, 1f)).height(6.dp).background(MaterialTheme.colorScheme.primary, RoundedCornerShape(3.dp)))
    }
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        HelpText(
            saveTimeText(state.saveStartedAt, blending ?: copying, stage = stringResource(if (blending != null) Res.string.combine_stage_drawing else Res.string.combine_stage_copying)),
            Modifier.weight(1f),
        )
        FormButton(stringResource(Res.string.common_cancel), viewModel::cancel, icon = Icons.Outlined.Close, height = 36.dp)
    }
}

/** A map to add: its box, its name in monospace, and its zoom levels (raster) or size (vector). */
@Composable
private fun AvailableRow(file: OfflineMapFile, info: OfflineMapInfo?, formatter: DisplayFormatter, enabled: Boolean, onToggle: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).toggleable(false, enabled = enabled, role = Role.Checkbox) { onToggle() }.padding(horizontal = 4.dp, vertical = 7.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SmallTickBox(false)
        Text(file.name, fontFamily = FontFamily.Monospace, fontSize = 12.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        val meta = when {
            file.kind == OfflineMapKind.Raster && info != null -> "z ${info.minZoom}–${info.maxZoom}"
            else -> file.sizeBytes.takeIf { it > 0 }?.let(formatter::size)
        }
        meta?.let { Text(it, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) }
    }
}
