package com.accord.hhtransfer.ui.transfer

import com.accord.hhtransfer.presentation.common.asString
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.accord.hhtransfer.domain.model.TransferDirection
import com.accord.hhtransfer.domain.model.UsbDevice
import com.accord.hhtransfer.presentation.port.DisplayFormatter
import com.accord.hhtransfer.presentation.transfer.DeviceTransferActivity
import com.accord.hhtransfer.presentation.transfer.TransferItem
import com.accord.hhtransfer.presentation.transfer.TransferStatus
import com.accord.hhtransfer.presentation.transfer.TransferViewModel
import com.accord.hhtransfer.presentation.transfer.byDevice
import com.accord.hhtransfer.ui.components.EmptyState
import com.accord.hhtransfer.ui.components.ScreenHeader
import com.accord.hhtransfer.ui.components.TooltipIconButton
import com.accord.hhtransfer.ui.smartnav.Card
import com.accord.hhtransfer.ui.smartnav.Pill
import com.accord.hhtransfer.ui.smartnav.TextAction
import com.accord.hhtransfer.ui.smartnav.Tile
import com.accord.hhtransfer.ui.theme.CodeTextStyle
import com.accord.hhtransfer.ui.theme.HHTheme
import org.jetbrains.compose.resources.stringResource
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.count_device
import com.accord.hhtransfer.ui.smartnav.countOf
import com.accord.hhtransfer.resources.common_failed_count
import com.accord.hhtransfer.resources.transfer_active
import com.accord.hhtransfer.resources.transfer_cancel
import com.accord.hhtransfer.resources.transfer_clear_finished
import com.accord.hhtransfer.resources.transfer_connected
import com.accord.hhtransfer.resources.transfer_done
import com.accord.hhtransfer.resources.transfer_done_2
import com.accord.hhtransfer.resources.transfer_failed
import com.accord.hhtransfer.resources.transfer_files_sent_fetched_from_phones
import com.accord.hhtransfer.resources.transfer_files_you_send_fetch_appear
import com.accord.hhtransfer.resources.transfer_from_phone
import com.accord.hhtransfer.resources.transfer_hide_s_transfers
import com.accord.hhtransfer.resources.transfer_no_transfers_yet
import com.accord.hhtransfer.resources.transfer_not_connected
import com.accord.hhtransfer.resources.transfer_nothing_has_finished_yet
import com.accord.hhtransfer.resources.transfer_nothing_running_queued
import com.accord.hhtransfer.resources.transfer_phone
import com.accord.hhtransfer.resources.transfer_sending
import com.accord.hhtransfer.resources.transfer_show_s_transfers
import com.accord.hhtransfer.resources.transfer_status_cancelled
import com.accord.hhtransfer.resources.transfer_status_queued
import com.accord.hhtransfer.resources.transfer_transfers
import com.accord.hhtransfer.resources.transfer_waiting
import com.accord.hhtransfer.resources.transfer_filter_active
import com.accord.hhtransfer.resources.transfer_filter_all
import com.accord.hhtransfer.resources.transfer_filter_finished
import org.jetbrains.compose.resources.StringResource

/** Which transfers the screen lists. */
private enum class TransferFilter(val label: StringResource) {
    All(Res.string.transfer_filter_all),
    Active(Res.string.transfer_filter_active),
    Finished(Res.string.transfer_filter_finished),
}

/**
 * The transfer queue, one card per device ID: the device's progress at the top, then one compact
 * line per transfer, the ones still to run first.
 */
