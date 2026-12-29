package com.accord.hhtransfer.domain.model

/**
 * What one check found, in SmartNav's words: healthy or not; the antenna in use (Antenna mode); the
 * antenna's state (Antenna status); unknown; or unavailable where the device lacks the service. In the
 * device's order (the command sends ordinals): only ever add at the end.
 */
enum class BistOutcome {
    Healthy, Unhealthy, Unknown, Unavailable, Internal, External, Connected, Open, Short;

    /** A fault: something on the device needs looking at. */
    val isProblem: Boolean get() = this == Unhealthy || this == Open || this == Short

    /** The device couldn't say either way. */
    val isUnsure: Boolean get() = this == Unknown || this == Unavailable
}
