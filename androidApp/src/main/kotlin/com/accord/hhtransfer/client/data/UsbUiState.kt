package com.accord.hhtransfer.client.data

sealed class UsbUiState {
    object Idle : UsbUiState()
    object NoDevice : UsbUiState()
    data class DeviceDetected(val name: String) : UsbUiState()
    object RequestingPermission : UsbUiState()
    object Connecting : UsbUiState()
    /** The USB link is open but there is no secure session: the host hasn't started one yet, or just ended it. */
    object WaitingForHost : UsbUiState()
    object Transferring : UsbUiState()
    data class Receiving(val fileName: String, val progress: Float) : UsbUiState()
    data class Success(val message: String, val deviceId: String? = null) : UsbUiState()
    data class Error(val error: String) : UsbUiState()
}