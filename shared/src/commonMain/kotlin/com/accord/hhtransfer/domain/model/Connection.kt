package com.accord.hhtransfer.domain.model

/**
 * A phone seen on USB. Several can be connected at once, each with its own [connection].
 * [location] says where it is plugged in, such as "port 5": two phones of the same model share a
 * [name], so [label] combines both wherever the phone has to be told apart in plain text.
 */
data class UsbDevice(
    val id: String,
    val name: String,
    val isAccessoryMode: Boolean,
    val connection: ConnectionState = ConnectionState.Disconnected,
    val location: String = "",
) {
    val isConnected: Boolean get() = connection is ConnectionState.Connected
    val label: String get() = if (location.isEmpty()) name else "$name · $location"
}

sealed interface ConnectionState {
    data object Disconnected : ConnectionState
    data object Connecting : ConnectionState
    data object Connected : ConnectionState
    data class Failed(val error: HostError) : ConnectionState
}
