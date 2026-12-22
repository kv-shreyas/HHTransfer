package com.accord.hhtransfer.ui.smartnav

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.accord.hhtransfer.presentation.port.DisplayFormatter
import com.accord.hhtransfer.presentation.transfer.TransferItem
import com.accord.hhtransfer.presentation.transfer.TransferStatus
import com.accord.hhtransfer.ui.theme.HHTheme
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.material.icons.outlined.History
import androidx.compose.runtime.getValue
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.common_done
import com.accord.hhtransfer.resources.common_failed
import com.accord.hhtransfer.resources.common_item
import com.accord.hhtransfer.resources.common_status
import com.accord.hhtransfer.resources.common_time
import com.accord.hhtransfer.resources.overview_nothing_yet
import com.accord.hhtransfer.resources.overview_recent_activity
import com.accord.hhtransfer.resources.overview_view_all_transfers
import com.accord.hhtransfer.resources.transfer_status_cancelled
import com.accord.hhtransfer.resources.transfer_status_in_progress
import com.accord.hhtransfer.resources.transfer_status_queued
import org.jetbrains.compose.resources.stringResource

/** Recent activity before anything has been sent or fetched: one quiet row. */
@Composable
internal fun NoActivity() {
    Column(Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text(stringResource(Res.string.overview_recent_activity), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, modifier = Modifier.semantics { heading() })
        Card(Modifier.fillMaxWidth(), padding = PaddingValues(horizontal = 20.dp, vertical = 18.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(32.dp).background(HHTheme.colors.neutral.container, CircleShape), contentAlignment = Alignment.Center) {
                    Icon(Icons.Outlined.History, contentDescription = null, tint = HHTheme.colors.neutral.content, modifier = Modifier.size(18.dp))
                }
                Muted(stringResource(Res.string.overview_nothing_yet))
            }
        }
    }
}

/** The tinted header row of a table card, its cells laid out like the rows under it. */
@Composable
private fun TableHeader(cells: @Composable RowScope.() -> Unit) {
    Row(
        Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainerLow).padding(horizontal = 20.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(TABLE_GAP),
        verticalAlignment = Alignment.CenterVertically,
        content = cells,
    )
}

@Composable
private fun HeaderCell(text: String, modifier: Modifier) {
    Text(text.uppercase(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, modifier = modifier)
}

/** Shown once something has been sent or fetched this session, as a table with aligned columns. */
@Composable
internal fun RecentActivity(items: List<TransferItem>, formatter: DisplayFormatter, onOpenTransfers: () -> Unit) {
    Section(stringResource(Res.string.overview_recent_activity), null, actions = { TextAction(stringResource(Res.string.overview_view_all_transfers), onOpenTransfers) }) {
        Card(Modifier.fillMaxWidth(), padding = PaddingValues(0.dp)) {
            Column {
                TableHeader {
                    Box(Modifier.width(10.dp))
                    HeaderCell(stringResource(Res.string.common_item), Modifier.weight(1f))
                    HeaderCell(stringResource(Res.string.common_status), Modifier.width(ACTIVITY_STATUS_COLUMN))
                    HeaderCell(stringResource(Res.string.common_time), Modifier.width(ACTIVITY_TIME_COLUMN))
                }
                items.forEachIndexed { index, item ->
                    HorizontalDivider(color = if (index == 0) MaterialTheme.colorScheme.outlineVariant else MaterialTheme.colorScheme.surfaceContainer)
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(TABLE_GAP),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        StatusDot(item.status)
                        Column(Modifier.weight(1f)) {
                            Text(item.request.displayName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(item.deviceName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Text(statusText(item.status), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(ACTIVITY_STATUS_COLUMN))
                        Text(
                            item.finishedAtEpochMs?.let(formatter::date)?.substringAfter(' ') ?: "—",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.width(ACTIVITY_TIME_COLUMN),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusDot(status: TransferStatus) {
    val color = when (status) {
        is TransferStatus.Completed -> HHTheme.colors.success.content
        is TransferStatus.Failed -> HHTheme.colors.danger.content
        is TransferStatus.Running -> HHTheme.colors.info.content
        TransferStatus.Queued, TransferStatus.Cancelled -> MaterialTheme.colorScheme.outline
    }
    Box(Modifier.size(10.dp).background(color, CircleShape))
}

@Composable
private fun statusText(status: TransferStatus): String = when (status) {
    TransferStatus.Queued -> stringResource(Res.string.transfer_status_queued)
    is TransferStatus.Running -> stringResource(Res.string.transfer_status_in_progress)
    is TransferStatus.Completed -> stringResource(Res.string.common_done)
    is TransferStatus.Failed -> stringResource(Res.string.common_failed)
    TransferStatus.Cancelled -> stringResource(Res.string.transfer_status_cancelled)
}

/**
 * Lays out [cells] in as many equal columns of at least [minWidth] dp as fit, rows matching height.
 * [balanced] uses fewer columns when that fills every row (2 × 2 rather than 3 + 1).
 */
@Composable
internal fun Columns(minWidth: Int, balanced: Boolean = false, cells: () -> List<@Composable () -> Unit>) {
    val all = cells()
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val fit = (maxWidth.value / minWidth).toInt().coerceIn(1, all.size.coerceAtLeast(1))
        val columns = if (balanced) (fit downTo 1).first { all.size % it == 0 } else fit
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            all.chunked(columns).forEach { row ->
                Row(Modifier.height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    row.forEach { Box(Modifier.weight(1f).fillMaxHeight()) { it() } }
                    repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}
