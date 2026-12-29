package com.accord.hhtransfer.ui.smartnav.tools

import com.accord.hhtransfer.resources.ot_close_app_button
import com.accord.hhtransfer.resources.ot_app_screen
import com.accord.hhtransfer.resources.ot_open_app_button
import com.accord.hhtransfer.resources.ot_usb_disable_confirm_body
import com.accord.hhtransfer.resources.ot_usb_disable_confirm_title
import com.accord.hhtransfer.resources.ot_usb_enable_confirm_body
import com.accord.hhtransfer.resources.ot_usb_enable_confirm_title
import com.accord.hhtransfer.ui.smartnav.common.ConfirmDialog
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.material.icons.outlined.RestartAlt
import com.accord.hhtransfer.resources.ot_restart_confirm_body
import com.accord.hhtransfer.resources.ot_restart_confirm_title
import com.accord.hhtransfer.resources.ot_restarting
import com.accord.hhtransfer.resources.ot_restart_button
import com.accord.hhtransfer.resources.ot_restart
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Adb
import androidx.compose.material.icons.outlined.Lock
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
import com.accord.hhtransfer.domain.model.DeviceControl
import com.accord.hhtransfer.domain.model.DeviceControls
import com.accord.hhtransfer.domain.model.Tool
import com.accord.hhtransfer.domain.model.UsbDevice
import com.accord.hhtransfer.presentation.common.asString
import com.accord.hhtransfer.presentation.port.DisplayFormatter
import com.accord.hhtransfer.presentation.smartnav.SmartNavUiState
import com.accord.hhtransfer.presentation.smartnav.SmartNavViewModel
import com.accord.hhtransfer.presentation.tools.OthersToolUiState
import com.accord.hhtransfer.presentation.tools.OthersToolViewModel
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.lv_start_title
import com.accord.hhtransfer.resources.ot_disable
import com.accord.hhtransfer.resources.ot_enable
import com.accord.hhtransfer.resources.ot_enter_kiosk
import com.accord.hhtransfer.resources.ot_exit_kiosk
import com.accord.hhtransfer.resources.ot_footer
import com.accord.hhtransfer.resources.ot_kiosk
import com.accord.hhtransfer.resources.ot_no_devices
import com.accord.hhtransfer.resources.ot_note
import com.accord.hhtransfer.resources.ot_off
import com.accord.hhtransfer.resources.ot_on
import com.accord.hhtransfer.resources.ot_start_body
import com.accord.hhtransfer.resources.ot_subtitle
import com.accord.hhtransfer.resources.ot_unavailable
import com.accord.hhtransfer.resources.ot_usb_debugging
import com.accord.hhtransfer.ui.smartnav.Message
import com.accord.hhtransfer.ui.smartnav.common.FormButton
import com.accord.hhtransfer.ui.smartnav.common.FormButtonStyle
import com.accord.hhtransfer.ui.smartnav.common.Pill
import com.accord.hhtransfer.ui.theme.HHTheme
import com.accord.hhtransfer.ui.theme.Tone
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/**
 * The Others tool: its heading with Read again; a card per ticked device with its kiosk mode and USB
 * debugging, each with the buttons to switch it (USB debugging asked first, either way), then the
 * HHTransfer app's Open and Close (it stays connected) and Restart (asked first); and the target devices
 * down the right. Each device is read as it's ticked.
 * Narrow windows tick by chips.
 */
