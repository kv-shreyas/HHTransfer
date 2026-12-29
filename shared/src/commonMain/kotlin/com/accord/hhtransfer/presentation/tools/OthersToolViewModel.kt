package com.accord.hhtransfer.presentation.tools

import com.accord.hhtransfer.resources.ot_app_closed
import com.accord.hhtransfer.domain.usecase.SetDeviceAppScreenUseCase
import com.accord.hhtransfer.resources.ot_app_opened
import com.accord.hhtransfer.resources.ot_restart_sent
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.presentation.common.uiText
import com.accord.hhtransfer.domain.usecase.RestartDeviceUseCase
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.accord.hhtransfer.domain.model.DeviceControl
import com.accord.hhtransfer.domain.model.DeviceControls
import com.accord.hhtransfer.domain.model.UsbDevice
import com.accord.hhtransfer.domain.usecase.GetDeviceControlsUseCase
import com.accord.hhtransfer.domain.usecase.SetDeviceControlUseCase
import com.accord.hhtransfer.presentation.common.toUiText
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * The Others tool: each ticked device's kiosk mode and USB debugging, read once as it's ticked and again
 * on Read again, and switched on or off a device at a time; its HHTransfer app's screen opened or closed
 * (it stays connected); and restarting it.
 */
class OthersToolViewModel(
    private val setAppScreen: SetDeviceAppScreenUseCase,
    private val getControls: GetDeviceControlsUseCase,
    private val setControl: SetDeviceControlUseCase,
    private val restartDevice: RestartDeviceUseCase,
    private val clock: () -> Long,
) : ViewModel() {

    private val _state = MutableStateFlow(OthersToolUiState())
    val state: StateFlow<OthersToolUiState> = _state.asStateFlow()

    private val reads = mutableMapOf<String, Job>()

    /** Opens ([open]) or closes the HHTransfer app's screen on [device], and says how that went. It stays connected. */
    fun setAppScreen(device: UsbDevice, open: Boolean) {
        if (device.id in _state.value.appScreen) return
        _state.update { it.copy(appScreen = it.appScreen + device.id) }
        viewModelScope.launch {
            val result = setAppScreen(device.id, open)
            val done = if (open) Res.string.ot_app_opened else Res.string.ot_app_closed
            _state.update { state ->
                state.copy(
                    appScreen = state.appScreen - device.id,
                    message = result.fold({ uiText(done, device.label) }, { it.toUiText() }),
                )
            }
        }
    }

    /** Reads each of [devices] not read yet: what the tool does as devices are ticked. */
    fun readNew(devices: List<UsbDevice>) =
        devices.filter { it.id !in _state.value.reads }.forEach(::read)

    /** Reads every one of [devices] again now: Read again. */
    fun read(devices: List<UsbDevice>) = devices.forEach(::read)

    fun read(device: UsbDevice) {
        if (reads[device.id]?.isActive == true) return
        _state.update { state ->
            // What was read stays up while it's read again; only a device with nothing to show says Reading.
            val shown = state.reads[device.id] as? LiveRead.Read
            state.copy(reads = state.reads + (device.id to (shown ?: LiveRead.Reading)))
        }
        reads[device.id] = viewModelScope.launch { show(device.id, getControls(device.id)) }
    }

    /** Turns [control] on or off on [device]; the card shows the device's answer, and a refusal is said. */
    fun set(device: UsbDevice, control: DeviceControl, enabled: Boolean) {
        val pending = PendingControl(device.id, control)
        if (pending in _state.value.pending) return
        _state.update { it.copy(pending = it.pending + pending) }
        viewModelScope.launch {
            val result = setControl(device.id, control, enabled)
            _state.update { it.copy(pending = it.pending - pending) }
            result.fold({ show(device.id, result) }, { error -> _state.update { it.copy(message = error.toUiText()) } })
            // A refusal leaves the card as the device has it.
            if (result.isFailure) read(device)
        }
    }

    /** Restarts [device]: it disconnects, and leaves the ticked devices until it's back. */
    fun restart(device: UsbDevice) {
        if (device.id in _state.value.restarting) return
        _state.update { it.copy(restarting = it.restarting + device.id) }
        viewModelScope.launch {
            val result = restartDevice(device.id)
            _state.update { state ->
                state.copy(
                    restarting = state.restarting - device.id,
                    // What was read goes: the device reads afresh when it's back.
                    reads = if (result.isSuccess) state.reads - device.id else state.reads,
                    message = result.fold({ uiText(Res.string.ot_restart_sent, device.label) }, { it.toUiText() }),
                )
            }
        }
    }

    fun dismissMessage() = _state.update { it.copy(message = null) }

    private fun show(deviceId: String, result: Result<DeviceControls>) {
        val read = result.fold({ LiveRead.Read(it, clock()) }, { LiveRead.Failed(it.toUiText()) })
        _state.update { it.copy(reads = it.reads + (deviceId to read)) }
    }
}
