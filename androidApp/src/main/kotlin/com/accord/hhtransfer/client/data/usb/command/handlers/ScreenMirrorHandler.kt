package com.accord.hhtransfer.client.data.usb.command.handlers

import com.accord.hhtransfer.client.data.logging.UsbLogger
import com.accord.hhtransfer.client.data.usb.command.CommandContext
import com.accord.hhtransfer.client.data.usb.command.ICommandHandler
import com.accord.hhtransfer.client.data.usb.protocol.AppCommandIds
import com.accord.hhtransfer.client.data.usb.protocol.ScreenMirrorCommandCodec
import com.accord.hhtransfer.client.data.usb.protocol.ScreenMirrorCommandCodec.Request
import com.accord.hhtransfer.client.domain.usecase.PollScreenMirrorUseCase
import com.accord.hhtransfer.client.domain.usecase.PressScreenKeyUseCase
import com.accord.hhtransfer.client.domain.usecase.SendScreenPinchUseCase
import com.accord.hhtransfer.client.domain.usecase.SendScreenScrollUseCase
import com.accord.hhtransfer.client.domain.usecase.SendScreenTouchUseCase
import com.accord.hhtransfer.client.domain.usecase.StartScreenMirrorUseCase
import com.accord.hhtransfer.client.domain.usecase.StopScreenMirrorUseCase
import com.example.secureqt.sdk.channel.SecureChannel
import java.nio.ByteBuffer
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val TAG = "ScreenMirrorHandler"

/**
 * [AppCommandIds.CMD_SCREEN_MIRROR]: the desktop's Screen mirror. Starts and stops mirroring, answers each
 * request for the next picture (waiting a moment for the screen to change), and plays the desktop's
 * touches, pinches, scrolls and button presses on the device. Pictures aren't logged: there are many a second.
 */
@Singleton
class ScreenMirrorHandler @Inject constructor(
    private val channel: SecureChannel,
    private val startMirror: StartScreenMirrorUseCase,
    private val pollMirror: PollScreenMirrorUseCase,
    private val stopMirror: StopScreenMirrorUseCase,
    private val sendTouch: SendScreenTouchUseCase,
    private val sendPinch: SendScreenPinchUseCase,
    private val sendScroll: SendScreenScrollUseCase,
    private val pressKey: PressScreenKeyUseCase,
    private val usbLogger: UsbLogger,
) : ICommandHandler {

    override val commandId: Byte = AppCommandIds.CMD_SCREEN_MIRROR

    override suspend fun handle(payload: ByteBuffer, cmdCtx: CommandContext): Boolean {
        val reply = withContext(Dispatchers.IO) {
            when (val request = ScreenMirrorCommandCodec.decode(payload)) {
                null -> ScreenMirrorCommandCodec.done(false).also { usbLogger.w(TAG, "CMD_SCREEN_MIRROR: unreadable request", null) }
                is Request.Start -> ScreenMirrorCommandCodec.done(startMirror(request.maxSize))
                    .also { usbLogger.i(TAG, "CMD_SCREEN_MIRROR: start, longest side ${request.maxSize}") }
                is Request.Poll -> ScreenMirrorCommandCodec.encode(pollMirror(request.afterSeq, POLL_WAIT_MS))
                Request.Stop -> ScreenMirrorCommandCodec.done(true).also {
                    stopMirror()
                    usbLogger.i(TAG, "CMD_SCREEN_MIRROR: stop")
                }
                is Request.Touch -> ScreenMirrorCommandCodec.done(sendTouch(request.action, request.at))
                is Request.Pinch -> ScreenMirrorCommandCodec.done(sendPinch(request.action, request.first, request.second))
                is Request.Scroll -> ScreenMirrorCommandCodec.done(sendScroll(request.at, request.horizontal, request.vertical))
                is Request.Key -> ScreenMirrorCommandCodec.done(pressKey(request.key))
            }
        }
        channel.sendSecure(reply)
        return true
    }

    private companion object {
        /**
         * How long a request for a picture waits for the screen to change before saying it hasn't. Short, as
         * the link is held meanwhile: a touch from the host waits behind it.
         */
        const val POLL_WAIT_MS = 50L
    }
}
