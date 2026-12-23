package com.accord.hhtransfer.ui.smartnav

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.accord.hhtransfer.presentation.transfer.TransferStatus
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.common_done
import com.accord.hhtransfer.resources.common_failed
import com.accord.hhtransfer.resources.transfer_status_cancelled
import com.accord.hhtransfer.resources.transfer_status_in_progress
import com.accord.hhtransfer.resources.transfer_status_queued
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun statusText(status: TransferStatus): String = when (status) {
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
