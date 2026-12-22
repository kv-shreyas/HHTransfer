package com.accord.hhtransfer.presentation.command

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.accord.hhtransfer.domain.repository.DeviceCommandRepository
import com.accord.hhtransfer.domain.usecase.SendDeviceIdUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import com.accord.hhtransfer.presentation.common.UiText
import com.accord.hhtransfer.presentation.common.uiText
import com.accord.hhtransfer.presentation.common.toUiText
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.command_device_id_sent
import com.accord.hhtransfer.resources.command_enter_hex
import com.accord.hhtransfer.resources.command_completed

data class CommandUiState(
    val isBusy: Boolean = false,
    val message: UiText? = null,
    val responseHex: String? = null,
    val responseText: String? = null,
)

class CommandViewModel(
    private val sendDeviceId: SendDeviceIdUseCase,
    private val repository: DeviceCommandRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(CommandUiState())
    val state: StateFlow<CommandUiState> = _state.asStateFlow()

    /** Sends [value] as the host's device ID to the client app on [target]. */
    fun submitDeviceId(target: String, value: String) {
        viewModelScope.launch {
            _state.update { CommandUiState(isBusy = true) }
            val result = sendDeviceId(target, value)
            _state.update {
                CommandUiState(message = result.fold({ uiText(Res.string.command_device_id_sent) }, { it.toUiText() }))
            }
        }
    }

    /** [commandIdHex] is a 1-byte hex value. [payloadHex] is optional hex bytes; spaces are ignored. */
    fun submitCustomCommand(target: String, commandIdHex: String, payloadHex: String) {
        val commandId = commandIdHex.trim().removePrefix("0x").toIntOrNull(16)?.takeIf { it in 0..0xFF }
        val payload = parseHex(payloadHex)
        if (commandId == null || payload == null) {
            _state.update { CommandUiState(message = uiText(Res.string.command_enter_hex)) }
            return
        }
        viewModelScope.launch {
            _state.update { CommandUiState(isBusy = true) }
            repository.executeCustomCommand(target, commandId.toByte(), payload)
                .onSuccess { response ->
                    _state.update {
                        CommandUiState(
                            message = uiText(Res.string.command_completed),
                            responseHex = response.toHex(),
                            responseText = response.decodeToString(),
                        )
                    }
                }
                .onFailure { error -> _state.update { CommandUiState(message = error.toUiText()) } }
        }
    }

    private fun parseHex(value: String): ByteArray? {
        val compact = value.filterNot(Char::isWhitespace)
        if (compact.length % 2 != 0) return null
        return runCatching {
            ByteArray(compact.length / 2) { compact.substring(it * 2, it * 2 + 2).toInt(16).toByte() }
        }.getOrNull()
    }

    private fun ByteArray.toHex(): String =
        joinToString(" ") { (it.toInt() and 0xFF).toString(16).padStart(2, '0').uppercase() }
}
