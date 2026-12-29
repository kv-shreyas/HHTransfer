package com.accord.hhtransfer.ui.transfer

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.accord.hhtransfer.domain.model.TransferDirection
import com.accord.hhtransfer.domain.model.UsbDevice
import com.accord.hhtransfer.presentation.common.asString
import com.accord.hhtransfer.presentation.port.DisplayFormatter
import com.accord.hhtransfer.presentation.transfer.TransferCounts
import com.accord.hhtransfer.presentation.transfer.TransferFilter
import com.accord.hhtransfer.presentation.transfer.TransferGroup
import com.accord.hhtransfer.presentation.transfer.TransferItem
import com.accord.hhtransfer.presentation.transfer.TransferQuery
import com.accord.hhtransfer.presentation.transfer.TransferStatus
import com.accord.hhtransfer.presentation.transfer.TransferViewModel
import com.accord.hhtransfer.presentation.transfer.byDevice
import com.accord.hhtransfer.presentation.transfer.matching
import com.accord.hhtransfer.presentation.transfer.shownPath
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.tr_all_devices
import com.accord.hhtransfer.resources.tr_devices_all
import com.accord.hhtransfer.resources.tr_devices_one
import com.accord.hhtransfer.resources.tr_failed_count
import com.accord.hhtransfer.resources.tr_id
import com.accord.hhtransfer.resources.tr_idle_note
import com.accord.hhtransfer.resources.tr_more_devices
import com.accord.hhtransfer.resources.tr_no_match
import com.accord.hhtransfer.resources.tr_of
import com.accord.hhtransfer.resources.tr_per_second
import com.accord.hhtransfer.resources.tr_queued_count
import com.accord.hhtransfer.resources.tr_retry
import com.accord.hhtransfer.resources.tr_search
import com.accord.hhtransfer.resources.tr_sending_count
import com.accord.hhtransfer.resources.tr_took
import com.accord.hhtransfer.resources.tr_waiting_for_device
import com.accord.hhtransfer.resources.transfer_active
import com.accord.hhtransfer.resources.transfer_cancel
import com.accord.hhtransfer.resources.transfer_clear_finished
import com.accord.hhtransfer.resources.transfer_connected
import com.accord.hhtransfer.resources.transfer_device
import com.accord.hhtransfer.resources.transfer_done
import com.accord.hhtransfer.resources.transfer_done_2
import com.accord.hhtransfer.resources.transfer_failed
import com.accord.hhtransfer.resources.transfer_files_you_send_fetch_appear
import com.accord.hhtransfer.resources.transfer_filter_active
import com.accord.hhtransfer.resources.transfer_filter_all
import com.accord.hhtransfer.resources.transfer_filter_finished
import com.accord.hhtransfer.resources.transfer_from_device
import com.accord.hhtransfer.resources.transfer_hide_s_transfers
import com.accord.hhtransfer.resources.transfer_no_transfers_yet
import com.accord.hhtransfer.resources.transfer_not_connected
import com.accord.hhtransfer.resources.transfer_nothing_has_finished_yet
import com.accord.hhtransfer.resources.transfer_nothing_running_queued
import com.accord.hhtransfer.resources.transfer_sending
import com.accord.hhtransfer.resources.transfer_show_s_transfers
import com.accord.hhtransfer.resources.transfer_status_cancelled
import com.accord.hhtransfer.resources.transfer_status_queued
import com.accord.hhtransfer.ui.components.EmptyState
import com.accord.hhtransfer.ui.components.TooltipIconButton
import com.accord.hhtransfer.ui.smartnav.common.BandSummary
import com.accord.hhtransfer.ui.smartnav.common.FormButton
import com.accord.hhtransfer.ui.smartnav.common.IconSquare
import com.accord.hhtransfer.ui.smartnav.common.Pill
import com.accord.hhtransfer.ui.smartnav.common.SegmentOption
import com.accord.hhtransfer.ui.smartnav.common.SegmentTrack
import com.accord.hhtransfer.ui.smartnav.navigation.SearchBox
import com.accord.hhtransfer.ui.smartnav.updates.dashedBorder
import com.accord.hhtransfer.ui.theme.HHTheme
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** "5 active" in the dark band over Transfers. */
@Composable
internal fun TransfersSummary(viewModel: TransferViewModel) {
    val items by viewModel.items.collectAsState()
    val active = items.count { !it.status.isFinished }
    BandSummary(stringResource(Res.string.transfer_active, active), active.toString())
}

/**
 * The transfer queue: a toolbar to filter it (by state, device and name) and clear what finished,
 * then a card per device with a line per transfer, and a note of the connected devices with none.
 */
