package com.accord.hhtransfer.client.data.usb.command.handlers

import com.example.secureqt.sdk.channel.SecureChannel
import com.example.secureqt.sdk.protocol.CommandPayloadParser
import com.accord.hhtransfer.client.data.logging.UsbLogger
import com.accord.hhtransfer.client.data.usb.command.CommandContext
import com.accord.hhtransfer.client.data.usb.command.ICommandHandler
import com.accord.hhtransfer.client.data.usb.protocol.AppCommandIds
import com.accord.hhtransfer.client.data.usb.protocol.OsUpdateCommandCodec
import com.accord.hhtransfer.client.osupdate.OsUpdateJob
import java.nio.ByteBuffer
import javax.inject.Inject
import javax.inject.Singleton

private const val TAG = "OsUpdateHandlers"

/** [AppCommandIds.CMD_START_OS_UPDATE]: checks, starts the A/B OS update in the background, answers at once. */
@Singleton
class StartOsUpdateHandler @Inject constructor(
    private val channel: SecureChannel,
    private val job: OsUpdateJob,
    private val usbLogger: UsbLogger,
) : ICommandHandler {
    override val commandId: Byte = AppCommandIds.CMD_START_OS_UPDATE

    override suspend fun handle(payload: ByteBuffer, cmdCtx: CommandContext): Boolean {
        val directory = CommandPayloadParser.readString(payload)
        usbLogger.i(TAG, ">>> CMD_START_OS_UPDATE: $directory")
        val reply = job.start(directory)
        usbLogger.i(TAG, "<<< CMD_START_OS_UPDATE: ${reply.start} ${reply.message}")
        channel.sendSecure(OsUpdateCommandCodec.encodeStart(reply))
        return true
    }
}

/** [AppCommandIds.CMD_GET_OS_UPDATE_STATUS]: the OS update's stage, percentage and outcome. */
@Singleton
class GetOsUpdateStatusHandler @Inject constructor(
    private val channel: SecureChannel,
    private val job: OsUpdateJob,
    private val usbLogger: UsbLogger,
) : ICommandHandler {
    override val commandId: Byte = AppCommandIds.CMD_GET_OS_UPDATE_STATUS

    override suspend fun handle(payload: ByteBuffer, cmdCtx: CommandContext): Boolean {
        val status = job.status()
        usbLogger.d(TAG, "CMD_GET_OS_UPDATE_STATUS: ${status.phase} ${status.step} ${status.percent}% engine=${status.engineAvailable}")
        channel.sendSecure(OsUpdateCommandCodec.encodeStatus(status))
        return true
    }
}

/** [AppCommandIds.CMD_REBOOT]: answers, then restarts the device (into an applied OS update). */
@Singleton
class RebootHandler @Inject constructor(
    private val channel: SecureChannel,
    private val job: OsUpdateJob,
    private val usbLogger: UsbLogger,
) : ICommandHandler {
    override val commandId: Byte = AppCommandIds.CMD_REBOOT

    override suspend fun handle(payload: ByteBuffer, cmdCtx: CommandContext): Boolean {
        usbLogger.i(TAG, ">>> CMD_REBOOT")
        val problem = job.reboot()
        channel.sendSecure(OsUpdateCommandCodec.encodeReboot(problem == null, problem ?: "Restarting."))
        return true
    }
}
