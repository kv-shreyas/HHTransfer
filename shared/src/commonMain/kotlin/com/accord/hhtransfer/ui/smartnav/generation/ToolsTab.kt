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
import com.accord.hhtransfer.presentation.maps.MapGenerationUiState
import com.accord.hhtransfer.presentation.maps.MapGenerationViewModel
import com.accord.hhtransfer.ui.smartnav.Card
import com.accord.hhtransfer.ui.smartnav.CardHeader
import com.accord.hhtransfer.ui.smartnav.InfoCallout
import com.accord.hhtransfer.ui.smartnav.Muted
import com.accord.hhtransfer.ui.smartnav.Pill
import com.accord.hhtransfer.ui.smartnav.SecondaryButton
import com.accord.hhtransfer.ui.smartnav.TextAction
import com.accord.hhtransfer.ui.theme.CodeTextStyle
import com.accord.hhtransfer.ui.theme.HHTheme
import com.accord.hhtransfer.ui.theme.cardBorder
import com.accord.hhtransfer.presentation.common.labelRes
import org.jetbrains.compose.resources.stringResource
import com.accord.hhtransfer.presentation.common.toUiText
import com.accord.hhtransfer.presentation.common.asString

@Composable
internal fun ToolsTab(state: MapGenerationUiState, viewModel: MapGenerationViewModel) {
    Card(Modifier.fillMaxWidth()) {
        CardHeader(
            "Tools",
            "Map generation runs these programs. Download each once; the app finds them on the PATH, or choose where they are. Only the tools a job needs have to be ready.",
        ) {
            if (state.isCheckingTools) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
            SecondaryButton("Check again", viewModel::refreshTools, icon = Icons.Outlined.Refresh, enabled = !state.isCheckingTools)
        }
        NeedsTable()
    }
    MapTool.entries.forEach { tool -> ToolCard(tool, state.statusOf(tool), viewModel) }
}

/** Which tools each kind of job uses. */
@Composable
private fun NeedsTable() {
    val rows = listOf(
        "Vector map" to "Java, Osmosis, map-writer plug-in",
        "  · merging or an area" to "+ osmium-tool",
        "  · search data" to "+ POI-writer plug-in",
        "  · routing data" to "+ GraphHopper (SmartNav's version)",
        "Raster map" to "GDAL",
        "Merge raster or vector + raster" to "Nothing: done by the app",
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
                status == null -> HHTheme.colors.neutral to "Checking…"
                status.isReady -> HHTheme.colors.success to "Ready"
                status.path == null -> HHTheme.colors.warning to "Not found"
                else -> HHTheme.colors.danger to "Needs attention"
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(tool.labelRes), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Pill(label, tone, dot = true)
                    status?.version?.let { Text(it, style = CodeTextStyle.copy(fontSize = 12.sp), color = MaterialTheme.colorScheme.onSurfaceVariant) }
                }
                Muted(tool.purpose)
            }
            SecondaryButton(if (tool == MapTool.MapWriter || tool == MapTool.PoiWriter) "Add jar…" else "Choose…", { viewModel.chooseTool(tool) }, icon = Icons.Outlined.FolderOpen)
            if (status?.path != null) TextAction("Find by itself", { viewModel.forgetTool(tool) })
        }
        status?.path?.let { SelectionContainer { Text(it, style = CodeTextStyle.copy(fontSize = 12.sp, lineHeight = 17.sp), color = MaterialTheme.colorScheme.onSurfaceVariant) } }
        status?.problem?.let { InfoCallout(it.toUiText().asString(), tone = if (status.path == null) HHTheme.colors.warning else HHTheme.colors.danger, icon = Icons.Outlined.ErrorOutline) }
        if (status?.isReady != true) {
            SelectionContainer { Text("How to get it: ${tool.install}", style = MaterialTheme.typography.bodySmall) }
        }
    }
}
