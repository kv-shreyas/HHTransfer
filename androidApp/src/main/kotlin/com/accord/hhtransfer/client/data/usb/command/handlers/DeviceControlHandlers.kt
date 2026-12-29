package com.accord.hhtransfer.client.data.usb.command.handlers

import com.accord.hhtransfer.client.domain.usecase.SetAppScreenUseCase
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import com.accord.hhtransfer.client.data.logging.UsbLogger
import com.accord.hhtransfer.client.data.usb.command.CommandContext
import com.accord.hhtransfer.client.data.usb.command.ICommandHandler
import com.accord.hhtransfer.client.data.usb.protocol.AppCommandIds
import com.accord.hhtransfer.client.data.usb.protocol.DeviceControlsCommandCodec
import com.accord.hhtransfer.client.domain.usecase.GetDeviceControlsUseCase
import com.accord.hhtransfer.client.domain.usecase.SetDeviceControlUseCase
import com.example.secureqt.sdk.channel.SecureChannel
import java.nio.ByteBuffer
import javax.inject.Inject
import javax.inject.Singleton

private const val TAG = "DeviceControlHandlers"

/** [AppCommandIds.CMD_GET_DEVICE_CONTROLS]: whether kiosk mode and USB debugging are on. */
@Singleton
class GetDeviceControlsHandler @Inject constructor(
    private val channel: SecureChannel,
    private val getControls: GetDeviceControlsUseCase,
    private val usbLogger: UsbLogger,
) : ICommandHandler {

    override val commandId: Byte = AppCommandIds.CMD_GET_DEVICE_CONTROLS

    override suspend fun handle(payload: ByteBuffer, cmdCtx: CommandContext): Boolean {
        val controls = getControls()
        usbLogger.d(TAG, "CMD_GET_DEVICE_CONTROLS: $controls")
        channel.sendSecure(DeviceControlsCommandCodec.encode(controls))
        return true
    }
}

/**
 * [AppCommandIds.CMD_APP_SCREEN]: opens or closes the transfer app's screen, and says whether it did. It
 * answers before a close takes effect, and the USB link stays: it's the client service's, not the screen's.
 */
@Singleton
class AppScreenHandler @Inject constructor(
    private val channel: SecureChannel,
    private val setAppScreen: SetAppScreenUseCase,
    private val usbLogger: UsbLogger,
) : ICommandHandler {

    override val commandId: Byte = AppCommandIds.CMD_APP_SCREEN

    override suspend fun handle(payload: ByteBuffer, cmdCtx: CommandContext): Boolean {
        val open = !payload.hasRemaining() || payload.get() != 0.toByte()
        val done = withContext(Dispatchers.Main) { setAppScreen(open) }
        usbLogger.i(TAG, "CMD_APP_SCREEN: ${if (open) "open" else "close"} -> $done")
        channel.sendSecure(byteArrayOf(if (done) 1 else 0))
        return true
    }
}

/**
 * [AppCommandIds.CMD_SET_DEVICE_CONTROL]: turns kiosk mode or USB debugging on or off, then replies with
 * both as they are now, so the desktop sees whether it took. A request it can't read changes nothing.
 */
@Singleton
class SetDeviceControlHandler @Inject constructor(
    private val channel: SecureChannel,
    private val getControls: GetDeviceControlsUseCase,
    private val setControl: SetDeviceControlUseCase,
    private val usbLogger: UsbLogger,
) : ICommandHandler {

    override val commandId: Byte = AppCommandIds.CMD_SET_DEVICE_CONTROL

    override suspend fun handle(payload: ByteBuffer, cmdCtx: CommandContext): Boolean {
        val change = DeviceControlsCommandCodec.decodeChange(payload)
        if (change == null) {
            usbLogger.w(TAG, "CMD_SET_DEVICE_CONTROL: unreadable request (${payload.remaining()} bytes)", null)
        } else {
            usbLogger.i(TAG, "CMD_SET_DEVICE_CONTROL: $change -> ${setControl(change)}")
        }
        channel.sendSecure(DeviceControlsCommandCodec.encode(getControls()))
        return true
    }
}
