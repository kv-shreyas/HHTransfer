package com.accord.hhtransfer.domain.usecase

import com.accord.hhtransfer.domain.logging.AppLogger
import com.accord.hhtransfer.domain.logging.NoOpLogger
import com.accord.hhtransfer.domain.logging.UploadProgressLog
import com.accord.hhtransfer.domain.model.FlashStage
import com.accord.hhtransfer.domain.model.AppUpdateTarget
import com.accord.hhtransfer.domain.model.FirmwareOutcome
import com.accord.hhtransfer.domain.model.HostError
import com.accord.hhtransfer.domain.model.RemotePath
import com.accord.hhtransfer.domain.model.TransferRequest
import com.accord.hhtransfer.domain.model.UpdateStep
import com.accord.hhtransfer.domain.repository.AppInstallRepository
import com.accord.hhtransfer.domain.repository.FileTransferRepository
import com.accord.hhtransfer.domain.repository.FirmwareUpdateRepository
import com.accord.hhtransfer.domain.repository.RemoteFileRepository
import kotlin.time.TimeSource

/**
 * Firmware on the Go: puts a receiver firmware file on a device and has the HHTransfer app
 * flash it with SmartNav's own protocol, with nobody touching the device and SmartNav unchanged.
 * Like an app update, it first checks the transfer app knows these commands.
 *
 * Once the receiver is flashed, the uploaded firmware file is deleted from the device.
 */
class UpdateFirmwareOnTheGoUseCase(
    private val transfers: FileTransferRepository,
    private val installs: AppInstallRepository,
    private val firmware: FirmwareUpdateRepository,
    private val remoteFiles: RemoteFileRepository,
    private val logger: AppLogger = NoOpLogger,
) {
    suspend operator fun invoke(deviceId: String, firmwarePath: String, onStep: (UpdateStep) -> Unit = {}): Result<FirmwareOutcome> {
        val started = TimeSource.Monotonic.markNow()
        fun fail(phase: String, error: Throwable): Result<FirmwareOutcome> {
            logger.e(TAG, "[$deviceId] Firmware update FAILED at $phase after ${started.elapsedNow()}: ${error.message}", error)
            return Result.failure(error)
        }
        logger.i(TAG, "[$deviceId] === Firmware update START: $firmwarePath")

        onStep(UpdateStep.Checking)
        logger.i(TAG, "[$deviceId] [1/3] Checking the transfer app supports the firmware command")
        val smartNav = installs.installedApp(deviceId, AppUpdateTarget.SMARTNAV_PACKAGE).getOrElse { return fail("check", it) }
        logger.i(TAG, "[$deviceId] SmartNav on the device: " + if (smartNav.installed) "${smartNav.versionName} (${smartNav.versionCode})" else "not installed")

        onStep(UpdateStep.Uploading(0, 0))
        val remote = RemotePath.join(AppUpdateTarget.INBOX, AppUpdateTarget.FIRMWARE_NAME)
        logger.i(TAG, "[$deviceId] [2/3] Uploading firmware to $remote")
        val upload = UploadProgressLog(logger, TAG, deviceId)
        val uploadStarted = TimeSource.Monotonic.markNow()
        transfers.execute(deviceId, TransferRequest.SendFile(firmwarePath, AppUpdateTarget.INBOX, AppUpdateTarget.FIRMWARE_NAME)) { progress ->
            upload.onProgress(progress.transferredBytes, progress.totalBytes)
            onStep(UpdateStep.Uploading(progress.transferredBytes, progress.totalBytes))
        }.getOrElse { return fail("upload", it) }
        logger.i(TAG, "[$deviceId] Upload done in ${uploadStarted.elapsedNow()}")

        onStep(UpdateStep.Installing)
        logger.i(TAG, "[$deviceId] [3/3] Asking the device to flash the receiver (can take several minutes)")
        val flashStarted = TimeSource.Monotonic.markNow()
        val outcome = firmware.updateFirmware(deviceId, remote) { progress ->
            onStep(UpdateStep.Flashing(progress.percent, FlashStage.Firmware(progress.step)))
        }.getOrElse { return fail("flash", it) }
        val result = when {
            outcome.updated -> "UPDATED"
            outcome.rejected -> "REJECTED"
            else -> "FAILED"
        }
        val summary = "[$deviceId] === Firmware update END: $result (flash ${flashStarted.elapsedNow()}, total ${started.elapsedNow()}), " +
            "version '${outcome.firmwareVersion}': ${outcome.message}"
        return if (outcome.updated) {
            logger.i(TAG, summary)
            remoteFiles.deleteUpdateFiles(deviceId, listOf(remote), logger, TAG)
            Result.success(outcome)
        } else {
            logger.w(TAG, summary)
            Result.failure(HostError.InvalidInput(outcome.message))
        }
    }

    private companion object {
        const val TAG = "FirmwareOnTheGo"
    }
}
