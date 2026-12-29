package com.accord.hhtransfer.client.data.battery

import android.os.SystemClock
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

/** How long to wait before trying to register again: 1 s, doubling to at most 30 s. As SmartNav_V3's. */
internal class RegistrationBackoff {
    private var delayMs = 1_000L

    fun nextDelayMs(): Long {
        val current = delayMs
        delayMs = (delayMs * 2).coerceAtMost(30_000L)
        return current
    }

    fun reset() {
        delayMs = 1_000L
    }
}

/**
 * Keeps a listener on a ROM service registered, as SmartNav_V3's RegistrationRecovery does in its
 * continuous mode: retries with [RegistrationBackoff] while registering fails, and registers again
 * after [SILENCE_MS] without data. Attempts take [owner]'s lock, as the helper's own calls do.
 */
internal class RegistrationRecovery(
    private val owner: Any,
    private val scope: CoroutineScope = CoroutineScope(Dispatchers.IO),
    private val nowMs: () -> Long = SystemClock::elapsedRealtime,
) {
    private companion object {
        const val SILENCE_MS = 30_000L
    }

    private var job: Job? = null

    @Volatile
    private var lastActivityMs = 0L

    fun onData() {
        lastActivityMs = nowMs()
    }

    fun start(register: () -> Boolean) {
        if (job?.isActive == true) return
        var registered = register()
        if (registered) onData()
        job = scope.launch {
            val backoff = RegistrationBackoff()
            while (isActive) {
                if (registered) {
                    val remaining = SILENCE_MS - (nowMs() - lastActivityMs)
                    if (remaining > 0) {
                        delay(remaining.milliseconds)
                        continue
                    }
                } else {
                    delay(backoff.nextDelayMs().milliseconds)
                }
                synchronized(owner) {
                    if (registered && nowMs() - lastActivityMs < SILENCE_MS) return@synchronized
                    registered = register()
                    if (registered) {
                        onData()
                        backoff.reset()
                    }
                }
            }
        }
    }
}
