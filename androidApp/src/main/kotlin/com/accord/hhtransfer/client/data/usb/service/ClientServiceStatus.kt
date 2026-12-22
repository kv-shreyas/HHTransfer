package com.accord.hhtransfer.client.data.usb.service

/** What the client loop is doing, for the foreground service's notification. The service words it. */
sealed interface ClientServiceStatus {
    data class Connecting(val hostModel: String?) : ClientServiceStatus
    data object ConnectionFailed : ClientServiceStatus
    data object WaitingForHost : ClientServiceStatus
    data object Listening : ClientServiceStatus
    data class Receiving(val fileName: String, val size: String) : ClientServiceStatus
    data class Received(val fileName: String) : ClientServiceStatus
    data object Ready : ClientServiceStatus
    data object Standby : ClientServiceStatus
    data class ConnectedTo(val deviceId: String) : ClientServiceStatus
    data class Failed(val detail: String) : ClientServiceStatus
}
