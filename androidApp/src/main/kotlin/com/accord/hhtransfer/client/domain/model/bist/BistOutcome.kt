package com.accord.hhtransfer.client.domain.model.bist

/**
 * What one check found, in SmartNav_V3's words: healthy or not; the antenna in use (Antenna mode); the
 * antenna's state (Antenna status); unknown; unavailable where the ROM lacks the service; or off, while
 * the device is in standby (SmartNav's power mode). In the host's order (the codec sends ordinals):
 * only ever add at the end.
 */
enum class BistOutcome { Healthy, Unhealthy, Unknown, Unavailable, Internal, External, Connected, Open, Short, Off }