@Composable
fun TransferScreen(
    viewModel: TransferViewModel,
    formatter: DisplayFormatter,
    /** The devices the app knows of now, for their current names and whether they are connected. */
    devices: List<UsbDevice> = emptyList(),
    modifier: Modifier = Modifier,
) {
    val items by viewModel.items.collectAsState()
    var filterName by rememberSaveable { mutableStateOf(TransferFilter.All.name) }
    var deviceId by rememberSaveable { mutableStateOf<String?>(null) }
    var text by rememberSaveable { mutableStateOf("") }
    val query = TransferQuery(TransferFilter.valueOf(filterName), deviceId, text)
    val activity = items.byDevice { id -> devices.firstOrNull { it.id == id }?.label }
    val groups = activity.matching(query)
    val counts = TransferCounts.of(items)
    // Every device the chooser offers: those with transfers, then connected ones with none yet.
    val choices = activity.map { it.deviceId to it.deviceName } +
        devices.filter { it.isConnected && activity.none { a -> a.deviceId == it.id } }.map { it.id to it.label }
    val idle = devices.filter { it.isConnected && activity.none { a -> a.deviceId == it.id } }
    val collapsed = remember { mutableStateMapOf<String, Boolean>() }

    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceContainerLow)) {
        Toolbar(
            query, counts, choices,
            onFilter = { filterName = it.name },
            onDevice = { deviceId = it },
            onText = { text = it },
            onClearFinished = viewModel::clearFinished,
        )
        if (items.isEmpty()) {
            EmptyState(Icons.Outlined.SwapVert, stringResource(Res.string.transfer_no_transfers_yet), stringResource(Res.string.transfer_files_you_send_fetch_appear), Modifier.weight(1f))
            return@Column
        }
        LazyColumn(
            Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 28.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (groups.isEmpty()) {
                item {
                    Text(
                        when {
                            text.isNotBlank() -> stringResource(Res.string.tr_no_match, text.trim())
                            query.filter == TransferFilter.Finished -> stringResource(Res.string.transfer_nothing_has_finished_yet)
                            else -> stringResource(Res.string.transfer_nothing_running_queued)
                        },
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            items(groups, key = { it.activity.deviceId }) { group ->
                val id = group.activity.deviceId
                DeviceCard(
                    group,
                    device = devices.firstOrNull { it.id == id },
                    open = collapsed[id] != true,
                    onToggle = { collapsed[id] = collapsed[id] != true },
                    formatter = formatter,
                    onCancel = viewModel::cancel,
                    onRetry = viewModel::retry,
                )
            }
            // Only while every device is listed: with one chosen, the others aren't meant to show.
            if (idle.isNotEmpty() && deviceId == null) item(key = "idle") { IdleDevices(idle) }
        }
    }
}

// ---- Toolbar

/** All / Active / Finished with their counts, the totals, the device chooser, search and Clear finished. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Toolbar(
    query: TransferQuery,
    counts: TransferCounts,
    choices: List<Pair<String, String>>,
    onFilter: (TransferFilter) -> Unit,
    onDevice: (String?) -> Unit,
    onText: (String) -> Unit,
    onClearFinished: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val line = colors.outlineVariant
    Column(Modifier.fillMaxWidth().background(colors.surfaceContainerLowest)) {
        FlowRow(
            Modifier.fillMaxWidth().padding(horizontal = 28.dp, vertical = 18.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            SegmentTrack {
                TransferFilter.entries.forEach { filter ->
                    SegmentOption(stringResource(filter.label), counts.of(filter), query.filter == filter) { onFilter(filter) }
                }
            }
            Row(Modifier.padding(start = 12.dp), horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                Total(stringResource(Res.string.tr_sending_count, counts.sending), counts.sending)
                Total(stringResource(Res.string.tr_queued_count, counts.queued), counts.queued)
                if (counts.failed > 0) Total(stringResource(Res.string.tr_failed_count, counts.failed), counts.failed, HHTheme.colors.danger.content)
            }
            Spacer(Modifier.weight(1f))
            DeviceChooser(query.deviceId, choices, onDevice)
            Box(Modifier.width(280.dp)) { SearchBox(query.text, stringResource(Res.string.tr_search), onText) }
            FormButton(
                stringResource(Res.string.transfer_clear_finished),
                onClearFinished,
                icon = Icons.Outlined.DeleteSweep,
                enabled = counts.finished > 0,
                height = 40.dp,
            )
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(line))
    }
}

/** "2 sending": the number in the strong ink (or [ink]), the rest muted. */
@Composable
private fun Total(text: String, count: Int, ink: Color = MaterialTheme.colorScheme.onSurface) {
    val number = count.toString()
    Text(
        buildAnnotatedString {
            val at = text.indexOf(number)
            if (at < 0) {
                append(text)
            } else {
                append(text.substring(0, at))
                withStyle(SpanStyle(color = ink, fontWeight = FontWeight.SemiBold)) { append(number) }
                append(text.substring(at + number.length))
            }
        },
        fontSize = 13.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
    )
}

/** "Devices: All 8", opening a list of every device to show only that one's transfers. */
@Composable
private fun DeviceChooser(selected: String?, choices: List<Pair<String, String>>, onChoose: (String?) -> Unit) {
    var open by remember { mutableStateOf(false) }
    val name = choices.firstOrNull { it.first == selected }?.second
    Box {
        FormButton(
            if (name == null) stringResource(Res.string.tr_devices_all, choices.size) else stringResource(Res.string.tr_devices_one, name),
            { open = true },
            icon = Icons.Outlined.PhoneAndroid,
            height = 40.dp,
        )
        DropdownMenu(open, onDismissRequest = { open = false }) {
            DropdownMenuItem(text = { Text(stringResource(Res.string.tr_all_devices)) }, onClick = { onChoose(null); open = false })
            choices.forEach { (id, label) ->
                DropdownMenuItem(text = { Text(label) }, onClick = { onChoose(id); open = false })
            }
        }
    }
}

private val TransferFilter.label
    get() = when (this) {
        TransferFilter.All -> Res.string.transfer_filter_all
        TransferFilter.Active -> Res.string.transfer_filter_active
        TransferFilter.Finished -> Res.string.transfer_filter_finished
    }

// ---- Device cards

/** One device: its name, whether it is connected, its ID and counts; then, while open, a line per transfer. */
@Composable
private fun DeviceCard(
    group: TransferGroup,
    device: UsbDevice?,
    open: Boolean,
    onToggle: () -> Unit,
    formatter: DisplayFormatter,
    onCancel: (Long) -> Unit,
    onRetry: (Long) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val activity = group.activity
    val shape = RoundedCornerShape(18.dp)
    val connected = device?.isConnected == true
    Column(Modifier.fillMaxWidth().clip(shape).background(colors.surfaceContainerLowest).border(1.dp, colors.outlineVariant, shape)) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TooltipIconButton(
                if (open) Icons.Outlined.ExpandMore else Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                stringResource(if (open) Res.string.transfer_hide_s_transfers else Res.string.transfer_show_s_transfers, activity.deviceName),
                onToggle,
            )
            IconSquare(Icons.Outlined.PhoneAndroid, 38)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(activity.deviceName, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                    if (connected) Pill(stringResource(Res.string.transfer_connected), HHTheme.colors.success, dot = true)
                    else Pill(stringResource(Res.string.transfer_not_connected), HHTheme.colors.warning, dot = true)
                }
                Text(stringResource(Res.string.tr_id, activity.deviceId), fontSize = 12.sp, color = colors.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Text(cardCounts(group), fontSize = 13.sp, color = colors.onSurfaceVariant, maxLines = 1)
        }
        if (open) {
            group.rows.forEach { item ->
                TransferRow(item, connected, formatter, onCancel = { onCancel(item.id) }, onRetry = { onRetry(item.id) })
            }
        }
    }
}

/** "1 sending · 2 queued · 2 done · 1 failed", leaving out what there is none of. */
@Composable
private fun cardCounts(group: TransferGroup): String {
    val counts = TransferCounts.of(group.activity.items)
    return listOfNotNull(
        stringResource(Res.string.tr_sending_count, counts.sending).takeIf { counts.sending > 0 },
        stringResource(Res.string.tr_queued_count, counts.queued).takeIf { counts.queued > 0 },
        stringResource(Res.string.transfer_done, counts.completed).takeIf { counts.completed > 0 },
        stringResource(Res.string.tr_failed_count, counts.failed).takeIf { counts.failed > 0 },
    ).joinToString(" · ")
}

/**
 * One transfer: its direction, path and the detail that matters now, a progress bar, its state, and
 * Cancel while it hasn't finished or Retry once it failed.
 */
@Composable
private fun TransferRow(item: TransferItem, connected: Boolean, formatter: DisplayFormatter, onCancel: () -> Unit, onRetry: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val line = colors.outlineVariant
    val upload = item.request.direction == TransferDirection.Upload
    val direction = stringResource(if (upload) Res.string.transfer_device else Res.string.transfer_from_device)
    val path = item.request.shownPath
    Column(Modifier.fillMaxWidth()) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(line))
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconSquare(if (upload) Icons.Outlined.Upload else Icons.Outlined.Download, 34, description = direction)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(path, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    listOf(direction, item.status.detail(connected, formatter)).filter { it.isNotEmpty() }.joinToString(" · "),
                    fontSize = 12.sp,
                    color = if (item.status is TransferStatus.Failed) HHTheme.colors.danger.content else colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            ProgressBar(item.status, Modifier.weight(0.7f).widthIn(max = 300.dp))
            StatusText(item.status, Modifier.width(90.dp))
            Box(Modifier.width(72.dp), contentAlignment = Alignment.CenterEnd) {
                when {
                    item.status is TransferStatus.Failed -> FormButton(stringResource(Res.string.tr_retry), onRetry, height = 30.dp)
                    !item.status.isFinished -> TooltipIconButton(Icons.Outlined.Close, stringResource(Res.string.transfer_cancel, path), onCancel)
                }
            }
        }
    }
}

