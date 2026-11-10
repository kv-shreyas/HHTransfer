package com.accord.hhtransfer.ui.transfer

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.accord.hhtransfer.domain.model.TransferDirection
import com.accord.hhtransfer.presentation.port.DisplayFormatter
import com.accord.hhtransfer.presentation.transfer.TransferItem
import com.accord.hhtransfer.presentation.transfer.TransferStatus
import com.accord.hhtransfer.presentation.transfer.TransferViewModel
import com.accord.hhtransfer.ui.components.EmptyState
import com.accord.hhtransfer.ui.components.IconBadge
import com.accord.hhtransfer.ui.components.ScreenHeader
import com.accord.hhtransfer.ui.components.SectionCard
import com.accord.hhtransfer.ui.components.StatusPill
import com.accord.hhtransfer.ui.components.TooltipIconButton

@Composable
fun TransferScreen(viewModel: TransferViewModel, formatter: DisplayFormatter) {
    val items by viewModel.items.collectAsState()
    val active = items.count { !it.status.isFinished }

    Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        ScreenHeader(
            title = "Transfers",
            subtitle = if (active > 0) "$active in progress or queued" else null,
        ) {
            if (items.any { it.status.isFinished }) {
                TextButton(viewModel::clearFinished) { Text("Clear finished") }
            }
        }
        if (items.isEmpty()) {
            EmptyState(Icons.Outlined.SwapVert, "No transfers yet", "Files you send or download appear here.")
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(items, key = { it.id }) { item ->
                TransferRow(item, formatter) { viewModel.cancel(item.id) }
            }
        }
    }
}

@Composable
private fun TransferRow(item: TransferItem, formatter: DisplayFormatter, onCancel: () -> Unit) {
    val isUpload = item.request.direction == TransferDirection.Upload
    SectionCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(start = 16.dp, end = 8.dp, top = 10.dp, bottom = 10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                IconBadge(if (isUpload) Icons.Outlined.Upload else Icons.Outlined.Download)
                Column(Modifier.weight(1f)) {
                    Text(
                        item.request.displayName,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        "${item.deviceName} · ${item.status.detail(formatter, isUpload)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                StatusBadge(item.status)
                // Finished rows keep the button's space, so the status labels stay in line.
                if (item.status.isFinished) {
                    Spacer(Modifier.size(48.dp))
                } else {
                    TooltipIconButton(Icons.Outlined.Close, "Cancel ${item.request.displayName}", onCancel)
                }
            }
            (item.status as? TransferStatus.Running)?.let { running ->
                val modifier = Modifier.fillMaxWidth().padding(top = 8.dp, end = 8.dp)
                // A folder is streamed as a ZIP, so its total size isn't known up front.
                if (running.progress.totalBytes > 0) {
                    LinearProgressIndicator(progress = { running.progress.fraction }, modifier = modifier)
                } else {
                    LinearProgressIndicator(modifier)
                }
            }
        }
    }
}

@Composable
private fun StatusBadge(status: TransferStatus) {
    val colors = MaterialTheme.colorScheme
    val (label, container: Color, content: Color) = when (status) {
        TransferStatus.Queued -> Triple("Queued", colors.surfaceContainerHigh, colors.onSurfaceVariant)
        is TransferStatus.Running -> Triple("Transferring", colors.primaryContainer, colors.onPrimaryContainer)
        is TransferStatus.Completed -> Triple("Done", colors.tertiaryContainer, colors.onTertiaryContainer)
        is TransferStatus.Failed -> Triple("Failed", colors.errorContainer, colors.onErrorContainer)
        TransferStatus.Cancelled -> Triple("Cancelled", colors.surfaceContainerHigh, colors.onSurfaceVariant)
    }
    StatusPill(label, container, content)
}

private fun TransferStatus.detail(formatter: DisplayFormatter, isUpload: Boolean): String {
    val direction = if (isUpload) "To phone" else "From phone"
    return when (this) {
        TransferStatus.Queued, TransferStatus.Cancelled -> direction
        is TransferStatus.Failed -> reason
        is TransferStatus.Completed -> "$direction · took ${formatter.duration(elapsedMs)}"
        is TransferStatus.Running -> {
            val done = formatter.size(progress.transferredBytes)
            val amount = if (progress.totalBytes > 0) "$done of ${formatter.size(progress.totalBytes)}" else done
            val perSecond = if (elapsedMs > 0) progress.transferredBytes * 1000 / elapsedMs else 0
            "$direction · $amount · ${formatter.size(perSecond)}/s"
        }
    }
}
