package com.accord.hhtransfer.presentation.connection

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.accord.hhtransfer.domain.model.ConnectionState
import com.accord.hhtransfer.domain.model.UsbDevice
import com.accord.hhtransfer.domain.repository.ConnectionRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ConnectionUiState(
    val devices: List<UsbDevice> = emptyList(),
    val selectedDeviceId: String? = null,
    val connection: ConnectionState = ConnectionState.Disconnected,
) {
    val canConnect: Boolean
        get() = selectedDeviceId != null && (connection is ConnectionState.Disconnected || connection is ConnectionState.Failed)
}

class ConnectionViewModel(private val repository: ConnectionRepository) : ViewModel() {

    private val _state = MutableStateFlow(ConnectionUiState())
    val state: StateFlow<ConnectionUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            repository.observeDevices().collect { devices ->
                _state.update { current ->
                    val selected = current.selectedDeviceId?.takeIf { id -> devices.any { it.id == id } }
                    current.copy(devices = devices, selectedDeviceId = selected ?: devices.singleOrNull()?.id)
                }
            }
        }
        viewModelScope.launch {
            repository.state.collect { connection -> _state.update { it.copy(connection = connection) } }
        }
    }

    fun selectDevice(deviceId: String) = _state.update { it.copy(selectedDeviceId = deviceId) }

    fun connect() {
        val deviceId = _state.value.selectedDeviceId ?: return
        if (!_state.value.canConnect) return
        viewModelScope.launch { repository.connect(deviceId) }
    }

    fun disconnect() {
        viewModelScope.launch { repository.disconnect() }
    }
}
