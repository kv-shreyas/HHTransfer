package com.accord.hhtransfer.client.osupdate

import android.content.Context
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.PowerManager
import android.os.StatFs
import com.accord.hhtransfer.client.data.logging.UsbLogger
import com.accord.hhtransfer.client.data.update.UpdateProgressReporter
import com.accord.hhtransfer.client.data.usb.storage.AndroidFilePathResolver
import com.accord.hhtransfer.client.data.usb.protocol.OsUpdatePhase
import com.accord.hhtransfer.client.data.usb.protocol.OsUpdateResult
import com.accord.hhtransfer.client.data.usb.protocol.OsUpdateStart
import com.accord.hhtransfer.client.data.usb.protocol.OsUpdateStartReply
import com.accord.hhtransfer.client.data.usb.protocol.OsUpdateStatus
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import com.accord.hhtransfer.client.R

/**
 * "OS Update on the Go": SmartNav_V3's OsUpdateManager, run by this app for the host.
 *
 * Same as SmartNav: payload.bin and payload_properties.txt in the update folder (/sdcard/updateOs),
 * battery at least 10 %, at least 5 GB free, then update_engine applies the payload to the inactive
 * slot while the device keeps running. Different: started and followed by the host over USB
 * ([start] answers at once; [status] is polled), shown on the device as a silent notification and
 * snackbar, and the restart into the new OS is left to the host ([reboot]).
 */
