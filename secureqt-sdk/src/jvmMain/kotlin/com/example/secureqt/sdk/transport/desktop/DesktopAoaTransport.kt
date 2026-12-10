package com.example.secureqt.sdk.transport.desktop

import com.example.secureqt.sdk.transport.IUsbTransport
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.usb4java.DeviceHandle
import org.usb4java.LibUsb
import java.nio.ByteBuffer
import java.nio.IntBuffer

/**
 * High-performance desktop USB transport implementation for SecureQT SDK.
 * Communicates with Android devices running in AOA (Android Open Accessory) mode
 * over USB bulk IN and OUT endpoints using native libusb (via usb4java).
 */
class DesktopAoaTransport(
    val handle: DeviceHandle,
    val endpointIn: Byte,
    val endpointOut: Byte,
    val interfaceNumber: Int = 0
) : IUsbTransport {

    @Volatile
    private var connected: Boolean = true

    /** The last libusb error that ended the connection or stopped a drain, for diagnostics; SUCCESS if none. */
    @Volatile
    var lastError: Int = LibUsb.SUCCESS
        private set

    private val readBuffer: ByteBuffer = ByteBuffer.allocateDirect(300 * 1024)
    private val writeBuffer: ByteBuffer = ByteBuffer.allocateDirect(300 * 1024)
    private val transferredBuffer: IntBuffer = IntBuffer.allocate(1)

    private val readLock = Any()
    private var consecutiveStalls = 0
    private val writeLock = Any()

    private fun readSync(buffer: ByteArray): Int {
        synchronized(readLock) {
            if (!connected || handle.pointer == 0L) return -1

            readBuffer.clear()
            transferredBuffer.clear()

            val result = LibUsb.bulkTransfer(
                handle,
                endpointIn,
                readBuffer,
                transferredBuffer,
                1000 // 1s polling timeout
            )

            val size = transferredBuffer.get(0)
            if (result != LibUsb.ERROR_PIPE) consecutiveStalls = 0

            if (result != LibUsb.SUCCESS) {
                if (result == LibUsb.ERROR_TIMEOUT) {
                    return if (size > 0) {
                        readBuffer.rewind()
                        val bytesToCopy = minOf(size, buffer.size)
                        readBuffer.get(buffer, 0, bytesToCopy)
                        bytesToCopy
                    } else {
                        0 // Normal timeout waiting for data
                    }
                } else {
                    lastError = result
                    // A stall is left behind when the other side or a previous session stopped mid-transfer.
                    // Clearing it resets the endpoint, so treat it as "no data yet" rather than a lost link.
                    // An endpoint that stalls again and again is treated as lost.
                    if (result == LibUsb.ERROR_PIPE && ++consecutiveStalls <= MAX_STALL_CLEARS &&
                        LibUsb.clearHalt(handle, endpointIn) == LibUsb.SUCCESS
                    ) {
                        return 0
                    }
                    if (result == LibUsb.ERROR_NO_DEVICE || result == LibUsb.ERROR_IO || result == LibUsb.ERROR_PIPE) {
                        connected = false
                    }
                    return -1
                }
            }

            if (size <= 0) return 0

            readBuffer.rewind()
            val bytesToCopy = minOf(size, buffer.size)
            readBuffer.get(buffer, 0, bytesToCopy)
            return bytesToCopy
        }
    }

    override suspend fun read(buffer: ByteArray): Int = withContext(Dispatchers.IO) {
        readSync(buffer)
    }

    private fun writeSync(buffer: ByteArray): Boolean {
        synchronized(writeLock) {
            if (!connected || handle.pointer == 0L) return false

            val useTempBuffer = buffer.size > writeBuffer.capacity()
            val baseBuffer = if (useTempBuffer) ByteBuffer.allocateDirect(buffer.size) else writeBuffer

            if (!useTempBuffer) baseBuffer.clear()

            baseBuffer.put(buffer)
            baseBuffer.flip()

            // usb4java passes the direct buffer capacity to native C, so .slice() is critical
            val directSlice = baseBuffer.slice()
            transferredBuffer.clear()

            var attempt = 0
            var result: Int
            do {
                result = LibUsb.bulkTransfer(
                    handle,
                    endpointOut,
                    directSlice,
                    transferredBuffer,
                    15000 // 15s write timeout
                )
                if (result == LibUsb.SUCCESS) break
                attempt++
                // Clear a stalled OUT endpoint before the retry; see readSync.
                if (result == LibUsb.ERROR_PIPE) LibUsb.clearHalt(handle, endpointOut)
                if (attempt < 2) Thread.sleep(50)
            } while (attempt < 2)

            if (result != LibUsb.SUCCESS) {
                lastError = result
                if (result == LibUsb.ERROR_NO_DEVICE || result == LibUsb.ERROR_IO || result == LibUsb.ERROR_PIPE) {
                    connected = false
                }
                return false
            }

            val sent = transferredBuffer.get(0)
            return sent == buffer.size
        }
    }

    override suspend fun write(buffer: ByteArray): Boolean = withContext(Dispatchers.IO) {
        writeSync(buffer)
    }

    override fun isConnected(): Boolean = connected && handle.pointer != 0L

    /**
     * Drops whatever the device sent before this point, such as the reply to a request the previous
     * session gave up on, so the next handshake starts on a clean pipe. Stops once the device has
     * nothing more to send (a read times out), or after [DRAIN_LIMIT_MS] if it keeps sending.
     *
     * An endpoint stalled by an interrupted transfer is cleared and drained again. Before, the drain
     * stopped at the stall and the handshake's first read failed on it, so a reconnect right after a
     * disconnect could fail at once.
     */
    override fun clearBuffer() {
        if (!connected || handle.pointer == 0L) return
        try {
            val discardBuffer = ByteBuffer.allocateDirect(16384)
            val transferred = IntBuffer.allocate(1)
            val started = System.currentTimeMillis()
            var stallsCleared = 0
            synchronized(readLock) {
                while (System.currentTimeMillis() - started < DRAIN_LIMIT_MS) {
                    discardBuffer.clear()
                    transferred.clear()
                    val result = LibUsb.bulkTransfer(handle, endpointIn, discardBuffer, transferred, 50)
                    when {
                        result == LibUsb.SUCCESS && transferred.get(0) > 0 -> continue
                        // Partly filled before the timeout: keep draining.
                        result == LibUsb.ERROR_TIMEOUT && transferred.get(0) > 0 -> continue
                        // The device sent more than one read takes: the data is dropped anyway, so keep going.
                        result == LibUsb.ERROR_OVERFLOW -> continue
                        result == LibUsb.ERROR_PIPE && stallsCleared < MAX_STALL_CLEARS -> {
                            stallsCleared++
                            if (LibUsb.clearHalt(handle, endpointIn) != LibUsb.SUCCESS) {
                                lastError = result
                                break
                            }
                        }
                        result == LibUsb.SUCCESS || result == LibUsb.ERROR_TIMEOUT -> break
                        else -> {
                            lastError = result
                            break
                        }
                    }
                }
            }
        } catch (_: Exception) {}
    }

    private companion object {
        const val DRAIN_LIMIT_MS = 1_000L
        const val MAX_STALL_CLEARS = 2
    }

    /**
     * Closes the device handle and releases USB interfaces.
     */
    fun close() {
        synchronized(writeLock) {
            synchronized(readLock) {
                if (connected && handle.pointer != 0L) {
                    try { LibUsb.releaseInterface(handle, interfaceNumber) } catch (_: Exception) {}
                    try {
                        if (LibUsb.kernelDriverActive(handle, interfaceNumber) == 0) {
                            LibUsb.attachKernelDriver(handle, interfaceNumber)
                        }
                    } catch (_: Exception) {}
                    try { LibUsb.close(handle) } catch (_: Exception) {}
                    connected = false
                }
            }
        }
    }
}
