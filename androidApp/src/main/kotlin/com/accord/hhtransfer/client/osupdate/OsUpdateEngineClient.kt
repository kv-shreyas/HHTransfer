package com.accord.hhtransfer.client.osupdate

import android.os.UpdateEngine
import android.os.UpdateEngineCallback
import com.accord.hhtransfer.client.data.logging.UsbLogger
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** What update_engine last reported. [completedWith] is its result code once it has finished, else null. */
data class EngineState(
    val status: Int = STATUS_IDLE,
    val progress: Float = 0f,
    val completedWith: Int? = null,
) {
    companion object {
        const val STATUS_IDLE = 0
        const val STATUS_UPDATE_AVAILABLE = 2
        const val STATUS_DOWNLOADING = 3
        const val STATUS_VERIFYING = 4
        const val STATUS_FINALIZING = 5
        const val STATUS_UPDATED_NEED_REBOOT = 6
    }
}

/**
 * Android's update_engine, which writes an A/B OTA payload to the inactive slot while the device keeps
 * running. Ported from SmartNav_V3's UpdateRepositoryImpl. The class is a @SystemApi, compiled
 * against libs/OSUpdateEngine.jar and resolved to the device's framework at run time.
 *
 * Whether this app may reach update_engine is down to the device's SELinux policy: SmartNav runs as
 * system_app, this app as platform_app. [unavailableReason] says so plainly when it can't.
 */
@Singleton
class OsUpdateEngineClient @Inject constructor(
    private val logger: UsbLogger,
) {
    private val _state = MutableStateFlow(EngineState())
    val state: StateFlow<EngineState> = _state.asStateFlow()

    private var engine: UpdateEngine? = null
    private var bound = false

    private val callback = object : UpdateEngineCallback() {
        override fun onStatusUpdate(status: Int, percent: Float) {
            _state.update { it.copy(status = status, progress = percent) }
        }

        override fun onPayloadApplicationComplete(errorCode: Int) {
            logger.i(TAG, "update_engine finished with code $errorCode (${errorText(errorCode)})")
            _state.update { it.copy(completedWith = errorCode, progress = if (errorCode == 0) 1f else it.progress) }
        }
    }

    /** Null when update_engine can be reached, else why not. Connects (and binds) on first use. */
    @Synchronized
    fun unavailableReason(): String? {
        if (engine != null && bound) return null
        return try {
            val created = engine ?: UpdateEngine().also { engine = it }
            // Binding reports update_engine's current status straight away (e.g. an update already applied).
            bound = created.bind(callback)
            if (bound) null else "Android's OS updater (update_engine) refused the connection."
        } catch (error: Throwable) {
            logger.e(TAG, "update_engine unreachable", error)
            engine = null
            "This device's OS doesn't let HHTransfer reach Android's OS updater (update_engine): ${error.message ?: error.javaClass.simpleName}. " +
                "It needs AccordOS to allow it (SELinux), or HHTransfer running as the system user."
        }
    }

    /**
     * Starts applying [payloadPath] with the key=value [headers] of payload_properties.txt.
     * Returns null once started, else why it couldn't start.
     */
    fun apply(payloadPath: String, headers: List<String>): String? {
        unavailableReason()?.let { return it }
        _state.update { it.copy(completedWith = null, progress = 0f) }
        return try {
            logger.i(TAG, "applyPayload file://$payloadPath with ${headers.size} header(s)")
            engine!!.applyPayload("file://$payloadPath", 0, 0, headers.toTypedArray())
            null
        } catch (error: Throwable) {
            logger.e(TAG, "applyPayload failed", error)
            "update_engine didn't start the update: ${error.message ?: error.javaClass.simpleName}"
        }
    }

    companion object {
        private const val TAG = "OsUpdateEngine"

        /** update_engine's status, in words. */
        fun statusText(status: Int): String = when (status) {
            0 -> "Idle"
            1 -> "Checking"
            2 -> "Preparing"
            3 -> "Writing the update"
            4 -> "Verifying"
            5 -> "Finalizing"
            6 -> "Applied; restart to finish"
            7 -> "Reporting an error"
            8 -> "Rolling back"
            9 -> "Updates disabled"
            else -> "Updating"
        }

        /** update_engine's result codes, as SmartNav explains them. */
        fun errorText(code: Int): String = when (code) {
            0 -> "Success"
            7 -> "Can't open the target partitions. Restart the device and try again."
            9 -> "update_engine couldn't read the payload file."
            10 -> "The payload doesn't match its expected hash: payload.bin and payload_properties.txt may not belong together."
            11 -> "The payload size doesn't match payload_properties.txt."
            12 -> "The payload's signature couldn't be verified for this device."
            26 -> "The payload's metadata signature doesn't match this device."
            32 -> "The payload's metadata size is invalid."
            51 -> "The payload is older than the OS on the device."
            60 -> "Not enough space to apply the update."
            else -> "The update failed (update_engine error $code)."
        }
    }
}
