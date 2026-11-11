package com.accord.hhtransfer.domain.logging

import kotlin.time.TimeSource

/** Logs an upload's progress every [stepPercent] percent, so a 100 MB upload doesn't flood the log. */
internal class UploadProgressLog(
    private val logger: AppLogger,
    private val tag: String,
    private val deviceId: String,
    private val stepPercent: Int = 25,
) {
    private val started = TimeSource.Monotonic.markNow()
    private var nextPercent = stepPercent

    fun onProgress(sent: Long, total: Long) {
        if (total <= 0) return
        val percent = (sent * 100 / total).toInt()
        if (percent >= nextPercent && percent < 100) {
            logger.d(tag, "[$deviceId] upload $percent% ($sent / $total bytes, ${started.elapsedNow().inWholeMilliseconds} ms)")
            while (nextPercent <= percent) nextPercent += stepPercent
        }
    }
}
