package com.accord.hhtransfer.ui.smartnav.logs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Article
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
import com.accord.hhtransfer.presentation.common.titleRes
import com.accord.hhtransfer.presentation.devicemanagement.DeviceStorageUiState
import com.accord.hhtransfer.presentation.port.DisplayFormatter
import com.accord.hhtransfer.presentation.smartnav.SmartNavUiState
import com.accord.hhtransfer.presentation.smartnav.SmartNavViewModel
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.devices_download
import com.accord.hhtransfer.resources.devices_logs_from_each_device_saved
import com.accord.hhtransfer.resources.overview_logs
import com.accord.hhtransfer.ui.smartnav.common.Card
import com.accord.hhtransfer.ui.smartnav.common.Columns
import com.accord.hhtransfer.ui.smartnav.common.InfoCallout
import com.accord.hhtransfer.ui.smartnav.common.PageHeading
import com.accord.hhtransfer.ui.smartnav.common.PathText
import com.accord.hhtransfer.ui.smartnav.common.PrimaryButton
import com.accord.hhtransfer.ui.smartnav.common.Tile
import com.accord.hhtransfer.ui.smartnav.navigation.icon
import com.accord.hhtransfer.ui.theme.HHTheme
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun LogsPage(
    state: SmartNavUiState,
    /** Device management's storage reads, for each log folder's size. */
    storage: DeviceStorageUiState,
    viewModel: SmartNavViewModel,
    formatter: DisplayFormatter,
    onOverview: () -> Unit,
) {
    PageHeading(
        Icons.AutoMirrored.Outlined.Article, HHTheme.colors.logsTile, stringResource(Res.string.overview_logs),
        null,
        onOverview,
    )
    if (state.targets.size > 1) InfoCallout(stringResource(Res.string.devices_logs_from_each_device_saved))

    // Each log's size, once its phone's storage has been read in Device management (only with one target).
    val single = state.targets.singleOrNull()?.let { storage.phones[it.id]?.report }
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
