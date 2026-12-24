package com.accord.hhtransfer.client.data.usb.command.handlers

import com.accord.hhtransfer.client.data.logging.UsbLogger
import com.accord.hhtransfer.client.data.usb.command.CommandContext
import com.accord.hhtransfer.client.data.usb.command.ICommandHandler
import com.accord.hhtransfer.client.data.usb.protocol.AppCommandIds
import com.accord.hhtransfer.client.data.usb.protocol.DeviceInfoCommandCodec
import com.accord.hhtransfer.client.domain.usecase.GetDeviceInfoUseCase
import com.example.secureqt.sdk.channel.SecureChannel
import java.nio.ByteBuffer
import javax.inject.Inject
import javax.inject.Singleton

private const val TAG = "GetDeviceInfoHandler"

/** [AppCommandIds.CMD_GET_DEVICE_INFO]: SmartNav's version, the OS, firmware, serial and battery. */
@Singleton
class GetDeviceInfoHandler @Inject constructor(
    private val channel: SecureChannel,
    private val getDeviceInfo: GetDeviceInfoUseCase,
    private val usbLogger: UsbLogger,
) : ICommandHandler {

    override val commandId: Byte = AppCommandIds.CMD_GET_DEVICE_INFO

    override suspend fun handle(payload: ByteBuffer, cmdCtx: CommandContext): Boolean {
        val info = getDeviceInfo()
        usbLogger.i(TAG, "CMD_GET_DEVICE_INFO: SmartNav ${info.smartNavVersion}, OS ${info.osVersion}, firmware ${info.firmwareVersion}, battery ${info.battery.levelPercent}%")
        channel.sendSecure(DeviceInfoCommandCodec.encode(info))
        return true
    }
}
