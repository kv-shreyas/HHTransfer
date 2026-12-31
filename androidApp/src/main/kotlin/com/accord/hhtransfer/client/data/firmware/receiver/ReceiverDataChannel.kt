package com.accord.hhtransfer.client.data.firmware.receiver

import android.annotation.SuppressLint
import android.content.Context
import android.hardware.nav.IReceiverDataCallback
import com.accord.hhtransfer.client.data.logging.UsbLogger
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * The handheld ROM's receiver service ("receiverdataservice", android.hardware.nav.ReceiverDataManager),
 * reached the way SmartNav_V3's ReceiverHelper and SdkReflection reach it: the manager by reflection,
 * the callback as an IReceiverDataCallback.Stub. The stub's class comes from the device's framework;
 * libs/receiver-service-stubs.jar only lets this compile.
 */
@Singleton
class ReceiverDataChannel @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val logger: UsbLogger,
) : ReceiverRepository {

    private val _receiverData = MutableStateFlow<ByteArray?>(null)
    override val receiverData: StateFlow<ByteArray?> = _receiverData.asStateFlow()

    // Every block in order, for readers that piece sentences together (a StateFlow may skip some).
    private val _receiverBlocks = MutableSharedFlow<ByteArray>(extraBufferCapacity = 256)
    val receiverBlocks: SharedFlow<ByteArray> = _receiverBlocks.asSharedFlow()

    @get:SuppressLint("WrongConstant")
    private val manager: Any? by lazy {
        try {
            context.getSystemService(SERVICE_NAME).also {
                if (it == null) logger.w(TAG, "System service '$SERVICE_NAME' not found on this device")
                else logger.i(TAG, "System service '$SERVICE_NAME' found: ${it.javaClass.name}")
            }
        } catch (error: Throwable) {
            logger.w(TAG, "Receiver service unavailable", error)
            null
        }
    }

    // A strong reference, so the binder isn't collected while registered.
    private var callback: IReceiverDataCallback.Stub? = null

    val isAvailable: Boolean get() = manager != null

    /** Starts receiving the receiver's output into [receiverData]. False if the service refused. */
    fun open(): Boolean {
        close()
        return try {
            val stub = object : IReceiverDataCallback.Stub() {
                override fun onReceiverCallback(data: ByteArray?) {
                    if (data != null) {
                        _receiverData.value = data
                        _receiverBlocks.tryEmit(data)
                    }
                }
            }
            if (!invoke("registerCallback", stub)) {
                logger.w(TAG, "registerCallback refused by the receiver service")
                return false
            }
            callback = stub
            logger.i(TAG, "Receiver callback registered")
            true
        } catch (error: LinkageError) {
            // Not a SmartNav handheld: the framework has no receiver callback class.
            logger.w(TAG, "Receiver callback class unavailable", error)
            false
        }
    }

    fun close() {
        callback?.let {
            val ok = invoke("unregisterCallback", it)
            logger.i(TAG, "Receiver callback unregistered (ok=$ok)")
        }
        callback = null
    }

    override fun sendRawToReceiver(target: ReceiverTarget, data: ByteArray): Boolean =
        data.isNotEmpty() && invoke("sendRawToReceiver", target.target, data)

    override fun sendRawCommand(target: ReceiverTarget, command: String): Boolean {
        if (command.isBlank()) return false
        val terminated = if (command.endsWith("\r\n")) command else "$command\r\n"
        return sendRawToReceiver(target, terminated.toByteArray(Charsets.US_ASCII))
    }

    override fun enableMaintenanceMode(target: Int) {
        val ok = invoke("enableMaintenanceMode", target)
        logger.i(TAG, "enableMaintenanceMode($target) ok=$ok")
    }

    override fun disableMaintenanceMode() {
        val ok = invoke("disableMaintenanceMode")
        logger.i(TAG, "disableMaintenanceMode() ok=$ok")
    }

    /** SdkReflection.invoke: true when the call itself went through (most of these return void). */
    private fun invoke(methodName: String, vararg args: Any?): Boolean {
        val target = manager ?: return false
        return try {
            val method = target.javaClass.methods.firstOrNull { it.name == methodName && it.parameterTypes.size == args.size }
            if (method == null) {
                logger.w(TAG, "Receiver service has no $methodName(${args.size} args)")
                return false
            }
            method.invoke(target, *args)
            true
        } catch (error: Throwable) {
            logger.w(TAG, "Receiver service call failed: $methodName", (error as? java.lang.reflect.InvocationTargetException)?.targetException ?: error)
            false
        }
    }

    private companion object {
        const val TAG = "ReceiverDataChannel"
        const val SERVICE_NAME = "receiverdataservice"
    }
}
