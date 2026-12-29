package com.accord.hhtransfer.domain.usecase

import com.accord.hhtransfer.domain.model.FlashStage
import com.accord.hhtransfer.domain.model.ValidationProblem
import com.accord.hhtransfer.domain.logging.AppLogger
import com.accord.hhtransfer.domain.logging.NoOpLogger
import com.accord.hhtransfer.domain.logging.UploadProgressLog
import com.accord.hhtransfer.domain.model.HostError
import com.accord.hhtransfer.domain.model.OsUpdateOutcome
import com.accord.hhtransfer.domain.model.OsUpdateTarget
import com.accord.hhtransfer.domain.model.RemotePath
import com.accord.hhtransfer.domain.model.TransferRequest
import com.accord.hhtransfer.domain.model.UpdateStep
import com.accord.hhtransfer.domain.repository.FileTransferRepository
import com.accord.hhtransfer.domain.repository.OsUpdateRepository
import com.accord.hhtransfer.domain.repository.RemoteFileRepository
import kotlin.time.TimeSource

/**
 * "OS Update on the Go": an A/B OTA (payload.bin + payload_properties.txt) put on a device and applied
 * by the HHTransfer app through Android's update_engine, the way SmartNav's OsUpdateManager
 * does it, with no taps on the device. update_engine writes the new OS to the spare slot while the
 * device keeps working; the device runs it after a restart, which this does too when [restartWhenDone].
 *
 * The device is checked first: an update is only sent when the transfer app can reach update_engine,
 * since the payload is usually a gigabyte or more.
 *
 * Once update_engine has applied the update, payload.bin and payload_properties.txt are deleted from
 * the device, before any restart: the new OS is already in the spare slot, so they are no longer
 * needed, and leaving them would make SmartNav offer the same update again.
 */
class UpdateOsOnTheGoUseCase(
    private val transfers: FileTransferRepository,
    private val os: OsUpdateRepository,
    private val remoteFiles: RemoteFileRepository,
    private val logger: AppLogger = NoOpLogger,
) {
    /** [payloadPath] is payload.bin on this computer; payload_properties.txt must be next to it. */
    suspend operator fun invoke(
        deviceId: String,
        payloadPath: String,
        restartWhenDone: Boolean,
        onStep: (UpdateStep) -> Unit = {},
    ): Result<OsUpdateOutcome> {
        val started = TimeSource.Monotonic.markNow()
        fun fail(phase: String, error: Throwable): Result<OsUpdateOutcome> {
            logger.e(TAG, "[$deviceId] OS update FAILED at $phase after ${started.elapsedNow()}: ${error.message}", error)
            return Result.failure(error)
        }
        // payload_properties.txt sits next to payload.bin; keep whichever separator the path uses (Windows or not).
        val cut = maxOf(payloadPath.lastIndexOf('/'), payloadPath.lastIndexOf('\\'))
        val propertiesPath = if (cut < 0) OsUpdateTarget.PROPERTIES else payloadPath.substring(0, cut + 1) + OsUpdateTarget.PROPERTIES
        logger.i(TAG, "[$deviceId] === OS update START: $payloadPath (restart when done: $restartWhenDone)")

        onStep(UpdateStep.Checking)
        val check = os.check(deviceId).getOrElse { return fail("check", it) }
        logger.i(TAG, "[$deviceId] [1/4] OS ${check.osVersion}; update_engine reachable=${check.reachable}, pending restart=${check.pendingRestart}")
        if (!check.reachable) return fail("check", HostError.InvalidInput(check.message))
        if (check.pendingRestart) {
            return fail("check", HostError.Invalid(ValidationProblem.OsUpdatePendingRestart))
        }

        // Properties first: small, and it makes a missing payload_properties.txt show up before the big upload.
        onStep(UpdateStep.Uploading(0, 0))
        logger.i(TAG, "[$deviceId] [2/4] Sending $propertiesPath and $payloadPath to ${OsUpdateTarget.DIRECTORY}")
        transfers.execute(deviceId, TransferRequest.SendFile(propertiesPath, OsUpdateTarget.DIRECTORY, OsUpdateTarget.PROPERTIES)) {}
            .getOrElse { return fail("send properties", it) }
        val upload = UploadProgressLog(logger, TAG, deviceId)
        transfers.execute(deviceId, TransferRequest.SendFile(payloadPath, OsUpdateTarget.DIRECTORY, OsUpdateTarget.PAYLOAD)) { progress ->
            upload.onProgress(progress.transferredBytes, progress.totalBytes)
            onStep(UpdateStep.Uploading(progress.transferredBytes, progress.totalBytes))
        }.getOrElse { return fail("send payload", it) }

        onStep(UpdateStep.Flashing(0, FlashStage.OsStarting))
        logger.i(TAG, "[$deviceId] [3/4] Applying with update_engine")
        val outcome = os.apply(deviceId, OsUpdateTarget.DIRECTORY) { progress -> onStep(UpdateStep.Flashing(progress.percent, FlashStage.Device(progress.label))) }
            .getOrElse { return fail("apply", it) }
            .copy(osVersionBefore = check.osVersion)
        if (!outcome.applied) return fail("apply", HostError.InvalidInput(outcome.message))

        // Applied: clear the OTA files now, while the device is still connected (it may be restarted next).
        remoteFiles.deleteUpdateFiles(
            deviceId,
            listOf(
                RemotePath.join(OsUpdateTarget.DIRECTORY, OsUpdateTarget.PAYLOAD),
                RemotePath.join(OsUpdateTarget.DIRECTORY, OsUpdateTarget.PROPERTIES),
            ),
            logger,
            TAG,
        )

        if (!restartWhenDone) {
            logger.i(TAG, "[$deviceId] === OS update END in ${started.elapsedNow()}: applied; restart left to the user")
            return Result.success(outcome)
        }
        onStep(UpdateStep.Flashing(100, FlashStage.OsRestarting))
        logger.i(TAG, "[$deviceId] [4/4] Restarting the device")
        os.restart(deviceId).getOrElse { return fail("restart", it) }
        logger.i(TAG, "[$deviceId] === OS update END in ${started.elapsedNow()}: applied, device restarting")
        return Result.success(outcome.copy(restarted = true))
    }

    private companion object {
        const val TAG = "OsUpdateOnTheGo"
    }
}
