package com.accord.hhtransfer.ui.smartnav.logs

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Article
import androidx.compose.material.icons.automirrored.outlined.InsertDriveFile
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.SatelliteAlt
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.accord.hhtransfer.domain.model.SmartNavLog
import com.accord.hhtransfer.domain.model.StorageReport
import com.accord.hhtransfer.presentation.common.asString
import com.accord.hhtransfer.presentation.common.titleRes
import com.accord.hhtransfer.presentation.port.DisplayFormatter
import com.accord.hhtransfer.presentation.smartnav.SmartNavUiState
import com.accord.hhtransfer.presentation.smartnav.SmartNavViewModel
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.devices_0_b_128_gb
import com.accord.hhtransfer.resources.devices_0_b_128_gb_used
import com.accord.hhtransfer.resources.devices_0_b_128_gb_used_2
import com.accord.hhtransfer.resources.devices_128_gb
import com.accord.hhtransfer.resources.devices_128_gb_total
import com.accord.hhtransfer.resources.devices_128_gb_total_each_device
import com.accord.hhtransfer.resources.devices_128_gb_used
import com.accord.hhtransfer.resources.devices_128_gb_used_available
import com.accord.hhtransfer.resources.devices_128_gb_used_available_2
import com.accord.hhtransfer.resources.devices_available
import com.accord.hhtransfer.resources.devices_calculate
import com.accord.hhtransfer.resources.devices_couldnt_read_device
import com.accord.hhtransfer.resources.devices_device_storage
import com.accord.hhtransfer.resources.devices_download
import com.accord.hhtransfer.resources.devices_files_root
import com.accord.hhtransfer.resources.devices_logs_amp_storage
import com.accord.hhtransfer.resources.devices_logs_from_each_device_saved
import com.accord.hhtransfer.resources.devices_not_calculated_yet_can_take
import com.accord.hhtransfer.resources.devices_occupied_smartnav
import com.accord.hhtransfer.resources.devices_other_smartnav
import com.accord.hhtransfer.resources.devices_recalculate
import com.accord.hhtransfer.resources.devices_smartnav_root_has_no_folders
import com.accord.hhtransfer.resources.devices_storage_description
import com.accord.hhtransfer.resources.devices_tick_target_device_overview_check
import com.accord.hhtransfer.resources.devices_total_device_storage
import com.accord.hhtransfer.ui.components.describedAs
import com.accord.hhtransfer.ui.smartnav.common.Card
import com.accord.hhtransfer.ui.smartnav.common.CardHeader
import com.accord.hhtransfer.ui.smartnav.common.Columns
import com.accord.hhtransfer.ui.smartnav.common.InfoCallout
import com.accord.hhtransfer.ui.smartnav.common.Muted
import com.accord.hhtransfer.ui.smartnav.common.PageHeading
import com.accord.hhtransfer.ui.smartnav.common.PathText
import com.accord.hhtransfer.ui.smartnav.common.PrimaryButton
import com.accord.hhtransfer.ui.smartnav.common.SecondaryButton
import com.accord.hhtransfer.ui.smartnav.common.Tile
import com.accord.hhtransfer.ui.smartnav.navigation.color
import com.accord.hhtransfer.ui.smartnav.navigation.icon
import com.accord.hhtransfer.ui.theme.HHTheme
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun LogsPage(state: SmartNavUiState, viewModel: SmartNavViewModel, formatter: DisplayFormatter, onOverview: () -> Unit) {
    PageHeading(
        Icons.AutoMirrored.Outlined.Article, HHTheme.colors.logsTile, stringResource(Res.string.devices_logs_amp_storage),
        null,
        onOverview,
    )
    if (state.targets.size > 1) InfoCallout(stringResource(Res.string.devices_logs_from_each_device_saved))

    // Log sizes come from the storage check, when it has been run on a single device.
    val single = state.storage.values.singleOrNull()?.report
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

    Card(Modifier.fillMaxWidth()) {
        CardHeader(
            stringResource(Res.string.devices_device_storage),
            when (state.targets.size) {
                0 -> stringResource(Res.string.devices_tick_target_device_overview_check)
                1 -> stringResource(Res.string.devices_128_gb_total, state.targets.single().label)
                else -> stringResource(Res.string.devices_128_gb_total_each_device)
            },
        ) {
            SecondaryButton(
                if (state.storage.isEmpty()) stringResource(Res.string.devices_calculate) else stringResource(Res.string.devices_recalculate),
                viewModel::calculateStorage,
                enabled = state.targets.isNotEmpty() && !state.isCalculatingStorage,
                icon = Icons.Outlined.Refresh,
            )
        }
        if (state.isCalculatingStorage) LinearProgressIndicator(Modifier.fillMaxWidth())
        if (state.storage.isEmpty() && !state.isCalculatingStorage) {
            Row(
                Modifier.fillMaxWidth().padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Tile(Icons.Outlined.Storage, HHTheme.colors.logsTile, size = 44.dp)
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(stringResource(Res.string.devices_0_b_128_gb), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Muted(stringResource(Res.string.devices_not_calculated_yet_can_take))
                }
            }
        }
        state.storage.values.forEach { device ->
            val report = device.report
            if (state.storage.size > 1) {
                Text(
                    text = if (report != null) stringResource(Res.string.devices_128_gb_used, device.deviceName, formatter.size(report.totalBytes)) else device.deviceName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            when {
                report == null -> Text(stringResource(Res.string.devices_couldnt_read_device, device.error?.asString().orEmpty()), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
                report.folders.isEmpty() && report.totalBytes == 0L -> {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(stringResource(Res.string.devices_0_b_128_gb_used_2), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Muted("· " + stringResource(Res.string.devices_0_b_128_gb_used))
                        }
                        Muted(stringResource(Res.string.devices_smartnav_root_has_no_folders))
                    }
                }
                else -> StorageBreakdown(report, formatter)
            }
        }
    }
}

private const val TOTAL_DEVICE_STORAGE_BYTES = 128L * 1024L * 1024L * 1024L // 128 GB

/** Total device storage (128 GB), occupied storage by SmartNav, available space, and folder breakdown. */
@Composable
private fun StorageBreakdown(report: StorageReport, formatter: DisplayFormatter) {
    val totalDeviceBytes = TOTAL_DEVICE_STORAGE_BYTES
    val occupiedBytes = report.totalBytes
    val availableBytes = (totalDeviceBytes - occupiedBytes).coerceAtLeast(0L)

    val primary = MaterialTheme.colorScheme.primary
    val teal = HHTheme.colors.mapsTile.content
    val other = MaterialTheme.colorScheme.outline
    val availableColor = MaterialTheme.colorScheme.surfaceContainerHighest

    val top = report.folders.take(2)
    val otherSmartNavBytes = (occupiedBytes - top.sumOf { it.sizeBytes }).coerceAtLeast(0L)

    val segments = mutableListOf<Triple<String, Long, Color>>()
    top.forEachIndexed { i, f ->
        segments.add(Triple(f.name, f.sizeBytes, if (i == 0) primary else teal))
    }
    if (otherSmartNavBytes > 0) {
        segments.add(Triple(stringResource(Res.string.devices_other_smartnav), otherSmartNavBytes, other))
    }
    segments.add(Triple(stringResource(Res.string.devices_available), availableBytes, availableColor))

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(Res.string.devices_128_gb, formatter.size(occupiedBytes)), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Muted(stringResource(Res.string.devices_128_gb_used_available, formatter.size(occupiedBytes), formatter.size(availableBytes)))
            }
        }
        Row(
            Modifier.fillMaxWidth().height(12.dp).clip(RoundedCornerShape(6.dp)).background(MaterialTheme.colorScheme.surfaceContainer)
                .describedAs(stringResource(Res.string.devices_storage_description, formatter.size(occupiedBytes), formatter.size(availableBytes))),
        ) {
            segments.filter { it.second > 0 }.forEach { (_, size, color) ->
                Box(Modifier.weight((size.toDouble() / totalDeviceBytes).toFloat()).height(12.dp).background(color))
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            segments.forEach { (name, size, color) ->
                Legend("$name (${formatter.size(size)})", color)
            }
        }
    }
    Column {
        report.folders.forEachIndexed { index, folder ->
            if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.surfaceContainer)
            Row(Modifier.fillMaxWidth().heightIn(min = 38.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Row(Modifier.width(180.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Folder, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                    Text(folder.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                LinearProgressIndicator(
                    progress = { (folder.sizeBytes.toFloat() / occupiedBytes.coerceAtLeast(1L)).coerceIn(0f, 1f) },
                    modifier = Modifier.weight(1f),
                    color = if (index == 0) primary else if (index == 1) teal else other,
                    trackColor = MaterialTheme.colorScheme.surfaceContainer,
                    drawStopIndicator = {},
                    gapSize = 0.dp,
                )
                Text(formatter.size(folder.sizeBytes), style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.End, modifier = Modifier.width(80.dp))
            }
        }
        val rootFilesSize = report.files.sumOf { it.sizeBytes }
        if (rootFilesSize > 0) {
            if (report.folders.isNotEmpty()) HorizontalDivider(color = MaterialTheme.colorScheme.surfaceContainer)
            Row(Modifier.fillMaxWidth().heightIn(min = 38.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Row(Modifier.width(180.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.AutoMirrored.Outlined.InsertDriveFile, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                    Text(stringResource(Res.string.devices_files_root), style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                LinearProgressIndicator(
                    progress = { (rootFilesSize.toFloat() / occupiedBytes.coerceAtLeast(1L)).coerceIn(0f, 1f) },
                    modifier = Modifier.weight(1f),
                    color = other,
                    trackColor = MaterialTheme.colorScheme.surfaceContainer,
                    drawStopIndicator = {},
                    gapSize = 0.dp,
                )
                Text(formatter.size(rootFilesSize), style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.End, modifier = Modifier.width(80.dp))
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Row(
            Modifier.fillMaxWidth().heightIn(min = 38.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(Modifier.width(180.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Folder, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                Text(stringResource(Res.string.devices_occupied_smartnav), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            LinearProgressIndicator(
                progress = { (occupiedBytes.toDouble() / totalDeviceBytes).toFloat() },
                modifier = Modifier.weight(1f),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceContainer,
                drawStopIndicator = {},
                gapSize = 0.dp,
            )
            Text(formatter.size(occupiedBytes), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.End, modifier = Modifier.width(80.dp))
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Row(
            Modifier.fillMaxWidth().heightIn(min = 40.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(Modifier.width(180.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Storage, contentDescription = null, tint = primary, modifier = Modifier.size(16.dp))
                Text(stringResource(Res.string.devices_total_device_storage), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Box(Modifier.weight(1f)) {
                Text(
                    stringResource(Res.string.devices_128_gb_used_available_2, formatter.size(occupiedBytes), formatter.size(availableBytes)),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(stringResource(Res.string.devices_128_gb, formatter.size(occupiedBytes)), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, textAlign = TextAlign.End, modifier = Modifier.width(120.dp))
        }
    }
}

@Composable
private fun Legend(name: String, color: Color) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(8.dp).background(color, CircleShape))
        Text(name, style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp), color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
