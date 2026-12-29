package com.accord.hhtransfer.client.domain.repo

import kotlinx.coroutines.flow.StateFlow

/**
 * The connection log shown under Diagnostics, and the way to write to it.
 * [w] and [e] take the throwable explicitly (pass null for none), so an implementation can also
 * implement other logger interfaces that declare their own defaults.
 */
interface ClientLog {
    val logLines: StateFlow<List<String>>

    /** Where the log is saved on the device, for the user to find it. */
    fun getLogFilePath(): String

    fun clearLogs()

    fun d(tag: String, message: String)
    fun i(tag: String, message: String)
    fun w(tag: String, message: String, throwable: Throwable?)
    fun e(tag: String, message: String, throwable: Throwable?)
}
