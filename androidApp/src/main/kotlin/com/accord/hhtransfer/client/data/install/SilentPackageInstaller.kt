package com.accord.hhtransfer.client.data.install

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageInfo
import android.content.pm.PackageInstaller
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.accord.hhtransfer.client.data.logging.UsbLogger
import com.accord.hhtransfer.client.domain.model.install.AppInstallOutcome
import com.accord.hhtransfer.client.domain.model.install.AppInstallResult
import com.accord.hhtransfer.client.domain.model.install.InstalledApp
import com.accord.hhtransfer.client.domain.repo.AppInstaller
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

private const val TAG = "SilentPackageInstaller"

/**
 * Installs or updates an app from an APK with no prompt on the device.
 *
 * Android only skips the confirmation for an installer holding INSTALL_PACKAGES, which it grants to
 * apps signed with the platform key. Release builds of this app are signed with the handheld's
 * platform key (SQT-APK-Signer), so this works without changing the app being updated. A build
 * without that signature gets [AppInstallResult.NeedsUserAction] back instead of a silent install.
 */
@Singleton
class SilentPackageInstaller @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val logger: UsbLogger,
) : AppInstaller {

    override fun installedApp(packageName: String): InstalledApp {
        val info = installedInfo(packageName) ?: return InstalledApp(packageName, installed = false)
        return InstalledApp(packageName, installed = true, versionCode = info.versionCodeLong(), versionName = info.versionName.orEmpty())
    }

    /** The device's copy of SmartNav (or any app) is never changed by anything but Android's own installer. */
    override suspend fun install(
        apkPath: String,
        expectedPackage: String,
        beforeSelfReplace: suspend (InstalledApp) -> Unit,
    ): AppInstallOutcome = withContext(Dispatchers.IO) {
        val apk = File(apkPath)
        fun reply(result: AppInstallResult, message: String): AppInstallOutcome {
            logger.w(TAG, "Install $result: $message")
            return AppInstallOutcome(result, message, installedApp(expectedPackage))
        }

        logger.i(TAG, "Checking ${apk.path} (${apk.length()} bytes) for ${expectedPackage.ifEmpty { "<any package>" }}")
        if (!apk.isFile || apk.length() == 0L) return@withContext reply(AppInstallResult.Rejected, "The APK isn't on the device (${apk.path}).")
        val archive = archiveInfo(apk) ?: return@withContext reply(AppInstallResult.Rejected, "${apk.name} isn't a valid APK.")
        if (expectedPackage.isNotEmpty() && archive.packageName != expectedPackage) {
            return@withContext reply(AppInstallResult.Rejected, "${apk.name} is ${archive.packageName}, not $expectedPackage.")
        }
        val installed = installedInfo(archive.packageName)
        logger.i(
            TAG,
            "APK: ${archive.packageName} ${archive.versionName} (${archive.versionCodeLong()}); installed: " +
                (installed?.let { "${it.versionName} (${it.versionCodeLong()})" } ?: "none (fresh install)"),
        )
        if (installed != null) {
            val apkSigners = signers(archive)
            logger.d(
                TAG,
                "Signers: apk=${apkSigners.map { it.fingerprint() }} installed=${signers(installed).map { it.fingerprint() }}" +
                    if (apkSigners.isEmpty()) " (archive certificates unreadable; leaving the check to Android)" else "",
            )
            if (!sameSigners(archive, installed)) {
                return@withContext reply(AppInstallResult.Rejected, "${apk.name} is signed with a different key from the installed app, so Android would refuse it.")
            }
            if (archive.versionCodeLong() < installed.versionCodeLong()) {
                return@withContext reply(
                    AppInstallResult.Rejected,
                    "${apk.name} is version ${archive.versionName} (${archive.versionCodeLong()}), older than the installed ${installed.versionName} (${installed.versionCodeLong()}).",
                )
            }
        }

        logger.i(TAG, "Installing ${archive.packageName} ${archive.versionName} (${archive.versionCodeLong()}) from ${apk.path}")
        if (archive.packageName == context.packageName) {
            // Updating this app: Android stops it as the install commits, so this is the last chance to say so.
            logger.i(TAG, "This is an update to this app itself; it will be stopped and restarted by Android")
            beforeSelfReplace(InstalledApp(archive.packageName, installed = true, versionCode = archive.versionCodeLong(), versionName = archive.versionName.orEmpty()))
        }
        val started = System.currentTimeMillis()
        val (status, message) = commit(apk, archive.packageName)
        logger.i(TAG, "Installer answered status=${statusName(status)} ($status) after ${(System.currentTimeMillis() - started) / 1000.0} s: ${message ?: "-"}")
        val result = when (status) {
            PackageInstaller.STATUS_SUCCESS -> AppInstallResult.Installed
            PackageInstaller.STATUS_PENDING_USER_ACTION -> AppInstallResult.NeedsUserAction
            else -> AppInstallResult.Failed
        }
        val text = when (result) {
            AppInstallResult.Installed -> "Installed ${archive.versionName}."
            AppInstallResult.NeedsUserAction ->
                "Android asked for confirmation on the device. This transfer app isn't signed with the handheld's platform key, so it can't install silently."
            else -> "Android's installer failed: ${message ?: "status $status"}."
        }
        val after = installedApp(archive.packageName)
        val summary = "Install of ${archive.packageName} finished: $result ($message); now installed: ${after.versionName} (${after.versionCode})"
        if (result == AppInstallResult.Installed) logger.i(TAG, summary) else logger.w(TAG, summary)
        AppInstallOutcome(result, text, after)
    }

    /** Writes the APK into an installer session, commits it and waits for Android's answer. */
    private suspend fun commit(apk: File, packageName: String): Pair<Int, String?> {
        val installer = context.packageManager.packageInstaller
        val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
            setAppPackageName(packageName)
            setSize(apk.length())
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)
        }
        val sessionId = try {
            installer.createSession(params)
        } catch (error: Exception) {
            logger.e(TAG, "createSession failed for $packageName", error)
            return PackageInstaller.STATUS_FAILURE to "couldn't start an install (${error.message})"
        }
        logger.d(TAG, "Installer session $sessionId created (userActionNotRequired=${Build.VERSION.SDK_INT >= Build.VERSION_CODES.S})")
        return try {
            installer.openSession(sessionId).use { session ->
                val writeStarted = System.currentTimeMillis()
                val written = session.openWrite("base.apk", 0, apk.length()).use { out ->
                    val copied = apk.inputStream().use { it.copyTo(out, 1 shl 16) }
                    session.fsync(out)
                    copied
                }
                logger.d(TAG, "Session $sessionId: wrote $written bytes in ${System.currentTimeMillis() - writeStarted} ms; committing")
                awaitResult(sessionId) { sender -> session.commit(sender) }
            }
        } catch (error: Exception) {
            logger.e(TAG, "Installer session $sessionId failed; abandoning it", error)
            runCatching { installer.abandonSession(sessionId) }
            PackageInstaller.STATUS_FAILURE to error.message
        }
    }

    /** Android reports the outcome to a PendingIntent; this turns that into a return value. */
    private suspend fun awaitResult(sessionId: Int, commit: (android.content.IntentSender) -> Unit): Pair<Int, String?> {
        val action = "${context.packageName}.INSTALL_RESULT.$sessionId"
        return withTimeoutOrNull(INSTALL_TIMEOUT_MS) {
            suspendCancellableCoroutine { continuation ->
                val receiver = object : BroadcastReceiver() {
                    override fun onReceive(c: Context, intent: Intent) {
                        val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)
                        // A pending user action isn't final, but nobody is there to act on it.
                        runCatching { context.unregisterReceiver(this) }
                        if (continuation.isActive) continuation.resume(status to intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE))
                    }
                }
                ContextCompat.registerReceiver(context, receiver, IntentFilter(action), ContextCompat.RECEIVER_NOT_EXPORTED)
                continuation.invokeOnCancellation { runCatching { context.unregisterReceiver(receiver) } }
                // Mutable, so the installer can add the status to it.
                val flags = PendingIntent.FLAG_UPDATE_CURRENT or (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0)
                val pending = PendingIntent.getBroadcast(context, sessionId, Intent(action).setPackage(context.packageName), flags)
                commit(pending.intentSender)
            }
        } ?: run {
            logger.e(TAG, "Session $sessionId: no answer from Android's installer within ${INSTALL_TIMEOUT_MS / 1000} s")
            PackageInstaller.STATUS_FAILURE to "no answer from Android's installer within ${INSTALL_TIMEOUT_MS / 1000} s"
        }
    }

    private fun installedInfo(packageName: String): PackageInfo? = try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.packageManager.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(signingFlags().toLong()))
        } else {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageInfo(packageName, signingFlags())
        }
    } catch (_: PackageManager.NameNotFoundException) {
        null
    }

    private fun archiveInfo(apk: File): PackageInfo? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.packageManager.getPackageArchiveInfo(apk.path, PackageManager.PackageInfoFlags.of(signingFlags().toLong()))
        } else {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageArchiveInfo(apk.path, signingFlags())
        }

    @Suppress("DEPRECATION")
    private fun signingFlags(): Int =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) PackageManager.GET_SIGNING_CERTIFICATES else PackageManager.GET_SIGNATURES

    @Suppress("DEPRECATION")
    private fun signers(info: PackageInfo): Set<String> {
        val signatures = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            info.signingInfo?.apkContentsSigners
        } else {
            info.signatures
        }
        return signatures.orEmpty().map { it.toCharsString() }.toSet()
    }

    /** Android only updates an app with an APK signed by the same key; check first for a clear reason. */
    private fun sameSigners(archive: PackageInfo, installed: PackageInfo): Boolean {
        val apk = signers(archive)
        // Some Android versions don't read an archive's certificates; let the installer decide then.
        return apk.isEmpty() || apk == signers(installed)
    }

    /** A short, stable id for a signing certificate, for logs only. */
    private fun String.fingerprint(): String = "%08x".format(hashCode())

    private fun statusName(status: Int): String = when (status) {
        PackageInstaller.STATUS_SUCCESS -> "SUCCESS"
        PackageInstaller.STATUS_PENDING_USER_ACTION -> "PENDING_USER_ACTION"
        PackageInstaller.STATUS_FAILURE -> "FAILURE"
        PackageInstaller.STATUS_FAILURE_ABORTED -> "FAILURE_ABORTED"
        PackageInstaller.STATUS_FAILURE_BLOCKED -> "FAILURE_BLOCKED"
        PackageInstaller.STATUS_FAILURE_CONFLICT -> "FAILURE_CONFLICT"
        PackageInstaller.STATUS_FAILURE_INCOMPATIBLE -> "FAILURE_INCOMPATIBLE"
        PackageInstaller.STATUS_FAILURE_INVALID -> "FAILURE_INVALID"
        PackageInstaller.STATUS_FAILURE_STORAGE -> "FAILURE_STORAGE"
        else -> "UNKNOWN"
    }

    @Suppress("DEPRECATION")
    private fun PackageInfo.versionCodeLong(): Long =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) longVersionCode else versionCode.toLong()

    private companion object {
        /** Large apps (SmartNav is about 100 MB) take a while to verify and optimise. */
        const val INSTALL_TIMEOUT_MS = 180_000L
    }
}
