package com.accord.hhtransfer.presentation.devicemanagement

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.accord.hhtransfer.domain.usecase.GetDeviceInfoUseCase
import com.accord.hhtransfer.domain.usecase.ObserveConnectedPhonesUseCase
import com.accord.hhtransfer.presentation.common.toUiText
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Device management's Info tab: SmartNav's version, the OS, receiver firmware, serial and battery of a
 * connected phone. Read when the tab first shows a phone, and again on Refresh; a phone that
 * disconnects is forgotten, since its battery (and perhaps its apps) will have changed when it's back.
 */
class DeviceInfoViewModel(
    private val getDeviceInfo: GetDeviceInfoUseCase,
    observeConnectedPhones: ObserveConnectedPhonesUseCase,
) : ViewModel() {

    private val _state = MutableStateFlow(DeviceInfoUiState())
    val state: StateFlow<DeviceInfoUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            observeConnectedPhones().collect { phones ->
                val connected = phones.map { it.id }.toSet()
                _state.update { it.copy(phones = it.phones.filterKeys(connected::contains)) }
            }
        }
    }

    /** Reads [deviceId]'s details unless they have been read already or are being read. */
    fun load(deviceId: String) {
        if (_state.value.phones[deviceId] != null) return
        refresh(deviceId)
    }

    /** Reads [deviceId]'s details again, keeping what was shown until the answer comes. */
    fun refresh(deviceId: String) {
        if (_state.value.phones[deviceId]?.isLoading == true) return
        _state.update { it.copy(phones = it.phones + (deviceId to (it.phones[deviceId] ?: PhoneInfoState()).copy(isLoading = true, error = null))) }
        viewModelScope.launch {
            val result = getDeviceInfo(deviceId)
            _state.update { state ->
                val before = state.phones[deviceId] ?: return@update state // disconnected meanwhile
                val after = result.fold(
                    onSuccess = { PhoneInfoState(info = it) },
                    onFailure = { before.copy(isLoading = false, error = it.toUiText()) },
                )
                state.copy(phones = state.phones + (deviceId to after))
            }
        }
    }
}
