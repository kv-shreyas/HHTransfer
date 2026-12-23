package com.accord.hhtransfer.presentation.auth

import com.accord.hhtransfer.presentation.common.UiText
import com.accord.hhtransfer.presentation.common.uiText
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.auth_locked
import kotlinx.coroutines.delay

/** Counts failed password attempts and runs the pause once they reach [LockoutPolicy.maxAttempts]. */
class AttemptLimiter(private val policy: LockoutPolicy) {
    private var failures = 0

    fun reset() {
        failures = 0
    }

    /** Records a failure; true when it uses up the allowance, and the count starts over. */
    fun recordFailure(): Boolean {
        failures++
        if (failures < policy.maxAttempts) return false
        failures = 0
        return true
    }

    /** Waits out the pause, telling [onTick] the seconds left each second, and 0 when it is over. */
    suspend fun waitOut(onTick: (secondsLeft: Int) -> Unit) {
        for (left in policy.lockSeconds downTo 1) {
            onTick(left)
            delay(1_000)
        }
        onTick(0)
    }
}

internal fun lockedMessage(secondsLeft: Int): UiText = uiText(Res.string.auth_locked, secondsLeft)
