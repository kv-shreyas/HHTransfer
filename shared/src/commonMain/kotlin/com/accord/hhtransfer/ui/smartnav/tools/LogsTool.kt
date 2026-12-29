package com.accord.hhtransfer.ui.smartnav.tools

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.SatelliteAlt
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.accord.hhtransfer.domain.model.SmartNavLog
import com.accord.hhtransfer.domain.model.Tool
import com.accord.hhtransfer.presentation.common.titleRes
import com.accord.hhtransfer.presentation.devicemanagement.DeviceStorageUiState
import com.accord.hhtransfer.presentation.port.DisplayFormatter
import com.accord.hhtransfer.presentation.smartnav.SmartNavTask
import com.accord.hhtransfer.presentation.smartnav.SmartNavUiState
import com.accord.hhtransfer.presentation.smartnav.SmartNavViewModel
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.devices_download
import com.accord.hhtransfer.resources.devices_logs_from_each_device_saved
import com.accord.hhtransfer.resources.overview_logs_hint
import com.accord.hhtransfer.ui.smartnav.common.Card
import com.accord.hhtransfer.ui.smartnav.common.Columns
import com.accord.hhtransfer.ui.smartnav.common.InfoCallout
import com.accord.hhtransfer.ui.smartnav.common.PathText
import com.accord.hhtransfer.ui.smartnav.common.PrimaryButton
import com.accord.hhtransfer.ui.smartnav.common.TaskBanner
import com.accord.hhtransfer.ui.smartnav.common.Tile
import com.accord.hhtransfer.ui.theme.HHTheme
import org.jetbrains.compose.resources.stringResource

/**
 * The Logs tool, opened from its tile: SmartNav's dev and GNSS logs, downloaded from every ticked
 * device. Each log's size shows once its device's storage has been read in Device management (with
 * one ticked device).
 */
@Composable
internal fun LogsTool(
    state: SmartNavUiState,
    storage: DeviceStorageUiState,
    viewModel: SmartNavViewModel,
    formatter: DisplayFormatter,
    onOpenTransfers: () -> Unit,
    onBack: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
        BackToTools(onBack)
        ToolHeading(Tool.Logs.icon, stringResource(Tool.Logs.nameRes), stringResource(Res.string.overview_logs_hint))
        TaskBanner(state, SmartNavTask.Logs, onOpenTransfers)
        if (state.targets.size > 1) InfoCallout(stringResource(Res.string.devices_logs_from_each_device_saved))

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
}