@Composable
internal fun OthersTool(
    state: SmartNavUiState,
    smartNav: SmartNavViewModel,
    viewModel: OthersToolViewModel,
    formatter: DisplayFormatter,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ui by viewModel.state.collectAsState()
    val targets = state.targets
    var restart by remember { mutableStateOf<UsbDevice?>(null) }
    var usbDebugging by remember { mutableStateOf<UsbDebuggingChange?>(null) }
    LaunchedEffect(targets.map { it.id }) { viewModel.readNew(targets) }
    DeviceToolPage(
        state, smartNav, modifier,
        header = {
            ReadToolHeading(
                Tool.Others, stringResource(Res.string.ot_subtitle), targets.any { ui.isReading(it.id) }, targets, onBack,
                { viewModel.read(targets) },
            )
            Text(stringResource(Res.string.ot_note), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            ui.message?.let { Message(it.asString(), viewModel::dismissMessage) }
        },
        aside = {
            ReadTargets(state, smartNav, ui.reads, { false }, formatter, stringResource(Res.string.ot_no_devices), stringResource(Res.string.ot_footer), it)
        },
    ) {
        when {
            state.devices.isEmpty() -> ToolStartNote(Tool.Others.icon, stringResource(Res.string.ot_no_devices), null)
            targets.isEmpty() -> ToolStartNote(Tool.Others.icon, stringResource(Res.string.lv_start_title), stringResource(Res.string.ot_start_body))
            else -> LiveCardGrid(targets) { device ->
                ReadDeviceCard(
                    device, ui.reads[device.id], live = false, formatter, Tool.Others.icon, { viewModel.read(device) },
                    footer = {
                        AppScreenLine(device.id in ui.appScreen) { open -> viewModel.setAppScreen(device, open) }
                        RestartLine(device.id in ui.restarting) { restart = device }
                    },
                ) { controls ->
                    Controls(device, controls, ui) { control, enabled ->
                        // USB debugging is asked first; kiosk mode switches at once.
                        if (control == DeviceControl.UsbDebugging) usbDebugging = UsbDebuggingChange(device, enabled)
                        else viewModel.set(device, control, enabled)
                    }
                }
            }
        }
    }

    usbDebugging?.let { (device, enabled) ->
        ConfirmDialog(
            stringResource(if (enabled) Res.string.ot_usb_enable_confirm_title else Res.string.ot_usb_disable_confirm_title, device.label),
            stringResource(if (enabled) Res.string.ot_usb_enable_confirm_body else Res.string.ot_usb_disable_confirm_body),
            stringResource(if (enabled) Res.string.ot_enable else Res.string.ot_disable),
            onResult = { confirmed ->
                usbDebugging = null
                if (confirmed) viewModel.set(device, DeviceControl.UsbDebugging, enabled)
            },
            destructive = true, icon = Icons.Outlined.Adb,
        )
    }

    restart?.let { device ->
        ConfirmDialog(
            stringResource(Res.string.ot_restart_confirm_title, device.label), stringResource(Res.string.ot_restart_confirm_body),
            stringResource(Res.string.ot_restart_button),
            onResult = { confirmed ->
                restart = null
                if (confirmed) viewModel.restart(device)
            },
            destructive = true, icon = Icons.Outlined.RestartAlt,
        )
    }
}

/**
 * The HHTransfer app's screen: Open brings it to the front, Close shuts it; the device stays connected either
 * way. Both wait while the device is asked.
 */
@Composable
private fun AppScreenLine(asking: Boolean, onSet: (open: Boolean) -> Unit) {
    InfoLine(Icons.AutoMirrored.Outlined.OpenInNew, Res.string.ot_app_screen) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            FormButton(stringResource(Res.string.ot_open_app_button), { onSet(true) }, enabled = !asking, busy = asking, height = 36.dp)
            FormButton(stringResource(Res.string.ot_close_app_button), { onSet(false) }, enabled = !asking, height = 36.dp)
        }
    }
}

/** Restart device, with its button (busy while the device is asked). Answered whatever the controls' read. */
@Composable
private fun RestartLine(restarting: Boolean, onRestart: () -> Unit) {
    InfoLine(Icons.Outlined.RestartAlt, Res.string.ot_restart) {
        FormButton(
            stringResource(if (restarting) Res.string.ot_restarting else Res.string.ot_restart_button), onRestart,
            enabled = !restarting, busy = restarting, height = 36.dp,
        )
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
}

/** The device's two controls, a line each with whether it's on, then its buttons. */
@Composable
private fun Controls(device: UsbDevice, controls: DeviceControls, ui: OthersToolUiState, onSwitch: (DeviceControl, Boolean) -> Unit) {
    Column {
        DeviceControl.entries.forEach { control ->
            val enabled = controls.isEnabled(control)
            val switching = ui.isSwitching(device.id, control)
            InfoLine(control.icon, control.label) { StatePill(enabled) }
            Row(
                Modifier.padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FormButton(
                    stringResource(control.turnOn), { onSwitch(control, true) },
                    style = FormButtonStyle.Dark, enabled = enabled != true && !switching, busy = switching && enabled != true, height = 36.dp,
                )
                FormButton(
                    stringResource(control.turnOff), { onSwitch(control, false) },
                    enabled = enabled != false && !switching, busy = switching && enabled == true, height = 36.dp,
                )
            }
        }
    }
}

/** Turning USB debugging on or off on [device], waiting to be confirmed. */
private data class UsbDebuggingChange(val device: UsbDevice, val enabled: Boolean)

/** On, off, or unavailable where the device can't say. */
@Composable
private fun StatePill(enabled: Boolean?) {
    val colors = MaterialTheme.colorScheme
    when (enabled) {
        true -> Pill(stringResource(Res.string.ot_on), Tone(colors.primaryContainer, colors.primary), dot = true)
        false -> Pill(stringResource(Res.string.ot_off), HHTheme.colors.neutral, dot = true)
        null -> Pill(stringResource(Res.string.ot_unavailable), HHTheme.colors.warning, dot = true)
    }
}

private val DeviceControl.label: StringResource
    get() = when (this) {
        DeviceControl.Kiosk -> Res.string.ot_kiosk
        DeviceControl.UsbDebugging -> Res.string.ot_usb_debugging
    }

private val DeviceControl.icon: ImageVector
    get() = when (this) {
        DeviceControl.Kiosk -> Icons.Outlined.Lock
        DeviceControl.UsbDebugging -> Icons.Outlined.Adb
    }

private val DeviceControl.turnOn: StringResource
    get() = when (this) {
        DeviceControl.Kiosk -> Res.string.ot_enter_kiosk
        DeviceControl.UsbDebugging -> Res.string.ot_enable
    }

private val DeviceControl.turnOff: StringResource
    get() = when (this) {
        DeviceControl.Kiosk -> Res.string.ot_exit_kiosk
        DeviceControl.UsbDebugging -> Res.string.ot_disable
    }