/** How far a transfer has got: full once done, moving without a size while a folder is streamed, empty otherwise. */
@Composable
private fun ProgressBar(status: TransferStatus, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(3.dp)
    val running = status as? TransferStatus.Running
    if (running != null && running.progress.totalBytes <= 0) {
        // A folder is streamed as a ZIP, so its total size isn't known up front.
        LinearProgressIndicator(modifier.height(6.dp).clip(shape), color = colors.primary, trackColor = colors.surfaceContainer, gapSize = 0.dp)
        return
    }
    val fraction = when (status) {
        is TransferStatus.Running -> status.progress.fraction
        is TransferStatus.Completed -> 1f
        else -> 0f
    }.coerceIn(0f, 1f)
    Box(modifier.height(6.dp).clip(shape).background(colors.surfaceContainer)) {
        if (fraction > 0f) Box(Modifier.fillMaxHeight().fillMaxWidth(fraction).background(colors.primary, shape))
    }
}

/** "64%", "Queued", "Done", "Failed" or "Cancelled", against the right edge. */
@Composable
private fun StatusText(status: TransferStatus, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    val (text, ink) = when (status) {
        TransferStatus.Queued -> stringResource(Res.string.transfer_status_queued) to colors.onSurfaceVariant
        is TransferStatus.Running ->
            (status.progress.takeIf { it.totalBytes > 0 }?.let { "${(it.fraction * 100).toInt()}%" } ?: stringResource(Res.string.transfer_sending)) to colors.primary
        is TransferStatus.Completed -> stringResource(Res.string.transfer_done_2) to colors.primary
        is TransferStatus.Failed -> stringResource(Res.string.transfer_failed) to HHTheme.colors.danger.content
        TransferStatus.Cancelled -> stringResource(Res.string.transfer_status_cancelled) to colors.onSurfaceVariant
    }
    Text(text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = ink, textAlign = TextAlign.End, maxLines = 1, modifier = modifier)
}

