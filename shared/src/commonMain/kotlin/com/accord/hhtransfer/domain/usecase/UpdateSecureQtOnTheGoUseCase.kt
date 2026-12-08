package com.accord.hhtransfer.domain.usecase

import com.accord.hhtransfer.domain.logging.AppLogger
import com.accord.hhtransfer.domain.logging.NoOpLogger
import com.accord.hhtransfer.domain.logging.UploadProgressLog
import com.accord.hhtransfer.domain.model.AppUpdateTarget
import com.accord.hhtransfer.domain.model.HostError
import com.accord.hhtransfer.domain.model.InstallResult
import com.accord.hhtransfer.domain.model.InstalledApp
import com.accord.hhtransfer.domain.model.RemotePath
import com.accord.hhtransfer.domain.model.SelfUpdateOutcome
import com.accord.hhtransfer.domain.model.TransferRequest
import com.accord.hhtransfer.domain.model.UpdateStep
import com.accord.hhtransfer.domain.repository.AppInstallRepository
import com.accord.hhtransfer.domain.repository.ConnectionRepository
import com.accord.hhtransfer.domain.repository.FileTransferRepository
import com.accord.hhtransfer.domain.repository.RemoteFileRepository
import kotlin.time.TimeSource
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration.Companion.milliseconds

/**
 * "Update on the Go" for the HHTransfer app itself: the APK is sent to the phone and the app
 * installs its own update, with no taps on the phone.
 *
 * Unlike updating SmartNav, the app doing the install is the one being replaced. Android stops it
 * as soon as the install commits, so no "installed" reply can come. A current HHTransfer says
 * "restarting" (with the version it is installing) just before it commits, and reconnecting starts at
 * once. An older one goes quiet instead, and is taken to be restarting after [Timing.replyWaitMs].
 * Any other reply means the phone refused before installing (wrong package, older version, another
 * signing key, or no silent-install permission), and the app is still the old one.
 *
 * The phone is then reconnected on the same bus and port until the restarted app answers, and its
 * version is read: it must be the version announced, or, when none was, a different one from before.
 * If it never answers, the app was most likely replaced but not restarted; opening HHTransfer on the
 * phone, or plugging the cable in again, brings it back.
 *
 * Once the new version is confirmed, the uploaded APK is deleted from the phone.
 */
