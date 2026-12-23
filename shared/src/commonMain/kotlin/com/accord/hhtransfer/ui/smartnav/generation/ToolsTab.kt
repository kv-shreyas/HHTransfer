package com.accord.hhtransfer.ui.smartnav.generation

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.accord.hhtransfer.domain.model.MapTool
import com.accord.hhtransfer.domain.model.ToolStatus
import com.accord.hhtransfer.presentation.common.asString
import com.accord.hhtransfer.presentation.common.labelRes
import com.accord.hhtransfer.presentation.common.toUiText
import com.accord.hhtransfer.presentation.maps.MapGenerationUiState
import com.accord.hhtransfer.presentation.maps.MapGenerationViewModel
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.common_choose
import com.accord.hhtransfer.resources.gen_add_jar
import com.accord.hhtransfer.resources.gen_check_again
import com.accord.hhtransfer.resources.gen_checking
import com.accord.hhtransfer.resources.gen_find_itself
import com.accord.hhtransfer.resources.gen_graphhopper_smartnavs_version
import com.accord.hhtransfer.resources.gen_how_get
import com.accord.hhtransfer.resources.gen_java_osmosis_map_writer_plug
import com.accord.hhtransfer.resources.gen_map_generation_runs_these_programs
import com.accord.hhtransfer.resources.gen_merge_raster_vector_raster
import com.accord.hhtransfer.resources.gen_merging_area
import com.accord.hhtransfer.resources.gen_needs_attention
import com.accord.hhtransfer.resources.gen_not_found
import com.accord.hhtransfer.resources.gen_nothing_done_app
import com.accord.hhtransfer.resources.gen_osmium_tool
import com.accord.hhtransfer.resources.gen_poi_writer_plug
import com.accord.hhtransfer.resources.gen_raster_map
import com.accord.hhtransfer.resources.gen_ready
import com.accord.hhtransfer.resources.gen_routing_data
import com.accord.hhtransfer.resources.gen_search_data
import com.accord.hhtransfer.resources.gen_tools
import com.accord.hhtransfer.resources.gen_vector_map
import com.accord.hhtransfer.ui.smartnav.common.Card
import com.accord.hhtransfer.ui.smartnav.common.CardHeader
import com.accord.hhtransfer.ui.smartnav.common.InfoCallout
import com.accord.hhtransfer.ui.smartnav.common.Muted
import com.accord.hhtransfer.ui.smartnav.common.Pill
import com.accord.hhtransfer.ui.smartnav.common.SecondaryButton
import com.accord.hhtransfer.ui.smartnav.common.TextAction
import com.accord.hhtransfer.ui.theme.CodeTextStyle
import com.accord.hhtransfer.ui.theme.HHTheme
import com.accord.hhtransfer.ui.theme.cardBorder
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun ToolsTab(state: MapGenerationUiState, viewModel: MapGenerationViewModel) {
    Card(Modifier.fillMaxWidth()) {
        CardHeader(
            stringResource(Res.string.gen_tools),
            stringResource(Res.string.gen_map_generation_runs_these_programs),
        ) {
            if (state.isCheckingTools) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
            SecondaryButton(stringResource(Res.string.gen_check_again), viewModel::refreshTools, icon = Icons.Outlined.Refresh, enabled = !state.isCheckingTools)
        }
        NeedsTable()
    }
    MapTool.entries.forEach { tool -> ToolCard(tool, state.statusOf(tool), viewModel) }
}

/** Which tools each kind of job uses. */
@Composable
private fun NeedsTable() {
    val rows = listOf(
        stringResource(Res.string.gen_vector_map) to stringResource(Res.string.gen_java_osmosis_map_writer_plug),
        "  · " + stringResource(Res.string.gen_merging_area) to stringResource(Res.string.gen_osmium_tool),
        "  · " + stringResource(Res.string.gen_search_data) to stringResource(Res.string.gen_poi_writer_plug),
        "  · " + stringResource(Res.string.gen_routing_data) to stringResource(Res.string.gen_graphhopper_smartnavs_version),
        stringResource(Res.string.gen_raster_map) to "GDAL",
        stringResource(Res.string.gen_merge_raster_vector_raster) to stringResource(Res.string.gen_nothing_done_app),
    )
    Column(Modifier.fillMaxWidth().border(cardBorder(), RoundedCornerShape(10.dp)).padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        rows.forEach { (job, tools) ->
            Row {
                Text(job, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.width(260.dp))
                Text(tools, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun ToolCard(tool: MapTool, status: ToolStatus?, viewModel: MapGenerationViewModel) {
    Card(Modifier.fillMaxWidth(), padding = androidx.compose.foundation.layout.PaddingValues(18.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            val (tone, label) = when {
                status == null -> HHTheme.colors.neutral to stringResource(Res.string.gen_checking)
                status.isReady -> HHTheme.colors.success to stringResource(Res.string.gen_ready)
                status.path == null -> HHTheme.colors.warning to stringResource(Res.string.gen_not_found)
                else -> HHTheme.colors.danger to stringResource(Res.string.gen_needs_attention)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(tool.labelRes), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Pill(label, tone, dot = true)
                    status?.version?.let { Text(it, style = CodeTextStyle.copy(fontSize = 12.sp), color = MaterialTheme.colorScheme.onSurfaceVariant) }
                }
                Muted(stringResource(tool.purpose))
            }
            SecondaryButton(if (tool == MapTool.MapWriter || tool == MapTool.PoiWriter) stringResource(Res.string.gen_add_jar) else stringResource(Res.string.common_choose), { viewModel.chooseTool(tool) }, icon = Icons.Outlined.FolderOpen)
            if (status?.path != null) TextAction(stringResource(Res.string.gen_find_itself), { viewModel.forgetTool(tool) })
        }
        status?.path?.let { SelectionContainer { Text(it, style = CodeTextStyle.copy(fontSize = 12.sp, lineHeight = 17.sp), color = MaterialTheme.colorScheme.onSurfaceVariant) } }
        status?.problem?.let { InfoCallout(it.toUiText().asString(), tone = if (status.path == null) HHTheme.colors.warning else HHTheme.colors.danger, icon = Icons.Outlined.ErrorOutline) }
        if (status?.isReady != true) {
            SelectionContainer { Text(stringResource(Res.string.gen_how_get, stringResource(tool.install)), style = MaterialTheme.typography.bodySmall) }
        }
    }
}
