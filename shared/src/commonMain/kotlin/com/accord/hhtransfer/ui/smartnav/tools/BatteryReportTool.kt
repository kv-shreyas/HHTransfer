package com.accord.hhtransfer.ui.smartnav.tools

import com.accord.hhtransfer.resources.br_refresh_title
import com.accord.hhtransfer.resources.br_every_seconds
import com.accord.hhtransfer.ui.smartnav.common.countOf
import com.accord.hhtransfer.domain.model.BatteryRefreshRate
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DropdownMenu
import androidx.compose.material.icons.outlined.HourglassBottom
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.ElectricBolt
import org.jetbrains.compose.resources.StringResource
import com.accord.hhtransfer.presentation.tools.batteryInfoItems
import com.accord.hhtransfer.presentation.tools.BatteryInfoItem
import com.accord.hhtransfer.presentation.tools.BatteryInfoField
import com.accord.hhtransfer.resources.br_full_capacity
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.BatteryStd
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Power
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Thermostat
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.accord.hhtransfer.domain.model.BatteryHealth
import com.accord.hhtransfer.domain.model.BatteryReport
import com.accord.hhtransfer.domain.model.Tool
import com.accord.hhtransfer.domain.model.UsbDevice
import com.accord.hhtransfer.presentation.common.asString
import com.accord.hhtransfer.presentation.port.DisplayFormatter
import com.accord.hhtransfer.presentation.smartnav.SmartNavUiState
import com.accord.hhtransfer.presentation.smartnav.SmartNavViewModel
import com.accord.hhtransfer.presentation.tools.BatteryRead
import com.accord.hhtransfer.presentation.tools.BatteryReportUiState
import com.accord.hhtransfer.presentation.tools.BatteryReportViewModel
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.br_attention_note
import com.accord.hhtransfer.resources.br_average_current
import com.accord.hhtransfer.resources.br_capacity
import com.accord.hhtransfer.resources.br_charge
import com.accord.hhtransfer.resources.br_current
import com.accord.hhtransfer.resources.br_empty_voltage
import com.accord.hhtransfer.resources.br_export
import com.accord.hhtransfer.resources.br_failed
import com.accord.hhtransfer.resources.br_footer
import com.accord.hhtransfer.resources.br_health
import com.accord.hhtransfer.resources.br_low_note
import com.accord.hhtransfer.resources.br_no_devices
import com.accord.hhtransfer.resources.br_not_read
import com.accord.hhtransfer.resources.br_not_read_body
import com.accord.hhtransfer.resources.br_note
import com.accord.hhtransfer.resources.br_read
import com.accord.hhtransfer.resources.br_read_again
import com.accord.hhtransfer.resources.br_live
import com.accord.hhtransfer.resources.br_updated_at
import com.accord.hhtransfer.resources.br_read_device
import com.accord.hhtransfer.resources.br_reading
import com.accord.hhtransfer.resources.br_reading_body
import com.accord.hhtransfer.resources.br_remaining
import com.accord.hhtransfer.resources.br_start_body
import com.accord.hhtransfer.resources.br_start_title
import com.accord.hhtransfer.resources.br_status
import com.accord.hhtransfer.resources.br_subtitle
import com.accord.hhtransfer.resources.br_temperature
import com.accord.hhtransfer.resources.br_time_to_empty
import com.accord.hhtransfer.resources.br_time_to_full
import com.accord.hhtransfer.resources.br_try_again
import com.accord.hhtransfer.resources.br_voltage
import com.accord.hhtransfer.resources.tl_back
import com.accord.hhtransfer.resources.td_ticked
import com.accord.hhtransfer.ui.files.IconAction
import com.accord.hhtransfer.ui.smartnav.Message
import com.accord.hhtransfer.ui.smartnav.common.FormButton
import com.accord.hhtransfer.ui.smartnav.common.FormButtonStyle
import com.accord.hhtransfer.ui.smartnav.common.HeroColors
import com.accord.hhtransfer.ui.smartnav.common.Pill
import com.accord.hhtransfer.ui.smartnav.common.TargetDevicesAside
import com.accord.hhtransfer.ui.smartnav.device.label
import com.accord.hhtransfer.ui.smartnav.device.tone
import com.accord.hhtransfer.ui.theme.HHTheme
import com.accord.hhtransfer.ui.theme.Tone
import com.accord.hhtransfer.ui.theme.brandHeadingFont
import org.jetbrains.compose.resources.stringResource

