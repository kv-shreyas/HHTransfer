package com.accord.hhtransfer.domain.model

/**
 * What went wrong talking to a device. The messages are for logs; the UI words each case itself
 * (see `presentation.common.toUiText`).
 */
sealed class HostError(message: String, cause: Throwable? = null) : Exception(message, cause) {
    class ConnectionFailed : HostError(
        "Could not connect. Check that the device is unlocked and the client app is open and allowed to use " +
            "the accessory. On Linux, also check the udev rule described in the README.",
    )
    class NotConnected : HostError("No device is connected.")
    class ConnectionLost : HostError("The connection to the device was lost.")
    /** [operation] says what was being done, e.g. "delete notes.txt". */
    class OperationFailed(val operation: String) : HostError("The device could not complete: $operation.")
    class TransferCancelled : HostError("The transfer was cancelled.")
    /** There is no SmartNav database at [path] yet: not an error to show, only something to create. */
    class NoDatabase(val path: String) : InvalidInput("There is no SmartNav database at $path.")
    /**
     * A refused input. [detail] is already worded for the user (it comes from the device, or explains a
     * file it can't use); an [Invalid] instead names the domain rule that refused it.
     */
    open class InvalidInput(val detail: String) : HostError(detail)
    /** An input a domain rule refused; the UI words [problem]. */
    class Invalid(val problem: ValidationProblem) : InvalidInput(problem.toString())
    class Unexpected(cause: Throwable) : HostError(cause.message ?: "An unexpected error occurred.", cause)
}
