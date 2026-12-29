package com.accord.hhtransfer.client.data.usb.protocol

import java.nio.ByteBuffer

/** The answer to [AppCommandIds.CMD_START_OS_UPDATE]. */
enum class OsUpdateStart(val code: Byte) {
    STARTED(0),

    /** An OS update is already running on this device; follow it with the status command. */
    BUSY(1),

    /** Not started: files missing, low battery or storage, or the OS updater unreachable. */
    REJECTED(2), ;

    companion object {
        fun of(code: Byte) = entries.firstOrNull { it.code == code } ?: REJECTED
    }
}

data class OsUpdateStartReply(val start: OsUpdateStart, val message: String)

enum class OsUpdatePhase(val code: Byte) {
    IDLE(0), RUNNING(1), FINISHED(2);

    companion object {
        fun of(code: Byte) = entries.firstOrNull { it.code == code } ?: IDLE
    }
}

enum class OsUpdateResult(val code: Byte) {
    /** Written to the inactive slot; the device boots into it on its next restart. */
    APPLIED(0),
    FAILED(1),
    NONE(2), ;

    companion object {
        fun of(code: Byte) = entries.firstOrNull { it.code == code } ?: NONE
    }
}

/**
 * An A/B OS update as [AppCommandIds.CMD_GET_OS_UPDATE_STATUS] reports it.
 * [engineAvailable] is false when this app can't reach Android's update_engine at all.
 * [engineStatus] is update_engine's own status number, [percent] the overall 0..100,
 * [errorCode] update_engine's result code once finished, [step] a readable name for the stage,
 * [osVersion] the build the device is running now (Build.DISPLAY).
 */
data class OsUpdateStatus(
    val phase: OsUpdatePhase,
    val result: OsUpdateResult = OsUpdateResult.NONE,
    val engineAvailable: Boolean = true,
    val engineStatus: Int = 0,
    val percent: Int = 0,
    val errorCode: Int = 0,
    val step: String = "",
    val message: String = "",
    val osVersion: String = "",
)

/**
 * The OS update commands, shared by client and host:
 * - start request `[4: len][directory]`, reply `[1: start][4: len][message]`
 * - status reply `[1: phase][1: result][1: engineAvailable][4: engineStatus][4: percent][4: errorCode]`
 *   `[4: len][step][4: len][message][4: len][osVersion]`
 * - restart reply `[1: accepted][4: len][message]`, after which the device restarts.
 */
object OsUpdateCommandCodec {
    fun encodeStart(reply: OsUpdateStartReply): ByteArray {
        val message = reply.message.toByteArray(Charsets.UTF_8)
        return ByteBuffer.allocate(1 + 4 + message.size).put(reply.start.code).putInt(message.size).put(message).array()
    }

    fun decodeStart(bytes: ByteArray): OsUpdateStartReply {
        val buffer = ByteBuffer.wrap(bytes)
        return OsUpdateStartReply(OsUpdateStart.of(buffer.get()), buffer.readString())
    }

    fun encodeStatus(status: OsUpdateStatus): ByteArray {
        val strings = listOf(status.step, status.message, status.osVersion).map { it.toByteArray(Charsets.UTF_8) }
        val buffer = ByteBuffer.allocate(3 + 12 + strings.sumOf { 4 + it.size })
            .put(status.phase.code)
            .put(status.result.code)
            .put(if (status.engineAvailable) 1 else 0)
            .putInt(status.engineStatus)
            .putInt(status.percent)
            .putInt(status.errorCode)
        strings.forEach { buffer.putInt(it.size).put(it) }
        return buffer.array()
    }

    fun decodeStatus(bytes: ByteArray): OsUpdateStatus {
        val buffer = ByteBuffer.wrap(bytes)
        val phase = OsUpdatePhase.of(buffer.get())
        val result = OsUpdateResult.of(buffer.get())
        val available = buffer.get() == 1.toByte()
        val engineStatus = buffer.int
        val percent = buffer.int
        val errorCode = buffer.int
        return OsUpdateStatus(phase, result, available, engineStatus, percent, errorCode, buffer.readString(), buffer.readString(), buffer.readString())
    }

    fun encodeReboot(accepted: Boolean, message: String): ByteArray {
        val bytes = message.toByteArray(Charsets.UTF_8)
        return ByteBuffer.allocate(1 + 4 + bytes.size).put(if (accepted) 1 else 0).putInt(bytes.size).put(bytes).array()
    }

    private fun ByteBuffer.readString(): String {
        val length = int
        if (length <= 0) return ""
        return ByteArray(length).also { get(it) }.toString(Charsets.UTF_8)
    }
}
