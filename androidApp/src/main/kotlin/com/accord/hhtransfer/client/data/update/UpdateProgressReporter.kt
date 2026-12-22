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
import com.accord.hhtransfer.client.domain.model.UpdateActivity
import com.accord.hhtransfer.client.domain.repo.UpdateActivitySource
import androidx.annotation.StringRes
import com.accord.hhtransfer.client.R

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
) : UpdateActivitySource {
    private val _current = MutableStateFlow<UpdateActivity?>(null)
    override val current: StateFlow<UpdateActivity?> = _current.asStateFlow()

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

    /** Text for an update's title or detail, in the phone's language. */
    fun text(@StringRes id: Int, vararg args: Any): String = context.getString(id, *args)

    /** What a firmware update step is called on the phone; an unknown step is shown by its own name. */
    fun firmwareStep(step: String): String =
        FIRMWARE_STEPS[step]?.let { context.getString(it) } ?: step.lowercase().replace('_', ' ').replaceFirstChar { it.uppercase() }

    /** The name to show for [packageName]: SmartNav, this app, or the package name itself. */
    fun appName(packageName: String): String = when (packageName) {
        Constants.SmartNav.PACKAGE -> Constants.SmartNav.DISPLAY_NAME
        context.packageName -> Constants.App.NAME
        "" -> context.getString(R.string.update_the_app)
        else -> packageName
    }

    /** Takes it off the screen and out of the notification shade. */
    override fun dismiss() {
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
            builder.setTimeoutAfter(UpdateActivity.FINISHED_VISIBLE_MS)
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
        val channel = NotificationChannel(CHANNEL_ID, context.getString(R.string.update_channel_name), NotificationManager.IMPORTANCE_LOW).apply {
            description = context.getString(R.string.update_channel_description)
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

        /** The firmware runner's step names, as the phone shows them. */
        private val FIRMWARE_            "IDLE" to R.string.fw_step_starting,
            "PREPARING" to R.string.fw_step_preparing,
            "VALIDATING_FILE" to R.string.fw_step_validating,
            "INITIALIZING" to R.string.fw_step_initializing,
            "FACTORY_CONNECTING" to R.string.fw_step_factory_connecting,
            "FACTORY_LOADING" to R.string.fw_step_factory_loading,
            "REQUESTING_UPGRADE" to R.string.fw_step_requesting_upgrade,
            "ENTERING_SWUG_MODE" to R.string.fw_step_entering_swug,
            "REQUESTING_CRC" to R.string.fw_step_requesting_crc,
            "SENDING_CRC" to R.string.fw_step_sending_crc,
            "TRANSFERRING_DATA" to R.string.fw_step_transferring,
            "COMPLETING" to R.string.fw_step_completing,
            "SUCCESS" to R.string.fw_step_success,
            "FAILED" to R.string.fw_step_failed, = mapOf(
            "IDLE" to R.string.fw_step_starting,
            "PREPARING" to R.string.fw_step_preparing,
            "VALIDATING_FILE" to R.string.fw_step_validating,
            "INITIALIZING" to R.string.fw_step_initializing,
            "FACTORY_CONNECTING" to R.string.fw_step_factory_connecting,
            "FACTORY_LOADING" to R.string.fw_step_factory_loading,
            "REQUESTING_UPGRADE" to R.string.fw_step_requesting_upgrade,
            "ENTERING_SWUG_MODE" to R.string.fw_step_entering_swug,
            "REQUESTING_CRC" to R.string.fw_step_requesting_crc,
            "SENDING_CRC" to R.string.fw_step_sending_crc,
            "TRANSFERRING_DATA" to R.string.fw_step_transferring,
            "COMPLETING" to R.string.fw_step_completing,
            "SUCCESS" to R.string.fw_step_success,
            "FAILED" to R.string.fw_step_failed,
        )
    }
}

/** Wording for the update notification and snackbar. */
object UpdateWording {
    /** Where the host stages update files on the phone: this app's own HHTransfer folder. */
    private const val UPDATE_INBOX = "/files/HHTransfer/"

    /** Whether a file the host is sending is an update (an APK or firmware) rather than ordinary data. */
    fun isUpdateFile(path: String): Boolean = path.contains(UPDATE_INBOX)
}
