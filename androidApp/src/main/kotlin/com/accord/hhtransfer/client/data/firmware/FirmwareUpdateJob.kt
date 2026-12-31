package com.accord.hhtransfer.client.data.firmware

import com.accord.hhtransfer.client.data.update.UpdateProgressReporter
import com.accord.hhtransfer.client.data.logging.UsbLogger
import com.accord.hhtransfer.client.data.usb.command.CommandContext
import com.accord.hhtransfer.client.data.usb.storage.AndroidFilePathResolver
import com.accord.hhtransfer.client.data.usb.protocol.FirmwarePhase
import com.accord.hhtransfer.client.data.usb.protocol.FirmwareResult
import com.accord.hhtransfer.client.data.usb.protocol.FirmwareStart
import com.accord.hhtransfer.client.data.usb.protocol.FirmwareStartReply
import com.accord.hhtransfer.client.data.usb.protocol.FirmwareStatus
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import com.accord.hhtransfer.client.R
import com.accord.hhtransfer.client.domain.model.firmware.FirmwareRunResult
import com.accord.hhtransfer.client.domain.repo.ReceiverFirmwareUpdater

private const val TAG = "FirmwareUpdateJob"

/**
 * Runs a receiver firmware update in the background, so the USB command loop stays free and the host
 * can ask how far it has got (CMD_GET_FIRMWARE_STATUS) while it runs.
 *
 * The update lives in this app's own scope, not the USB session's: a cable pulled mid-flash doesn't
 * stop the receiver half-way, and a host that reconnects can still read the outcome.
 */
@Singleton
class FirmwareUpdateJob @Inject constructor(
    private val runner: ReceiverFirmwareUpdater,
    private val usbLogger: UsbLogger,
    private val progress: UpdateProgressReporter,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    var status: FirmwareStatus = FirmwareStatus(FirmwarePhase.IDLE, step = "IDLE", percent = 0)
        private set

    /** Starts an update of [path] unless one is already running. Answers at once. */
    @Synchronized
    fun start(path: String, cmdCtx: CommandContext): FirmwareStartReply {
        if (status.phase == FirmwarePhase.RUNNING) {
            usbLogger.w(TAG, "Firmware update for $path refused: one is already running (${status.step} ${status.percent}%)")
            return FirmwareStartReply(FirmwareStart.BUSY, "A receiver firmware update is already running on this device.")
        }
        val file = AndroidFilePathResolver.resolve(path)
        usbLogger.i(TAG, "Start firmware update: $path -> ${file.path} (exists=${file.exists()}, ${file.length()} bytes)")
        if (!file.isFile) return FirmwareStartReply(FirmwareStart.REJECTED, "The firmware file isn't on the device ($path).")

        status = FirmwareStatus(FirmwarePhase.RUNNING, step = "PREPARING", percent = 0)
        scope.launch {
            progress.started(progress.text(R.string.update_firmware_title), progress.firmwareStep("PREPARING"), 0)
            val started = System.currentTimeMillis()
            val result = try {
                runner.run(file.path) { step, percent ->
                    val clamped = percent.coerceIn(0, 100)
                    status = status.copy(step = step.name, percent = clamped)
                    progress.progress(clamped, progress.firmwareStep(step.name))
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                usbLogger.e(TAG, "Firmware update threw", error)
                FirmwareRunResult(FirmwareRunResult.Outcome.FAILED, "The firmware update failed on the device: ${error.message ?: error.javaClass.simpleName}.")
            }
            val code = when (result.outcome) {
                FirmwareRunResult.Outcome.UPDATED -> FirmwareResult.UPDATED
                FirmwareRunResult.Outcome.REJECTED -> FirmwareResult.REJECTED
                FirmwareRunResult.Outcome.FAILED -> FirmwareResult.FAILED
            }
            status = FirmwareStatus(
                FirmwarePhase.FINISHED,
                step = if (code == FirmwareResult.UPDATED) "SUCCESS" else "FAILED",
                percent = if (code == FirmwareResult.UPDATED) 100 else status.percent,
                result = code,
                message = result.message,
                firmwareVersion = result.firmwareVersion,
            )
            usbLogger.i(TAG, "Firmware update finished in ${(System.currentTimeMillis() - started) / 1000.0} s: $code ${result.message}")
            if (code == FirmwareResult.UPDATED) {
                progress.finished(progress.text(R.string.update_firmware_done), progress.text(R.string.update_version, result.firmwareVersion.ifEmpty { "?" }))
            } else {
                progress.failed(progress.text(R.string.update_firmware_failed), result.message)
            }
        }
        return FirmwareStartReply(FirmwareStart.STARTED, "Receiver firmware update started.")
    }
}
