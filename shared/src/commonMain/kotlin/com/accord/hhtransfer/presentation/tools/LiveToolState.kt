package com.accord.hhtransfer.presentation.tools

import com.accord.hhtransfer.domain.model.RefreshRate

/** A live tool's devices: each one's latest read by device id, the ones being watched, and how often. */
data class LiveToolState<T>(
    val reads: Map<String, LiveRead<T>> = emptyMap(),
    val watching: Set<String> = emptySet(),
    val refreshRate: RefreshRate = RefreshRate.DEFAULT,
) {
    fun valueOf(deviceId: String): T? = (reads[deviceId] as? LiveRead.Read<T>)?.value

    fun isReading(deviceId: String): Boolean = reads[deviceId] == LiveRead.Reading

    /** Shown as it changes: read, and still watched. */
    fun isLive(deviceId: String): Boolean = deviceId in watching && reads[deviceId] is LiveRead.Read
}
