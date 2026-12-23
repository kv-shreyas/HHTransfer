package com.accord.hhtransfer.ui.smartnav.generation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.accord.hhtransfer.domain.model.OfflineMapFile
import com.accord.hhtransfer.presentation.maps.CombineViewModel
import com.accord.hhtransfer.presentation.maps.MapGenerationViewModel
import com.accord.hhtransfer.presentation.maps.MapViewerViewModel
import com.accord.hhtransfer.presentation.port.DisplayFormatter
import com.accord.hhtransfer.ui.components.TooltipIconButton
import com.accord.hhtransfer.ui.components.dialog.ErrorDialog
import com.accord.hhtransfer.ui.smartnav.Muted
import com.accord.hhtransfer.ui.smartnav.Pill
import com.accord.hhtransfer.ui.smartnav.Tile
import com.accord.hhtransfer.ui.theme.HHTheme
import com.accord.hhtransfer.presentation.common.asString
import org.jetbrains.compose.resources.stringResource
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.gen_back_maps
import com.accord.hhtransfer.resources.gen_build_vector_raster_maps_merge
import com.accord.hhtransfer.resources.gen_map_generation
import com.accord.hhtransfer.resources.gen_tools_ready
import com.accord.hhtransfer.resources.gen_raster_map
import com.accord.hhtransfer.resources.gen_tab_merge
import com.accord.hhtransfer.resources.gen_tab_tools
import com.accord.hhtransfer.resources.gen_vector_map
import org.jetbrains.compose.resources.StringResource

private enum class GenerationTab(val title: StringResource) {
    Vector(Res.string.gen_vector_map),
    Raster(Res.string.gen_raster_map),
    Merge(Res.string.gen_tab_merge),
    Tools(Res.string.gen_tab_tools),
}

/**
 * Map generation, opened from Maps: build a vector map from OpenStreetMap data, make a raster map from
 * images, merge maps, and set up the tools those take. What is made goes to the work directory first,
 * and to the staging folder (for the handhelds) only when asked.
 */
@Composable
internal fun MapGenerationPage(
    viewModel: MapGenerationViewModel,
    /** The Merge tab's own combine state and map viewer, apart from Map preview's. */
    combine: CombineViewModel,
    mergeViewer: MapViewerViewModel,
    /** The staging folder's maps: merging picks from them, and staging warns before replacing one. */
    maps: List<OfflineMapFile>,
    workspacePath: String,
    workDirectory: String,
    formatter: DisplayFormatter,
    onBack: () -> Unit,
    /** Reads the staging folder again, after a map was put there. */
    onMapsChanged: () -> Unit,
    /** Opens Map preview showing [OfflineMapFile]. */
    onPreview: (OfflineMapFile) -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.state.collectAsState()
    var tab by rememberSaveable { mutableStateOf(GenerationTab.Vector.name) }
    val current = GenerationTab.valueOf(tab)
    LaunchedEffect(Unit) { viewModel.refreshTools() }

    Column(modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 20.dp, bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TooltipIconButton(Icons.AutoMirrored.Outlined.ArrowBack, stringResource(Res.string.gen_back_maps), onBack)
            Tile(Icons.Outlined.Build, HHTheme.colors.mapsTile, size = 44.dp)
            Column(Modifier.weight(1f)) {
                Text(stringResource(Res.string.gen_map_generation), style = MaterialTheme.typography.headlineSmall)
                Muted(stringResource(Res.string.gen_build_vector_raster_maps_merge))
            }
            val ready = state.tools.count { it.isReady }
            if (state.tools.isNotEmpty()) Pill(stringResource(Res.string.gen_tools_ready, ready, state.tools.size), if (ready == state.tools.size) HHTheme.colors.success else HHTheme.colors.warning, dot = true)
        }
        SingleChoiceSegmentedButtonRow(Modifier.padding(horizontal = 24.dp).widthIn(max = 720.dp).fillMaxWidth()) {
            GenerationTab.entries.forEachIndexed { index, entry ->
                SegmentedButton(
                    selected = current == entry,
                    onClick = { tab = entry.name },
                    shape = SegmentedButtonDefaults.itemShape(index, GenerationTab.entries.size),
                    modifier = Modifier.height(38.dp),
                ) { Text(stringResource(entry.title), style = MaterialTheme.typography.labelLarge, maxLines = 1) }
            }
        }
        Spacer(Modifier.height(12.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        when (current) {
            GenerationTab.Merge -> MergeTab(combine, mergeViewer, maps, formatter, onMapsChanged, onUseVector = { tab = GenerationTab.Vector.name }, Modifier.weight(1f))
            else -> Box(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()), contentAlignment = Alignment.TopCenter) {
                Column(
                    Modifier.widthIn(max = 1040.dp).fillMaxWidth().padding(start = 32.dp, end = 32.dp, top = 24.dp, bottom = 48.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                ) {
                    when (current) {
                        GenerationTab.Vector -> VectorTab(state, viewModel, workDirectory, onOpenTools = { tab = GenerationTab.Tools.name })
                        GenerationTab.Raster -> RasterTab(state, viewModel, workDirectory, onOpenTools = { tab = GenerationTab.Tools.name })
                        else -> ToolsTab(state, viewModel)
                    }
                    state.job?.takeIf { current != GenerationTab.Tools }?.let { job ->
                        JobCard(job, maps, workspacePath, viewModel, onMapsChanged, onPreview)
                    }
                }
            }
        }
    }

    state.notice?.let { ErrorDialog(stringResource(Res.string.gen_map_generation), it.asString(), onDismiss = viewModel::dismissNotice) }
}
