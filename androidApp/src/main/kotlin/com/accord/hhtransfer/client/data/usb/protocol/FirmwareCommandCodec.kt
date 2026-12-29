package com.accord.hhtransfer.client.data.usb.protocol

import java.nio.ByteBuffer

/** How a [AppCommandIds.CMD_UPDATE_FIRMWARE] ended. */
enum class FirmwareResult(val code: Byte) {
    UPDATED(0),

    /** Not attempted: no receiver service, low battery, or not a valid firmware file. */
    REJECTED(1),

    /** Started but the receiver didn't complete it; the reason is in the message. */
    FAILED(2),
    ;

    companion object {
        fun of(code: Byte) = entries.firstOrNull { it.code == code } ?: FAILED
    }
}

data class FirmwareReply(val result: FirmwareResult, val message: String, val firmwareVersion: String)

/** The answer to [AppCommandIds.CMD_START_FIRMWARE_UPDATE]. */
enum class FirmwareStart(val code: Byte) {
    STARTED(0),

    /** An update is already running on this device; follow it with the status command. */
    BUSY(1),

    /** Not started, e.g. the file isn't on the device; the reason is in the message. */
    REJECTED(2), ;

    companion object {
        fun of(code: Byte) = entries.firstOrNull { it.code == code } ?: REJECTED
    }
}

data class FirmwareStartReply(val start: FirmwareStart, val message: String)

/** Whether a background firmware update is running, and how [FirmwareStatus.result] ended if finished. */
enum class FirmwarePhase(val code: Byte) {
    IDLE(0), RUNNING(1), FINISHED(2);

    companion object {
        fun of(code: Byte) = entries.firstOrNull { it.code == code } ?: IDLE
    }
}

/**
 * The background firmware update as [AppCommandIds.CMD_GET_FIRMWARE_STATUS] reports it.
 * [step] is a `FirmwareUpgradeStep` name (or `PREPARING` before the upgrade protocol starts);
 * [percent] is the overall 0..100 the device shows; [result], [message] and [firmwareVersion] are
 * meaningful once [phase] is [FirmwarePhase.FINISHED].
 */
data class FirmwareStatus(
    val phase: FirmwarePhase,
    val step: String,
    val percent: Int,
    val result: FirmwareResult = FirmwareResult.FAILED,
    val message: String = "",
    val firmwareVersion: String = "",
)

/**
 * Reply to the firmware command, shared by client and host:
 * `[1: result][4: len][message][4: len][firmwareVersion]`, the version being the file's.
 */
object FirmwareCommandCodec {
    fun encode(reply: FirmwareReply): ByteArray {
        val message = reply.message.toByteArray(Charsets.UTF_8)
        val version = reply.firmwareVersion.toByteArray(Charsets.UTF_8)
        return ByteBuffer.allocate(1 + 4 + message.size + 4 + version.size)
            .put(reply.result.code)
            .putInt(message.size).put(message)
            .putInt(version.size).put(version)
            .array()
    }

    fun decode(bytes: ByteArray): FirmwareReply {
        val buffer = ByteBuffer.wrap(bytes)
        val result = FirmwareResult.of(buffer.get())
        return FirmwareReply(result, buffer.readString(), buffer.readString())
    }

    /** `[1: start][4: len][message]` */
    fun encodeStart(reply: FirmwareStartReply): ByteArray {
        val message = reply.message.toByteArray(Charsets.UTF_8)
        return ByteBuffer.allocate(1 + 4 + message.size).put(reply.start.code).putInt(message.size).put(message).array()
    }

    fun decodeStart(bytes: ByteArray): FirmwareStartReply {
        val buffer = ByteBuffer.wrap(bytes)
        return FirmwareStartReply(FirmwareStart.of(buffer.get()), buffer.readString())
    }

    /** `[1: phase][1: result][4: percent][4: len][step][4: len][message][4: len][firmwareVersion]` */
    fun encodeStatus(status: FirmwareStatus): ByteArray {
        val step = status.step.toByteArray(Charsets.UTF_8)
        val message = status.message.toByteArray(Charsets.UTF_8)
        val version = status.firmwareVersion.toByteArray(Charsets.UTF_8)
        return ByteBuffer.allocate(1 + 1 + 4 + 4 + step.size + 4 + message.size + 4 + version.size)
            .put(status.phase.code)
            .put(status.result.code)
            .putInt(status.percent)
            .putInt(step.size).put(step)
            .putInt(message.size).put(message)
            .putInt(version.size).put(version)
            .array()
    }

    fun decodeStatus(bytes: ByteArray): FirmwareStatus {
        val buffer = ByteBuffer.wrap(bytes)
        val phase = FirmwarePhase.of(buffer.get())
        val result = FirmwareResult.of(buffer.get())
        val percent = buffer.int
        return FirmwareStatus(phase, buffer.readString(), percent, result, buffer.readString(), buffer.readString())
    }

    private fun ByteBuffer.readString(): String {
        val length = int
        if (length <= 0) return ""
        return ByteArray(length).also { get(it) }.toString(Charsets.UTF_8)
    }
}
