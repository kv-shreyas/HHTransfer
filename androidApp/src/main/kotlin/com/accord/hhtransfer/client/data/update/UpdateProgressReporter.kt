package com.accord.hhtransfer.client.data.update

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.accord.hhtransfer.client.MainActivity
import com.accord.hhtransfer.client.data.logging.UsbLogger
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import com.accord.hhtransfer.client.domain.constants.Constants

/** What an "on the Go" update from the host is doing on this phone right now, or just did. */
data class UpdateActivity(
    val title: String,
    val detail: String,
    /** 0..100, or null while the step can't be measured (Android installing an app). */
    val percent: Int? = null,
    val state: State = State.Running,
) {
    enum class State { Running, Done, Failed }

    val isFinished: Boolean get() = state != State.Running
}

/**
 * Shows the host's app and firmware updates on the phone without getting in anyone's way: a silent,
 * low-priority notification with a progress bar (seen over whatever app is open, SmartNav included),
 * and [current] for a snackbar on this app's own screen. Nothing modal, nothing that takes focus.
 *
 * One update runs at a time on a phone, so there is a single [current] activity. A finished one
 * stays a few seconds and then clears itself.
 */
@Singleton
class UpdateProgressReporter @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val logger: UsbLogger,
) {
    private val _current = MutableStateFlow<UpdateActivity?>(null)
    val current: StateFlow<UpdateActivity?> = _current.asStateFlow()

    /** Progress notifications are throttled: Android drops updates posted faster than a few a second. */
    private var lastPostedAt = 0L
    private var lastPercent: Int? = -1

    init {
        createChannel()
    }

    fun started(title: String, detail: String, percent: Int? = null) =
        show(UpdateActivity(title, detail, percent), force = true)

    fun progress(percent: Int?, detail: String? = null) {
        val now = _current.value ?: return
        if (now.isFinished) return
        show(now.copy(percent = percent?.coerceIn(0, 100), detail = detail ?: now.detail), force = false)
    }

    fun finished(title: String, detail: String) = show(UpdateActivity(title, detail, 100, UpdateActivity.State.Done), force = true)

    fun failed(title: String, detail: String) = show(UpdateActivity(title, detail, null, UpdateActivity.State.Failed), force = true)

    /** Takes it off the screen and out of the notification shade. */
    fun dismiss() {
        _current.value = null
        runCatching { NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID) }
    }

    private fun show(activity: UpdateActivity, force: Boolean) {
        _current.value = activity
        val now = System.currentTimeMillis()
        val percentChanged = activity.percent != lastPercent
        if (!force && (!percentChanged || now - lastPostedAt < MIN_POST_INTERVAL_MS)) return
        lastPostedAt = now
        lastPercent = activity.percent
        logger.d(TAG, "${activity.state} ${activity.title}: ${activity.detail} ${activity.percent?.let { "$it%" } ?: ""}")
        post(activity)
    }

    private fun post(activity: UpdateActivity) {
        val open = PendingIntent.getActivity(
            context,
            REQUEST_OPEN,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra("open_client_mode", true)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val running = activity.state == UpdateActivity.State.Running
        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(
                when (activity.state) {
                    UpdateActivity.State.Running -> android.R.drawable.stat_sys_download
                    UpdateActivity.State.Done -> android.R.drawable.stat_sys_download_done
                    UpdateActivity.State.Failed -> android.R.drawable.stat_notify_error
                },
            )
            .setLargeIcon(null as android.graphics.Bitmap?)
            .setContentTitle(activity.title)
            .setContentText(activity.detail)
            .setStyle(NotificationCompat.BigTextStyle().bigText(activity.detail))
            .setContentIntent(open)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setSilent(true)
            .setOnlyAlertOnce(true)
            .setOngoing(running)
            .setAutoCancel(!running)
            .setShowWhen(!running)
        if (running) {
            val percent = activity.percent
            builder.setProgress(100, percent ?: 0, percent == null)
        } else {
            builder.setTimeoutAfter(FINISHED_VISIBLE_MS)
        }
        try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, builder.build())
        } catch (error: SecurityException) {
            // Notifications turned off for this app: the in-app snackbar still shows it.
            logger.w(TAG, "Couldn't post the update notification: ${error.message}")
        }
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val channel = NotificationChannel(CHANNEL_ID, "App & firmware updates", NotificationManager.IMPORTANCE_LOW).apply {
            description = "Progress of updates the desktop installs on this phone. Silent; never pops up over other apps."
            setShowBadge(false)
            enableVibration(false)
            setSound(null, null)
        }
        (context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).createNotificationChannel(channel)
    }

    companion object {
        private const val TAG = "UpdateProgress"
        private const val CHANNEL_ID = "updates_on_the_go"
        private const val NOTIFICATION_ID = 2027
        private const val REQUEST_OPEN = 2027
        private const val MIN_POST_INTERVAL_MS = 500L

        /** How long a finished update stays in the notification shade and on the screen. */
        const val FINISHED_VISIBLE_MS = 8_000L
    }
}

/** Wording for the update notification and snackbar. */
object UpdateWording {
    /** Where the host stages update files on the phone: this app's own HHTransfer folder. */
    private const val UPDATE_INBOX = "/files/HHTransfer/"

    fun appName(packageName: String, selfPackage: String): String = when (packageName) {
        Constants.SmartNav.PACKAGE -> Constants.SmartNav.DISPLAY_NAME
        selfPackage -> "HHTransfer"
        "" -> "the app"
        else -> packageName
    }

    /** Whether a file the host is sending is an update (an APK or firmware) rather than ordinary data. */
    fun isUpdateFile(path: String): Boolean = path.contains(UPDATE_INBOX)

    fun firmwareStep(step: String): String = FIRMWARE_STEPS[step] ?: step.lowercase().replace('_', ' ').replaceFirstChar { it.uppercase() }

    private val FIRMWARE_STEPS = mapOf(
        "IDLE" to "Starting",
        "PREPARING" to "Closing SmartNav and preparing the receiver",
        "VALIDATING_FILE" to "Checking the firmware file",
        "INITIALIZING" to "Preparing the receiver",
        "FACTORY_CONNECTING" to "Connecting to the receiver",
        "FACTORY_LOADING" to "Loading the receiver's updater",
        "REQUESTING_UPGRADE" to "Requesting the update",
        "ENTERING_SWUG_MODE" to "Entering update mode",
        "REQUESTING_CRC" to "Reading the receiver's checksums",
        "SENDING_CRC" to "Sending the configuration",
        "TRANSFERRING_DATA" to "Writing the firmware",
        "COMPLETING" to "Verifying after the receiver restarts",
        "SUCCESS" to "Done",
        "FAILED" to "Failed",
    )
}
