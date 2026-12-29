package com.accord.hhtransfer.domain.usecase

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlin.time.Duration.Companion.milliseconds

/**
 * [read] now, then again every [intervalMs], giving each result that differs from the last. A failed
 * read is given and ends the watch (a device app too old for the command would only time out again);
 * collecting again starts over.
 */
internal fun <T> watchChanges(intervalMs: Long, read: suspend () -> Result<T>): Flow<Result<T>> = flow {
    var last: T? = null
    while (true) {
        val result = read()
        val value = result.getOrNull()
        if (value == null) {
            emit(result)
            return@flow
        }
        if (value != last) emit(result)
        last = value
        delay(intervalMs.milliseconds)
    }
}
