package com.accord.hhtransfer.client.data.usb.command.handlers

import com.accord.hhtransfer.client.data.update.UpdateWording
import com.accord.hhtransfer.client.data.update.UpdateProgressReporter
import com.example.secureqt.sdk.channel.SecureChannel
import com.example.secureqt.sdk.protocol.CommandPayloadParser
import com.accord.hhtransfer.client.data.logging.UsbLogger
import com.accord.hhtransfer.client.data.usb.command.CommandContext
import com.accord.hhtransfer.client.data.usb.command.ICommandHandler
import com.accord.hhtransfer.client.data.usb.storage.AndroidFilePathResolver
import com.accord.hhtransfer.client.domain.command.AppCommandIds
import com.accord.hhtransfer.client.domain.command.FirmwareCommandCodec
import com.accord.hhtransfer.client.domain.command.FirmwareReply
import com.accord.hhtransfer.client.domain.command.FirmwareResult
import com.accord.hhtransfer.client.firmware.FirmwareRunResult
import com.accord.hhtransfer.client.firmware.FirmwareUpdateRunner
import java.nio.ByteBuffer
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val TAG = "UpdateFirmwareHandler"

/**
 * [AppCommandIds.CMD_UPDATE_FIRMWARE]: updates the GNSS receiver firmware from a file the host already
 * sent, with no taps on the phone. Answers once the update has finished, with its outcome.
 */
@Singleton
class UpdateFirmwareHandler @Inject constructor(
    private val channel: SecureChannel,
    private val runner: FirmwareUpdateRunner,
    private val usbLogger: UsbLogger,
    private val progress: UpdateProgressReporter,
) : ICommandHandler {

    override val commandId: Byte = AppCommandIds.CMD_UPDATE_FIRMWARE

    override suspend fun handle(payload: ByteBuffer, cmdCtx: CommandContext): Boolean {
        val path = CommandPayloadParser.readString(payload)
        val file = AndroidFilePathResolver.resolve(path)
        val started = System.currentTimeMillis()
        usbLogger.i(TAG, ">>> CMD_UPDATE_FIRMWARE: $path -> ${file.path} (exists=${file.exists()}, ${file.length()} bytes)")
        progress.started("Updating receiver firmware", UpdateWording.firmwareStep("PREPARING"), 0)

        val result = if (!file.isFile) {
            FirmwareRunResult(FirmwareRunResult.Outcome.REJECTED, "The firmware file isn't on the phone ($path).")
        } else {
            try {
                runner.run(file.path) { step, percent ->
                    // Shown on the phone; the host gets the outcome when it is done.
                    progress.progress(percent.coerceIn(0, 100), UpdateWording.firmwareStep(step.name))
                }
            } catch (error: kotlinx.coroutines.CancellationException) {
                usbLogger.w(TAG, "Firmware update cancelled (USB session closing?)", error)
                throw error
            } catch (error: Exception) {
                usbLogger.e(TAG, "Firmware update threw", error)
                FirmwareRunResult(FirmwareRunResult.Outcome.FAILED, "The firmware update failed on the phone: ${error.message ?: error.javaClass.simpleName}.")
            }
        }
        usbLogger.i(TAG, "Firmware update finished: ${result.outcome} ${result.message}")

        if (result.outcome == FirmwareRunResult.Outcome.UPDATED) {
            progress.finished("Receiver firmware updated", "Version ${result.firmwareVersion.ifEmpty { "?" }}.")
        } else {
            progress.failed("Receiver firmware wasn't updated", result.message)
        }
        val code = when (result.outcome) {
            FirmwareRunResult.Outcome.UPDATED -> FirmwareResult.UPDATED
            FirmwareRunResult.Outcome.REJECTED -> FirmwareResult.REJECTED
            FirmwareRunResult.Outcome.FAILED -> FirmwareResult.FAILED
        }
        channel.sendSecure(FirmwareCommandCodec.encode(FirmwareReply(code, result.message, result.firmwareVersion)))
        usbLogger.i(TAG, "<<< CMD_UPDATE_FIRMWARE reply: $code (version '${result.firmwareVersion}') in ${(System.currentTimeMillis() - started) / 1000.0} s")
        return true
    }
}
