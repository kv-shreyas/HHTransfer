package com.accord.hhtransfer.client.data.update

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import androidx.core.content.FileProvider
import com.accord.hhtransfer.client.data.logging.UsbLogger
import com.accord.hhtransfer.client.domain.constants.Constants
import com.accord.hhtransfer.client.domain.model.SelfUpdateResult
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
 * Finds the update APK the desktop host copied to [Constants.SelfUpdate.DIR] and hands it to
 * Android's package installer. Looks for the named candidates first, then any APK in the folder.
 */
@Singleton
class ApkSelfUpdateInstaller @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val logger: UsbLogger,
) : SelfUpdateInstaller {

    override suspend fun install(): SelfUpdateResult = withContext(Dispatchers.IO) {
        val apk = findApk() ?: run {
            logger.e(TAG, "Update file not found in ${updateDirs().joinToString { it.path }}")
            return@withContext SelfUpdateResult.NotFound(
                expectedFile = Constants.SelfUpdate.APK_CANDIDATES.first(),
                folder = "${Constants.Storage.SDCARD}/${Constants.SelfUpdate.DIR}",
            )
        }
        logger.i(TAG, "Found update APK: ${apk.absolutePath} (${apk.length()} bytes)")

        // Android 8.0+ asks the user to allow this app to install others, once.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !context.packageManager.canRequestPackageInstalls()) {
            withContext(Dispatchers.Main) { openInstallPermissionSettings() }
            return@withContext SelfUpdateResult.NeedsInstallPermission
        }

        try {
            withContext(Dispatchers.Main) { launchInstaller(apk) }
            logger.i(TAG, "Launched installer for: ${apk.name}")
            SelfUpdateResult.InstallerOpened
        } catch (e: Exception) {
            val reason = e.localizedMessage ?: e.message.orEmpty()
            logger.e(TAG, "Update failed: $reason", e)
            SelfUpdateResult.Failed(reason)
        }
    }

    private fun updateDirs(): List<File> = listOf(
        File(Environment.getExternalStorageDirectory(), Constants.SelfUpdate.DIR),
        File(Constants.Storage.SDCARD, Constants.SelfUpdate.DIR),
    )

    private fun findApk(): File? {
        val dirs = updateDirs()
        for (dir in dirs) {
            for (name in Constants.SelfUpdate.APK_CANDIDATES) {
                File(dir, name).takeIf { it.isFile }?.let { return it }
            }
        }
        return dirs.asSequence()
            .filter { it.isDirectory }
            .mapNotNull { dir -> dir.listFiles { f -> f.isFile && f.name.endsWith(Constants.FileExtensions.APK_SUFFIX, ignoreCase = true) }?.firstOrNull() }
            .firstOrNull()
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
