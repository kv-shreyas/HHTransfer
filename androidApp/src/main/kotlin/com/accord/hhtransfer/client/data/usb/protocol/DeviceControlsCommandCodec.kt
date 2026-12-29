package com.accord.hhtransfer.client.data.usb.protocol

import com.accord.hhtransfer.client.domain.model.controls.DeviceControl
import com.accord.hhtransfer.client.domain.model.controls.DeviceControlChange
import com.accord.hhtransfer.client.domain.model.controls.DeviceControls
import java.nio.ByteBuffer

/**
 * [AppCommandIds.CMD_GET_DEVICE_CONTROLS] and [AppCommandIds.CMD_SET_DEVICE_CONTROL]. Both reply
 * `[1: version][1: kiosk][1: usbDebugging]`, each [NO], [YES] or [UNKNOWN]; the set's request is
 * `[1: control (DeviceControl ordinal)][1: enabled (0 or 1)]`. Fields are only ever added at the end.
 */
object DeviceControlsCommandCodec {

    const val VERSION: Byte = 1
    const val NO: Byte = 0
    const val YES: Byte = 1
    const val UNKNOWN: Byte = 2

    fun encode(controls: DeviceControls): ByteArray =
        byteArrayOf(VERSION, flag(controls.kioskEnabled), flag(controls.usbDebuggingEnabled))

    /** The change asked for, or null when the request is short or names a control this app doesn't know. */
    fun decodeChange(payload: ByteBuffer): DeviceControlChange? {
        if (payload.remaining() < 2) return null
        val control = DeviceControl.entries.getOrNull(payload.get().toInt()) ?: return null
        return DeviceControlChange(control, payload.get() == YES)
    }

    private fun flag(value: Boolean?): Byte = when (value) {
        true -> YES
        false -> NO
        null -> UNKNOWN
    }
}
