package com.accord.hhtransfer.ui.smartnav.tools

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.accord.hhtransfer.domain.model.RefreshRate
import com.accord.hhtransfer.domain.model.Tool
import com.accord.hhtransfer.domain.model.UsbDevice
import com.accord.hhtransfer.presentation.common.asString
import com.accord.hhtransfer.presentation.port.DisplayFormatter
import com.accord.hhtransfer.presentation.smartnav.SmartNavUiState
import com.accord.hhtransfer.presentation.smartnav.SmartNavViewModel
import com.accord.hhtransfer.presentation.tools.LiveRead
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.lv_every_seconds
import com.accord.hhtransfer.resources.lv_failed
import com.accord.hhtransfer.resources.lv_live
import com.accord.hhtransfer.resources.lv_not_read
import com.accord.hhtransfer.resources.lv_not_read_body
import com.accord.hhtransfer.resources.lv_read
import com.accord.hhtransfer.resources.lv_read_again
import com.accord.hhtransfer.resources.lv_read_device
import com.accord.hhtransfer.resources.lv_reading
import com.accord.hhtransfer.resources.lv_reading_body
import com.accord.hhtransfer.resources.lv_refresh_title
import com.accord.hhtransfer.resources.lv_try_again
import com.accord.hhtransfer.resources.lv_updated_at
import com.accord.hhtransfer.resources.tl_back
import com.accord.hhtransfer.ui.files.IconAction
import com.accord.hhtransfer.ui.smartnav.common.FormButton
import com.accord.hhtransfer.ui.smartnav.common.FormButtonStyle
import com.accord.hhtransfer.ui.smartnav.common.Pill
import com.accord.hhtransfer.ui.smartnav.common.countOf
import com.accord.hhtransfer.ui.theme.HHTheme
import com.accord.hhtransfer.ui.theme.Tone
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

// What the tools that read each ticked device share (Battery report, Antenna info, Others): a heading
// with Read again, a card per device with how reading it went, and the target devices with the same.
// The live ones also watch each device while the tool is open, at a refresh rate the person picks.

/** Watches the ticked [targets] while the tool is open, and stops when it closes. */
@Composable
internal fun WatchWhileOpen(targets: List<UsbDevice>, watch: (List<UsbDevice>) -> Unit, stop: () -> Unit) {
    LaunchedEffect(targets.map { it.id }) { watch(targets) }
    DisposableEffect(Unit) { onDispose(stop) }
}

/** Back, [tool]'s pale tile, name and [subtitle], any [actions], then Read again ([again]; [reading] while any device is). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ReadToolHeading(
    tool: Tool,
    subtitle: String,
    reading: Boolean,
    targets: List<UsbDevice>,
    onBack: () -> Unit,
    onReadAgain: () -> Unit,
    again: StringResource = Res.string.lv_read_again,
    /** False keeps [again] off whatever the devices: Verification's, until a version is entered. */
    enabled: Boolean = true,
    actions: @Composable () -> Unit = {},
) {
    FlowRow(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        IconAction(Icons.AutoMirrored.Filled.ArrowBack, stringResource(Res.string.tl_back), enabled = true, bordered = true, size = 40.dp, onClick = onBack)
        ToolHeading(tool.icon, stringResource(tool.nameRes), subtitle, Modifier.weight(1f).widthIn(min = 300.dp), light = true)
        actions()
        FormButton(
            stringResource(again), onReadAgain,
            icon = Icons.Outlined.Refresh, style = FormButtonStyle.Dark, enabled = enabled && targets.isNotEmpty() && !reading, busy = reading, height = 40.dp,
        )
    }
}

/** How often each ticked device is read again: a button saying it, opening the choices. */
@Composable
internal fun RefreshRateMenu(rate: RefreshRate, onChoose: (RefreshRate) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        FormButton(countOf(Res.plurals.lv_every_seconds, rate.seconds), { open = true }, icon = Icons.Outlined.Timer, height = 40.dp)
        DropdownMenu(open, onDismissRequest = { open = false }) {
            Text(
                stringResource(Res.string.lv_refresh_title), fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
            )
            RefreshRate.entries.forEach { choice ->
                DropdownMenuItem(
                    text = { Text(countOf(Res.plurals.lv_every_seconds, choice.seconds)) },
                    onClick = {
                        open = false
                        onChoose(choice)
                    },
                    trailingIcon = {
                        if (choice == rate) Icon(Icons.Outlined.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                    },
                )
            }
        }
    }
}

