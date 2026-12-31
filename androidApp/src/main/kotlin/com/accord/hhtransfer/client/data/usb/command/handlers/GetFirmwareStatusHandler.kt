package com.accord.hhtransfer.client.data.usb.command.handlers

import com.example.secureqt.sdk.channel.SecureChannel
import com.accord.hhtransfer.client.data.logging.UsbLogger
import com.accord.hhtransfer.client.data.usb.command.CommandContext
import com.accord.hhtransfer.client.data.usb.command.ICommandHandler
import com.accord.hhtransfer.client.data.usb.protocol.AppCommandIds
import com.accord.hhtransfer.client.data.usb.protocol.FirmwareCommandCodec
import com.accord.hhtransfer.client.data.firmware.FirmwareUpdateJob
import java.nio.ByteBuffer
import javax.inject.Inject
import javax.inject.Singleton

private const val TAG = "FirmwareStatusHandler"

/** [AppCommandIds.CMD_GET_FIRMWARE_STATUS]: the background firmware update's step, percentage and outcome. */
@Singleton
class GetFirmwareStatusHandler @Inject constructor(
    private val channel: SecureChannel,
    private val job: FirmwareUpdateJob,
    private val usbLogger: UsbLogger,
) : ICommandHandler {

    override val commandId: Byte = AppCommandIds.CMD_GET_FIRMWARE_STATUS

    override suspend fun handle(payload: ByteBuffer, cmdCtx: CommandContext): Boolean {
        val status = job.status
        usbLogger.d(TAG, "CMD_GET_FIRMWARE_STATUS: ${status.phase} ${status.step} ${status.percent}%")
        channel.sendSecure(FirmwareCommandCodec.encodeStatus(status))
        return true
    }
}
