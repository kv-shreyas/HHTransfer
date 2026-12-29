package com.accord.hhtransfer.data.repository

import com.accord.hhtransfer.domain.logging.AppLogger
import com.accord.hhtransfer.domain.logging.NoOpLogger
import com.accord.hhtransfer.domain.model.MirrorFrame
import com.accord.hhtransfer.domain.model.MirrorKey
import com.accord.hhtransfer.domain.model.MirrorPoint
import com.accord.hhtransfer.domain.model.MirrorPoll
import com.accord.hhtransfer.domain.model.MirrorTouchAction
import com.accord.hhtransfer.domain.model.ValidationProblem
import com.accord.hhtransfer.domain.repository.ScreenMirrorRepository
import java.nio.ByteBuffer
import kotlin.math.roundToInt

/**
 * The HHTransfer app's `0x21` screen mirror command (its AppCommandIds and ScreenMirrorCommandCodec).
 * Requests start with `[1: operation]`, numbers big-endian:
 * - start `[2: longest side]` → `[1: done]`
 * - poll `[4: last picture's number]` → `[1: status]`, then for a picture `[4: number][2: width][2: height][JPEG]`
 *   (status 0 a picture, 1 unchanged, 2 not mirroring)
 * - stop → `[1: done]`
 * - touch `[1: action][2: x][2: y]`, x and y in 0–65535 across the picture → `[1: done]`
 * - scroll `[2: x][2: y][2: horizontal][2: vertical]`, the amounts signed, in 1/256ths of a notch → `[1: done]`
 * - pinch `[1: action]` then `[2: x][2: y]` for each of two fingers → `[1: done]`
 * - key `[1: key]` → `[1: done]`
 * Pictures are asked for many times a second, so polls, touches, pinches and scrolls stay out of the log.
 */
class SdkScreenMirrorRepository(
    private val logger: AppLogger = NoOpLogger,
    private val client: ClientProvider,
    private val links: DeviceLinks = DeviceLinks(client, logger),
) : ScreenMirrorRepository {

    override suspend fun start(deviceId: String, maxSize: Int): Result<Boolean> = sdkResult {
        command(deviceId, "start", request(START) { putShort(maxSize.coerceIn(0, 0xFFFF).toShort()) }, ::decodeDone)
    }

    override suspend fun poll(deviceId: String, afterSeq: Int): Result<MirrorPoll> = sdkResult {
        command(deviceId, "poll", request(POLL) { putInt(afterSeq) }, ::decodePoll, quiet = true)
    }

    override suspend fun stop(deviceId: String): Result<Unit> = sdkResult {
        command(deviceId, "stop", request(STOP) {}, ::decodeDone)
        Unit
    }

    override suspend fun touch(deviceId: String, action: MirrorTouchAction, at: MirrorPoint): Result<Unit> = sdkResult {
        val payload = request(TOUCH) { put(action.ordinal.toByte()).putPoint(at) }
        command(deviceId, "touch", payload, ::decodeDone, quiet = true)
    }

    override suspend fun pinch(deviceId: String, action: MirrorTouchAction, first: MirrorPoint, second: MirrorPoint): Result<Unit> = sdkResult {
        val payload = request(PINCH) { put(action.ordinal.toByte()).putPoint(first).putPoint(second) }
        command(deviceId, "pinch", payload, ::decodeDone, quiet = true)
    }

    override suspend fun scroll(deviceId: String, at: MirrorPoint, horizontal: Float, vertical: Float): Result<Unit> = sdkResult {
        val payload = request(SCROLL) { putPoint(at).putShort(notches(horizontal)).putShort(notches(vertical)) }
        command(deviceId, "scroll", payload, ::decodeDone, quiet = true)
        Unit
    }

    override suspend fun press(deviceId: String, key: MirrorKey): Result<Unit> = sdkResult {
        command(deviceId, "key $key", request(KEY) { put(key.ordinal.toByte()) }, ::decodeDone)
        Unit
    }

    private suspend fun <T> command(deviceId: String, operation: String, payload: ByteArray, decode: (ByteArray) -> T, quiet: Boolean = false): T =
        links.appCommand(
            client, logger, TAG, deviceId, CMD_SCREEN_MIRROR, "0x21 SCREEN_MIRROR $operation", TIMEOUT_MS,
            ValidationProblem.DeviceAppTooOldForMirror, decode, payload, quiet,
        )

    internal fun request(operation: Byte, body: ByteBuffer.() -> Unit): ByteArray {
        val buffer = ByteBuffer.allocate(MAX_REQUEST).put(operation).apply(body)
        return buffer.array().copyOf(buffer.position())
    }

    internal fun decodeDone(bytes: ByteArray): Boolean {
        require(bytes.isNotEmpty()) { "Expected 1 byte, got none" }
        return bytes[0] == 1.toByte()
    }

    internal fun decodePoll(bytes: ByteArray): MirrorPoll {
        require(bytes.isNotEmpty()) { "Expected a status, got nothing" }
        return when (bytes[0].toInt()) {
            0 -> {
                require(bytes.size > HEADER) { "Expected a picture, got ${bytes.size} bytes" }
                val buffer = ByteBuffer.wrap(bytes, 1, HEADER - 1)
                val seq = buffer.int
                val width = buffer.short.toInt() and 0xFFFF
                val height = buffer.short.toInt() and 0xFFFF
                MirrorPoll.Frame(MirrorFrame(seq, width, height, bytes.copyOfRange(HEADER, bytes.size)))
            }
            1 -> MirrorPoll.Unchanged
            2 -> MirrorPoll.NotRunning
            else -> throw IllegalArgumentException("Unknown status ${bytes[0]}")
        }
    }

    /** A point as two fractions of the picture, each 0–65535. */
    private fun ByteBuffer.putPoint(point: MirrorPoint): ByteBuffer = putShort(scaled(point.x)).putShort(scaled(point.y))

    private fun scaled(fraction: Float): Short = (fraction.coerceIn(0f, 1f) * 0xFFFF).roundToInt().toShort()

    /** Wheel notches in 1/256ths, as far as a signed short goes. */
    private fun notches(amount: Float): Short = (amount * 256).roundToInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()

    private companion object {
        const val TAG = "SdkScreenMirror"
        const val CMD_SCREEN_MIRROR: Byte = 0x21
        const val START: Byte = 0
        const val POLL: Byte = 1
        const val STOP: Byte = 2
        const val TOUCH: Byte = 3
        const val KEY: Byte = 4
        const val SCROLL: Byte = 5
        const val PINCH: Byte = 6

        /** A picture's status, number, width and height. */
        const val HEADER = 1 + 4 + 2 + 2

        /** The longest request: a pinch's operation, action and two points. */
        const val MAX_REQUEST = 1 + 1 + 4 + 4

        /** A device waits about 150 ms for its screen to change; a transfer app that doesn't know the command never answers. */
        const val TIMEOUT_MS = 8_000L
    }
}
