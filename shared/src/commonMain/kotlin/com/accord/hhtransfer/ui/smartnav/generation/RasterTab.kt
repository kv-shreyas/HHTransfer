package com.accord.hhtransfer.ui.smartnav.generation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.accord.hhtransfer.domain.model.FileExtensions
import com.accord.hhtransfer.domain.model.MapTool
import com.accord.hhtransfer.domain.model.RasterTileFormat
import com.accord.hhtransfer.presentation.common.labelRes
import com.accord.hhtransfer.presentation.maps.MapGenerationUiState
import com.accord.hhtransfer.presentation.maps.MapGenerationViewModel
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.count_image
import com.accord.hhtransfer.resources.gen_1_images
import com.accord.hhtransfer.resources.gen_2_tiles
import com.accord.hhtransfer.resources.gen_add_image
import com.accord.hhtransfer.resources.gen_detail_joined
import com.accord.hhtransfer.resources.gen_each_level_more_four_times
import com.accord.hhtransfer.resources.gen_highest_zoom
import com.accord.hhtransfer.resources.gen_how_far_out_map_goes
import com.accord.hhtransfer.resources.gen_images_own_detail
import com.accord.hhtransfer.resources.gen_jpeg_quality_1_100
import com.accord.hhtransfer.resources.gen_lowest_zoom
import com.accord.hhtransfer.resources.gen_maps_imagery_say_where_they
import com.accord.hhtransfer.resources.gen_move_down
import com.accord.hhtransfer.resources.gen_move_up_shown_over_images
import com.accord.hhtransfer.resources.gen_name
import com.accord.hhtransfer.resources.gen_scan_without_position_needs_placing
import com.accord.hhtransfer.resources.gen_smartnavs_json
import com.accord.hhtransfer.resources.gen_tile_format
import com.accord.hhtransfer.resources.gen_your_map
import com.accord.hhtransfer.ui.components.TooltipIconButton
import com.accord.hhtransfer.ui.smartnav.common.Card
import com.accord.hhtransfer.ui.smartnav.common.CardHeader
import com.accord.hhtransfer.ui.smartnav.common.Muted
import com.accord.hhtransfer.ui.smartnav.common.SecondaryButton
import com.accord.hhtransfer.ui.smartnav.common.Tile
import com.accord.hhtransfer.ui.smartnav.common.countOf
import com.accord.hhtransfer.ui.theme.CodeTextStyle
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun RasterTab(state: MapGenerationUiState, viewModel: MapGenerationViewModel, workDirectory: String, onOpenTools: () -> Unit) {
    val form = state.raster
    val edit = viewModel::editRaster

    Card(Modifier.fillMaxWidth()) {
        CardHeader(stringResource(Res.string.gen_1_images), stringResource(Res.string.gen_maps_imagery_say_where_they))
        form.sources.forEachIndexed { index, file ->
            SourceRow(file, onRemove = { viewModel.removeRasterSource(index) }) {
                TooltipIconButton(Icons.Outlined.ArrowUpward, stringResource(Res.string.gen_move_up_shown_over_images), { viewModel.moveRasterSource(index, -1) }, enabled = index > 0)
                TooltipIconButton(Icons.Outlined.ArrowDownward, stringResource(Res.string.gen_move_down), { viewModel.moveRasterSource(index, 1) }, enabled = index < form.sources.lastIndex)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            SecondaryButton(stringResource(Res.string.gen_add_image), viewModel::addRasterSource, icon = Icons.Outlined.Add)
            Muted(stringResource(Res.string.gen_scan_without_position_needs_placing))
        }
    }

    Card(Modifier.fillMaxWidth()) {
        CardHeader(stringResource(Res.string.gen_2_tiles), stringResource(Res.string.gen_how_far_out_map_goes))
        OutlinedTextField(
            form.name, { v -> edit { it.copy(name = v) } }, label = { Text(stringResource(Res.string.gen_name)) }, suffix = { Text(FileExtensions.RASTER_MAP_SUFFIX, style = CodeTextStyle) },
            singleLine = true, shape = MaterialTheme.shapes.small, modifier = Modifier.fillMaxWidth(),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            NumberField(stringResource(Res.string.gen_lowest_zoom), form.minZoom, Modifier.weight(1f)) { v -> edit { it.copy(minZoom = v) } }
            NumberField(stringResource(Res.string.gen_highest_zoom), form.maxZoom, Modifier.weight(1f), placeholder = stringResource(Res.string.gen_images_own_detail)) { v -> edit { it.copy(maxZoom = v) } }
        }
        Muted(stringResource(Res.string.gen_each_level_more_four_times))
        Text(stringResource(Res.string.gen_tile_format), style = MaterialTheme.typography.labelLarge)
        SingleChoiceSegmentedButtonRow(Modifier.widthIn(max = 640.dp).fillMaxWidth()) {
            RasterTileFormat.entries.forEachIndexed { index, format ->
                SegmentedButton(form.format == format, { edit { it.copy(format = format) } }, SegmentedButtonDefaults.itemShape(index, RasterTileFormat.entries.size)) {
                    Text(stringResource(format.labelRes), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        if (form.format == RasterTileFormat.Jpeg) {
            NumberField(stringResource(Res.string.gen_jpeg_quality_1_100), form.quality, Modifier.width(240.dp)) { v -> edit { it.copy(quality = v) } }
        }
    }

    LaunchedEffect(form, workDirectory) { viewModel.estimateRaster(workDirectory) }
    GenerateFooter(
        what = "${form.name.trim().ifEmpty { stringResource(Res.string.gen_your_map) }}${FileExtensions.RASTER_MAP_SUFFIX}",
        detail = listOfNotNull(countOf(Res.plurals.count_image, form.sources.size), stringResource(Res.string.gen_detail_joined).takeIf { form.sources.size > 1 }, stringResource(Res.string.gen_smartnavs_json)).joinToString(" · "),
        missing = state.missing(setOf(MapTool.Gdal)),
        busy = state.job?.running == true,
        estimate = state.rasterEstimate,
        onOpenTools = onOpenTools,
        onGenerate = { viewModel.generateRaster(workDirectory) },
    )
}