class UpdateSecureQtOnTheGoUseCase(
    private val transfers: FileTransferRepository,
    private val installs: AppInstallRepository,
    private val connections: ConnectionRepository,
    private val remoteFiles: RemoteFileRepository,
    private val logger: AppLogger = NoOpLogger,
    private val timing: Timing = Timing(),
) {
    /** How long to wait at each stage; tests shorten them. */
    data class Timing(
        /**
         * For a HHTransfer too old to say "restarting": a refusal comes back in a second or two, and a
         * real install stops the app within seconds, so silence this long means it is restarting.
         */
        val replyWaitMs: Long = 45_000,
        /** Time for Android to finish replacing the app and for it to start again. */
        val reconnectWaitMs: Long = 180_000,
        val reconnectIntervalMs: Long = 3_000,
        val pause: suspend (Long) -> Unit = { delay(it.milliseconds) },
    )

    suspend operator fun invoke(
        deviceId: String,
        apkPath: String,
        onStep: (UpdateStep) -> Unit = {},
    ): Result<SelfUpdateOutcome> {
        val started = TimeSource.Monotonic.markNow()
        val packageName = AppUpdateTarget.SECUREQT_PACKAGE
        fun fail(phase: String, error: Throwable): Result<SelfUpdateOutcome> {
            logger.e(TAG, "[$deviceId] HHTransfer update FAILED at $phase after ${started.elapsedNow()}: ${error.message}", error)
            return Result.failure(error)
        }
        logger.i(TAG, "[$deviceId] === HHTransfer update START: $apkPath")

        onStep(UpdateStep.Checking)
        val before = installs.installedApp(deviceId, packageName).getOrElse { return fail("check", it) }
        logger.i(TAG, "[$deviceId] [1/4] Installed now: ${before.versionName} (${before.versionCode})")

        onStep(UpdateStep.Uploading(0, 0))
        val remote = RemotePath.join(AppUpdateTarget.INBOX, AppUpdateTarget.SECUREQT_APK_NAME)
        logger.i(TAG, "[$deviceId] [2/4] Uploading to $remote")
        val upload = UploadProgressLog(logger, TAG, deviceId)
        transfers.execute(deviceId, TransferRequest.SendFile(apkPath, AppUpdateTarget.INBOX, AppUpdateTarget.SECUREQT_APK_NAME)) { progress ->
            upload.onProgress(progress.transferredBytes, progress.totalBytes)
            onStep(UpdateStep.Uploading(progress.transferredBytes, progress.totalBytes))
        }.getOrElse { return fail("upload", it) }

        onStep(UpdateStep.Installing)
        logger.i(TAG, "[$deviceId] [3/4] Asking the phone to install it; the app stops as Android replaces it")
        val reply = withTimeoutOrNull(timing.replyWaitMs.milliseconds) { installs.install(deviceId, remote, packageName) }
        val outcome = reply?.getOrNull()
        // The version the phone said it is installing, when it said so.
        val target: InstalledApp? = when {
            outcome != null && outcome.result == InstallResult.Installed -> {
                // The app answered after installing, so it wasn't stopped: nothing to wait for.
                logger.i(TAG, "[$deviceId] === HHTransfer update END: installed without a restart, now ${outcome.app.versionName}")
                remoteFiles.deleteUpdateFiles(deviceId, listOf(remote), logger, TAG)
                return Result.success(SelfUpdateOutcome(before, outcome.app))
            }
            outcome != null && outcome.result == InstallResult.Restarting -> {
                logger.i(TAG, "[$deviceId] Phone is restarting into ${outcome.app.versionName} (${outcome.app.versionCode})")
                outcome.app
            }
            outcome != null -> return fail("install", HostError.InvalidInput(outcome.message))
            else -> {
                logger.i(
                    TAG,
                    "[$deviceId] No reply (${reply?.exceptionOrNull()?.message ?: "none in ${timing.replyWaitMs / 1000} s"}): " +
                        "an older HHTransfer that doesn't announce its restart; taking it to be restarting",
                )
                null
            }
        }

        onStep(UpdateStep.Reconnecting)
        logger.i(TAG, "[$deviceId] [4/4] Waiting up to ${timing.reconnectWaitMs / 1000} s for the updated app to reconnect")
        val after = reconnect(deviceId) ?: return fail(
            "reconnect",
            HostError.InvalidInput(
                "The update was sent and HHTransfer was told to install it, but it hasn't reconnected. " +
                    "Open HHTransfer on the phone, or plug the cable in again, then check the version.",
            ),
        )
        val installed = if (target != null) after.versionCode == target.versionCode else after.versionCode != before.versionCode || after.versionName != before.versionName
        if (!installed) {
            val expected = target?.let { " instead of ${it.versionName} (${it.versionCode})" }.orEmpty()
            return fail(
                "verify",
                HostError.InvalidInput(
                    "HHTransfer came back as ${after.versionName} (${after.versionCode})$expected, so the update wasn't installed. " +
                        "The phone's own log (usb_transfer_debug.log in Downloads) says why.",
                ),
            )
        }
        logger.i(TAG, "[$deviceId] === HHTransfer update END in ${started.elapsedNow()}: ${before.versionName} -> ${after.versionName} (${after.versionCode})")
        remoteFiles.deleteUpdateFiles(deviceId, listOf(remote), logger, TAG)
        return Result.success(SelfUpdateOutcome(before, after))
    }

    /**
     * Drops the stale link, then connects again until the restarted app answers a version check,
     * or the wait runs out. Returns what is installed once it answers.
     */
    private suspend fun reconnect(deviceId: String): InstalledApp? {
        var waited = 0L
        var dropped = false
        while (waited < timing.reconnectWaitMs) {
            timing.pause(timing.reconnectIntervalMs)
            waited += timing.reconnectIntervalMs
            // Only after a pause: the phone may still be finishing the install it just announced.
            if (!dropped) {
                connections.disconnect(deviceId)
                dropped = true
            }
            val device = connections.devices.value.firstOrNull { it.id == deviceId } ?: continue
            if (!device.isConnected) {
                connections.connect(deviceId)
                if (connections.devices.value.none { it.id == deviceId && it.isConnected }) continue
            }
            installs.installedApp(deviceId, AppUpdateTarget.SECUREQT_PACKAGE).getOrNull()?.let { return it }
        }
        return null
    }

    private companion object {
        const val TAG = "SecureQtUpdate"
    }
}
