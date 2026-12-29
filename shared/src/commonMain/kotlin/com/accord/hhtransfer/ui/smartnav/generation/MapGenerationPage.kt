package com.accord.hhtransfer.ui.smartnav.generation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.accord.hhtransfer.domain.model.OfflineMapFile
import com.accord.hhtransfer.presentation.common.asString
import com.accord.hhtransfer.presentation.maps.CombineViewModel
import com.accord.hhtransfer.presentation.maps.MapGenerationViewModel
import com.accord.hhtransfer.presentation.maps.MapViewerViewModel
import com.accord.hhtransfer.presentation.port.DisplayFormatter
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.gen_build_vector_raster_maps_merge
import com.accord.hhtransfer.resources.gen_count_of
import com.accord.hhtransfer.resources.gen_map_generation
import com.accord.hhtransfer.resources.gen_tools_of_ready
import com.accord.hhtransfer.resources.maps_band_tools
import com.accord.hhtransfer.ui.components.dialog.ErrorDialog
import com.accord.hhtransfer.ui.smartnav.common.BandSummary
import com.accord.hhtransfer.ui.smartnav.common.Pill
import com.accord.hhtransfer.ui.smartnav.maps.MapsIcons
import com.accord.hhtransfer.ui.theme.HHTheme
import com.accord.hhtransfer.ui.theme.brandHeadingFont
import org.jetbrains.compose.resources.stringResource

/**
 * Maps › Map generation, as in the design: build a vector map from OpenStreetMap data, make a raster map
 * from images, merge maps, and set up the tools those take. Under a header and underlined tabs, the form
 * fills the left and the job making a map sits in a column on the right. What is made goes to the work
 * directory first, and to the staging folder (for the handhelds) only when asked.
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
    val colors = MaterialTheme.colorScheme

    Column(modifier.fillMaxSize()) {
        Column(
            Modifier.fillMaxWidth().background(colors.surfaceContainerLowest).padding(start = 40.dp, end = 40.dp, top = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(44.dp).background(colors.surfaceContainer, RoundedCornerShape(13.dp)), contentAlignment = Alignment.Center) {
                    Icon(MapsIcons.Generate, contentDescription = null, tint = colors.secondary, modifier = Modifier.size(22.dp))
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        stringResource(Res.string.gen_map_generation),
                        fontFamily = brandHeadingFont(),
                        fontSize = 22.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.semantics { heading() },
                    )
                    Text(stringResource(Res.string.gen_build_vector_raster_maps_merge), fontSize = 12.5.sp, color = colors.onSurfaceVariant)
                }
            }
            UnderlineTabs(current, state.tools.count { it.isReady }, state.tools.size) { tab = it.name }
        }
        HorizontalDivider(color = colors.outlineVariant)

        when (current) {
            GenerationTab.Merge -> MergeTab(combine, mergeViewer, maps, formatter, onMapsChanged, onUseVector = { tab = GenerationTab.Vector.name }, Modifier.weight(1f))
            else -> BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().background(colors.background)) {
                val job = state.job?.takeIf { current != GenerationTab.Tools }
                // The design's two columns: the form, then the job at 520. On a narrow window the job goes under it.
                val sideBySide = job != null && maxWidth >= 1100.dp
                val form: @Composable (Modifier) -> Unit = { formModifier ->
                    Column(formModifier, verticalArrangement = Arrangement.spacedBy(18.dp)) {
                        when (current) {
                            GenerationTab.Vector -> VectorTab(state, viewModel, workDirectory, formatter, onOpenTools = { tab = GenerationTab.Tools.name })
                            GenerationTab.Raster -> RasterTab(state, viewModel, workDirectory, formatter, onOpenTools = { tab = GenerationTab.Tools.name })
                            else -> ToolsTab(state, viewModel)
                        }
                        if (job != null && !sideBySide) JobCard(job, maps, workspacePath, viewModel, onMapsChanged, onPreview)
                    }
                }
                if (sideBySide && job != null) {
                    Row(Modifier.fillMaxSize().padding(start = 40.dp, end = 40.dp, top = 24.dp), horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                        form(Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()).padding(bottom = 40.dp))
                        Column(Modifier.width(520.dp).fillMaxHeight().verticalScroll(rememberScrollState()).padding(bottom = 40.dp)) {
                            JobCard(job, maps, workspacePath, viewModel, onMapsChanged, onPreview)
                        }
                    }
                } else {
                    Box(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), contentAlignment = Alignment.TopCenter) {
                        form(Modifier.widthIn(max = 1040.dp).fillMaxWidth().padding(start = 40.dp, end = 40.dp, top = 24.dp, bottom = 40.dp))
                    }
                }
            }
        }
    }

    state.notice?.let { ErrorDialog(stringResource(Res.string.gen_map_generation), it.asString(), onDismiss = viewModel::dismissNotice) }
}

/**
 * Vector map · Raster map · Merge maps · Tools, underlined in the accent when open; Tools carries a pill
 * with how many of its tools are ready, amber until all are.
 */
@Composable
private fun UnderlineTabs(current: GenerationTab, ready: Int, total: Int, onSelect: (GenerationTab) -> Unit) {
    val colors = MaterialTheme.colorScheme
    Row(Modifier.selectableGroup()) {
        GenerationTab.entries.forEach { entry ->
            val on = entry == current
            val accent = colors.primary
            Row(
                Modifier.height(42.dp)
                    .selectable(on, role = Role.Tab, onClick = { onSelect(entry) })
                    .drawBehind { if (on) drawRect(accent, topLeft = Offset(0f, size.height - 2.dp.toPx()), size = Size(size.width, 2.dp.toPx())) }
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    stringResource(entry.title),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (on) colors.onSurface else colors.onSurfaceVariant,
                    maxLines = 1,
                )
                if (entry == GenerationTab.Tools && total > 0) {
                    Pill(stringResource(Res.string.gen_tools_of_ready, ready, total), if (ready == total) HHTheme.colors.success else HHTheme.colors.warning, dot = true)
                }
            }
        }
    }
}

/** The band's summary on Map generation: "Tools: 6 of 7 ready". */
@Composable
internal fun GenerationSummary(viewModel: MapGenerationViewModel) {
    val state by viewModel.state.collectAsState()
    if (state.tools.isEmpty()) return
    val ready = stringResource(Res.string.gen_count_of, state.tools.count { it.isReady }, state.tools.size)
    BandSummary(stringResource(Res.string.maps_band_tools, ready), ready)
}
