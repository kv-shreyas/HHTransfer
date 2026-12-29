package com.accord.hhtransfer.client.data.usb.command.handlers

import com.accord.hhtransfer.client.data.logging.UsbLogger
import com.accord.hhtransfer.client.data.usb.command.CommandContext
import com.accord.hhtransfer.client.data.usb.command.ICommandHandler
import com.accord.hhtransfer.client.data.usb.protocol.AntennaInfoCommandCodec
import com.accord.hhtransfer.client.data.usb.protocol.AppCommandIds
import com.accord.hhtransfer.client.domain.usecase.GetAntennaInfoUseCase
import com.example.secureqt.sdk.channel.SecureChannel
import java.nio.ByteBuffer
import javax.inject.Inject
import javax.inject.Singleton

private const val TAG = "GetAntennaInfoHandler"

/** [AppCommandIds.CMD_GET_ANTENNA_INFO]: the antenna as SmartNav's Battery test shows it. */
@Singleton
class GetAntennaInfoHandler @Inject constructor(
    private val channel: SecureChannel,
    private val getAntennaInfo: GetAntennaInfoUseCase,
    private val usbLogger: UsbLogger,
) : ICommandHandler {

    override val commandId: Byte = AppCommandIds.CMD_GET_ANTENNA_INFO

    override suspend fun handle(payload: ByteBuffer, cmdCtx: CommandContext): Boolean {
        val info = getAntennaInfo()
        usbLogger.d(TAG, "CMD_GET_ANTENNA_INFO: $info")
        channel.sendSecure(AntennaInfoCommandCodec.encode(info))
        return true
    }
}
