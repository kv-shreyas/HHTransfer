package com.accord.hhtransfer.data.repository

import com.accord.hhtransfer.domain.logging.AppLogger
import com.accord.hhtransfer.domain.logging.NoOpLogger
import com.accord.hhtransfer.domain.model.HostError
import com.example.secureqt.sdk.client.ISecureTransferClient
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration.Companion.milliseconds

/**
 * Each device's USB link carries one operation at a time. The SDK session isn't made for several calls
 * at once: a transfer, a folder listing and a custom command sent together can take each other's
 * replies or leave one waiting for good. So every repository that talks to a device goes through
 * [exclusive], and transfers queued on the Transfers screen, pushes from Waypoints & routes and
 * update commands wait their turn instead of interleaving.
 *
 * The lock is not re-entrant: code inside [exclusive] calls the SDK client directly, never another
 * repository.
 */
class DeviceLinks(
    private val client: ClientProvider,
    private val logger: AppLogger = NoOpLogger,
    /** How long a short call ([call]) may go unanswered; tests shorten it. */
    private val callTimeoutMs: Long = CALL_TIMEOUT_MS,
) {
    private val locks = ConcurrentHashMap<String, Mutex>()

    // A call runs here rather than in the caller, so the caller can stop waiting for a stuck one.
    private val sdkCalls = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /**
     * Runs [block] while nothing else uses [deviceId]'s link, saying in the log when it had to wait (unless
     * [quiet]: an operation asked many times a second, such as the screen mirror's).
     */
    suspend fun <T> exclusive(deviceId: String, operation: String, quiet: Boolean = false, block: suspend () -> T): T {
        val lock = locks.computeIfAbsent(deviceId) { Mutex() }
        if (lock.isLocked && !quiet) {
            logger.i(TAG, "[$deviceId] $operation waits for the device's link (another operation is using it)")
            val waitStarted = System.currentTimeMillis()
            return lock.withLock {
                logger.i(TAG, "[$deviceId] $operation starts after waiting ${(System.currentTimeMillis() - waitStarted) / 1000.0} s")
                block()
            }
        }
        return lock.withLock { block() }
    }

    /**
     * Runs one short SDK call ([block]) on [deviceId]'s link and waits for it, but not forever: it fails
     * once the device's session is gone or replaced (unplugged, or reconnected), or after [timeoutMs]
     * without an answer. A stuck SDK call is left behind, so the link is free for the next operation.
     */
    suspend fun <T> call(
        deviceId: String,
        operation: String,
        timeoutMs: Long = callTimeoutMs,
        block: suspend ISecureTransferClient.() -> T,
    ): T = exclusive(deviceId, operation) {
        val started = client(deviceId) ?: throw HostError.NotConnected()
        val call = sdkCalls.async { started.block() }
        awaitAnswer(deviceId, operation, started, call, timeoutMs)
    }

    private suspend fun <T> awaitAnswer(
        deviceId: String,
        operation: String,
        started: ISecureTransferClient,
        call: Deferred<T>,
        timeoutMs: Long,
    ): T {
        val startedAt = System.currentTimeMillis()
        while (true) {
            withTimeoutOrNull(POLL_MS.milliseconds) { call.join() }
            if (call.isCompleted) return call.await()
            if (client(deviceId) !== started) {
                logger.w(TAG, "[$deviceId] $operation: the device's session ended while waiting for it")
                // Don't leave it reading: on the new connection it would take the next operation's reply.
                call.cancel()
                throw HostError.ConnectionLost()
            }
            val waited = System.currentTimeMillis() - startedAt
            if (waited >= timeoutMs) {
                logger.e(TAG, "[$deviceId] $operation: no answer from the device in ${waited / 1000} s; giving up")
                call.cancel()
                throw HostError.OperationFailed("$operation (the device didn't answer in ${waited / 1000} s)")
            }
        }
    }

    private companion object {
        const val TAG = "DeviceLink"
        const val POLL_MS = 1_000L
        /** Long enough for a listing of a big folder; a device that answers at all answers well inside it. */
        const val CALL_TIMEOUT_MS = 60_000L
    }
}
