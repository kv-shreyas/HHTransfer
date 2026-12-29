package com.accord.hhtransfer.domain.model

/** A track log in SmartNav's `tracks` folder on a device, as listed there. */
data class DeviceTrack(val name: String, val remotePath: String, val sizeBytes: Long, val modifiedAtMs: Long) {
    /** The name without `.atf`, as SmartNav shows it. */
    val title: String get() = TrackFile(name, remotePath).title
}
