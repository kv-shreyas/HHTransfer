package com.accord.hhtransfer.presentation.connection

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.accord.hhtransfer.domain.model.UsbDevice
import com.accord.hhtransfer.domain.usecase.ConnectDeviceUseCase
import com.accord.hhtransfer.domain.usecase.DisconnectDeviceUseCase
import com.accord.hhtransfer.domain.usecase.ObserveUsbDevicesUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** The devices on USB for the sidebar rail: which one is selected, and connecting and disconnecting them. */
class ConnectionViewModel(
    observeUsbDevices: ObserveUsbDevicesUseCase,
    private val connectDevice: ConnectDeviceUseCase,
    private val disconnectDevice: DisconnectDeviceUseCase,
) : ViewModel() {

    private val _state = MutableStateFlow(ConnectionUiState())
    val state: StateFlow<ConnectionUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            observeUsbDevices().collect { devices ->
                _state.update { current -> current.copy(devices = devices, selectedDeviceId = pickSelection(current, devices)) }
            }
        }
    }

    fun selectDevice(deviceId: String) = _state.update { it.copy(selectedDeviceId = deviceId) }

    fun connect(deviceId: String) {
        val device = _state.value.devices.firstOrNull { it.id == deviceId } ?: return
        if (device.isConnected) return
        // The first device connected becomes the one Files and Commands work on.
        if (_state.value.activeDevice == null) selectDevice(deviceId)
        viewModelScope.launch { connectDevice(deviceId) }
    }

    fun connectAll() = _state.value.devices.filterNot { it.isConnected }.forEach { connect(it.id) }

    fun disconnect(deviceId: String) {
        viewModelScope.launch { disconnectDevice(deviceId) }
    }

    // Keep the user's choice while that device is plugged in. Otherwise prefer one that is connected,
    // so Files and Commands have something to work on, and then the only device there is.
    private fun pickSelection(current: ConnectionUiState, devices: List<UsbDevice>): String? {
        val kept = current.selectedDeviceId?.takeIf { id -> devices.any { it.id == id } }
        val keptIsUsable = devices.any { it.id == kept && it.isConnected }
        if (kept != null && (keptIsUsable || devices.none { it.isConnected })) return kept
        return devices.firstOrNull { it.isConnected }?.id ?: kept ?: devices.singleOrNull()?.id
    }
}
