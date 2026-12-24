package com.accord.hhtransfer.presentation.devicemanagement

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.accord.hhtransfer.domain.usecase.CalculateDeviceStorageUseCase
import com.accord.hhtransfer.domain.usecase.ObserveConnectedPhonesUseCase
import com.accord.hhtransfer.presentation.common.toUiText
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Device management's storage section (on the Info tab): how much of a phone SmartNav's folder takes,
 * folder by folder. Read once when Connected devices first shows a phone, and again on Recalculate.
 * Each phone's result is kept while it stays connected, so switching phones shows what was last read.
 */
class DeviceStorageViewModel(
    private val calculateStorage: CalculateDeviceStorageUseCase,
    observeConnectedPhones: ObserveConnectedPhonesUseCase,
) : ViewModel() {

    private val _state = MutableStateFlow(DeviceStorageUiState())
    val state: StateFlow<DeviceStorageUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            observeConnectedPhones().collect { phones ->
                val connected = phones.map { it.id }.toSet()
                _state.update { it.copy(phones = it.phones.filterKeys(connected::contains)) }
            }
        }
    }

    /** Reads [deviceId]'s SmartNav folder unless it has been read already or is being read. */
    fun load(deviceId: String) {
        if (_state.value.phones[deviceId] != null) return
        calculate(deviceId)
    }

    /** Reads [deviceId]'s SmartNav folder again, keeping what was shown until the answer comes. */
    fun calculate(deviceId: String) {
        if (_state.value.phones[deviceId]?.isCalculating == true) return
        _state.update { it.copy(phones = it.phones + (deviceId to (it.phones[deviceId] ?: PhoneStorageState()).copy(isCalculating = true, error = null))) }
        viewModelScope.launch {
            val result = calculateStorage(deviceId)
            _state.update { state ->
                val before = state.phones[deviceId] ?: return@update state // disconnected meanwhile
                val after = result.fold(
                    onSuccess = { PhoneStorageState(report = it) },
                    onFailure = { before.copy(isCalculating = false, error = it.toUiText()) },
                )
                state.copy(phones = state.phones + (deviceId to after))
            }
        }
    }
}
