package com.accord.hhtransfer.domain.model

/**
 * A phone seen on USB. Several can be connected at once, each with its own [connection].
 *
 * Two phones of the same model share a [name], so where a phone is plugged in is what tells them
 * apart: [busNumber] and [portPath] (the port, or the chain of ports through hubs, such as "1.4").
 * [usbPosition] puts that in words, and [label] combines it with the name, which is how a phone is
 * shown everywhere in the app. [location] is a free-text fallback when bus and port aren't known.
 */
data class UsbDevice(
    val id: String,
    val name: String,
    val isAccessoryMode: Boolean,
    val connection: ConnectionState = ConnectionState.Disconnected,
    val location: String = "",
    val busNumber: Int? = null,
    val portPath: String? = null,
) {
    val isConnected: Boolean get() = connection is ConnectionState.Connected

    /** "Bus 1 · Port 3", or [location] when the bus and port aren't known. */
    val usbPosition: String
        get() = if (busNumber != null && !portPath.isNullOrEmpty()) "Bus $busNumber · Port $portPath" else location

    val label: String get() = if (usbPosition.isEmpty()) name else "$name · $usbPosition"
}

sealed interface ConnectionState {
    data object Disconnected : ConnectionState
    data object Connecting : ConnectionState
    data object Connected : ConnectionState
    data class Failed(val error: HostError) : ConnectionState
}
