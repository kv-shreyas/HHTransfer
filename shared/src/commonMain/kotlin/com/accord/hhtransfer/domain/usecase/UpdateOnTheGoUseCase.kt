package com.accord.hhtransfer.domain.usecase

import com.accord.hhtransfer.domain.logging.AppLogger
import com.accord.hhtransfer.domain.logging.NoOpLogger
import com.accord.hhtransfer.domain.logging.UploadProgressLog
import com.accord.hhtransfer.domain.model.AppUpdateTarget
import com.accord.hhtransfer.domain.model.HostError
import com.accord.hhtransfer.domain.model.InstallOutcome
import com.accord.hhtransfer.domain.model.InstallResult
import com.accord.hhtransfer.domain.model.RemotePath
import com.accord.hhtransfer.domain.model.TransferRequest
import com.accord.hhtransfer.domain.model.UpdateStep
import com.accord.hhtransfer.domain.repository.AppInstallRepository
import com.accord.hhtransfer.domain.repository.FileTransferRepository
import com.accord.hhtransfer.domain.repository.RemoteFileRepository
import kotlin.time.TimeSource

/**
 * "Update on the Go": puts a SmartNav APK on a phone and has the SecureQT transfer app install it,
 * with nobody touching the phone. SmartNav itself takes no part, so it needs no changes.
 *
 * The transfer app is asked about SmartNav first: an older transfer app doesn't know the command
 * and never answers, and that is better found out before a 100 MB upload.
 *
 * Once SmartNav is installed, the uploaded APK is deleted from the phone so the inbox is left clean.
 */
class UpdateOnTheGoUseCase(
    private val transfers: FileTransferRepository,
    private val installs: AppInstallRepository,
    private val remoteFiles: RemoteFileRepository,
    private val logger: AppLogger = NoOpLogger,
) {
    suspend operator fun invoke(
        deviceId: String,
        apkPath: String,
        packageName: String = AppUpdateTarget.SMARTNAV_PACKAGE,
        onStep: (UpdateStep) -> Unit = {},
    ): Result<InstallOutcome> {
        val started = TimeSource.Monotonic.markNow()
        fun fail(phase: String, error: Throwable): Result<InstallOutcome> {
            logger.e(TAG, "[$deviceId] App update FAILED at $phase after ${started.elapsedNow()}: ${error.message}", error)
            return Result.failure(error)
        }
        logger.i(TAG, "[$deviceId] === App update START: $apkPath -> $packageName")

        onStep(UpdateStep.Checking)
        logger.i(TAG, "[$deviceId] [1/3] Checking the transfer app supports install and what $packageName is installed")
        val before = installs.installedApp(deviceId, packageName).getOrElse { return fail("check", it) }
        logger.i(TAG, "[$deviceId] Installed before: " + if (before.installed) "${before.versionName} (${before.versionCode})" else "not installed")

        onStep(UpdateStep.Uploading(0, 0))
        val remote = RemotePath.join(AppUpdateTarget.INBOX, AppUpdateTarget.APK_NAME)
        logger.i(TAG, "[$deviceId] [2/3] Uploading APK to $remote")
        val upload = UploadProgressLog(logger, TAG, deviceId)
        val uploadStarted = TimeSource.Monotonic.markNow()
        transfers.execute(deviceId, TransferRequest.SendFile(apkPath, AppUpdateTarget.INBOX, AppUpdateTarget.APK_NAME)) { progress ->
            upload.onProgress(progress.transferredBytes, progress.totalBytes)
            onStep(UpdateStep.Uploading(progress.transferredBytes, progress.totalBytes))
        }.getOrElse { return fail("upload", it) }
        logger.i(TAG, "[$deviceId] Upload done in ${uploadStarted.elapsedNow()}")

        onStep(UpdateStep.Installing)
        logger.i(TAG, "[$deviceId] [3/3] Asking the phone to install $remote")
        val installStarted = TimeSource.Monotonic.markNow()
        val outcome = installs.install(deviceId, remote, packageName).getOrElse { return fail("install", it) }
        val summary = "[$deviceId] === App update END: ${outcome.result} (install ${installStarted.elapsedNow()}, total ${started.elapsedNow()}); " +
            "${before.versionName.ifEmpty { "-" }} -> ${outcome.app.versionName.ifEmpty { "-" }} (${outcome.app.versionCode}): ${outcome.message}"
        return if (outcome.result == InstallResult.Installed) {
            logger.i(TAG, summary)
            remoteFiles.deleteUpdateFiles(deviceId, listOf(remote), logger, TAG)
            Result.success(outcome)
        } else {
            logger.w(TAG, summary)
            Result.failure(HostError.InvalidInput(outcome.message))
        }
    }

    private companion object {
        const val TAG = "UpdateOnTheGo"
    }
}
