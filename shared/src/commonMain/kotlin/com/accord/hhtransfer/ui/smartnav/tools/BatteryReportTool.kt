package com.accord.hhtransfer.ui.smartnav.tools

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.BatteryStd
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.ElectricBolt
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.HourglassBottom
import androidx.compose.material.icons.outlined.Power
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Thermostat
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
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
import com.accord.hhtransfer.presentation.tools.BatteryInfoField
import com.accord.hhtransfer.presentation.tools.BatteryReportViewModel
import com.accord.hhtransfer.presentation.tools.InfoItem
import com.accord.hhtransfer.presentation.tools.LiveToolState
import com.accord.hhtransfer.presentation.tools.batteryInfoItems
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.br_attention_note
import com.accord.hhtransfer.resources.br_average_current
import com.accord.hhtransfer.resources.br_capacity
import com.accord.hhtransfer.resources.br_charge
import com.accord.hhtransfer.resources.br_current
import com.accord.hhtransfer.resources.br_empty_voltage
import com.accord.hhtransfer.resources.br_export
import com.accord.hhtransfer.resources.br_footer
import com.accord.hhtransfer.resources.br_full_capacity
import com.accord.hhtransfer.resources.br_health
import com.accord.hhtransfer.resources.br_low_note
import com.accord.hhtransfer.resources.br_no_devices
import com.accord.hhtransfer.resources.br_note
import com.accord.hhtransfer.resources.br_remaining
import com.accord.hhtransfer.resources.br_start_body
import com.accord.hhtransfer.resources.br_status
import com.accord.hhtransfer.resources.br_subtitle
import com.accord.hhtransfer.resources.br_temperature
import com.accord.hhtransfer.resources.br_time_to_empty
import com.accord.hhtransfer.resources.br_time_to_full
import com.accord.hhtransfer.resources.br_voltage
import com.accord.hhtransfer.resources.lv_start_title
import com.accord.hhtransfer.ui.smartnav.Message
import com.accord.hhtransfer.ui.smartnav.common.FormButton
import com.accord.hhtransfer.ui.smartnav.common.Pill
import com.accord.hhtransfer.ui.smartnav.device.label
import com.accord.hhtransfer.ui.smartnav.device.tone
import com.accord.hhtransfer.ui.theme.HHTheme
import com.accord.hhtransfer.ui.theme.Tone
import com.accord.hhtransfer.ui.theme.brandHeadingFont
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/**
 * The Battery report tool: its heading with the refresh rate, Export report… and Read again, a card per
 * ticked device (the charge and its bar, then SmartNav's Battery section line for line), a note for each
 * device too low or unwell, and the target devices down the right. Ticked devices are watched while the
 * tool is open, so every change shows as it happens. Narrow windows tick by chips.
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
    val live = ui.live
    val targets = state.targets
    WatchWhileOpen(targets, viewModel::watch, viewModel::stopWatching)
    DeviceToolPage(
        state, smartNav, modifier,
        header = {
            ReadToolHeading(
                Tool.BatteryReport, stringResource(Res.string.br_subtitle), targets.any { live.isReading(it.id) }, targets, onBack,
                { viewModel.read(targets) },
            ) {
                RefreshRateMenu(live.refreshRate, viewModel::setRefreshRate)
                FormButton(
                    stringResource(Res.string.br_export), { viewModel.export(targets) },
                    icon = Icons.Outlined.Download, enabled = targets.any { live.valueOf(it.id) != null }, height = 40.dp,
                )
            }
            Text(stringResource(Res.string.br_note), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            ui.message?.let { Message(it.asString(), viewModel::dismissMessage) }
        },
        aside = { ReadTargets(state, smartNav, live.reads, live::isLive, formatter, stringResource(Res.string.br_no_devices), stringResource(Res.string.br_footer), it) },
    ) {
        when {
            state.devices.isEmpty() -> ToolStartNote(Icons.Outlined.BatteryStd, stringResource(Res.string.br_no_devices), null)
            targets.isEmpty() -> ToolStartNote(Icons.Outlined.BatteryStd, stringResource(Res.string.lv_start_title), stringResource(Res.string.br_start_body))
            else -> {
                LiveCardGrid(targets) { device ->
                    ReadDeviceCard(device, live.reads[device.id], live.isLive(device.id), formatter, Icons.Outlined.BatteryStd, { viewModel.read(device) }) { report -> Report(report) }
                }
                Warnings(targets, live)
            }
        }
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
        batteryInfoItems(report).forEach { item -> BatteryLine(item, report) }
        HorizontalDivider(color = colors.outlineVariant)
    }
}

/** A battery line: status and health as pills in the service's own words (Android's where it has none). */
@Composable
private fun BatteryLine(item: InfoItem<BatteryInfoField>, report: BatteryReport) = InfoLine(item.field.icon, item.field.label) {
    val colors = MaterialTheme.colorScheme
    when (item.field) {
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
        else -> PlainValue(item.value)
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
private fun Warnings(targets: List<UsbDevice>, live: LiveToolState<BatteryReport>) {
    targets.forEach { device ->
        val report = live.valueOf(device.id) ?: return@forEach
        if (report.isLow) {
            WarningNote(stringResource(Res.string.br_low_note, device.label, "${report.summary.levelPercent}%"))
        } else if (report.needsAttention) {
            val health = report.serviceHealth?.takeIf { report.summary.health == BatteryHealth.Unknown } ?: stringResource(report.summary.health.label)
            WarningNote(stringResource(Res.string.br_attention_note, device.label, health))
        }
    }
}

/** The design's low-charge orange, for the bar, the line and the figure. */
private val LOW = Color(0xFFC2410C)