/**
 * What follows the direction: how much and how fast while running, "waiting for the device" while
 * queued for one that isn't connected, the time taken when done, and the reason on failure.
 */
@Composable
private fun TransferStatus.detail(connected: Boolean, formatter: DisplayFormatter): String = when (this) {
    TransferStatus.Queued -> if (connected) "" else stringResource(Res.string.tr_waiting_for_device)
    TransferStatus.Cancelled -> ""
    is TransferStatus.Failed -> reason.asString()
    is TransferStatus.Completed -> if (elapsedMs > 0) stringResource(Res.string.tr_took, formatter.duration(elapsedMs)) else ""
    is TransferStatus.Running -> {
        val done = formatter.size(progress.transferredBytes)
        val amount = if (progress.totalBytes > 0) stringResource(Res.string.tr_of, done, formatter.size(progress.totalBytes)) else done
        val perSecond = if (elapsedMs > 0) progress.transferredBytes * 1000 / elapsedMs else 0
        if (perSecond > 0) "$amount · ${stringResource(Res.string.tr_per_second, formatter.size(perSecond))}" else amount
    }
}

// ---- Devices with nothing yet

/** "5 more devices · Device 4–Device 8 · nothing sent or fetched yet", in a dashed outline. */
@Composable
private fun IdleDevices(devices: List<UsbDevice>) {
    val colors = MaterialTheme.colorScheme
    val names = if (devices.size <= 3) devices.joinToString { it.label } else "${devices.first().label}–${devices.last().label}"
    val strong = pluralStringResource(Res.plurals.tr_more_devices, devices.size, devices.size)
    Box(
        Modifier.fillMaxWidth().dashedBorder(colors.outlineVariant, 18.dp, 1.dp).padding(horizontal = 20.dp, vertical = 14.dp),
    ) {
        Text(
            buildAnnotatedString {
                withStyle(SpanStyle(color = colors.onSurface, fontWeight = FontWeight.SemiBold)) { append(strong) }
                append(" · ")
                append(stringResource(Res.string.tr_idle_note, names))
            },
            fontSize = 13.sp,
            color = colors.onSurfaceVariant,
        )
    }
}
