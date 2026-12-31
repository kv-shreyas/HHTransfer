package com.accord.hhtransfer.client.data.firmware

import com.accord.hhtransfer.client.data.battery.LatestBatteryData
import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.os.PowerManager
import com.accord.hhtransfer.client.data.logging.UsbLogger
import com.accord.hhtransfer.client.data.firmware.engine.FirmwareFileStore
import com.accord.hhtransfer.client.data.firmware.engine.FirmwareImageRepository
import com.accord.hhtransfer.client.data.firmware.engine.FirmwareReceiverController
import com.accord.hhtransfer.client.data.firmware.engine.IFirmwareUpgradeManager
import com.accord.hhtransfer.client.domain.model.firmware.FirmwareUpgradeStep
import com.accord.hhtransfer.client.data.firmware.parsing.FirmwareUpgradeParser
import com.accord.hhtransfer.client.data.firmware.receiver.ReceiverDataChannel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import com.accord.hhtransfer.client.domain.constants.Constants
import com.accord.hhtransfer.client.domain.model.firmware.FirmwareRunResult
import com.accord.hhtransfer.client.domain.repo.ReceiverFirmwareUpdater

/**
 * Updates the GNSS receiver's firmware the way SmartNav_V3's FirmwareUpgradeService does, without
 * SmartNav: the SWUG/factory-load protocol is SmartNav's own code (ported verbatim), driven here.
 *
 * Same as SmartNav: battery at least 10 %, the file validated first, the receiver in maintenance
 * mode on L5 while the manager runs, and receiver output fed to the parser as it arrives.
 * Different: SmartNav is stopped for the duration, because it otherwise keeps writing its own
 * commands to the same receiver, and is opened again afterwards so it re-registers with it.
 */
