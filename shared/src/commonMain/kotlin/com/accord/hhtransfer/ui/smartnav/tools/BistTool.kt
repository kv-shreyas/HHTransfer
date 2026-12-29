package com.accord.hhtransfer.ui.smartnav.tools

import com.accord.hhtransfer.resources.bi_standby_note
import com.accord.hhtransfer.resources.bi_off
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BatteryStd
import androidx.compose.material.icons.outlined.DeveloperBoard
import androidx.compose.material.icons.outlined.ElectricalServices
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.SatelliteAlt
import androidx.compose.material.icons.outlined.ScreenRotation
import androidx.compose.material.icons.outlined.SdStorage
import androidx.compose.material.icons.outlined.SettingsInputAntenna
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.accord.hhtransfer.domain.model.BistCheck
import com.accord.hhtransfer.domain.model.BistOutcome
import com.accord.hhtransfer.domain.model.BistReport
import com.accord.hhtransfer.domain.model.BistResult
import com.accord.hhtransfer.domain.model.Tool
import com.accord.hhtransfer.presentation.port.DisplayFormatter
import com.accord.hhtransfer.presentation.smartnav.SmartNavUiState
import com.accord.hhtransfer.presentation.smartnav.SmartNavViewModel
import com.accord.hhtransfer.presentation.tools.BistToolViewModel
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.bi_all_passed
import com.accord.hhtransfer.resources.bi_antenna_mode
import com.accord.hhtransfer.resources.bi_antenna_status
import com.accord.hhtransfer.resources.bi_barometer
import com.accord.hhtransfer.resources.bi_battery
import com.accord.hhtransfer.resources.bi_connected
import com.accord.hhtransfer.resources.bi_external
import com.accord.hhtransfer.resources.bi_footer
import com.accord.hhtransfer.resources.bi_gnss_error_note
import com.accord.hhtransfer.resources.bi_gnss_receiver
import com.accord.hhtransfer.resources.bi_healthy
import com.accord.hhtransfer.resources.bi_internal
import com.accord.hhtransfer.resources.bi_motion_sensors
import com.accord.hhtransfer.resources.bi_no_devices
import com.accord.hhtransfer.resources.bi_note
import com.accord.hhtransfer.resources.bi_open
import com.accord.hhtransfer.resources.bi_problems
import com.accord.hhtransfer.resources.bi_processor
import com.accord.hhtransfer.resources.bi_ram
import com.accord.hhtransfer.resources.bi_run_again
import com.accord.hhtransfer.resources.bi_run_device
import com.accord.hhtransfer.resources.bi_running_body
import com.accord.hhtransfer.resources.bi_short
import com.accord.hhtransfer.resources.bi_start_body
import com.accord.hhtransfer.resources.bi_storage
import com.accord.hhtransfer.resources.bi_subtitle
import com.accord.hhtransfer.resources.bi_unavailable
import com.accord.hhtransfer.resources.bi_unhealthy
import com.accord.hhtransfer.resources.bi_unknown
import com.accord.hhtransfer.resources.lv_start_title
import com.accord.hhtransfer.ui.smartnav.common.Pill
import com.accord.hhtransfer.ui.theme.HHTheme
import com.accord.hhtransfer.ui.theme.Tone
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * The BIST tool: its heading with Run again; a card per ticked device with SmartNav's built-in self-test,
 * check by check in SmartNav's order, each with what it found (and what it read, where that helps); a
 * note for each device in standby or with a GNSS error code; and the target devices down the right. Each device is
 * tested as it's ticked. Narrow windows tick by chips.
 */
