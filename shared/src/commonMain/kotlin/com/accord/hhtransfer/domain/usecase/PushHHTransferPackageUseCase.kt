package com.accord.hhtransfer.domain.usecase

import com.accord.hhtransfer.domain.logging.AppLogger
import com.accord.hhtransfer.domain.logging.NoOpLogger
import com.accord.hhtransfer.domain.logging.UploadProgressLog
import com.accord.hhtransfer.domain.model.AppUpdateTarget
import com.accord.hhtransfer.domain.model.RemotePath
import com.accord.hhtransfer.domain.model.TransferRequest
import com.accord.hhtransfer.domain.repository.FileTransferRepository

/**
 * Push package for the HHTransfer app: the APK is only copied to [AppUpdateTarget.INBOX]
 * on the device as [AppUpdateTarget.HHTRANSFER_APK_NAME], the name the app's self-updater picks first
 * (an earlier push there is replaced). Nothing is installed
 * and HHTransfer keeps running; someone installs it on the device with a tap later.
 *
 * Returns the path the APK now has on the device.
 */
class PushHHTransferPackageUseCase(
    private val transfers: FileTransferRepository,
    private val logger: AppLogger = NoOpLogger,
) {
    suspend operator fun invoke(
        deviceId: String,
        apkPath: String,
        onProgress: (sentBytes: Long, totalBytes: Long) -> Unit = { _, _ -> },
    ): Result<String> {
        val remote = RemotePath.join(AppUpdateTarget.INBOX, AppUpdateTarget.HHTRANSFER_APK_NAME)
        logger.i(TAG, "[$deviceId] Pushing HHTransfer APK $apkPath to $remote")
        val upload = UploadProgressLog(logger, TAG, deviceId)
        return transfers.execute(deviceId, TransferRequest.SendFile(apkPath, AppUpdateTarget.INBOX, AppUpdateTarget.HHTRANSFER_APK_NAME)) { progress ->
            upload.onProgress(progress.transferredBytes, progress.totalBytes)
            onProgress(progress.transferredBytes, progress.totalBytes)
        }.map { remote }
            .onSuccess { logger.i(TAG, "[$deviceId] HHTransfer APK pushed to $remote") }
            .onFailure { logger.e(TAG, "[$deviceId] HHTransfer APK push FAILED: ${it.message}", it) }
    }

    private companion object {
        const val TAG = "PushHHTransfer"
    }
}