@Composable
fun TransferScreen(
    viewModel: TransferViewModel,
    formatter: DisplayFormatter,
    /** The phones the app knows of now, for their current names and whether they are connected. */
    devices: List<UsbDevice> = emptyList(),
) {
    val items by viewModel.items.collectAsState()
    var filterName by rememberSaveable { mutableStateOf(TransferFilter.All.name) }
    val filter = TransferFilter.valueOf(filterName)
    val groups = items.byDevice { id -> devices.firstOrNull { it.id == id }?.label }

    val active = items.count { !it.status.isFinished }
    val done = items.count { it.status is TransferStatus.Completed }
    val failed = items.count { it.status is TransferStatus.Failed }

    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier.widthIn(max = 1120.dp).fillMaxSize().padding(horizontal = 32.dp, vertical = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            ScreenHeader(
                title = stringResource(Res.string.transfer_transfers),
                subtitle = if (items.isEmpty()) stringResource(Res.string.transfer_files_sent_fetched_from_phones)
                else listOfNotNull(
                    stringResource(Res.string.transfer_active, active).takeIf { active > 0 },
                    stringResource(Res.string.transfer_done, done).takeIf { done > 0 },
                    stringResource(Res.string.common_failed_count, failed).takeIf { failed > 0 },
                    countOf(Res.plurals.count_device, groups.size),
                ).joinToString(" · "),
            ) {
                if (items.isNotEmpty()) {
                    SingleChoiceSegmentedButtonRow {
                        TransferFilter.entries.forEachIndexed { i, f ->
                            SegmentedButton(
                                selected = f == filter,
                                onClick = { filterName = f.name },
                                shape = SegmentedButtonDefaults.itemShape(i, TransferFilter.entries.size),
                                modifier = Modifier.height(34.dp),
                            ) { Text(stringResource(f.label), style = MaterialTheme.typography.labelLarge, maxLines = 1) }
                        }
                    }
                }
                if (items.any { it.status.isFinished }) TextAction(stringResource(Res.string.transfer_clear_finished), viewModel::clearFinished)
            }

            if (items.isEmpty()) {
                EmptyState(Icons.Outlined.SwapVert, stringResource(Res.string.transfer_no_transfers_yet), stringResource(Res.string.transfer_files_you_send_fetch_appear))
            }

            val shown = groups.mapNotNull { group ->
                val rows = group.items.filter {
                    when (filter) {
                        TransferFilter.All -> true
                        TransferFilter.Active -> !it.status.isFinished
                        TransferFilter.Finished -> it.status.isFinished
                    }
                }
                if (rows.isEmpty()) null else group to rows
            }
            if (items.isNotEmpty() && shown.isEmpty()) {
                Text(
                    if (filter == TransferFilter.Active) stringResource(Res.string.transfer_nothing_running_queued) else stringResource(Res.string.transfer_nothing_has_finished_yet),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
                items(shown, key = { it.first.deviceId }) { (group, rows) ->
                    DeviceGroup(group, rows, devices.firstOrNull { it.id == group.deviceId }, formatter, viewModel::cancel)
                }
            }
        }
    }
}

