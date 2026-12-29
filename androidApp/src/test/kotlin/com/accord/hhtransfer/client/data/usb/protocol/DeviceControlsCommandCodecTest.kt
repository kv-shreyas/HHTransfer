package com.accord.hhtransfer.client.data.usb.protocol

import com.accord.hhtransfer.client.domain.model.controls.DeviceControl
import com.accord.hhtransfer.client.domain.model.controls.DeviceControlChange
import com.accord.hhtransfer.client.domain.model.controls.DeviceControls
import java.nio.ByteBuffer
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertNull

class DeviceControlsCommandCodecTest {

    @Test
    fun bothControlsAreSentAsYesNoOrUnknown() {
        assertContentEquals(byteArrayOf(1, 1, 0), DeviceControlsCommandCodec.encode(DeviceControls(kioskEnabled = true, usbDebuggingEnabled = false)))
        assertContentEquals(byteArrayOf(1, 2, 1), DeviceControlsCommandCodec.encode(DeviceControls(kioskEnabled = null, usbDebuggingEnabled = true)))
    }

    @Test
    fun aChangeIsReadAndABadOneIsNot() {
        assertEquals(DeviceControlChange(DeviceControl.UsbDebugging, true), DeviceControlsCommandCodec.decodeChange(ByteBuffer.wrap(byteArrayOf(1, 1))))
        assertEquals(DeviceControlChange(DeviceControl.Kiosk, false), DeviceControlsCommandCodec.decodeChange(ByteBuffer.wrap(byteArrayOf(0, 0))))
        assertNull(DeviceControlsCommandCodec.decodeChange(ByteBuffer.wrap(byteArrayOf(0))))
        assertNull(DeviceControlsCommandCodec.decodeChange(ByteBuffer.wrap(byteArrayOf(9, 1))))
    }
}
