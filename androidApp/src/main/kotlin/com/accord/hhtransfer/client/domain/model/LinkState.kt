package com.accord.hhtransfer.client.domain.model

/** Where the USB link to the desktop host stands. Carries data only; the UI words it. */
sealed class LinkState {
    object Idle : LinkState()
    object NoDevice : LinkState()
    data class DeviceDetected(val name: String) : LinkState()
    object RequestingPermission : LinkState()
    object Connecting : LinkState()
    /** The USB link is open but there is no secure session: the host hasn't started one yet, or just ended it. */
    object WaitingForHost : LinkState()
    object Transferring : LinkState()
    data class Receiving(val fileName: String, val progress: Float) : LinkState()
    /** The secure session is up; [event] is the last thing that happened on it. */
    data class Success(val event: LinkEvent = LinkEvent.Ready, val deviceId: String? = null) : LinkState()
    data class Error(val reason: LinkError) : LinkState()
}

/** The last thing that happened on an open session. */
sealed interface LinkEvent {
    /** Waiting for the host's next request. */
    data object Ready : LinkEvent
    data class Received(val fileName: String) : LinkEvent
    data object HostCancelledTransfer : LinkEvent
    data object TransferCancelled : LinkEvent
}

/** Why the link failed. */
sealed interface LinkError {
    /** The accessory couldn't be opened, even after retrying. */
    data object OpenFailed : LinkError
    data object PermissionDenied : LinkError
    /** Anything else; [detail] is the system's or the host's own message. */
    data class Failed(val detail: String) : LinkError
}
