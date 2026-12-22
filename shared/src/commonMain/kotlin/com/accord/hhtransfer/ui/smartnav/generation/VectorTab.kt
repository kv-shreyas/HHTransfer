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
import com.accord.hhtransfer.domain.model.MapTool
import com.accord.hhtransfer.presentation.maps.MapGenerationUiState
import com.accord.hhtransfer.presentation.maps.MapGenerationViewModel
import com.accord.hhtransfer.ui.smartnav.Card
import com.accord.hhtransfer.ui.smartnav.CardHeader
import com.accord.hhtransfer.ui.smartnav.InfoCallout
import com.accord.hhtransfer.ui.smartnav.Muted
import com.accord.hhtransfer.ui.smartnav.SecondaryButton
import com.accord.hhtransfer.ui.smartnav.plural
import com.accord.hhtransfer.ui.theme.CodeTextStyle
import com.accord.hhtransfer.ui.theme.HHTheme
import com.accord.hhtransfer.domain.model.FileExtensions

@Composable
internal fun VectorTab(state: MapGenerationUiState, viewModel: MapGenerationViewModel, workDirectory: String, onOpenTools: () -> Unit) {
    val form = state.vector
    val edit = viewModel::editVector

    Card(Modifier.fillMaxWidth()) {
        CardHeader("1 · OpenStreetMap data", "The .osm.pbf files to build from. Two or more are merged into one map: that's how vector maps are joined.")
        form.sources.forEachIndexed { index, file -> SourceRow(file, onRemove = { viewModel.removeVectorSource(index) }) }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            SecondaryButton("Add .osm.pbf file…", viewModel::addVectorSource, icon = Icons.Outlined.Add)
            Muted("Get them from download.geofabrik.de. When merging, use files downloaded the same day.")
        }
    }

    Card(Modifier.fillMaxWidth()) {
        CardHeader("2 · Area", "The whole of the data, or just a rectangle of it, like one city out of a country.") {
            Switch(form.limitArea, { on -> edit { it.copy(limitArea = on) } })
        }
        if (form.limitArea) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                NumberField("North", form.north, Modifier.weight(1f)) { v -> edit { it.copy(north = v) } }
                NumberField("South", form.south, Modifier.weight(1f)) { v -> edit { it.copy(south = v) } }
                NumberField("West", form.west, Modifier.weight(1f)) { v -> edit { it.copy(west = v) } }
                NumberField("East", form.east, Modifier.weight(1f)) { v -> edit { it.copy(east = v) } }
            }
            Muted("In degrees: latitude for north and south, longitude for west and east. Delhi is about 28.4 to 28.9 N, 76.8 to 77.4 E.")
        }
    }

    Card(Modifier.fillMaxWidth()) {
        CardHeader("3 · Map", "What the .map is called and how it is written.")
        OutlinedTextField(
            form.name, { v -> edit { it.copy(name = v) } }, label = { Text("Name") }, suffix = { Text(FileExtensions.VECTOR_MAP_SUFFIX, style = CodeTextStyle) },
            singleLine = true, shape = MaterialTheme.shapes.small, modifier = Modifier.fillMaxWidth(),
            supportingText = { Text("Saved as this name in the work directory's map-generation folder. SmartNav finds the theme, search data and routing named the same.") },
        )
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            LabelledField("Name languages", form.languages, "en,hi", Modifier.weight(1f)) { v -> edit { it.copy(languages = v) } }
            LabelledField("Comment", form.comment, "Stored in the map", Modifier.weight(2f)) { v -> edit { it.copy(comment = v) } }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            NumberField("Start latitude", form.startLatitude, Modifier.weight(1f)) { v -> edit { it.copy(startLatitude = v) } }
            NumberField("Start longitude", form.startLongitude, Modifier.weight(1f)) { v -> edit { it.copy(startLongitude = v) } }
            NumberField("Start zoom", form.startZoom, Modifier.weight(1f)) { v -> edit { it.copy(startZoom = v) } }
        }
        FileChoice(
            "Tag mapping", form.tagMapping,
            "Which OpenStreetMap tags go into the map. Leave it to use the map-writer's own; a theme like Elevate needs the tags it was written for.",
            onChoose = viewModel::chooseTagMapping, onClear = { edit { it.copy(tagMapping = null) } },
        )
        FileChoice(
            "Theme", form.theme,
            "Put beside the map as its .xml, with the icon folders it uses, so the handhelds draw it with this theme.",
            onChoose = viewModel::chooseTheme, onClear = { edit { it.copy(theme = null) } },
        )
        Text("Work", style = MaterialTheme.typography.labelLarge)
        SingleChoiceSegmentedButtonRow(Modifier.widthIn(max = 520.dp).fillMaxWidth()) {
            listOf(true to "On disk: for a country", false to "In memory: faster, a city").forEachIndexed { index, (onDisk, label) ->
                SegmentedButton(form.onDisk == onDisk, { edit { it.copy(onDisk = onDisk) } }, SegmentedButtonDefaults.itemShape(index, 2)) { Text(label, maxLines = 1) }
            }
        }
    }

    Card(Modifier.fillMaxWidth()) {
        CardHeader("4 · SmartNav map set (optional)", "The files SmartNav keeps beside the map, built from the same data, so search and routing match what's drawn.")
        SwitchRow(
            "Leave out what the map doesn't show",
            "Faster: drops data the tag mapping doesn't use before writing, and gives routing just the roads. The map is the same. Needs osmium.",
            form.leaveOutUnused,
        ) { on -> edit { it.copy(leaveOutUnused = on) } }
        SwitchRow("Search data (.sqlite)", "Places to search for. Needs the POI-writer plug-in.", form.withSearch) { on -> edit { it.copy(withSearch = on) } }
        SwitchRow("Routing data (-gh folder)", "Car, motorcycle and foot routing. Needs GraphHopper; for India, expect hours.", form.withRouting) { on -> edit { it.copy(withRouting = on) } }
        if (form.withRouting) {
            InfoCallout(
                "The handhelds only read routing data from the GraphHopper version SmartNav includes. Choose that version on the Tools tab, or the routing won't load on the devices.",
                tone = HHTheme.colors.warning, icon = Icons.Outlined.WarningAmber,
            )
        }
    }

    val needed = form.toRequest().getOrNull()?.requiredTools ?: setOf(MapTool.Java, MapTool.Osmosis, MapTool.MapWriter)
    // Worked out again whenever the form changes: more data, more steps, a longer job.
    LaunchedEffect(form, workDirectory) { viewModel.estimateVector(workDirectory) }
    GenerateFooter(
        what = "${form.name.trim().ifEmpty { "Your map" }}${FileExtensions.VECTOR_MAP_SUFFIX}",
        detail = listOfNotNull(
            plural(form.sources.size, "source file"),
            "merged".takeIf { form.sources.size > 1 },
            "search".takeIf { form.withSearch },
            "routing".takeIf { form.withRouting },
        ).joinToString(" · "),
        missing = state.missing(needed),
        busy = state.job?.running == true,
        estimate = state.vectorEstimate,
        onOpenTools = onOpenTools,
        onGenerate = { viewModel.generateVector(workDirectory) },
    )
}
