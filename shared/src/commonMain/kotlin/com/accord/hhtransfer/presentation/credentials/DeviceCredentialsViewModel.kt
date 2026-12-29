package com.accord.hhtransfer.presentation.credentials

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.accord.hhtransfer.domain.usecase.ObserveConnectedDevicesUseCase
import com.accord.hhtransfer.domain.usecase.ReadDeviceCredentialsUseCase
import com.accord.hhtransfer.presentation.common.toUiText
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Credentials' device list: which passwords each device holds, so it can say whether a device still
 * has the SmartNav defaults, has what this computer last wrote, or differs. Devices are read when the
 * page asks ([checkUnread]) and again after a write ([check]); a device's result goes when it disconnects.
 */
class DeviceCredentialsViewModel(
    private val read: ReadDeviceCredentialsUseCase,
    observeConnectedDevices: ObserveConnectedDevicesUseCase,
) : ViewModel() {

    private val _state = MutableStateFlow(DeviceCredentialsUiState())
    val state: StateFlow<DeviceCredentialsUiState> = _state.asStateFlow()

    private var connected: Set<String> = emptySet()

    init {
        viewModelScope.launch {
            observeConnectedDevices().collect { devices ->
                connected = devices.map { it.id }.toSet()
                _state.update { it.copy(devices = it.devices.filterKeys(connected::contains)) }
            }
        }
    }

    /** Reads each of [deviceIds] not read yet (or whose read failed). */
    fun checkUnread(deviceIds: Collection<String>) =
        deviceIds.filter { _state.value.devices[it] == null || _state.value.devices[it] is DeviceCredentialsState.Failed }.forEach(::check)

    /** Reads [deviceId] again, unless it is being read now. */
    fun check(deviceId: String) {
        if (deviceId !in connected || _state.value.devices[deviceId] == DeviceCredentialsState.Checking) return
        _state.update { it.copy(devices = it.devices + (deviceId to DeviceCredentialsState.Checking)) }
        viewModelScope.launch {
            val result = read(deviceId)
            _state.update { state ->
                if (deviceId !in state.devices) return@update state // disconnected meanwhile
                val after = result.fold(
                    onSuccess = { DeviceCredentialsState.Read(it) },
                    onFailure = { DeviceCredentialsState.Failed(it.toUiText()) },
                )
                state.copy(devices = state.devices + (deviceId to after))
            }
        }
    }
}