/**
 * The Battery report tool: its heading with the refresh rate, Export report… and Read again, a card per
 * ticked device (the charge and its bar, then SmartNav's Battery section line for line), a note for
 * each device too low or unwell, and the target devices down the right. Ticked devices are watched
 * while the tool is open, so every change shows as it happens. Narrow windows tick by chips.
 */
@Composable
internal fun BatteryReportTool(
    state: SmartNavUiState,
    smartNav: SmartNavViewModel,
    viewModel: BatteryReportViewModel,
    formatter: DisplayFormatter,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ui by viewModel.state.collectAsState()
    val targets = state.targets
    // Each ticked device is watched while the tool is open, as SmartNav's Battery test follows its own.
    LaunchedEffect(targets.map { it.id }) { viewModel.watch(targets) }
    DisposableEffect(viewModel) { onDispose { viewModel.stopWatching() } }
    BoxWithConstraints(modifier.fillMaxSize()) {
        // Read here: the scopes below can't see BoxWithConstraints' own values.
        val asideWidth: Dp? = when {
            maxWidth >= WIDE_ASIDE_MIN_WIDTH -> 380.dp
            maxWidth >= ASIDE_MIN_WIDTH -> 300.dp
            else -> null
        }
        val compact = maxWidth < COMPACT_WIDTH
        Row(Modifier.fillMaxSize()) {
            Column(
                Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState())
                    .padding(horizontal = if (compact) 20.dp else 40.dp, vertical = if (compact) 20.dp else 32.dp),
                verticalArrangement = Arrangement.spacedBy(22.dp),
            ) {
                Heading(ui, targets, viewModel, onBack)
                Text(stringResource(Res.string.br_note), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                ui.message?.let { Message(it.asString(), viewModel::dismissMessage) }
                if (asideWidth == null && state.devices.isNotEmpty()) DeviceChips(state, smartNav)
                when {
                    state.devices.isEmpty() -> StartNote(stringResource(Res.string.br_no_devices), null)
                    targets.isEmpty() -> StartNote(stringResource(Res.string.br_start_title), stringResource(Res.string.br_start_body))
                    else -> {
                        CardGrid(targets) { device -> DeviceCard(device, ui, viewModel, formatter) }
                        Warnings(targets, ui)
                    }
                }
            }
            if (asideWidth != null) Targets(state, smartNav, ui, formatter, Modifier.width(asideWidth).fillMaxHeight())
        }
    }
}

// ---- Heading

