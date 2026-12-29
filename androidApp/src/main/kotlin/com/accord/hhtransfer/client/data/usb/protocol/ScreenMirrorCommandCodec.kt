package com.accord.hhtransfer.client.data.usb.protocol

import com.accord.hhtransfer.client.domain.model.mirror.MirrorKey
import com.accord.hhtransfer.client.domain.model.mirror.MirrorPoint
import com.accord.hhtransfer.client.domain.model.mirror.MirrorPoll
import com.accord.hhtransfer.client.domain.model.mirror.MirrorTouchAction
import java.nio.ByteBuffer

/**
 * [AppCommandIds.CMD_SCREEN_MIRROR]: requests start with `[1: operation]`, numbers are big-endian.
 * - [START] `[2: longest side]` → `[1: done]`
 * - [POLL] `[4: last picture's number]` → `[1: status][4: number][2: width][2: height][JPEG]`, the status being
 *   [FRAME], [UNCHANGED] (only the status follows) or [NOT_RUNNING] (likewise)
 * - [STOP] → `[1: done]`
 * - [TOUCH] `[1: action (MirrorTouchAction ordinal)][2: x][2: y]`, x and y in 0–65535 across the picture → `[1: done]`
 * - [KEY] `[1: key (MirrorKey ordinal)]` → `[1: done]`
 * - [SCROLL] `[2: x][2: y][2: horizontal][2: vertical]`, the amounts signed, in 1/256ths of a wheel notch
 *   (right and up positive) → `[1: done]`
 * - [PINCH] `[1: action][2: x][2: y]` for each of two fingers → `[1: done]`
 */
object ScreenMirrorCommandCodec {

    const val START: Byte = 0
    const val POLL: Byte = 1
    const val STOP: Byte = 2
    const val TOUCH: Byte = 3
    const val KEY: Byte = 4
    const val SCROLL: Byte = 5
    const val PINCH: Byte = 6

    const val FRAME: Byte = 0
    const val UNCHANGED: Byte = 1
    const val NOT_RUNNING: Byte = 2

    /** A request as the host sent it; null when it can't be read. */
    sealed interface Request {
        data class Start(val maxSize: Int) : Request
        data class Poll(val afterSeq: Int) : Request
        data object Stop : Request
        data class Touch(val action: MirrorTouchAction, val at: MirrorPoint) : Request
        data class Pinch(val action: MirrorTouchAction, val first: MirrorPoint, val second: MirrorPoint) : Request
        data class Scroll(val at: MirrorPoint, val horizontal: Float, val vertical: Float) : Request
        data class Key(val key: MirrorKey) : Request
    }

    fun decode(payload: ByteBuffer): Request? = try {
        when (payload.get()) {
            START -> Request.Start(payload.short.toInt() and 0xFFFF)
            POLL -> Request.Poll(payload.int)
            STOP -> Request.Stop
            TOUCH -> {
                val action = touchAction(payload)
                val at = point(payload)
                action?.let { Request.Touch(it, at) }
            }
            PINCH -> {
                val action = touchAction(payload)
                val first = point(payload)
                val second = point(payload)
                action?.let { Request.Pinch(it, first, second) }
            }
            SCROLL -> Request.Scroll(point(payload), notches(payload.short), notches(payload.short))
            KEY -> MirrorKey.entries.getOrNull(payload.get().toInt() and 0xFF)?.let(Request::Key)
            else -> null
        }
    } catch (short: java.nio.BufferUnderflowException) {
        null
    }

    fun done(ok: Boolean): ByteArray = byteArrayOf(if (ok) 1 else 0)

    fun encode(poll: MirrorPoll): ByteArray = when (poll) {
        MirrorPoll.NotRunning -> byteArrayOf(NOT_RUNNING)
        MirrorPoll.Unchanged -> byteArrayOf(UNCHANGED)
        is MirrorPoll.Frame -> {
            val frame = poll.frame
            ByteBuffer.allocate(1 + 4 + 2 + 2 + frame.jpeg.size)
                .put(FRAME).putInt(frame.seq).putShort(frame.width.toShort()).putShort(frame.height.toShort()).put(frame.jpeg)
                .array()
        }
    }

    private fun touchAction(payload: ByteBuffer): MirrorTouchAction? = MirrorTouchAction.entries.getOrNull(payload.get().toInt() and 0xFF)

    private fun point(payload: ByteBuffer): MirrorPoint = MirrorPoint(fraction(payload.short), fraction(payload.short))

    private fun fraction(value: Short): Float = (value.toInt() and 0xFFFF) / 65535f

    private fun notches(value: Short): Float = value / 256f
}
