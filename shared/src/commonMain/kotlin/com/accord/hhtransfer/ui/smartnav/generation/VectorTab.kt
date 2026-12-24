package com.accord.hhtransfer.ui.smartnav.generation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.accord.hhtransfer.domain.model.FileExtensions
import com.accord.hhtransfer.domain.model.MapTool
import com.accord.hhtransfer.presentation.maps.MapGenerationUiState
import com.accord.hhtransfer.presentation.maps.MapGenerationViewModel
import com.accord.hhtransfer.presentation.port.DisplayFormatter
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.common_remove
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
import com.accord.hhtransfer.resources.gen_just_rectangle
import com.accord.hhtransfer.resources.gen_leave_out_what_map_doesnt
import com.accord.hhtransfer.resources.gen_mapwriters_own
import com.accord.hhtransfer.resources.gen_memory_faster_city
import com.accord.hhtransfer.resources.gen_name
import com.accord.hhtransfer.resources.gen_name_languages
import com.accord.hhtransfer.resources.gen_no_theme
import com.accord.hhtransfer.resources.gen_north
import com.accord.hhtransfer.resources.gen_pick_tag_mapping
import com.accord.hhtransfer.resources.gen_pick_theme
import com.accord.hhtransfer.resources.gen_places_search_needs_poi_writer
import com.accord.hhtransfer.resources.gen_routing_data_gh_folder
import com.accord.hhtransfer.resources.gen_saved_name_work_directorys_map
import com.accord.hhtransfer.resources.gen_search_data_sqlite
import com.accord.hhtransfer.resources.gen_south
import com.accord.hhtransfer.resources.gen_start_latitude
import com.accord.hhtransfer.resources.gen_start_longitude
import com.accord.hhtransfer.resources.gen_start_zoom
import com.accord.hhtransfer.resources.gen_stored_map
import com.accord.hhtransfer.resources.gen_west
import com.accord.hhtransfer.resources.gen_whole_data_just_rectangle_like
import com.accord.hhtransfer.resources.gen_whole_of_data
import com.accord.hhtransfer.resources.gen_work
import com.accord.hhtransfer.resources.gen_your_map
import com.accord.hhtransfer.ui.smartnav.common.CheckRow
import com.accord.hhtransfer.ui.smartnav.common.FieldLabel
import com.accord.hhtransfer.ui.smartnav.common.FileField
import com.accord.hhtransfer.ui.smartnav.common.FormButton
import com.accord.hhtransfer.ui.smartnav.common.FormField
import com.accord.hhtransfer.ui.smartnav.common.FormSection
import com.accord.hhtransfer.ui.smartnav.common.HelpText
import com.accord.hhtransfer.ui.smartnav.common.PillToggle
import com.accord.hhtransfer.ui.smartnav.common.WarningNote
import com.accord.hhtransfer.ui.smartnav.common.countOf
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun VectorTab(state: MapGenerationUiState, viewModel: MapGenerationViewModel, workDirectory: String, formatter: DisplayFormatter, onOpenTools: () -> Unit) {
    val form = state.vector
    val edit = viewModel::editVector

    FormSection(stringResource(Res.string.gen_1_openstreetmap_data), stringResource(Res.string.gen_get_them_from_download_geofabrik)) {
        form.sources.forEachIndexed { index, file -> SourceRow(file, formatter, onRemove = { viewModel.removeVectorSource(index) }) }
        Row { FormButton(stringResource(Res.string.gen_add_osm_pbf_file), viewModel::addVectorSource, icon = Icons.Outlined.Add) }
    }

    FormSection(stringResource(Res.string.gen_2_area), stringResource(Res.string.gen_whole_data_just_rectangle_like)) {
        PillToggle(
            listOf(false to stringResource(Res.string.gen_whole_of_data), true to stringResource(Res.string.gen_just_rectangle)),
            selected = form.limitArea,
            onSelect = { on -> edit { it.copy(limitArea = on) } },
        )
        if (form.limitArea) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FormField(stringResource(Res.string.gen_north), form.north, { v -> edit { it.copy(north = v) } }, Modifier.weight(1f), mono = true, numeric = true)
                FormField(stringResource(Res.string.gen_south), form.south, { v -> edit { it.copy(south = v) } }, Modifier.weight(1f), mono = true, numeric = true)
                FormField(stringResource(Res.string.gen_west), form.west, { v -> edit { it.copy(west = v) } }, Modifier.weight(1f), mono = true, numeric = true)
                FormField(stringResource(Res.string.gen_east), form.east, { v -> edit { it.copy(east = v) } }, Modifier.weight(1f), mono = true, numeric = true)
            }
            HelpText(stringResource(Res.string.gen_degrees_latitude_north_south_longitude))
        }
    }

    FormSection(stringResource(Res.string.gen_3_map), stringResource(Res.string.gen_saved_name_work_directorys_map)) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            FormField(stringResource(Res.string.gen_name), form.name, { v -> edit { it.copy(name = v) } }, Modifier.weight(2f), suffix = FileExtensions.VECTOR_MAP_SUFFIX)
            FormField(stringResource(Res.string.gen_name_languages), form.languages, { v -> edit { it.copy(languages = v) } }, Modifier.weight(1f), placeholder = "en,hi")
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            FormField(stringResource(Res.string.gen_start_latitude), form.startLatitude, { v -> edit { it.copy(startLatitude = v) } }, Modifier.weight(1f), mono = true, numeric = true)
            FormField(stringResource(Res.string.gen_start_longitude), form.startLongitude, { v -> edit { it.copy(startLongitude = v) } }, Modifier.weight(1f), mono = true, numeric = true)
            FormField(stringResource(Res.string.gen_start_zoom), form.startZoom, { v -> edit { it.copy(startZoom = v) } }, Modifier.width(110.dp), mono = true, numeric = true)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            FileField(
                stringResource(Res.string.gen_pick_tag_mapping), form.tagMapping?.name, stringResource(Res.string.gen_mapwriters_own),
                onChoose = viewModel::chooseTagMapping, onClear = { edit { it.copy(tagMapping = null) } },
                clearLabel = stringResource(Res.string.common_remove), modifier = Modifier.weight(1f),
            )
            FileField(
                stringResource(Res.string.gen_pick_theme), form.theme?.name, stringResource(Res.string.gen_no_theme),
                onChoose = viewModel::chooseTheme, onClear = { edit { it.copy(theme = null) } },
                clearLabel = stringResource(Res.string.common_remove), modifier = Modifier.weight(1f),
            )
        }
        FormField(stringResource(Res.string.gen_comment), form.comment, { v -> edit { it.copy(comment = v) } }, placeholder = stringResource(Res.string.gen_stored_map))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            FieldLabel(stringResource(Res.string.gen_work))
            PillToggle(
                listOf(true to stringResource(Res.string.gen_disk_country), false to stringResource(Res.string.gen_memory_faster_city)),
                selected = form.onDisk,
                onSelect = { onDisk -> edit { it.copy(onDisk = onDisk) } },
                fontSize = 12.sp,
            )
        }
    }

    FormSection(stringResource(Res.string.gen_4_smartnav_map_set_optional), stringResource(Res.string.gen_files_smartnav_keeps_beside_map)) {
        Column {
            CheckRow(stringResource(Res.string.gen_leave_out_what_map_doesnt), stringResource(Res.string.gen_faster_drops_data_tag_mapping), form.leaveOutUnused, { on -> edit { it.copy(leaveOutUnused = on) } })
            CheckRow(stringResource(Res.string.gen_search_data_sqlite), stringResource(Res.string.gen_places_search_needs_poi_writer), form.withSearch, { on -> edit { it.copy(withSearch = on) } })
            CheckRow(stringResource(Res.string.gen_routing_data_gh_folder), stringResource(Res.string.gen_car_motorcycle_foot_routing_needs), form.withRouting, { on -> edit { it.copy(withRouting = on) } }) {
                if (form.withRouting) WarningNote(stringResource(Res.string.gen_handhelds_only_read_routing_data), Modifier.padding(top = 6.dp))
            }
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
