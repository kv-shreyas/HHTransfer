package com.accord.hhtransfer.client.data.usb.protocol

import com.accord.hhtransfer.client.data.usb.protocol.ScreenMirrorCommandCodec.Request
import com.accord.hhtransfer.client.domain.model.mirror.MirrorFrame
import com.accord.hhtransfer.client.domain.model.mirror.MirrorKey
import com.accord.hhtransfer.client.domain.model.mirror.MirrorPoint
import com.accord.hhtransfer.client.domain.model.mirror.MirrorPoll
import com.accord.hhtransfer.client.domain.model.mirror.MirrorTouchAction
import java.nio.ByteBuffer
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ScreenMirrorCommandCodecTest {

    private fun decode(vararg bytes: Int) = ScreenMirrorCommandCodec.decode(ByteBuffer.wrap(bytes.map { it.toByte() }.toByteArray()))

    @Test
    fun eachRequestIsRead() {
        assertEquals(Request.Start(1024), decode(0, 0x04, 0x00))
        assertEquals(Request.Poll(258), decode(1, 0, 0, 1, 2))
        assertEquals(Request.Stop, decode(2))
        assertEquals(Request.Touch(MirrorTouchAction.Up, MirrorPoint(1f, 0f)), decode(3, 2, 0xFF, 0xFF, 0, 0))
        assertEquals(Request.Pinch(MirrorTouchAction.Down, MirrorPoint(0f, 1f), MirrorPoint(1f, 0f)), decode(6, 0, 0, 0, 0xFF, 0xFF, 0xFF, 0xFF, 0, 0))
        assertEquals(Request.Scroll(MirrorPoint(0f, 0f), -1f, 0.5f), decode(5, 0, 0, 0, 0, 0xFF, 0x00, 0x00, 0x80))
        assertEquals(Request.Key(MirrorKey.Home), decode(4, 1))
    }

    @Test
    fun aRequestCutShortOrUnknownIsNotRead() {
        assertNull(decode(1, 0, 0))
        assertNull(decode(4, 99))
        assertNull(decode(9))
    }

    @Test
    fun aPictureIsSentWithItsNumberAndSizeAndTheRestAsAStatus() {
        val frame = MirrorFrame(seq = 3, width = 320, height = 640, jpeg = byteArrayOf(7, 8))
        assertContentEquals(byteArrayOf(0, 0, 0, 0, 3, 1, 64, 2, -128, 7, 8), ScreenMirrorCommandCodec.encode(MirrorPoll.Frame(frame)))
        assertContentEquals(byteArrayOf(1), ScreenMirrorCommandCodec.encode(MirrorPoll.Unchanged))
        assertContentEquals(byteArrayOf(2), ScreenMirrorCommandCodec.encode(MirrorPoll.NotRunning))
    }
}
