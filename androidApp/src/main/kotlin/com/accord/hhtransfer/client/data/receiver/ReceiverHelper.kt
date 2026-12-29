package com.accord.hhtransfer.client.data.receiver

import android.annotation.SuppressLint
import android.content.Context
import android.hardware.nav.IReceiverDataCallback
import android.hardware.nav.ReceiverDataManager
import com.accord.hhtransfer.client.data.logging.UsbLogger
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import javax.inject.Singleton

/**
 * SmartNav_V3's ReceiverHelper: the handheld ROM's receiver service ("receiverdataservice"), and a
 * callback for what the GNSS receiver sends. Only the listening part, which the built-in self-test uses;
 * it keeps its own callback, so it never takes the firmware update's callback (ReceiverDataChannel's) away.
 * libs/receiver-service-stubs.jar only lets this compile: the device's framework provides the classes.
 */
@SuppressLint("WrongConstant")
@Singleton
class ReceiverHelper @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val logger: UsbLogger,
) {

    @Volatile
    private var activeCallback: IReceiverDataCallback? = null
    private var registeredManager: ReceiverDataManager? = null

    @Volatile
    private var unavailableReported = false

    @get:SuppressLint("WrongConstant")
    private val receiverDataManager: ReceiverDataManager?
        get() {
            val service = context.getSystemService(SERVICE) as? ReceiverDataManager
            if (service == null && !unavailableReported) {
                logger.w(TAG, "ReceiverDataManager unavailable", null)
            }
            unavailableReported = service == null
            return service
        }

    fun isServiceAvailable(): Boolean = attempt(false) { receiverDataManager != null }

    /** Sends every block the receiver gives to [onDataReceived] until [unregisterCallback]. False if the service refused. */
    @Synchronized
    fun registerCallback(onDataReceived: (ByteArray) -> Unit): Boolean {
        unregisterCallback()
        val registered = attempt(false) {
            val manager = receiverDataManager ?: return@attempt false
            val callback = object : IReceiverDataCallback.Stub() {
                private val firstPacket = AtomicBoolean(true)

                override fun onReceiverCallback(data: ByteArray?) {
                    if (activeCallback !== this || data == null || data.isEmpty()) return
                    if (firstPacket.getAndSet(false)) logger.i(TAG, "First receiver packet: ${data.size} bytes")
                    onDataReceived(data)
                }
            }
            registeredManager = manager
            activeCallback = callback
            manager.registerCallback(callback)
            true
        }
        if (registered) logger.i(TAG, "Receiver callback registered")
        else {
            unregisterCallback()
            logger.w(TAG, "Receiver service unavailable or callback registration failed", null)
        }
        return registered
    }

    @Synchronized
    fun unregisterCallback() {
        val callback = activeCallback ?: return
        activeCallback = null
        attempt(Unit) { registeredManager?.unregisterCallback(callback) }
        registeredManager = null
    }

    private inline fun <T> attempt(fallback: T, block: () -> T): T = try {
        block()
    } catch (error: LinkageError) {
        // Not a SmartNav handheld: the framework has no receiver classes.
        logger.e(TAG, "Receiver service classes missing", error)
        fallback
    } catch (error: Exception) {
        logger.e(TAG, "Receiver service call failed", error)
        fallback
    }

    private companion object {
        const val TAG = "ReceiverHelper"
        const val SERVICE = "receiverdataservice"
    }
}
