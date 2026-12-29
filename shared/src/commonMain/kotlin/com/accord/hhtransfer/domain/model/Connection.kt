package com.accord.hhtransfer.domain.model

/**
 * A device seen on USB. Several can be connected at once, each with its own [connection].
 *
 * Where a device is plugged in is what tells connected devices apart: [busNumber] and [portPath]
 * (the port, or the chain of ports through hubs, such as "1.4"). [usbPosition] puts that in words,
 * and [label] exposes only the port information (never the device name), which is how a device is
 * shown across the desktop app. [location] is a free-text fallback when bus and port aren't known.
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

    /** "Bus 1 · Port 3", [location], or "Port 3" when only the port path is known. */
    val usbPosition: String
        get() = when {
            busNumber != null && !portPath.isNullOrEmpty() -> "Bus $busNumber · Port $portPath"
            location.isNotEmpty() -> location
            !portPath.isNullOrEmpty() -> "Port $portPath"
            else -> ""
        }

    val label: String get() = usbPosition.ifEmpty { "Unknown port" }
}

sealed interface ConnectionState {
    data object Disconnected : ConnectionState
    data object Connecting : ConnectionState
    data object Connected : ConnectionState
    data class Failed(val error: HostError) : ConnectionState
}