/** One device's transfers: a header with its ID, counts and batch progress, then a line per transfer. */
@Composable
private fun DeviceGroup(
    group: DeviceTransferActivity,
    rows: List<TransferItem>,
    device: UsbDevice?,
    formatter: DisplayFormatter,
    onCancel: (Long) -> Unit,
) {
    var expanded by remember(group.deviceId) { mutableStateOf(true) }
    // Still to run first, in queue order; then the finished ones, newest first.
    val ordered = remember(rows) { rows.filter { !it.status.isFinished } + rows.filter { it.status.isFinished }.asReversed() }

    Card(Modifier.fillMaxWidth().animateContentSize(), padding = PaddingValues(0.dp)) {
        Column {
            Row(
                Modifier.fillMaxWidth().clickable { expanded = !expanded }.padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Tile(Icons.Outlined.PhoneAndroid, HHTheme.colors.transferTile, size = 36.dp)
                Column(Modifier.weight(1f)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(group.deviceName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                        val connected = device?.isConnected == true
                        Box(Modifier.size(6.dp).background(if (connected) HHTheme.colors.success.content else MaterialTheme.colorScheme.outline, CircleShape))
                        Text(if (connected) stringResource(Res.string.transfer_connected) else stringResource(Res.string.transfer_not_connected), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text("ID ${group.deviceId}", style = CodeTextStyle.copy(fontSize = MaterialTheme.typography.bodySmall.fontSize), color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                if (group.active > 0) Pill(stringResource(Res.string.transfer_active, group.active), HHTheme.colors.info, dot = true)
                if (group.completed > 0) Pill(stringResource(Res.string.transfer_done, group.completed), HHTheme.colors.success)
                if (group.failed > 0) Pill(stringResource(Res.string.common_failed_count, group.failed), HHTheme.colors.danger)
                Icon(
                    if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                    contentDescription = if (expanded) stringResource(Res.string.transfer_hide_s_transfers, group.deviceName) else stringResource(Res.string.transfer_show_s_transfers, group.deviceName),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (group.isActive) {
                Row(
                    Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    LinearProgressIndicator(
                        progress = { group.batchFraction },
                        modifier = Modifier.weight(1f).height(6.dp),
                        trackColor = MaterialTheme.colorScheme.surfaceContainer,
                        drawStopIndicator = {},
                        gapSize = 0.dp,
                    )
                    Text(
                        listOfNotNull(
                            group.batchPosition?.let { (at, of) -> "$at of $of" },
                            "${(group.batchFraction * 100).toInt()}%",
                        ).joinToString(" · "),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.widthIn(min = 72.dp),
                    )
                }
            }

            if (expanded) {
                ordered.forEach { item ->
                    HorizontalDivider(color = MaterialTheme.colorScheme.surfaceContainer)
                    TransferRow(item, formatter) { onCancel(item.id) }
                }
            }
        }
    }
}

/** One transfer on one line: direction, name, the detail that matters now, status and cancel. */
@Composable
private fun TransferRow(item: TransferItem, formatter: DisplayFormatter, onCancel: () -> Unit) {
    val isUpload = item.request.direction == TransferDirection.Upload
    val running = item.status as? TransferStatus.Running
    Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 44.dp).padding(start = 20.dp, end = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                if (isUpload) Icons.Outlined.Upload else Icons.Outlined.Download,
                contentDescription = if (isUpload) stringResource(Res.string.transfer_phone) else stringResource(Res.string.transfer_from_phone),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp),
            )
            Text(item.request.displayName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            Text(
                item.status.detail(formatter),
                style = MaterialTheme.typography.bodySmall,
                color = if (item.status is TransferStatus.Failed) HHTheme.colors.danger.content else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 320.dp),
            )
            Box(Modifier.width(STATUS_WIDTH), contentAlignment = Alignment.CenterEnd) { StatusBadge(item.status) }
            // Finished rows keep the button's space, so the status labels stay in line.
            Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                if (!item.status.isFinished) TooltipIconButton(Icons.Outlined.Close, stringResource(Res.string.transfer_cancel, item.request.displayName), onCancel)
            }
        }
        if (running != null) {
            val modifier = Modifier.fillMaxWidth().padding(start = 48.dp, end = 56.dp, bottom = 10.dp).height(4.dp)
            // A folder is streamed as a ZIP, so its total size isn't known up front.
            if (running.progress.totalBytes > 0) {
                LinearProgressIndicator(progress = { running.progress.fraction }, modifier = modifier, trackColor = MaterialTheme.colorScheme.surfaceContainer, drawStopIndicator = {}, gapSize = 0.dp)
            } else {
                LinearProgressIndicator(modifier, trackColor = MaterialTheme.colorScheme.surfaceContainer, gapSize = 0.dp)
            }
        }
    }
}

@Composable
private fun StatusBadge(status: TransferStatus) {
    val c = HHTheme.colors
    when (status) {
        TransferStatus.Queued -> Pill(stringResource(Res.string.transfer_status_queued), c.neutral)
        is TransferStatus.Running -> Pill(
            status.progress.takeIf { it.totalBytes > 0 }?.let { "${(it.fraction * 100).toInt()}%" } ?: stringResource(Res.string.transfer_sending),
            c.info,
            dot = true,
        )
        is TransferStatus.Completed -> Pill(stringResource(Res.string.transfer_done_2), c.success)
        is TransferStatus.Failed -> Pill(stringResource(Res.string.transfer_failed), c.danger)
        TransferStatus.Cancelled -> Pill(stringResource(Res.string.transfer_status_cancelled), c.neutral)
    }
}

/** Only what matters for the status: size and speed while running, time taken when done, the reason on failure. */
@Composable
private fun TransferStatus.detail(formatter: DisplayFormatter): String = when (this) {
    TransferStatus.Queued -> stringResource(Res.string.transfer_waiting)
    TransferStatus.Cancelled -> ""
    is TransferStatus.Failed -> reason.asString()
    is TransferStatus.Completed -> formatter.duration(elapsedMs)
    is TransferStatus.Running -> {
        val done = formatter.size(progress.transferredBytes)
        val amount = if (progress.totalBytes > 0) "$done / ${formatter.size(progress.totalBytes)}" else done
        val perSecond = if (elapsedMs > 0) progress.transferredBytes * 1000 / elapsedMs else 0
        if (perSecond > 0) "$amount · ${formatter.size(perSecond)}/s" else amount
    }
}


private val STATUS_WIDTH = 96.dp
