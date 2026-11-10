package com.accord.hhtransfer.presentation.connection

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.accord.hhtransfer.domain.model.UsbDevice
import com.accord.hhtransfer.domain.repository.ConnectionRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * [selectedDeviceId] is the device that Files and Commands work on. Any number of other devices
 * can be connected at the same time, for transfers and SmartNav.
 */
data class ConnectionUiState(
    val devices: List<UsbDevice> = emptyList(),
    val selectedDeviceId: String? = null,
) {
    val connectedDevices: List<UsbDevice> get() = devices.filter { it.isConnected }

    /** The selected device, when it is connected. */
    val activeDevice: UsbDevice? get() = devices.firstOrNull { it.id == selectedDeviceId && it.isConnected }
}

class ConnectionViewModel(private val repository: ConnectionRepository) : ViewModel() {

    private val _state = MutableStateFlow(ConnectionUiState())
    val state: StateFlow<ConnectionUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            repository.devices.collect { devices ->
                _state.update { current -> current.copy(devices = devices, selectedDeviceId = pickSelection(current, devices)) }
            }
        }
    }

    fun selectDevice(deviceId: String) = _state.update { it.copy(selectedDeviceId = deviceId) }

    fun connect(deviceId: String) {
        val device = _state.value.devices.firstOrNull { it.id == deviceId } ?: return
        if (device.isConnected) return
        if (_state.value.activeDevice == null) selectDevice(deviceId)
        viewModelScope.launch { repository.connect(deviceId) }
    }

    fun connectAll() = _state.value.devices.filterNot { it.isConnected }.forEach { connect(it.id) }

    fun disconnect(deviceId: String) {
        viewModelScope.launch { repository.disconnect(deviceId) }
    }

    // Keep the user's choice while that phone is plugged in. Otherwise prefer one that is connected,
    // so Files and Commands have something to work on, and then the only phone there is.
    private fun pickSelection(current: ConnectionUiState, devices: List<UsbDevice>): String? {
        val kept = current.selectedDeviceId?.takeIf { id -> devices.any { it.id == id } }
        val keptIsUsable = devices.any { it.id == kept && it.isConnected }
        if (kept != null && (keptIsUsable || devices.none { it.isConnected })) return kept
        return devices.firstOrNull { it.isConnected }?.id ?: kept ?: devices.singleOrNull()?.id
    }
}
