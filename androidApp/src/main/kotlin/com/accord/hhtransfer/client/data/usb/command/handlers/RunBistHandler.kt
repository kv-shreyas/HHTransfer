package com.accord.hhtransfer.client.data.usb.command.handlers

import com.accord.hhtransfer.client.data.logging.UsbLogger
import com.accord.hhtransfer.client.data.usb.command.CommandContext
import com.accord.hhtransfer.client.data.usb.command.ICommandHandler
import com.accord.hhtransfer.client.data.usb.protocol.AppCommandIds
import com.accord.hhtransfer.client.data.usb.protocol.BistCommandCodec
import com.accord.hhtransfer.client.domain.usecase.RunBistUseCase
import com.example.secureqt.sdk.channel.SecureChannel
import java.nio.ByteBuffer
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val TAG = "RunBistHandler"

/** [AppCommandIds.CMD_RUN_BIST]: SmartNav_V3's built-in self-test, every check's outcome. */
@Singleton
class RunBistHandler @Inject constructor(
    private val channel: SecureChannel,
    private val runBist: RunBistUseCase,
    private val usbLogger: UsbLogger,
) : ICommandHandler {

    override val commandId: Byte = AppCommandIds.CMD_RUN_BIST

    override suspend fun handle(payload: ByteBuffer, cmdCtx: CommandContext): Boolean {
        val results = withContext(Dispatchers.IO) { runBist() }
        usbLogger.i(TAG, "CMD_RUN_BIST: ${results.joinToString { "${it.check}=${it.outcome}${it.detail?.let { d -> " ($d)" }.orEmpty()}" }}")
        channel.sendSecure(BistCommandCodec.encode(results))
        return true
    }
}
