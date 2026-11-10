package com.accord.hhtransfer.ui.smartnav

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Article
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.SatelliteAlt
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.accord.hhtransfer.domain.model.SmartNavLog
import com.accord.hhtransfer.domain.model.StorageReport
import com.accord.hhtransfer.presentation.port.DisplayFormatter
import com.accord.hhtransfer.presentation.smartnav.SmartNavUiState
import com.accord.hhtransfer.presentation.smartnav.SmartNavViewModel
import com.accord.hhtransfer.ui.theme.HHTheme

@Composable
internal fun LogsPage(state: SmartNavUiState, viewModel: SmartNavViewModel, formatter: DisplayFormatter, onOverview: () -> Unit) {
    PageHeading(
        Icons.AutoMirrored.Outlined.Article, HHTheme.colors.logsTile, "Logs & storage",
        "Download device logs for support, and check how much space each SmartNav folder takes up.",
        onOverview,
    )
    if (state.targets.size > 1) InfoCallout("Logs from each device are saved in a folder named after that device.")

    // Log sizes come from the storage check, when it has been run on a single device.
    val single = state.storage.values.singleOrNull()?.report
    Columns(minWidth = 320) {
        SmartNavLog.entries.map { log ->
            @Composable {
                Card(Modifier.fillMaxWidth()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Tile(if (log == SmartNavLog.Dev) Icons.Outlined.Terminal else Icons.Outlined.SatelliteAlt, HHTheme.colors.logsTile, size = 40.dp)
                        Column(Modifier.weight(1f)) {
                            Text(log.title, style = MaterialTheme.typography.titleMedium)
                            val size = single?.folders?.firstOrNull { it.name == log.directoryName }?.let { " · ${formatter.size(it.sizeBytes)}" }.orEmpty()
                            PathText(log.remotePath + size)
                        }
                        PrimaryButton("Download to…", { viewModel.downloadLogs(log) }, enabled = state.targets.isNotEmpty(), icon = Icons.Outlined.Download)
                    }
                }
            }
        }
    }

    Card(Modifier.fillMaxWidth()) {
        CardHeader(
            "Device storage",
            when (state.targets.size) {
                0 -> "Tick a target device on the overview to check its storage."
                1 -> "Space used under the SmartNav root on ${state.targets.single().label}. Check before uploading large maps."
                else -> "Space used under the SmartNav root on each target device. Check before uploading large maps."
            },
        ) {
            SecondaryButton(
                if (state.storage.isEmpty()) "Calculate" else "Recalculate",
                viewModel::calculateStorage,
                enabled = state.targets.isNotEmpty() && !state.isCalculatingStorage,
                icon = Icons.Outlined.Refresh,
            )
        }
        if (state.isCalculatingStorage) LinearProgressIndicator(Modifier.fillMaxWidth())
        if (state.storage.isEmpty() && !state.isCalculatingStorage) {
            Muted("Not calculated yet. This lists every folder on the device, so it can take a while for large maps.")
        }
        state.storage.values.forEach { device ->
            if (state.storage.size > 1) Text(device.deviceName, style = MaterialTheme.typography.titleSmall)
            val report = device.report
            when {
                report == null -> Text("Couldn't read this device: ${device.error}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
                report.folders.isEmpty() -> Muted("The SmartNav root has no folders.")
                else -> StorageBreakdown(report, formatter)
            }
        }
    }
}

/** Total, a stacked bar of the biggest folders, then every folder with its own bar. */
@Composable
private fun StorageBreakdown(report: StorageReport, formatter: DisplayFormatter) {
    val primary = MaterialTheme.colorScheme.primary
    val teal = HHTheme.colors.mapsTile.content
    val other = MaterialTheme.colorScheme.outline
    // The two largest folders get their own colour; everything else is grouped.
    val top = report.folders.take(2)
    val segments = top.mapIndexed { i, f -> Triple(f.name, f.sizeBytes, if (i == 0) primary else teal) } +
        Triple("Other", report.totalBytes - top.sumOf { it.sizeBytes }, other)
    val total = report.totalBytes.coerceAtLeast(1)

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Bottom) {
            Text(formatter.size(report.totalBytes), style = MaterialTheme.typography.headlineSmall)
            Muted("used by SmartNav")
        }
        Row(
            Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(5.dp)).background(MaterialTheme.colorScheme.surfaceContainer)
                .semantics { contentDescription = segments.joinToString { "${it.first} ${it.second * 100 / total} percent" } },
        ) {
            segments.filter { it.second > 0 }.forEach { (_, size, color) ->
                Box(Modifier.weight(size.toFloat() / total).height(10.dp).background(color))
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            segments.forEach { (name, _, color) -> Legend(name, color) }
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
                    progress = { folder.sizeBytes.toFloat() / total },
                    modifier = Modifier.weight(1f),
                    color = if (index == 0) primary else if (index == 1) teal else other,
                    trackColor = MaterialTheme.colorScheme.surfaceContainer,
                    drawStopIndicator = {},
                    gapSize = 0.dp,
                )
                Text(formatter.size(folder.sizeBytes), style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.End, modifier = Modifier.width(80.dp))
            }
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