@Composable
internal fun BistTool(
    state: SmartNavUiState,
    smartNav: SmartNavViewModel,
    viewModel: BistToolViewModel,
    formatter: DisplayFormatter,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ui by viewModel.state.collectAsState()
    val targets = state.targets
    LaunchedEffect(targets.map { it.id }) { viewModel.runNew(targets) }
    DeviceToolPage(
        state, smartNav, modifier,
        header = {
            ReadToolHeading(
                Tool.Bist, stringResource(Res.string.bi_subtitle), targets.any { ui.isRunning(it.id) }, targets, onBack,
                { viewModel.run(targets) }, again = Res.string.bi_run_again,
            )
            Text(stringResource(Res.string.bi_note), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        },
        aside = {
            ReadTargets(state, smartNav, ui.runs, { false }, formatter, stringResource(Res.string.bi_no_devices), stringResource(Res.string.bi_footer), it)
        },
    ) {
        when {
            state.devices.isEmpty() -> ToolStartNote(Tool.Bist.icon, stringResource(Res.string.bi_no_devices), null)
            targets.isEmpty() -> ToolStartNote(Tool.Bist.icon, stringResource(Res.string.lv_start_title), stringResource(Res.string.bi_start_body))
            else -> {
                LiveCardGrid(targets) { device ->
                    ReadDeviceCard(
                        device, ui.runs[device.id], live = false, formatter, Tool.Bist.icon, { viewModel.run(device) },
                        readingBody = Res.string.bi_running_body, readDevice = Res.string.bi_run_device,
                    ) { report -> Report(report) }
                }
                targets.forEach { device ->
                    val report = ui.reportOf(device.id) ?: return@forEach
                    if (report.inStandby) WarningNote(stringResource(Res.string.bi_standby_note, device.label))
                    report.gnssErrorCode?.let { code -> WarningNote(stringResource(Res.string.bi_gnss_error_note, device.label, code)) }
                }
            }
        }
    }
}

/** How the run went overall, then SmartNav's checks line for line. */
@Composable
private fun Report(report: BistReport) {
    val colors = MaterialTheme.colorScheme
    Column {
        Row(Modifier.padding(bottom = 10.dp)) {
            if (report.problems == 0) Pill(stringResource(Res.string.bi_all_passed), Tone(colors.primaryContainer, colors.primary), dot = true)
            else Pill(pluralStringResource(Res.plurals.bi_problems, report.problems, report.problems), HHTheme.colors.danger, dot = true)
        }
        report.results.forEach { result -> CheckLine(result) }
        HorizontalDivider(color = colors.outlineVariant)
    }
}

/** A check: what it read (if anything), then what it found as a pill: red for a fault, grey when neither. */
@Composable
private fun CheckLine(result: BistResult) = InfoLine(result.check.icon, result.check.label) {
    val colors = MaterialTheme.colorScheme
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        result.detail?.let { PlainValue(it) }
        val tone = when {
            result.outcome.isProblem -> HHTheme.colors.danger
            result.outcome.isNeutral -> HHTheme.colors.neutral
            else -> Tone(colors.primaryContainer, colors.primary)
        }
        Pill(stringResource(result.outcome.label), tone, dot = true)
    }
}

private val BistCheck.label: StringResource
    get() = when (this) {
        BistCheck.GnssReceiver -> Res.string.bi_gnss_receiver
        BistCheck.AntennaMode -> Res.string.bi_antenna_mode
        BistCheck.AntennaStatus -> Res.string.bi_antenna_status
        BistCheck.MotionSensors -> Res.string.bi_motion_sensors
        BistCheck.Barometer -> Res.string.bi_barometer
        BistCheck.Battery -> Res.string.bi_battery
        BistCheck.Ram -> Res.string.bi_ram
        BistCheck.Storage -> Res.string.bi_storage
        BistCheck.Processor -> Res.string.bi_processor
    }

private val BistCheck.icon: ImageVector
    get() = when (this) {
        BistCheck.GnssReceiver -> Icons.Outlined.SatelliteAlt
        BistCheck.AntennaMode -> Icons.Outlined.SettingsInputAntenna
        BistCheck.AntennaStatus -> Icons.Outlined.ElectricalServices
        BistCheck.MotionSensors -> Icons.Outlined.ScreenRotation
        BistCheck.Barometer -> Icons.Outlined.Speed
        BistCheck.Battery -> Icons.Outlined.BatteryStd
        BistCheck.Ram -> Icons.Outlined.Memory
        BistCheck.Storage -> Icons.Outlined.SdStorage
        BistCheck.Processor -> Icons.Outlined.DeveloperBoard
    }

private val BistOutcome.label: StringResource
    get() = when (this) {
        BistOutcome.Healthy -> Res.string.bi_healthy
        BistOutcome.Unhealthy -> Res.string.bi_unhealthy
        BistOutcome.Unknown -> Res.string.bi_unknown
        BistOutcome.Unavailable -> Res.string.bi_unavailable
        BistOutcome.Internal -> Res.string.bi_internal
        BistOutcome.External -> Res.string.bi_external
        BistOutcome.Connected -> Res.string.bi_connected
        BistOutcome.Open -> Res.string.bi_open
        BistOutcome.Short -> Res.string.bi_short
        BistOutcome.Off -> Res.string.bi_off
    }
