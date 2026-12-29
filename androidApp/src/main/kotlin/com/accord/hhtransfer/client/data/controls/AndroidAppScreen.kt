package com.accord.hhtransfer.client.data.controls

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import com.accord.hhtransfer.client.data.logging.UsbLogger
import com.accord.hhtransfer.client.domain.repo.AppScreen
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Opens and closes the transfer app's screen at the desktop's request. Opening starts its launcher screen
 * from the background, as tapping its icon would (the app runs as the system user and holds
 * START_ACTIVITIES_FROM_BACKGROUND). Closing finishes the app's tasks, as swiping it away in Recents
 * would. The USB link lives in UsbClientForegroundService, which neither touches, so the desktop stays
 * connected either way.
 */
@Singleton
class AndroidAppScreen @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val logger: UsbLogger,
) : AppScreen {

    override fun bringToFront(): Boolean = attempt("Opening the app's screen failed") {
        val launch = context.packageManager.getLaunchIntentForPackage(context.packageName)
        if (launch == null) {
            logger.w(TAG, "No launcher screen to open", null)
            return@attempt false
        }
        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        context.startActivity(launch)
        logger.i(TAG, "Opened the app's screen at the host's request")
        true
    }

    override fun close(): Boolean = attempt("Closing the app's screen failed") {
        val tasks = context.getSystemService(ActivityManager::class.java)?.appTasks.orEmpty()
        tasks.forEach { it.finishAndRemoveTask() }
        logger.i(TAG, "Closed the app's screen at the host's request (${tasks.size} task(s)); the USB link stays")
        true
    }

    private inline fun attempt(failure: String, block: () -> Boolean): Boolean = try {
        block()
    } catch (error: Exception) {
        logger.e(TAG, failure, error)
        false
    }

    private companion object {
        const val TAG = "AndroidAppScreen"
    }
}
