package com.accord.hhtransfer.client.data.usb.command.handlers

import com.example.secureqt.sdk.channel.SecureChannel
import com.example.secureqt.sdk.protocol.CommandPayloadParser
import com.accord.hhtransfer.client.data.logging.UsbLogger
import com.accord.hhtransfer.client.data.usb.command.CommandContext
import com.accord.hhtransfer.client.data.usb.command.ICommandHandler
import com.accord.hhtransfer.client.data.usb.protocol.AppCommandIds
import com.accord.hhtransfer.client.data.usb.protocol.FirmwareCommandCodec
import com.accord.hhtransfer.client.data.firmware.FirmwareUpdateJob
import java.nio.ByteBuffer
import javax.inject.Inject
import javax.inject.Singleton

private const val TAG = "StartFirmwareHandler"

/**
 * [AppCommandIds.CMD_START_FIRMWARE_UPDATE]: starts the receiver firmware update in the background
 * and answers straight away; the host then follows it with [AppCommandIds.CMD_GET_FIRMWARE_STATUS].
 */
@Singleton
class StartFirmwareUpdateHandler @Inject constructor(
    private val channel: SecureChannel,
    private val job: FirmwareUpdateJob,
    private val usbLogger: UsbLogger,
) : ICommandHandler {

    override val commandId: Byte = AppCommandIds.CMD_START_FIRMWARE_UPDATE

    override suspend fun handle(payload: ByteBuffer, cmdCtx: CommandContext): Boolean {
        val path = CommandPayloadParser.readString(payload)
        val reply = job.start(path, cmdCtx)
        usbLogger.i(TAG, "CMD_START_FIRMWARE_UPDATE $path: ${reply.start} ${reply.message}")
        channel.sendSecure(FirmwareCommandCodec.encodeStart(reply))
        return true
    }
}
