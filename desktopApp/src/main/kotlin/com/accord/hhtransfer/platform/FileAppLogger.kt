package com.accord.hhtransfer.platform

import com.accord.hhtransfer.domain.logging.AppLogger
import java.io.File
import java.io.FileWriter
import java.io.PrintWriter
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/**
 * Writes every line to standard output and to `~/.hhtransfer/logs/hhtransfer-<date>.log`, so an
 * update on a device can be traced after the fact even from a packaged build with no console.
 * The folder can be changed with `-Dhhtransfer.logDir=<path>`.
 */
class FileAppLogger(
    private val directory: File = File(System.getProperty("hhtransfer.logDir") ?: File(System.getProperty("user.home"), ".hhtransfer/logs").path),
) : AppLogger {

    private val timeFormat = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS")
    private val lock = Any()

    val currentFile: File get() = File(directory, "hhtransfer-${LocalDate.now()}.log")

    override fun d(tag: String, message: String) = write("DEBUG", tag, message, null)
    override fun i(tag: String, message: String) = write("INFO", tag, message, null)
    override fun w(tag: String, message: String, throwable: Throwable?) = write("WARN", tag, message, throwable)
    override fun e(tag: String, message: String, throwable: Throwable?) = write("ERROR", tag, message, throwable)

    private fun write(level: String, tag: String, message: String, throwable: Throwable?) {
        val line = "${LocalDateTime.now().format(timeFormat)} [$level] [${Thread.currentThread().name}] [$tag] $message"
        val stack = throwable?.stackTraceToString()
        synchronized(lock) {
            println(line)
            stack?.let { System.err.println(it) }
            try {
                directory.mkdirs()
                PrintWriter(FileWriter(currentFile, true)).use { out ->
                    out.println(line)
                    stack?.let { out.println(it) }
                }
            } catch (_: Exception) {
                // Logging must never break an update; the console copy is still there.
            }
        }
    }
}
