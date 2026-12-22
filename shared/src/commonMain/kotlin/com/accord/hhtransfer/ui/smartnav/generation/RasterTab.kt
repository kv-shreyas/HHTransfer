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
import com.accord.hhtransfer.domain.model.MapTool
import com.accord.hhtransfer.domain.model.RasterTileFormat
import com.accord.hhtransfer.presentation.maps.MapGenerationUiState
import com.accord.hhtransfer.presentation.maps.MapGenerationViewModel
import com.accord.hhtransfer.ui.components.TooltipIconButton
import com.accord.hhtransfer.ui.smartnav.Card
import com.accord.hhtransfer.ui.smartnav.CardHeader
import com.accord.hhtransfer.ui.smartnav.Muted
import com.accord.hhtransfer.ui.smartnav.SecondaryButton
import com.accord.hhtransfer.ui.smartnav.Tile
import com.accord.hhtransfer.ui.smartnav.plural
import com.accord.hhtransfer.ui.theme.CodeTextStyle
import com.accord.hhtransfer.domain.model.FileExtensions
import com.accord.hhtransfer.presentation.common.labelRes
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun RasterTab(state: MapGenerationUiState, viewModel: MapGenerationViewModel, workDirectory: String, onOpenTools: () -> Unit) {
    val form = state.raster
    val edit = viewModel::editRaster

    Card(Modifier.fillMaxWidth()) {
        CardHeader("1 · Images", "Maps or imagery that say where they are on Earth, such as GeoTIFF. Two or more are joined into one: the one higher in the list shows where they overlap.")
        form.sources.forEachIndexed { index, file ->
            SourceRow(file, onRemove = { viewModel.removeRasterSource(index) }) {
                TooltipIconButton(Icons.Outlined.ArrowUpward, "Move up: shown over the images below", { viewModel.moveRasterSource(index, -1) }, enabled = index > 0)
                TooltipIconButton(Icons.Outlined.ArrowDownward, "Move down", { viewModel.moveRasterSource(index, 1) }, enabled = index < form.sources.lastIndex)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            SecondaryButton("Add image…", viewModel::addRasterSource, icon = Icons.Outlined.Add)
            Muted("A scan without position needs placing first, for example with QGIS's Georeferencer.")
        }
    }

    Card(Modifier.fillMaxWidth()) {
        CardHeader("2 · Tiles", "How far in and out the map goes, and how its tiles are stored.")
        OutlinedTextField(
            form.name, { v -> edit { it.copy(name = v) } }, label = { Text("Name") }, suffix = { Text(FileExtensions.RASTER_MAP_SUFFIX, style = CodeTextStyle) },
            singleLine = true, shape = MaterialTheme.shapes.small, modifier = Modifier.fillMaxWidth(),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            NumberField("Lowest zoom", form.minZoom, Modifier.weight(1f)) { v -> edit { it.copy(minZoom = v) } }
            NumberField("Highest zoom", form.maxZoom, Modifier.weight(1f), placeholder = "The images' own detail") { v -> edit { it.copy(maxZoom = v) } }
        }
        Muted("Each level more is four times the tiles. Leave the highest empty to stop at the images' own detail; a higher one only enlarges them.")
        Text("Tile format", style = MaterialTheme.typography.labelLarge)
        SingleChoiceSegmentedButtonRow(Modifier.widthIn(max = 640.dp).fillMaxWidth()) {
            RasterTileFormat.entries.forEachIndexed { index, format ->
                SegmentedButton(form.format == format, { edit { it.copy(format = format) } }, SegmentedButtonDefaults.itemShape(index, RasterTileFormat.entries.size)) {
                    Text(stringResource(format.labelRes), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        if (form.format == RasterTileFormat.Jpeg) {
            NumberField("JPEG quality (1 to 100)", form.quality, Modifier.width(240.dp)) { v -> edit { it.copy(quality = v) } }
        }
    }

    LaunchedEffect(form, workDirectory) { viewModel.estimateRaster(workDirectory) }
    GenerateFooter(
        what = "${form.name.trim().ifEmpty { "Your map" }}${FileExtensions.RASTER_MAP_SUFFIX}",
        detail = listOfNotNull(plural(form.sources.size, "image"), "joined".takeIf { form.sources.size > 1 }, "with SmartNav's .json").joinToString(" · "),
        missing = state.missing(setOf(MapTool.Gdal)),
        busy = state.job?.running == true,
        estimate = state.rasterEstimate,
        onOpenTools = onOpenTools,
        onGenerate = { viewModel.generateRaster(workDirectory) },
    )
}
