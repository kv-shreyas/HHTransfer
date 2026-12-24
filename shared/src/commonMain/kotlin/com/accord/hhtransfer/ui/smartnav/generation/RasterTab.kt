package com.accord.hhtransfer.ui.smartnav.generation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.accord.hhtransfer.domain.model.FileExtensions
import com.accord.hhtransfer.domain.model.MapTool
import com.accord.hhtransfer.domain.model.RasterTileFormat
import com.accord.hhtransfer.presentation.common.labelRes
import com.accord.hhtransfer.presentation.maps.MapGenerationUiState
import com.accord.hhtransfer.presentation.maps.MapGenerationViewModel
import com.accord.hhtransfer.presentation.port.DisplayFormatter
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
import com.accord.hhtransfer.ui.smartnav.common.FieldLabel
import com.accord.hhtransfer.ui.smartnav.common.FormButton
import com.accord.hhtransfer.ui.smartnav.common.FormField
import com.accord.hhtransfer.ui.smartnav.common.FormSection
import com.accord.hhtransfer.ui.smartnav.common.HelpText
import com.accord.hhtransfer.ui.smartnav.common.PillToggle
import com.accord.hhtransfer.ui.smartnav.common.SquareButton
import com.accord.hhtransfer.ui.smartnav.common.countOf
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun RasterTab(state: MapGenerationUiState, viewModel: MapGenerationViewModel, workDirectory: String, formatter: DisplayFormatter, onOpenTools: () -> Unit) {
    val form = state.raster
    val edit = viewModel::editRaster

    FormSection(stringResource(Res.string.gen_1_images), stringResource(Res.string.gen_maps_imagery_say_where_they)) {
        form.sources.forEachIndexed { index, file ->
            SourceRow(file, formatter, onRemove = { viewModel.removeRasterSource(index) }) {
                if (index > 0) SquareButton(Icons.Outlined.ExpandLess, stringResource(Res.string.gen_move_up_shown_over_images), { viewModel.moveRasterSource(index, -1) })
                if (index < form.sources.lastIndex) SquareButton(Icons.Outlined.ExpandMore, stringResource(Res.string.gen_move_down), { viewModel.moveRasterSource(index, 1) })
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            FormButton(stringResource(Res.string.gen_add_image), viewModel::addRasterSource, icon = Icons.Outlined.Add)
            HelpText(stringResource(Res.string.gen_scan_without_position_needs_placing), Modifier.weight(1f))
        }
    }

    FormSection(stringResource(Res.string.gen_2_tiles), stringResource(Res.string.gen_how_far_out_map_goes)) {
        FormField(stringResource(Res.string.gen_name), form.name, { v -> edit { it.copy(name = v) } }, suffix = FileExtensions.RASTER_MAP_SUFFIX)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            FormField(stringResource(Res.string.gen_lowest_zoom), form.minZoom, { v -> edit { it.copy(minZoom = v) } }, Modifier.weight(1f), mono = true, numeric = true)
            FormField(
                stringResource(Res.string.gen_highest_zoom), form.maxZoom, { v -> edit { it.copy(maxZoom = v) } }, Modifier.weight(1f),
                placeholder = stringResource(Res.string.gen_images_own_detail), mono = true, numeric = true,
            )
        }
        HelpText(stringResource(Res.string.gen_each_level_more_four_times))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            FieldLabel(stringResource(Res.string.gen_tile_format))
            PillToggle(RasterTileFormat.entries.map { it to stringResource(it.labelRes) }, form.format, { format -> edit { it.copy(format = format) } }, fontSize = 12.sp)
        }
        if (form.format == RasterTileFormat.Jpeg) {
            FormField(stringResource(Res.string.gen_jpeg_quality_1_100), form.quality, { v -> edit { it.copy(quality = v) } }, Modifier.width(240.dp), mono = true, numeric = true)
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
