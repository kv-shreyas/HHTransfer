package com.accord.hhtransfer.domain.model

sealed class HostError(message: String, cause: Throwable? = null) : Exception(message, cause) {
    class ConnectionFailed : HostError(
        "Could not connect. Check that the phone is unlocked and the client app is open and allowed to use " +
            "the accessory. On Linux, also check the udev rule described in the README.",
    )
    class NotConnected : HostError("No device is connected.")
    class ConnectionLost : HostError("The connection to the device was lost.")
    class OperationFailed(operation: String) : HostError("The device could not complete: $operation.")
    class TransferCancelled : HostError("The transfer was cancelled.")
    class InvalidInput(detail: String) : HostError(detail)
    class Unexpected(cause: Throwable) : HostError(cause.message ?: "An unexpected error occurred.", cause)
}
