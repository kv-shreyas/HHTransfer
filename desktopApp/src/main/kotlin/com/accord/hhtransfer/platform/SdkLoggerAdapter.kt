package com.accord.hhtransfer.platform

import com.accord.hhtransfer.domain.logging.AppLogger
import com.example.secureqt.sdk.logging.ILogger

/**
 * Adapts the application's [AppLogger] to the SDK's [ILogger] interface.
 */
class SdkLoggerAdapter(
    private val appLogger: AppLogger
) : ILogger {
    override fun d(tag: String, message: String) = appLogger.d(tag, message)
    override fun i(tag: String, message: String) = appLogger.i(tag, message)
    override fun w(tag: String, message: String, throwable: Throwable?) = appLogger.w(tag, message, throwable)
    override fun e(tag: String, message: String, throwable: Throwable?) = appLogger.e(tag, message, throwable)
}