@Singleton
class FirmwareUpdateRunner @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val channel: ReceiverDataChannel,
    private val manager: IFirmwareUpgradeManager,
    private val parser: FirmwareUpgradeParser,
    private val controller: FirmwareReceiverController,
    private val images: FirmwareImageRepository,
    private val files: FirmwareFileStore,
    private val latestBattery: LatestBatteryData,
    private val logger: UsbLogger,
) : ReceiverFirmwareUpdater {
    private val mutex = Mutex()

    override suspend fun run(firmwarePath: String, onProgress: (step: FirmwareUpgradeStep, percent: Int) -> Unit): FirmwareRunResult {
        if (mutex.isLocked) logger.w(TAG, "Another firmware update is running; waiting for it before $firmwarePath")
        return mutex.withLock {
            val started = System.currentTimeMillis()
            logger.i(TAG, "=== Firmware update START: $firmwarePath")
            val result = try {
                withContext(Dispatchers.IO) { runLocked(firmwarePath, onProgress) }
            } catch (error: Throwable) {
                logger.e(TAG, "Firmware update crashed after ${elapsed(started)}", error)
                throw error
            }
            val line = "=== Firmware update END: ${result.outcome} in ${elapsed(started)} (version '${result.firmwareVersion}'): ${result.message}"
            if (result.outcome == FirmwareRunResult.Outcome.UPDATED) logger.i(TAG, line) else logger.w(TAG, line)
            // Flashed, so the file is done with; kept after a failure, so the update can be tried again.
            if (result.outcome == FirmwareRunResult.Outcome.UPDATED) deleteFirmwareFile(firmwarePath)
            result
        }
    }

    private suspend fun runLocked(path: String, onProgress: (FirmwareUpgradeStep, Int) -> Unit): FirmwareRunResult {
        fun rejected(message: String) = FirmwareRunResult(FirmwareRunResult.Outcome.REJECTED, message)

        if (!channel.isAvailable) return rejected("This device has no SmartNav receiver service, so its firmware can't be updated.")
        val battery = latestBattery.percent()
        logger.i(TAG, "[1/6] Pre-checks: receiver service available, battery=${battery?.let { "$it%" } ?: "unknown"} (min $MIN_BATTERY_PERCENT%)")
        battery?.takeIf { it < MIN_BATTERY_PERCENT }?.let {
            return rejected("Battery is at $it%. SmartNav needs at least $MIN_BATTERY_PERCENT% to update the receiver firmware.")
        }
        logger.i(TAG, "[2/6] Validating firmware file ${path.substringAfterLast('/')} (${File(path).length()} bytes)")
        val firmware = images.validateFirmwareFile(path).getOrElse {
            logger.w(TAG, "Firmware file validation failed", it)
            return rejected("${path.substringAfterLast('/')} isn't a valid receiver firmware file (${it.message}).")
        }
        val version = firmware.metadata.let {
            "${it.firmwareMajorVersion.toInt() and 0xFF}.${it.firmwareMinorVersion.toInt() and 0xFF}.${it.firmwareMinorSubVersion.toInt() and 0xFF}"
        }
        logger.i(TAG, "Firmware file is valid: version $version")

        logger.i(TAG, "[3/6] Stopping SmartNav and taking a wake lock (${WAKE_LOCK_MILLIS / 60_000} min)")
        stopSmartNav()
        val wakeLock = (context.getSystemService(Context.POWER_SERVICE) as PowerManager)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "$TAG:firmware").apply { acquire(WAKE_LOCK_MILLIS) }
        return try {
            coroutineScope {
                logger.i(TAG, "[4/6] Registering receiver data callback")
                if (!channel.open()) return@coroutineScope FirmwareRunResult(FirmwareRunResult.Outcome.FAILED, "The receiver service refused this app's callback.", version)
                // SmartNav's PvtService does this: every receiver block goes to the firmware parser.
                var blocks = 0L
                var bytes = 0L
                val forwarding = launch {
                    channel.receiverData.filterNotNull().collect {
                        if (blocks++ == 0L) logger.d(TAG, "First receiver data block received (${it.size} bytes)")
                        bytes += it.size
                        parser.parseBinaryMessage(it)
                    }
                }
                try {
                    manager.resetUpgrade()
                    logger.i(TAG, "[5/6] Entering receiver maintenance mode (target L5=$MAINTENANCE_TARGET_L5) and starting upgrade")
                    controller.beginMaintenanceMode(MAINTENANCE_TARGET_L5)
                    manager.startUpgrade(path).getOrElse {
                        logger.e(TAG, "Firmware manager refused to start", it)
                        return@coroutineScope FirmwareRunResult(FirmwareRunResult.Outcome.FAILED, "The upgrade didn't start: ${it.message}", version)
                    }
                    var lastStep: FirmwareUpgradeStep? = null
                    var lastLoggedPercent = -PROGRESS_LOG_STEP
                    val stepStarted = System.currentTimeMillis()
                    var stepSince = stepStarted
                    val final = withTimeoutOrNull(OVERALL_TIMEOUT_MILLIS) {
                        manager.state.first { state ->
                            if (state.currentStep != lastStep) {
                                val now = System.currentTimeMillis()
                                logger.i(
                                    TAG,
                                    "Step ${lastStep ?: "-"} -> ${state.currentStep} (after ${elapsed(stepSince)}, total ${elapsed(stepStarted)}) " +
                                        "progress=${state.progress}% firmware=${state.firmwareProgress ?: "-"}%" + (state.error?.let { " error=$it" } ?: ""),
                                )
                                lastStep = state.currentStep
                                stepSince = now
                                lastLoggedPercent = state.progress
                            } else if (state.progress >= lastLoggedPercent + PROGRESS_LOG_STEP) {
                                logger.d(TAG, "Progress ${state.currentStep}: ${state.progress}% (receiver blocks=$blocks, bytes=$bytes)")
                                lastLoggedPercent = state.progress
                            }
                            onProgress(state.currentStep, state.progress)
                            state.currentStep == FirmwareUpgradeStep.SUCCESS || state.currentStep == FirmwareUpgradeStep.FAILED
                        }
                    }
                    logger.i(TAG, "[6/6] Upgrade loop ended: step=${final?.currentStep ?: "TIMEOUT"}, receiver blocks=$blocks, bytes=$bytes")
                    when (final?.currentStep) {
                        FirmwareUpgradeStep.SUCCESS -> FirmwareRunResult(FirmwareRunResult.Outcome.UPDATED, "Receiver firmware updated to $version.", version)
                        FirmwareUpgradeStep.FAILED -> FirmwareRunResult(FirmwareRunResult.Outcome.FAILED, "The receiver firmware update failed: ${final.error ?: "no reason given"}.", version)
                        else -> {
                            logger.e(TAG, "No SUCCESS/FAILED within ${OVERALL_TIMEOUT_MILLIS / 60_000} min (last step $lastStep); stopping the manager")
                            manager.stopUpgrade()
                            FirmwareRunResult(FirmwareRunResult.Outcome.FAILED, "The receiver firmware update didn't finish within ${OVERALL_TIMEOUT_MILLIS / 60_000} minutes.", version)
                        }
                    }
                } finally {
                    logger.i(TAG, "Cleanup: leaving maintenance mode, unregistering receiver callback")
                    controller.endMaintenanceMode()
                    forwarding.cancel()
                    channel.close()
                }
            }
        } finally {
            if (wakeLock.isHeld) wakeLock.release()
            logger.d(TAG, "Wake lock released")
            restartSmartNav()
        }
    }

    private suspend fun deleteFirmwareFile(path: String) {
        files.deleteFirmwareFile(path)
            .onSuccess { logger.i(TAG, "Firmware file removed after the update: $path") }
            // A file left behind must not turn a finished update into a failure.
            .onFailure { logger.w(TAG, "Couldn't remove the firmware file $path after the update", it) }
    }

    /** ActivityManager.forceStopPackage is hidden; FORCE_STOP_PACKAGES comes with the platform signature. */
    private suspend fun stopSmartNav() {
        val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        runCatching {
            ActivityManager::class.java.getMethod("forceStopPackage", String::class.java).invoke(activityManager, SMARTNAV_PACKAGE)
            logger.i(TAG, "Stopped SmartNav ($SMARTNAV_PACKAGE) for the firmware update")
        }.onFailure { logger.w(TAG, "Couldn't stop SmartNav; updating alongside it", it) }
        // Let the receiver service drop SmartNav's callback before taking over.
        delay(SETTLE_MILLIS)
    }

    private fun restartSmartNav() {
        runCatching {
            val launch = context.packageManager.getLaunchIntentForPackage(SMARTNAV_PACKAGE)
            if (launch == null) {
                logger.w(TAG, "SmartNav has no launch intent; not reopening it")
                return
            }
            context.startActivity(launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            logger.i(TAG, "Reopened SmartNav after the firmware update")
        }.onFailure { logger.w(TAG, "Couldn't reopen SmartNav", it) }
    }

    private fun elapsed(since: Long): String = "%.1f s".format((System.currentTimeMillis() - since) / 1000.0)

    private companion object {
        const val TAG = "FirmwareUpdateRunner"

        /** Log progress within a step every this many percent, so the log shows movement without flooding. */
        const val PROGRESS_LOG_STEP = 10
        const val SMARTNAV_PACKAGE = Constants.SmartNav.PACKAGE

        /** SmartNav_V3 Constants.FileConstants.MIN_BATTERY_PERCENTAGE. */
        const val MIN_BATTERY_PERCENT = 10

        /** SmartNav's FirmwareUpgradeService: beginMaintenanceMode(1), the L5 receiver. */
        const val MAINTENANCE_TARGET_L5 = 1

        /** The manager stops itself after 3 minutes; this only guards against it never answering. */
        const val OVERALL_TIMEOUT_MILLIS = 4 * 60_000L
        const val WAKE_LOCK_MILLIS = 6 * 60_000L
        const val SETTLE_MILLIS = 1_000L
    }
}
