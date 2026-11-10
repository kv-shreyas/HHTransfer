package com.accord.hhtransfer.domain.model

/** A phone seen on USB. Several can be connected at once, each with its own [connection]. */
data class UsbDevice(
    val id: String,
    val name: String,
    val isAccessoryMode: Boolean,
    val connection: ConnectionState = ConnectionState.Disconnected,
) {
    val isConnected: Boolean get() = connection is ConnectionState.Connected
}

sealed interface ConnectionState {
    data object Disconnected : ConnectionState
    data object Connecting : ConnectionState
    data object Connected : ConnectionState
    data class Failed(val error: HostError) : ConnectionState
}
