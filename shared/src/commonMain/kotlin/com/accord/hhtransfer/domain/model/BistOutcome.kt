package com.accord.hhtransfer.domain.model

/**
 * What one check found, in SmartNav's words: healthy or not; the antenna in use (Antenna mode); the
 * antenna's state (Antenna status); unknown; unavailable where the device lacks the service; or off,
 * while the device is in standby (SmartNav's power mode). In the device's order (the command sends
 * ordinals): only ever add at the end.
 */
enum class BistOutcome {
    Healthy, Unhealthy, Unknown, Unavailable, Internal, External, Connected, Open, Short, Off;

    /** A fault: something on the device needs looking at. */
    val isProblem: Boolean get() = this == Unhealthy || this == Open || this == Short

    /** Neither good nor a fault: the device couldn't say, or the check is off in standby. */
    val isNeutral: Boolean get() = this == Unknown || this == Unavailable || this == Off
}