/** The cards, as many across as fit at [CARD_MIN_WIDTH] or more, as the design's auto-fill grid. */
@Composable
internal fun LiveCardGrid(devices: List<UsbDevice>, card: @Composable (UsbDevice) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val columns = ((maxWidth + CARD_GAP) / (CARD_MIN_WIDTH + CARD_GAP)).toInt().coerceAtLeast(1)
        Column(verticalArrangement = Arrangement.spacedBy(CARD_GAP)) {
            devices.chunked(columns).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(CARD_GAP)) {
                    row.forEach { device -> Box(Modifier.weight(1f)) { card(device) } }
                    // Keeps the last row's cards the width of the others.
                    repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

/**
 * One ticked device on a white card: its name, when what it shows last changed and whether it's [live],
 * then [content] of what was [read], or what's happening instead ([icon] on the note before the first read),
 * then [footer] whatever the read. [readingBody] and [readDevice] word reading it (each given the device's name).
 */
@Composable
internal fun <T> ReadDeviceCard(
    device: UsbDevice,
    read: LiveRead<T>?,
    live: Boolean,
    formatter: DisplayFormatter,
    icon: ImageVector,
    onRead: () -> Unit,
    footer: @Composable ColumnScope.() -> Unit = {},
    readingBody: StringResource = Res.string.lv_reading_body,
    readDevice: StringResource = Res.string.lv_read_device,
    content: @Composable ColumnScope.(T) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    DeviceToolCard(PaddingValues(horizontal = 22.dp, vertical = 20.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                device.label, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (read is LiveRead.Read) {
                Text(stringResource(Res.string.lv_updated_at, formatter.date(read.atEpochMs)), fontSize = 12.sp, color = colors.onSurfaceVariant)
                if (live) Pill(stringResource(Res.string.lv_live), Tone(colors.primaryContainer, colors.primary), dot = true)
            } else {
                ReadPill(read, live)
            }
        }
        when (read) {
            is LiveRead.Read -> content(read.value)
            LiveRead.Reading -> ToolCardNote(null, stringResource(readingBody, device.label)) {}
            is LiveRead.Failed -> ToolCardNote(Icons.Outlined.ErrorOutline, read.reason.asString()) {
                FormButton(stringResource(Res.string.lv_try_again), onRead, icon = Icons.Outlined.Refresh, height = 36.dp)
            }
            null -> ToolCardNote(icon, stringResource(Res.string.lv_not_read_body)) {
                FormButton(stringResource(readDevice, device.label), onRead, icon = Icons.Outlined.Refresh, height = 36.dp)
            }
        }
        footer()
    }
}

/** The devices to read, each with when what it shows last changed ([isLive] if still watched), and how many are ticked. */
@Composable
internal fun ReadTargets(
    state: SmartNavUiState,
    smartNav: SmartNavViewModel,
    reads: Map<String, LiveRead<*>>,
    isLive: (deviceId: String) -> Boolean,
    formatter: DisplayFormatter,
    emptyText: String,
    footer: String,
    modifier: Modifier,
) {
    ToolTargetsAside(state, smartNav, emptyText, footer, modifier) { device ->
        val read = reads[device.id]
        TargetStatus(
            device.label,
            when (read) {
                is LiveRead.Read -> stringResource(Res.string.lv_updated_at, formatter.date(read.atEpochMs))
                LiveRead.Reading -> stringResource(Res.string.lv_reading)
                is LiveRead.Failed -> stringResource(Res.string.lv_failed)
                null -> stringResource(Res.string.lv_not_read)
            },
        )
        ReadPill(read, isLive(device.id))
    }
}

/** How reading a device went, as a pill. */
@Composable
private fun ReadPill(read: LiveRead<*>?, isLive: Boolean) {
    val colors = MaterialTheme.colorScheme
    when (read) {
        is LiveRead.Read -> Pill(stringResource(if (isLive) Res.string.lv_live else Res.string.lv_read), Tone(colors.primaryContainer, colors.primary), dot = true)
        LiveRead.Reading -> Pill(stringResource(Res.string.lv_reading), HHTheme.colors.neutral, dot = true)
        is LiveRead.Failed -> Pill(stringResource(Res.string.lv_failed), HHTheme.colors.danger, dot = true)
        null -> Pill(stringResource(Res.string.lv_not_read), HHTheme.colors.neutral, dot = true)
    }
}

/** One of SmartNav's lines under a hairline: an icon, its label, and its [value] at the end. */
@Composable
internal fun InfoLine(icon: ImageVector, label: StringResource, value: @Composable () -> Unit) {
    val colors = MaterialTheme.colorScheme
    HorizontalDivider(color = colors.outlineVariant)
    Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Icon(icon, contentDescription = null, tint = colors.onSurfaceVariant, modifier = Modifier.size(18.dp))
        Text(stringResource(label), fontSize = 13.sp, color = colors.onSurfaceVariant, modifier = Modifier.weight(1f))
        value()
    }
}

/** A reading as text, "—" where the device couldn't make it. */
@Composable
internal fun PlainValue(text: String?) {
    val colors = MaterialTheme.colorScheme
    Text(
        text ?: "—", fontSize = 13.sp, fontWeight = FontWeight.Medium, fontFamily = FontFamily.Monospace,
        color = if (text == null) colors.onSurfaceVariant else colors.onSurface,
    )
}

/** A warning under the cards, about one device. */
@Composable
internal fun WarningNote(text: String) {
    val tone = HHTheme.colors.warning
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(tone.container).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(Icons.Outlined.WarningAmber, contentDescription = null, tint = tone.content, modifier = Modifier.size(18.dp))
        Text(text, fontSize = 13.sp, color = tone.content)
    }
}

private val CARD_MIN_WIDTH = 380.dp
private val CARD_GAP = 18.dp
