package com.accord.hhtransfer.ui.smartnav.generation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.accord.hhtransfer.domain.model.FileExtensions
import com.accord.hhtransfer.domain.model.MapTool
import com.accord.hhtransfer.presentation.maps.MapGenerationUiState
import com.accord.hhtransfer.presentation.maps.MapGenerationViewModel
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.count_source_file
import com.accord.hhtransfer.resources.gen_1_openstreetmap_data
import com.accord.hhtransfer.resources.gen_2_area
import com.accord.hhtransfer.resources.gen_3_map
import com.accord.hhtransfer.resources.gen_4_smartnav_map_set_optional
import com.accord.hhtransfer.resources.gen_add_osm_pbf_file
import com.accord.hhtransfer.resources.gen_car_motorcycle_foot_routing_needs
import com.accord.hhtransfer.resources.gen_comment
import com.accord.hhtransfer.resources.gen_degrees_latitude_north_south_longitude
import com.accord.hhtransfer.resources.gen_detail_merged
import com.accord.hhtransfer.resources.gen_detail_routing
import com.accord.hhtransfer.resources.gen_detail_search
import com.accord.hhtransfer.resources.gen_disk_country
import com.accord.hhtransfer.resources.gen_east
import com.accord.hhtransfer.resources.gen_faster_drops_data_tag_mapping
import com.accord.hhtransfer.resources.gen_files_smartnav_keeps_beside_map
import com.accord.hhtransfer.resources.gen_get_them_from_download_geofabrik
import com.accord.hhtransfer.resources.gen_handhelds_only_read_routing_data
import com.accord.hhtransfer.resources.gen_leave_out_what_map_doesnt
import com.accord.hhtransfer.resources.gen_memory_faster_city
import com.accord.hhtransfer.resources.gen_name
import com.accord.hhtransfer.resources.gen_name_languages
import com.accord.hhtransfer.resources.gen_north
import com.accord.hhtransfer.resources.gen_osm_pbf_files_build_from
import com.accord.hhtransfer.resources.gen_pick_tag_mapping
import com.accord.hhtransfer.resources.gen_pick_theme
import com.accord.hhtransfer.resources.gen_places_search_needs_poi_writer
import com.accord.hhtransfer.resources.gen_put_beside_map_xml_icon
import com.accord.hhtransfer.resources.gen_routing_data_gh_folder
import com.accord.hhtransfer.resources.gen_saved_name_work_directorys_map
import com.accord.hhtransfer.resources.gen_search_data_sqlite
import com.accord.hhtransfer.resources.gen_south
import com.accord.hhtransfer.resources.gen_start_latitude
import com.accord.hhtransfer.resources.gen_start_longitude
import com.accord.hhtransfer.resources.gen_start_zoom
import com.accord.hhtransfer.resources.gen_stored_map
import com.accord.hhtransfer.resources.gen_west
import com.accord.hhtransfer.resources.gen_what_map_called_how_written
import com.accord.hhtransfer.resources.gen_which_openstreetmap_tags_go_into
import com.accord.hhtransfer.resources.gen_whole_data_just_rectangle_like
import com.accord.hhtransfer.resources.gen_work
import com.accord.hhtransfer.resources.gen_your_map
import com.accord.hhtransfer.ui.smartnav.common.Card
import com.accord.hhtransfer.ui.smartnav.common.CardHeader
import com.accord.hhtransfer.ui.smartnav.common.InfoCallout
import com.accord.hhtransfer.ui.smartnav.common.Muted
import com.accord.hhtransfer.ui.smartnav.common.SecondaryButton
import com.accord.hhtransfer.ui.smartnav.common.countOf
import com.accord.hhtransfer.ui.theme.CodeTextStyle
import com.accord.hhtransfer.ui.theme.HHTheme
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun VectorTab(state: MapGenerationUiState, viewModel: MapGenerationViewModel, workDirectory: String, onOpenTools: () -> Unit) {
    val form = state.vector
    val edit = viewModel::editVector

    Card(Modifier.fillMaxWidth()) {
        CardHeader(stringResource(Res.string.gen_1_openstreetmap_data), stringResource(Res.string.gen_osm_pbf_files_build_from))
        form.sources.forEachIndexed { index, file -> SourceRow(file, onRemove = { viewModel.removeVectorSource(index) }) }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            SecondaryButton(stringResource(Res.string.gen_add_osm_pbf_file), viewModel::addVectorSource, icon = Icons.Outlined.Add)
            Muted(stringResource(Res.string.gen_get_them_from_download_geofabrik))
        }
    }

    Card(Modifier.fillMaxWidth()) {
        CardHeader(stringResource(Res.string.gen_2_area), stringResource(Res.string.gen_whole_data_just_rectangle_like)) {
            Switch(form.limitArea, { on -> edit { it.copy(limitArea = on) } })
        }
        if (form.limitArea) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                NumberField(stringResource(Res.string.gen_north), form.north, Modifier.weight(1f)) { v -> edit { it.copy(north = v) } }
                NumberField(stringResource(Res.string.gen_south), form.south, Modifier.weight(1f)) { v -> edit { it.copy(south = v) } }
                NumberField(stringResource(Res.string.gen_west), form.west, Modifier.weight(1f)) { v -> edit { it.copy(west = v) } }
                NumberField(stringResource(Res.string.gen_east), form.east, Modifier.weight(1f)) { v -> edit { it.copy(east = v) } }
            }
            Muted(stringResource(Res.string.gen_degrees_latitude_north_south_longitude))
        }
    }

    Card(Modifier.fillMaxWidth()) {
        CardHeader(stringResource(Res.string.gen_3_map), stringResource(Res.string.gen_what_map_called_how_written))
        OutlinedTextField(
            form.name, { v -> edit { it.copy(name = v) } }, label = { Text(stringResource(Res.string.gen_name)) }, suffix = { Text(FileExtensions.VECTOR_MAP_SUFFIX, style = CodeTextStyle) },
            singleLine = true, shape = MaterialTheme.shapes.small, modifier = Modifier.fillMaxWidth(),
            supportingText = { Text(stringResource(Res.string.gen_saved_name_work_directorys_map)) },
        )
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            LabelledField(stringResource(Res.string.gen_name_languages), form.languages, "en,hi", Modifier.weight(1f)) { v -> edit { it.copy(languages = v) } }
            LabelledField(stringResource(Res.string.gen_comment), form.comment, stringResource(Res.string.gen_stored_map), Modifier.weight(2f)) { v -> edit { it.copy(comment = v) } }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            NumberField(stringResource(Res.string.gen_start_latitude), form.startLatitude, Modifier.weight(1f)) { v -> edit { it.copy(startLatitude = v) } }
            NumberField(stringResource(Res.string.gen_start_longitude), form.startLongitude, Modifier.weight(1f)) { v -> edit { it.copy(startLongitude = v) } }
            NumberField(stringResource(Res.string.gen_start_zoom), form.startZoom, Modifier.weight(1f)) { v -> edit { it.copy(startZoom = v) } }
        }
        FileChoice(
            stringResource(Res.string.gen_pick_tag_mapping), form.tagMapping,
            stringResource(Res.string.gen_which_openstreetmap_tags_go_into),
            onChoose = viewModel::chooseTagMapping, onClear = { edit { it.copy(tagMapping = null) } },
        )
        FileChoice(
            stringResource(Res.string.gen_pick_theme), form.theme,
            stringResource(Res.string.gen_put_beside_map_xml_icon),
            onChoose = viewModel::chooseTheme, onClear = { edit { it.copy(theme = null) } },
        )
        Text(stringResource(Res.string.gen_work), style = MaterialTheme.typography.labelLarge)
        SingleChoiceSegmentedButtonRow(Modifier.widthIn(max = 520.dp).fillMaxWidth()) {
            listOf(true to stringResource(Res.string.gen_disk_country), false to stringResource(Res.string.gen_memory_faster_city)).forEachIndexed { index, (onDisk, label) ->
                SegmentedButton(form.onDisk == onDisk, { edit { it.copy(onDisk = onDisk) } }, SegmentedButtonDefaults.itemShape(index, 2)) { Text(label, maxLines = 1) }
            }
        }
    }

    Card(Modifier.fillMaxWidth()) {
        CardHeader(stringResource(Res.string.gen_4_smartnav_map_set_optional), stringResource(Res.string.gen_files_smartnav_keeps_beside_map))
        SwitchRow(
            stringResource(Res.string.gen_leave_out_what_map_doesnt),
            stringResource(Res.string.gen_faster_drops_data_tag_mapping),
            form.leaveOutUnused,
        ) { on -> edit { it.copy(leaveOutUnused = on) } }
        SwitchRow(stringResource(Res.string.gen_search_data_sqlite), stringResource(Res.string.gen_places_search_needs_poi_writer), form.withSearch) { on -> edit { it.copy(withSearch = on) } }
        SwitchRow(stringResource(Res.string.gen_routing_data_gh_folder), stringResource(Res.string.gen_car_motorcycle_foot_routing_needs), form.withRouting) { on -> edit { it.copy(withRouting = on) } }
        if (form.withRouting) {
            InfoCallout(
                stringResource(Res.string.gen_handhelds_only_read_routing_data),
                tone = HHTheme.colors.warning, icon = Icons.Outlined.WarningAmber,
            )
        }
    }

    val needed = form.toRequest().getOrNull()?.requiredTools ?: setOf(MapTool.Java, MapTool.Osmosis, MapTool.MapWriter)
    // Worked out again whenever the form changes: more data, more steps, a longer job.
    LaunchedEffect(form, workDirectory) { viewModel.estimateVector(workDirectory) }
    GenerateFooter(
        what = "${form.name.trim().ifEmpty { stringResource(Res.string.gen_your_map) }}${FileExtensions.VECTOR_MAP_SUFFIX}",
        detail = listOfNotNull(
            countOf(Res.plurals.count_source_file, form.sources.size),
            stringResource(Res.string.gen_detail_merged).takeIf { form.sources.size > 1 },
            stringResource(Res.string.gen_detail_search).takeIf { form.withSearch },
            stringResource(Res.string.gen_detail_routing).takeIf { form.withRouting },
        ).joinToString(" · "),
        missing = state.missing(needed),
        busy = state.job?.running == true,
        estimate = state.vectorEstimate,
        onOpenTools = onOpenTools,
        onGenerate = { viewModel.generateVector(workDirectory) },
    )
}