/** Back, the tool's pale tile, name and line, then Export report… and Read again. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Heading(ui: BatteryReportUiState, targets: List<UsbDevice>, viewModel: BatteryReportViewModel, onBack: () -> Unit) {
    val reading = targets.any { ui.isReading(it.id) }
    FlowRow(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        IconAction(Icons.AutoMirrored.Filled.ArrowBack, stringResource(Res.string.tl_back), enabled = true, bordered = true, size = 40.dp, onClick = onBack)
        ToolHeading(
            Tool.BatteryReport.icon, stringResource(Tool.BatteryReport.nameRes), stringResource(Res.string.br_subtitle),
            Modifier.weight(1f).widthIn(min = 300.dp), light = true,
        )
        RefreshRateMenu(ui.refreshRate, viewModel::setRefreshRate)
        FormButton(
            stringResource(Res.string.br_export), { viewModel.export(targets) },
            icon = Icons.Outlined.Download, enabled = targets.any { ui.reportOf(it.id) != null }, height = 40.dp,
        )
        FormButton(
            stringResource(Res.string.br_read_again), { viewModel.read(targets) },
            icon = Icons.Outlined.Refresh, style = FormButtonStyle.Dark, enabled = targets.isNotEmpty() && !reading, busy = reading, height = 40.dp,
        )
    }
}

/** How often each ticked device is read again: a button saying it, opening the choices. */
@Composable
private fun RefreshRateMenu(rate: BatteryRefreshRate, onChoose: (BatteryRefreshRate) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        FormButton(countOf(Res.plurals.br_every_seconds, rate.seconds), { open = true }, icon = Icons.Outlined.Timer, height = 40.dp)
        DropdownMenu(open, onDismissRequest = { open = false }) {
            Text(
                stringResource(Res.string.br_refresh_title), fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
            )
            BatteryRefreshRate.entries.forEach { choice ->
                DropdownMenuItem(
                    text = { Text(countOf(Res.plurals.br_every_seconds, choice.seconds)) },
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

/** Nothing to show yet: no device connected, or none ticked. */
@Composable
private fun StartNote(title: String, body: String?) {
    val colors = MaterialTheme.colorScheme
    Column(
        Modifier.fillMaxWidth().padding(vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(Icons.Outlined.BatteryStd, contentDescription = null, tint = colors.onSurfaceVariant, modifier = Modifier.size(30.dp))
        Text(title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
        body?.let { Text(it, fontSize = 13.sp, color = colors.onSurfaceVariant, textAlign = TextAlign.Center) }
    }
}

/** The devices as chips to tick, for a window too narrow for the aside. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DeviceChips(state: SmartNavUiState, smartNav: SmartNavViewModel) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        state.devices.forEach { device ->
            FilterChip(
                selected = device.id in state.targetDeviceIds,
                onClick = { smartNav.toggleTarget(device.id) },
                label = { Text(device.label, maxLines = 1) },
            )
        }
    }
}

/** The cards, as many across as fit at [CARD_MIN_WIDTH] or more, as the design's auto-fill grid. */
@Composable
private fun CardGrid(devices: List<UsbDevice>, card: @Composable (UsbDevice) -> Unit) {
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

// ---- A device's card

/** One ticked device on a white card: its name and when it was read, then its report, or what's happening instead. */
@Composable
private fun DeviceCard(device: UsbDevice, ui: BatteryReportUiState, viewModel: BatteryReportViewModel, formatter: DisplayFormatter) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(18.dp)
    val read = ui.reads[device.id]
    Column(
        Modifier.fillMaxWidth()
            .shadow(3.dp, shape, ambientColor = HeroColors.Ink.copy(alpha = 0.25f), spotColor = HeroColors.Ink.copy(alpha = 0.25f))
            .background(colors.surfaceContainerLowest, shape)
            .border(1.dp, colors.outlineVariant, shape)
            .padding(horizontal = 22.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                device.label, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            when (read) {
                is BatteryRead.Read -> {
                    Text(stringResource(Res.string.br_updated_at, formatter.date(read.atEpochMs)), fontSize = 12.sp, color = colors.onSurfaceVariant)
                    if (ui.isLive(device.id)) Pill(stringResource(Res.string.br_live), Tone(colors.primaryContainer, colors.primary), dot = true)
                }
                BatteryRead.Reading -> Pill(stringResource(Res.string.br_reading), HHTheme.colors.neutral, dot = true)
                is BatteryRead.Failed -> Pill(stringResource(Res.string.br_failed), HHTheme.colors.danger, dot = true)
                null -> Pill(stringResource(Res.string.br_not_read), HHTheme.colors.neutral, dot = true)
            }
        }
        when (read) {
            is BatteryRead.Read -> Report(read.report)
            BatteryRead.Reading -> CardNote(null, stringResource(Res.string.br_reading_body, device.label)) {}
            is BatteryRead.Failed -> CardNote(Icons.Outlined.ErrorOutline, read.reason.asString()) {
                FormButton(stringResource(Res.string.br_try_again), { viewModel.read(device) }, icon = Icons.Outlined.Refresh, height = 36.dp)
            }
            null -> CardNote(Icons.Outlined.BatteryStd, stringResource(Res.string.br_not_read_body)) {
                FormButton(stringResource(Res.string.br_read_device, device.label), { viewModel.read(device) }, icon = Icons.Outlined.Refresh, height = 36.dp)
            }
        }
    }
}

/** A card's centred note: an icon (or a spinner, with none), a line, and the way on. */
@Composable
private fun CardNote(icon: ImageVector?, text: String, action: @Composable () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Column(
        Modifier.fillMaxWidth().padding(vertical = 34.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (icon != null) Icon(icon, contentDescription = null, tint = colors.onSurfaceVariant, modifier = Modifier.size(26.dp))
        else CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.5.dp)
        Text(text, fontSize = 13.sp, color = colors.onSurfaceVariant, textAlign = TextAlign.Center)
        action()
    }
}

/** The big charge and its bar, then SmartNav's Battery section. */
@Composable
private fun Report(report: BatteryReport) {
    val colors = MaterialTheme.colorScheme
    val percent = report.summary.levelPercent
    val accent = if (report.isLow) LOW else colors.primary
    Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(percent?.let { "$it%" } ?: "—", fontFamily = brandHeadingFont(), fontSize = 40.sp, fontWeight = FontWeight.SemiBold, lineHeight = 44.sp, color = if (report.isLow) LOW else colors.onSurface)
        Text(stringResource(Res.string.br_charge), fontSize = 13.sp, color = colors.onSurfaceVariant, modifier = Modifier.padding(bottom = 7.dp))
    }
    Box(Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)).background(colors.surfaceContainerHigh)) {
        Box(Modifier.fillMaxWidth((percent ?: 0).coerceIn(0, 100) / 100f).fillMaxHeight().clip(RoundedCornerShape(4.dp)).background(accent))
    }
    // SmartNav_V3's Battery test: its Battery section, line for line.
    Column {
        batteryInfoItems(report).forEach { item -> InfoRow(item, report) }
        HorizontalDivider(color = colors.outlineVariant)
    }
}

/** One of SmartNav's lines under a hairline: an icon, its label, and its value at the end. */
@Composable
private fun InfoRow(item: BatteryInfoItem, report: BatteryReport) {
    val colors = MaterialTheme.colorScheme
    HorizontalDivider(color = colors.outlineVariant)
    Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Icon(item.field.icon, contentDescription = null, tint = colors.onSurfaceVariant, modifier = Modifier.size(18.dp))
        Text(stringResource(item.field.label), fontSize = 13.sp, color = colors.onSurfaceVariant, modifier = Modifier.weight(1f))
        when (item.field) {
            // The service's own word, as SmartNav shows it; Android's reading where it has none.
            BatteryInfoField.Status -> {
                val status = report.summary.status
                Pill(item.value ?: stringResource(status.label), status.tone(), dot = true)
            }
            BatteryInfoField.Health -> {
                val health = report.summary.health
                val tone = when {
                    report.needsAttention -> HHTheme.colors.warning
                    item.value != null || health == BatteryHealth.Good -> Tone(colors.primaryContainer, colors.primary)
                    else -> health.tone()
                }
                Pill(item.value ?: stringResource(health.label), tone, dot = true)
            }
            else -> Text(
                item.value ?: "—", fontSize = 13.sp, fontWeight = FontWeight.Medium, fontFamily = FontFamily.Monospace,
                color = if (item.value == null) colors.onSurfaceVariant else colors.onSurface,
            )
        }
    }
}

private val BatteryInfoField.label: StringResource
    get() = when (this) {
        BatteryInfoField.Status -> Res.string.br_status
        BatteryInfoField.Capacity -> Res.string.br_capacity
        BatteryInfoField.Temperature -> Res.string.br_temperature
        BatteryInfoField.Health -> Res.string.br_health
        BatteryInfoField.Voltage -> Res.string.br_voltage
        BatteryInfoField.Current -> Res.string.br_current
        BatteryInfoField.FullCapacity -> Res.string.br_full_capacity
        BatteryInfoField.RemainingCapacity -> Res.string.br_remaining
        BatteryInfoField.TimeToFull -> Res.string.br_time_to_full
        BatteryInfoField.TimeToEmpty -> Res.string.br_time_to_empty
        BatteryInfoField.AverageCurrent -> Res.string.br_average_current
        BatteryInfoField.EmptyVoltage -> Res.string.br_empty_voltage
    }

private val BatteryInfoField.icon: ImageVector
    get() = when (this) {
        BatteryInfoField.Status -> Icons.Outlined.Power
        BatteryInfoField.Capacity -> Icons.Outlined.BatteryStd
        BatteryInfoField.Temperature -> Icons.Outlined.Thermostat
        BatteryInfoField.Health -> Icons.Outlined.FavoriteBorder
        BatteryInfoField.Voltage, BatteryInfoField.EmptyVoltage -> Icons.Outlined.ElectricBolt
        BatteryInfoField.Current -> Icons.Outlined.Bolt
        BatteryInfoField.AverageCurrent -> Icons.Outlined.Speed
        BatteryInfoField.FullCapacity -> Icons.Outlined.BatteryChargingFull
        BatteryInfoField.RemainingCapacity -> Icons.Outlined.BatteryStd
        BatteryInfoField.TimeToFull -> Icons.Outlined.Timer
        BatteryInfoField.TimeToEmpty -> Icons.Outlined.HourglassBottom
    }

/** A warning under the cards for each ticked device too low to update, or whose battery is unwell. */
@Composable
private fun Warnings(targets: List<UsbDevice>, ui: BatteryReportUiState) {
    targets.forEach { device ->
        val report = ui.reportOf(device.id) ?: return@forEach
        if (report.isLow) {
            WarningNote(stringResource(Res.string.br_low_note, device.label, "${report.summary.levelPercent}%"))
        } else if (report.needsAttention) {
            val health = report.serviceHealth?.takeIf { report.summary.health == BatteryHealth.Unknown } ?: stringResource(report.summary.health.label)
            WarningNote(stringResource(Res.string.br_attention_note, device.label, health))
        }
    }
}

@Composable
private fun WarningNote(text: String) {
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

// ---- Target devices

/** The devices to read, each with when it was read, and how many are ticked. */
@Composable
private fun Targets(state: SmartNavUiState, smartNav: SmartNavViewModel, ui: BatteryReportUiState, formatter: DisplayFormatter, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    TargetDevicesAside(
        devices = state.devices,
        ticked = state.targetDeviceIds,
        onToggle = smartNav::toggleTarget,
        onSelectAll = smartNav::selectAllTargets,
        onClear = smartNav::clearTargets,
        emptyText = stringResource(Res.string.br_no_devices),
        modifier = modifier,
        footer = {
            Text(
                buildAnnotatedString {
                    withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = colors.onSurface)) {
                        append(stringResource(Res.string.td_ticked, state.targets.size, state.devices.size))
                    }
                    append(" · ")
                    append(stringResource(Res.string.br_footer))
                },
                fontSize = 13.sp, color = colors.onSurfaceVariant,
            )
        },
    ) { device ->
        val read = ui.reads[device.id]
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(device.label, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                when (read) {
                    is BatteryRead.Read -> stringResource(Res.string.br_updated_at, formatter.date(read.atEpochMs))
                    BatteryRead.Reading -> stringResource(Res.string.br_reading)
                    is BatteryRead.Failed -> stringResource(Res.string.br_failed)
                    null -> stringResource(Res.string.br_not_read)
                },
                fontSize = 12.sp, color = colors.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
        when (read) {
            is BatteryRead.Read -> Pill(
                stringResource(if (ui.isLive(device.id)) Res.string.br_live else Res.string.br_read),
                Tone(colors.primaryContainer, colors.primary), dot = true,
            )
            BatteryRead.Reading -> Pill(stringResource(Res.string.br_reading), HHTheme.colors.neutral, dot = true)
            is BatteryRead.Failed -> Pill(stringResource(Res.string.br_failed), HHTheme.colors.danger, dot = true)
            null -> Pill(stringResource(Res.string.br_not_read), HHTheme.colors.neutral, dot = true)
        }
    }
}

/** The design's low-charge orange, for the bar, the line and the figure. */
private val LOW = Color(0xFFC2410C)

private val CARD_MIN_WIDTH = 380.dp
private val CARD_GAP = 18.dp

/** From this width the aside is the design's 380 wide; below [ASIDE_MIN_WIDTH] it gives way to chips. */
private val WIDE_ASIDE_MIN_WIDTH = 1200.dp
private val ASIDE_MIN_WIDTH = 900.dp
private val COMPACT_WIDTH = 640.dp
