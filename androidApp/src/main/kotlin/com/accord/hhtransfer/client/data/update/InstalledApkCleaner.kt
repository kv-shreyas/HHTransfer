package com.accord.hhtransfer.client.data.update

import android.content.Context
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import com.accord.hhtransfer.client.data.logging.UsbLogger
import com.accord.hhtransfer.client.domain.constants.Constants
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

private const val TAG = "InstalledApkCleaner"

/**
 * Deletes update APKs that have been installed: of those given, each that is [packageName] at the
 * version now installed or older. A newer one still waiting to be installed, another app's, or a file
 * that isn't an APK is kept; nothing is deleted while [packageName] isn't installed.
 */
@Singleton
class InstalledApkCleaner @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val logger: UsbLogger,
) {
    fun removeInstalled(packageName: String, apks: List<File>) {
        val installed = try {
            versionCode(context.packageManager.getPackageInfo(packageName, 0))
        } catch (_: PackageManager.NameNotFoundException) {
            return
        }
        apks.distinctBy { it.absolutePath }.filter { it.isFile }.forEach { apk ->
            val archive = runCatching { context.packageManager.getPackageArchiveInfo(apk.path, 0) }.getOrNull()
            if (archive?.packageName != packageName || versionCode(archive) > installed) return@forEach
            if (apk.delete()) logger.i(TAG, "Removed installed update ${apk.path}") else logger.w(TAG, "Couldn't remove installed update ${apk.path}")
        }
    }

    /** The APKs directly in [dir], or none when it isn't there. */
    fun apksIn(dir: File): List<File> =
        dir.listFiles { f -> f.isFile && f.name.endsWith(Constants.FileExtensions.APK_SUFFIX, ignoreCase = true) }.orEmpty().toList()

    @Suppress("DEPRECATION")
    private fun versionCode(info: PackageInfo): Long =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) info.longVersionCode else info.versionCode.toLong()
}
