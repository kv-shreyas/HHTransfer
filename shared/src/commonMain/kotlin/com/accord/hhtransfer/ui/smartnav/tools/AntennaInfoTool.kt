package com.accord.hhtransfer.ui.smartnav.tools

import androidx.compose.foundation.layout.Column
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ElectricalServices
import androidx.compose.material.icons.outlined.SettingsInputAntenna
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.sp
import com.accord.hhtransfer.domain.model.AntennaInfo
import com.accord.hhtransfer.domain.model.Tool
import com.accord.hhtransfer.presentation.port.DisplayFormatter
import com.accord.hhtransfer.presentation.smartnav.SmartNavUiState
import com.accord.hhtransfer.presentation.smartnav.SmartNavViewModel
import com.accord.hhtransfer.presentation.tools.AntennaInfoField
import com.accord.hhtransfer.presentation.tools.AntennaInfoViewModel
import com.accord.hhtransfer.presentation.tools.InfoItem
import com.accord.hhtransfer.presentation.tools.antennaInfoItems
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.an_antenna_used
import com.accord.hhtransfer.resources.an_external_short
import com.accord.hhtransfer.resources.an_footer
import com.accord.hhtransfer.resources.an_internal_short
import com.accord.hhtransfer.resources.an_no_devices
import com.accord.hhtransfer.resources.an_note
import com.accord.hhtransfer.resources.an_short_note
import com.accord.hhtransfer.resources.an_start_body
import com.accord.hhtransfer.resources.an_subtitle
import com.accord.hhtransfer.resources.lv_start_title
import com.accord.hhtransfer.ui.smartnav.common.Pill
import com.accord.hhtransfer.ui.theme.HHTheme
import com.accord.hhtransfer.ui.theme.Tone
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/**
 * The Antenna info tool: its heading with the refresh rate and Read again, a card per ticked device with
 * SmartNav's Antenna section line for line (the antenna in use, and whether each antenna is shorted), a
 * note for each device with a shorted antenna, and the target devices down the right. Ticked devices are
 * watched while the tool is open, so every change shows as it happens. Narrow windows tick by chips.
 */
@Composable
internal fun AntennaInfoTool(
    state: SmartNavUiState,
    smartNav: SmartNavViewModel,
    viewModel: AntennaInfoViewModel,
    formatter: DisplayFormatter,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val live by viewModel.state.collectAsState()
    val targets = state.targets
    WatchWhileOpen(targets, viewModel::watch, viewModel::stopWatching)
    DeviceToolPage(
        state, smartNav, modifier,
        header = {
            ReadToolHeading(
                Tool.AntennaInfo, stringResource(Res.string.an_subtitle), targets.any { live.isReading(it.id) }, targets, onBack,
                { viewModel.read(targets) },
            ) {
                RefreshRateMenu(live.refreshRate, viewModel::setRefreshRate)
            }
            Text(stringResource(Res.string.an_note), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        },
        aside = { ReadTargets(state, smartNav, live.reads, live::isLive, formatter, stringResource(Res.string.an_no_devices), stringResource(Res.string.an_footer), it) },
    ) {
        when {
            state.devices.isEmpty() -> ToolStartNote(Tool.AntennaInfo.icon, stringResource(Res.string.an_no_devices), null)
            targets.isEmpty() -> ToolStartNote(Tool.AntennaInfo.icon, stringResource(Res.string.lv_start_title), stringResource(Res.string.an_start_body))
            else -> {
                LiveCardGrid(targets) { device ->
                    ReadDeviceCard(device, live.reads[device.id], live.isLive(device.id), formatter, Tool.AntennaInfo.icon, { viewModel.read(device) }) { info -> Antenna(info) }
                }
                targets.filter { live.valueOf(it.id)?.anyShorted == true }
                    .forEach { device -> WarningNote(stringResource(Res.string.an_short_note, device.label)) }
            }
        }
    }
}

/** SmartNav_V3's Battery test: its Antenna section, line for line. */
@Composable
private fun Antenna(info: AntennaInfo) {
    Column {
        antennaInfoItems(info).forEach { item -> AntennaLine(item) }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    }
}

/** An antenna line: the antenna in use as text, each short as a pill (red when "true"). */
@Composable
private fun AntennaLine(item: InfoItem<AntennaInfoField>) = InfoLine(item.field.icon, item.field.label) {
    val colors = MaterialTheme.colorScheme
    val value = item.value
    if (item.field == AntennaInfoField.AntennaUsed || value == null) PlainValue(value)
    else Pill(value, if (value == true.toString()) HHTheme.colors.danger else Tone(colors.primaryContainer, colors.primary), dot = true)
}

private val AntennaInfoField.label: StringResource
    get() = when (this) {
        AntennaInfoField.AntennaUsed -> Res.string.an_antenna_used
        AntennaInfoField.InternalShort -> Res.string.an_internal_short
        AntennaInfoField.ExternalShort -> Res.string.an_external_short
    }

private val AntennaInfoField.icon: ImageVector
    get() = when (this) {
        AntennaInfoField.AntennaUsed -> Icons.Outlined.SettingsInputAntenna
        AntennaInfoField.InternalShort, AntennaInfoField.ExternalShort -> Icons.Outlined.ElectricalServices
    }