@Singleton
class OsUpdateJob @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val engine: OsUpdateEngineClient,
    private val progress: UpdateProgressReporter,
    private val logger: UsbLogger,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var running: Job? = null

    @Volatile
    private var current = OsUpdateStatus(OsUpdatePhase.IDLE)

    /** The update as the host sees it, with whether update_engine is reachable and the OS now running. */
    fun status(): OsUpdateStatus {
        val reason = if (current.phase == OsUpdatePhase.RUNNING) null else engine.unavailableReason()
        val base = if (reason != null && current.phase == OsUpdatePhase.IDLE) current.copy(message = reason) else current
        // An update applied earlier (by SmartNav, or before a disconnect) still waits for a restart.
        val pending = current.phase == OsUpdatePhase.IDLE && engine.state.value.status == EngineState.STATUS_UPDATED_NEED_REBOOT
        val shown = if (pending) base.copy(phase = OsUpdatePhase.FINISHED, result = OsUpdateResult.APPLIED, percent = 100, step = OsUpdateEngineClient.statusText(6)) else base
        return shown.copy(engineAvailable = reason == null, osVersion = Build.DISPLAY.orEmpty())
    }

    @Synchronized
    fun start(directory: String): OsUpdateStartReply {
        if (current.phase == OsUpdatePhase.RUNNING) return OsUpdateStartReply(OsUpdateStart.BUSY, "An OS update is already running on this device.")
        val folder = AndroidFilePathResolver.resolve(directory)
        val payload = File(folder, PAYLOAD)
        val properties = File(folder, PROPERTIES)
        logger.i(TAG, "Start OS update from ${folder.path}: payload=${payload.length()} bytes, properties=${properties.exists()}")

        fun reject(message: String): OsUpdateStartReply {
            logger.w(TAG, "OS update refused: $message")
            return OsUpdateStartReply(OsUpdateStart.REJECTED, message)
        }
        if (!payload.isFile || !payload.canRead()) return reject("$PAYLOAD isn't in ${folder.path} on the device.")
        if (!properties.isFile) return reject("$PROPERTIES isn't in ${folder.path} on the device.")
        val headers = runCatching { properties.readLines().map { it.trim() }.filter { it.isNotEmpty() } }.getOrNull()
        if (headers.isNullOrEmpty()) return reject("$PROPERTIES is empty or can't be read.")
        batteryPercent()?.takeIf { it < MIN_BATTERY_PERCENT }?.let { return reject("Battery is at $it%. An OS update needs at least $MIN_BATTERY_PERCENT%.") }
        val freeGb = freeStorageGb()
        if (freeGb < MIN_FREE_STORAGE_GB) return reject("Only ${"%.1f".format(freeGb)} GB is free. An OS update needs at least $MIN_FREE_STORAGE_GB GB.")
        engine.unavailableReason()?.let { return reject(it) }
        if (engine.state.value.status == EngineState.STATUS_UPDATED_NEED_REBOOT) {
            return reject("An OS update is already applied and waiting for a restart. Restart the device first.")
        }

        current = OsUpdateStatus(OsUpdatePhase.RUNNING, step = "Starting", osVersion = Build.DISPLAY.orEmpty())
        progress.started(progress.text(R.string.update_os_title), progress.text(R.string.update_os_starting), 0)
        engine.apply(payload.absolutePath, headers)?.let { reason ->
            finish(OsUpdateResult.FAILED, reason, errorCode = -1)
            return reject(reason)
        }
        running = scope.launch { follow() }
        return OsUpdateStartReply(OsUpdateStart.STARTED, "OS update started.")
    }

    /** Mirrors update_engine's progress into [current] and the notification until it finishes. */
    private suspend fun follow() {
        engine.state.first { state ->
            val code = state.completedWith
            if (code == null) {
                val percent = overallPercent(state)
                val step = OsUpdateEngineClient.statusText(state.status)
                current = current.copy(engineStatus = state.status, percent = percent, step = step)
                progress.progress(percent, "$step… Keep the device connected and charged.")
                false
            } else {
                if (code == 0) {
                    finish(OsUpdateResult.APPLIED, "OS update applied. Restart the device to finish.", 0)
                } else {
                    finish(OsUpdateResult.FAILED, OsUpdateEngineClient.errorText(code), code)
                }
                true
            }
        }
    }

    private fun finish(result: OsUpdateResult, message: String, errorCode: Int) {
        logger.i(TAG, "OS update finished: $result ($errorCode) $message")
        current = current.copy(
            phase = OsUpdatePhase.FINISHED,
            result = result,
            errorCode = errorCode,
            percent = if (result == OsUpdateResult.APPLIED) 100 else current.percent,
            step = if (result == OsUpdateResult.APPLIED) OsUpdateEngineClient.statusText(6) else "Failed",
            message = message,
        )
        if (result == OsUpdateResult.APPLIED) progress.finished(progress.text(R.string.update_os_applied), message) else progress.failed(progress.text(R.string.update_os_failed), message)
    }

    /** Answers the host first, then restarts the device into the new OS. */
    fun reboot(): String? {
        val power = context.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return "The device can't be restarted from here."
        logger.i(TAG, "Restarting the device at the host's request")
        progress.started(progress.text(R.string.update_os_restarting), progress.text(R.string.update_os_restarting_detail))
        scope.launch {
            delay(REBOOT_DELAY_MS)
            try {
                power.reboot(null)
            } catch (error: Exception) {
                logger.e(TAG, "Restart failed", error)
                progress.failed(progress.text(R.string.update_os_restart_failed), error.message ?: progress.text(R.string.update_os_restart_by_hand))
            }
        }
        return null
    }

    /** Writing is most of the work; verifying and finalizing (post-install) take the rest. */
    private fun overallPercent(state: EngineState): Int {
        val p = state.progress.coerceIn(0f, 1f)
        return when (state.status) {
            EngineState.STATUS_DOWNLOADING -> (p * 85).toInt()
            EngineState.STATUS_VERIFYING -> 85 + (p * 5).toInt()
            EngineState.STATUS_FINALIZING -> 90 + (p * 10).toInt()
            EngineState.STATUS_UPDATED_NEED_REBOOT -> 100
            else -> current.percent
        }.coerceIn(0, 100)
    }

    private fun batteryPercent(): Int? =
        (context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager)?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)?.takeIf { it in 0..100 }

    private fun freeStorageGb(): Double =
        runCatching { StatFs(Environment.getExternalStorageDirectory().path).availableBytes / 1_073_741_824.0 }.getOrDefault(Double.MAX_VALUE)

    companion object {
        private const val TAG = "OsUpdateJob"
        const val PAYLOAD = "payload.bin"
        const val PROPERTIES = "payload_properties.txt"

        /** SmartNav's limits (Constants.FileConstants.MIN_BATTERY_PERCENTAGE and MIN_STORAGE_PERCENTAGE, which is GB). */
        const val MIN_BATTERY_PERCENT = 10
        const val MIN_FREE_STORAGE_GB = 5
        private const val REBOOT_DELAY_MS = 1_500L
    }
}
