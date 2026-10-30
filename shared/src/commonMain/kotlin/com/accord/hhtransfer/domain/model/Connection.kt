package com.accord.hhtransfer.domain.model

data class UsbDevice(
    val id: String,
    val name: String,
    val isAccessoryMode: Boolean,
)

sealed interface ConnectionState {
    data object Disconnected : ConnectionState
    data object Connecting : ConnectionState
    data class Connected(val deviceId: String) : ConnectionState
    data class Failed(val error: HostError) : ConnectionState
}
