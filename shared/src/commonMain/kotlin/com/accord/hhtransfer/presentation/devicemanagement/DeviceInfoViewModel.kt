package com.accord.hhtransfer.presentation.devicemanagement

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.accord.hhtransfer.domain.usecase.GetDeviceInfoUseCase
import com.accord.hhtransfer.domain.usecase.ObserveConnectedDevicesUseCase
import com.accord.hhtransfer.presentation.common.toUiText
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Device management's Info tab: SmartNav's version, the OS, receiver firmware, serial and battery of a
 * connected device. Read when the tab first shows a device, and again on Refresh; a device that
 * disconnects is forgotten, since its battery (and perhaps its apps) will have changed when it's back.
 */
class DeviceInfoViewModel(
    private val getDeviceInfo: GetDeviceInfoUseCase,
    observeConnectedDevices: ObserveConnectedDevicesUseCase,
) : ViewModel() {

    private val _state = MutableStateFlow(DeviceInfoUiState())
    val state: StateFlow<DeviceInfoUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            observeConnectedDevices().collect { devices ->
                val connected = devices.map { it.id }.toSet()
                _state.update { it.copy(devices = it.devices.filterKeys(connected::contains)) }
            }
        }
    }

    /** Reads [deviceId]'s details unless they have been read already or are being read. */
    fun load(deviceId: String) {
        if (_state.value.devices[deviceId] != null) return
        refresh(deviceId)
    }

    /** Reads [deviceId]'s details again, keeping what was shown until the answer comes. */
    fun refresh(deviceId: String) {
        if (_state.value.devices[deviceId]?.isLoading == true) return
        _state.update { it.copy(devices = it.devices + (deviceId to (it.devices[deviceId] ?: DeviceInfoState()).copy(isLoading = true, error = null))) }
        viewModelScope.launch {
            val result = getDeviceInfo(deviceId)
            _state.update { state ->
                val before = state.devices[deviceId] ?: return@update state // disconnected meanwhile
                val after = result.fold(
                    onSuccess = { DeviceInfoState(info = it) },
                    onFailure = { before.copy(isLoading = false, error = it.toUiText()) },
                )
                state.copy(devices = state.devices + (deviceId to after))
            }
        }
    }
}
