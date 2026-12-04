package com.accord.hhtransfer.mapgen

import com.accord.hhtransfer.domain.logging.AppLogger
import java.io.File
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/**
 * One job's log file: the machine, every step and command, what each tool printed, and how it ended.
 * Each line is written out at once, so after a crash the file still shows the last thing that
 * happened. The main events also go to the app's log.
 */
internal class JobLog(val file: File, private val logger: AppLogger) {
    private val writer = file.apply { parentFile.mkdirs() }.bufferedWriter()

    /** A line for the job's file only, such as a tool's output. */
    @Synchronized
    fun line(text: String) {
        writer.write("${LocalDateTime.now().format(TIME)} $text\n")
        writer.flush()
    }

    fun info(text: String) {
        line(text)
        logger.i(TAG, text)
    }

    fun error(text: String, throwable: Throwable? = null) {
        line("ERROR: $text")
        throwable?.let { line(it.stackTraceToString()) }
        logger.e(TAG, text, throwable)
    }

    @Synchronized
    fun close() = runCatching { writer.close() }

    companion object {
        private const val TAG = "MapGeneration"
        private val TIME = DateTimeFormatter.ofPattern("HH:mm:ss.SSS")
        private val STAMP = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss")

        /** A new log in [folder] for the job [name], named by when it started. */
        fun start(folder: File, name: String, logger: AppLogger) = JobLog(File(folder, "$name-${LocalDateTime.now().format(STAMP)}.log"), logger)
    }
}
