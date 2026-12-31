package com.accord.hhtransfer.client.data.update

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.accord.hhtransfer.client.R
import com.accord.hhtransfer.client.data.logging.UsbLogger
import com.accord.hhtransfer.client.domain.constants.Constants
import com.accord.hhtransfer.client.domain.model.SelfUpdateResult
import com.accord.hhtransfer.client.domain.model.install.AppInstallResult
import com.accord.hhtransfer.client.domain.repo.AppInstaller
import com.accord.hhtransfer.client.domain.repo.SelfUpdateInstaller
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val TAG = "SelfUpdateInstaller"
private const val APK_MIME_TYPE = "application/vnd.android.package-archive"

/**
 * Finds the update APK the desktop host copied to this app's [Constants.SelfUpdate.INBOX_DIR] (or one
 * put in [Constants.SelfUpdate.DIR]; the named candidates first, then any APK in the folder) and installs it with [AppInstaller]: checked for this
 * app's package, signing key and version first, then installed with no prompt, as a platform-signed
 * build may. Android's own reason comes back when it refuses. Only when Android insists on asking
 * (a build without the platform key) is its install screen opened instead.
 */
@Singleton
class ApkSelfUpdateInstaller @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val installer: AppInstaller,
    private val progress: UpdateProgressReporter,
    private val folders: SelfUpdateFolders,
    private val cleaner: InstalledApkCleaner,
    private val logger: UsbLogger,
) : SelfUpdateInstaller {

    private val title: String get() = progress.text(R.string.update_app_title, Constants.App.NAME)

    /**
     * Shown as it goes, in the update snackbar and notification the desktop's updates use: checking,
     * then installing (as Android stops this app to replace it), or why it wasn't updated.
     */
    override suspend fun install(): SelfUpdateResult = withContext(Dispatchers.IO) {
        progress.started(title, progress.text(R.string.update_self_checking))
        val result = attempt()
        when (result) {
            is SelfUpdateResult.Failed -> progress.failed(progress.text(R.string.update_app_failed, Constants.App.NAME), result.reason)
            is SelfUpdateResult.NotFound ->
                progress.failed(progress.text(R.string.update_app_failed, Constants.App.NAME), progress.text(R.string.update_not_found, result.expectedFile, result.folder))
            // Android's own screens take over from here.
            SelfUpdateResult.NeedsInstallPermission, SelfUpdateResult.InstallerOpened -> progress.dismiss()
            SelfUpdateResult.Installed -> Unit
        }
        result
    }

    private suspend fun attempt(): SelfUpdateResult {
        val apk = findApk() ?: run {
            logger.e(TAG, "Update file not found in ${folders.all().joinToString { it.path }}")
            return SelfUpdateResult.NotFound(
                expectedFile = Constants.SelfUpdate.APK_CANDIDATES.first(),
                folder = folders.all().first().path,
            )
        }
        logger.i(TAG, "Found update APK: ${apk.absolutePath} (${apk.length()} bytes)")

        val reply = installer.install(apk.path, expectedPackage = context.packageName) { incoming ->
            progress.started(title, progress.text(R.string.update_self_installing_here, incoming.versionName))
        }
        when (reply.result) {
            AppInstallResult.Installed -> return SelfUpdateResult.Installed
            AppInstallResult.Rejected, AppInstallResult.Failed -> return SelfUpdateResult.Failed(reply.message)
            AppInstallResult.NeedsUserAction -> logger.w(TAG, "Android wants the update confirmed; opening its install screen")
        }

        // Android 8.0+ asks the user to allow this app to install others, once.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !context.packageManager.canRequestPackageInstalls()) {
            withContext(Dispatchers.Main) { openInstallPermissionSettings() }
            return SelfUpdateResult.NeedsInstallPermission
        }

        return try {
            withContext(Dispatchers.Main) { launchInstaller(apk) }
            logger.i(TAG, "Launched installer for: ${apk.name}")
            SelfUpdateResult.InstallerOpened
        } catch (e: Exception) {
            val reason = e.localizedMessage ?: e.message.orEmpty()
            logger.e(TAG, "Update failed: $reason", e)
            SelfUpdateResult.Failed(reason)
        }
    }

    private fun findApk(): File? {
        for (dir in folders.all()) {
            for (name in Constants.SelfUpdate.APK_CANDIDATES) {
                File(dir, name).takeIf { it.isFile }?.let { return it }
            }
        }
        // The inbox also holds SmartNav's update, so only the named files count there.
        return folders.shared().firstNotNullOfOrNull { cleaner.apksIn(it).firstOrNull() }
    }

    private fun openInstallPermissionSettings() {
        try {
            val intent = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        } catch (e: Exception) {
            logger.e(TAG, "Failed to open install unknown apps settings", e)
        }
    }

    private fun launchInstaller(apk: File) {
        val file = runCatching { apk.canonicalFile }.getOrDefault(apk)
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, APK_MIME_TYPE)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val handlers = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.packageManager.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong()))
        } else {
            context.packageManager.queryIntentActivities(intent, PackageManager.MATCH_DEFAULT_ONLY)
        }
        for (info in handlers) {
            context.grantUriPermission(info.activityInfo.packageName, uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(intent)
    }
}
