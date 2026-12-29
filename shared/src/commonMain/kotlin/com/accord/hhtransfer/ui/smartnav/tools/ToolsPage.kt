package com.accord.hhtransfer.ui.smartnav.tools

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Article
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Handyman
import androidx.compose.material.icons.outlined.SatelliteAlt
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.accord.hhtransfer.domain.model.SmartNavLog
import com.accord.hhtransfer.presentation.common.titleRes
import com.accord.hhtransfer.presentation.devicemanagement.DeviceStorageUiState
import com.accord.hhtransfer.presentation.port.DisplayFormatter
import com.accord.hhtransfer.presentation.smartnav.SmartNavUiState
import com.accord.hhtransfer.presentation.smartnav.SmartNavViewModel
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.devices_download
import com.accord.hhtransfer.resources.devices_logs_from_each_device_saved
import com.accord.hhtransfer.resources.overview_logs
import com.accord.hhtransfer.resources.overview_logs_hint
import com.accord.hhtransfer.resources.overview_tools
import com.accord.hhtransfer.resources.tools_subtitle
import com.accord.hhtransfer.ui.smartnav.common.Card
import com.accord.hhtransfer.ui.smartnav.common.Columns
import com.accord.hhtransfer.ui.smartnav.common.InfoCallout
import com.accord.hhtransfer.ui.smartnav.common.Muted
import com.accord.hhtransfer.ui.smartnav.common.PageHeading
import com.accord.hhtransfer.ui.smartnav.common.PathText
import com.accord.hhtransfer.ui.smartnav.common.PrimaryButton
import com.accord.hhtransfer.ui.smartnav.common.Tile
import com.accord.hhtransfer.ui.theme.HHTheme
import org.jetbrains.compose.resources.stringResource

/**
 * SmartNav's tools, opened from the Overview's Tools card. Logs comes first: SmartNav's dev and GNSS
 * logs, downloaded from every target device.
 */
@Composable
internal fun ToolsPage(
    state: SmartNavUiState,
    /** Device management's storage reads, for each log folder's size. */
    storage: DeviceStorageUiState,
    viewModel: SmartNavViewModel,
    formatter: DisplayFormatter,
    onOverview: () -> Unit,
) {
    PageHeading(
        Icons.Outlined.Handyman, HHTheme.colors.logsTile, stringResource(Res.string.overview_tools),
        stringResource(Res.string.tools_subtitle),
        onOverview,
    )
    ToolSection(Icons.AutoMirrored.Outlined.Article, stringResource(Res.string.overview_logs), stringResource(Res.string.overview_logs_hint))
    if (state.targets.size > 1) InfoCallout(stringResource(Res.string.devices_logs_from_each_device_saved))

    // Each log's size, once its device's storage has been read in Device management (only with one target).
    val single = state.targets.singleOrNull()?.let { storage.devices[it.id]?.report }
    Columns(minWidth = 320) {
        SmartNavLog.entries.map { log ->
            @Composable {
                Card(Modifier.fillMaxWidth()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Tile(if (log == SmartNavLog.Dev) Icons.Outlined.Terminal else Icons.Outlined.SatelliteAlt, HHTheme.colors.logsTile, size = 40.dp)
                        Column(Modifier.weight(1f)) {
                            Text(stringResource(log.titleRes), style = MaterialTheme.typography.titleMedium)
                            val size = single?.folders?.firstOrNull { it.name == log.directoryName }?.let { " · ${formatter.size(it.sizeBytes)}" }.orEmpty()
                            PathText(log.remotePath + size)
                        }
                        PrimaryButton(stringResource(Res.string.devices_download), { viewModel.downloadLogs(log) }, enabled = state.targets.isNotEmpty(), icon = Icons.Outlined.Download)
                    }
                }
            }
        }
    }
}

/** A titled group of the Tools page. */
@Composable
private fun ToolSection(icon: ImageVector, title: String, description: String) {
    Row(
        Modifier.fillMaxWidth().padding(top = 4.dp).semantics { heading() },
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = HHTheme.colors.logsTile.content, modifier = Modifier.size(20.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Muted("· $description")
    }
}
