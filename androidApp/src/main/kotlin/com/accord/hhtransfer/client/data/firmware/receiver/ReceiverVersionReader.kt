package com.accord.hhtransfer.client.data.firmware.receiver

import com.accord.hhtransfer.client.data.logging.UsbLogger
import com.accord.hhtransfer.client.data.usb.protocol.FirmwarePhase
import com.accord.hhtransfer.client.data.firmware.FirmwareUpdateJob
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

private const val TAG = "ReceiverVersion"

/**
 * Asks the GNSS receiver for its firmware version the way SmartNav_V3's About screen does: the
 * version request frame on L5, then the `$ACVER` reply, waiting at most [TIMEOUT_MS]. Null when the
 * device has no receiver service, a firmware update is using the receiver, or nothing came back (for
 * instance with the receiver in standby).
 */
@Singleton
class ReceiverVersionReader @Inject constructor(
    private val channel: ReceiverDataChannel,
    private val firmwareJob: FirmwareUpdateJob,
    private val logger: UsbLogger,
) {
    private val mutex = Mutex()

    suspend fun read(): String? = mutex.withLock {
        if (!channel.isAvailable) {
            logger.i(TAG, "No receiver service; firmware version unknown")
            return@withLock null
        }
        // A running update holds the receiver callback; opening ours would replace it.
        if (firmwareJob.status.phase == FirmwarePhase.RUNNING) {
            logger.i(TAG, "Firmware update running; not asking the receiver for its version")
            return@withLock null
        }
        withContext(Dispatchers.IO) { requestVersion() }
    }

    private suspend fun requestVersion(): String? {
        if (!channel.open()) return null
        return try {
            val parser = AcverParser()
            withTimeoutOrNull(TIMEOUT_MS.milliseconds) {
                coroutineScope {
                    // Listen before asking, so a quick reply isn't missed.
                    val reply = async(start = CoroutineStart.UNDISPATCHED) {
                        channel.receiverBlocks.mapNotNull(parser::feed).first()
                    }
                    if (channel.sendRawToReceiver(ReceiverTarget.L5, VERSION_REQUEST)) {
                        reply.await()
                    } else {
                        logger.w(TAG, "The receiver service refused the version request")
                        reply.cancel()
                        null
                    }
                }
            }.also { logger.i(TAG, "Receiver firmware version: ${it ?: "no reply in $TIMEOUT_MS ms"}") }
        } finally {
            channel.close()
        }
    }

    private companion object {
        const val TIMEOUT_MS = 2_000L

        /** SmartNav_V3 ReceiverProtocol.versionRequest(): `3F 3F AF`, message 0x08, XOR checksum, `0A`. */
        val VERSION_REQUEST = byteArrayOf(0x3F, 0x3F, 0xAF.toByte(), 0x08, 0x08, 0x0A)
    }
}
