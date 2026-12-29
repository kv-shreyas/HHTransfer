package com.accord.hhtransfer.client.data.usb.command.handlers

import com.accord.hhtransfer.client.data.update.UpdateProgressReporter
import android.content.Context
import com.example.secureqt.sdk.channel.SecureChannel
import com.example.secureqt.sdk.protocol.CommandPayloadParser
import com.accord.hhtransfer.client.data.logging.UsbLogger
import com.accord.hhtransfer.client.data.usb.command.CommandContext
import com.accord.hhtransfer.client.data.usb.command.ICommandHandler
import com.accord.hhtransfer.client.data.usb.install.SilentPackageInstaller
import com.accord.hhtransfer.client.data.usb.storage.AndroidFilePathResolver
import com.accord.hhtransfer.client.data.usb.storage.SmartNavStorageResolver
import com.accord.hhtransfer.client.data.usb.protocol.AppCommandIds
import com.accord.hhtransfer.client.data.usb.protocol.InstallReply
import com.accord.hhtransfer.client.data.usb.protocol.InstallResult
import com.accord.hhtransfer.client.data.usb.protocol.PackageCommandCodec
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.nio.ByteBuffer
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.accord.hhtransfer.client.R
import com.accord.hhtransfer.client.domain.constants.Constants

private const val TAG = "InstallPackageHandler"

/**
 * [AppCommandIds.CMD_INSTALL_PACKAGE]: installs an APK the host already sent, with no prompt on
 * the device ("Update on the Go"). The reply comes once Android has finished, so the host knows the
 * outcome and the version now installed.
 */
@Singleton
class InstallPackageHandler @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val channel: SecureChannel,
    private val installer: SilentPackageInstaller,
    private val usbLogger: UsbLogger,
    private val progress: UpdateProgressReporter,
) : ICommandHandler {

    override val commandId: Byte = AppCommandIds.CMD_INSTALL_PACKAGE

    override suspend fun handle(payload: ByteBuffer, cmdCtx: CommandContext): Boolean {
        val (apkPath, expectedPackage) = CommandPayloadParser.readTwoStrings(payload)
        val started = System.currentTimeMillis()
        usbLogger.i(TAG, ">>> CMD_INSTALL_PACKAGE: $apkPath (expecting ${expectedPackage.ifEmpty { "<any>" }})")
        val before = installer.packageInfo(expectedPackage)
        usbLogger.i(TAG, "Currently installed: " + if (before.installed) "${before.versionName} (${before.versionCode})" else "not installed")
        // Shown as a silent notification and a snackbar, never a dialog over whatever is on screen.
        val name = progress.appName(expectedPackage)
        progress.started(progress.text(R.string.update_app_title, name), progress.text(R.string.update_app_installing))

        val apk = try {
            localCopy(apkPath)
        } catch (error: Exception) {
            usbLogger.e(TAG, "Couldn't read the uploaded APK $apkPath", error)
            null
        }
        var announcedRestart = false
        val reply = if (apk == null) {
            InstallReply(InstallResult.REJECTED, "The APK $apkPath couldn't be read on the device.", installer.packageInfo(expectedPackage))
        } else {
            try {
                installer.install(apk.file, expectedPackage) { incoming ->
                    // This app is updating itself: Android stops it as the install commits, so no
                    // reply could follow. Tell the host now, so it reconnects straight away.
                    val restarting = InstallReply(
                        InstallResult.RESTARTING,
                        "Installing ${incoming.versionName} (${incoming.versionCode}); HHTransfer restarts to finish.",
                        incoming,
                    )
                    channel.sendSecure(PackageCommandCodec.encodeInstall(restarting))
                    announcedRestart = true
                    usbLogger.i(TAG, "<<< CMD_INSTALL_PACKAGE reply: RESTARTING to ${incoming.versionName} (${incoming.versionCode})")
                    progress.started(progress.text(R.string.update_app_title, Constants.App.NAME), progress.text(R.string.update_self_installing, incoming.versionName))
                }
            } finally {
                if (apk.temporary) apk.file.delete()
            }
        }
        if (announcedRestart) {
            // Still running, so Android didn't replace the app. The host has stopped waiting for a
            // reply; it finds the version unchanged when it reconnects and reports the failure.
            usbLogger.w(TAG, "Self-update didn't stop the app (${reply.result}: ${reply.message}); no second reply is sent")
            return true
        }
        // The uploaded APK is only needed once; free the space after a successful install.
        if (reply.result == InstallResult.INSTALLED && !SmartNavStorageResolver.isSmartNavPath(apkPath)) {
            runCatching { AndroidFilePathResolver.resolve(apkPath).delete() }
                .onSuccess { usbLogger.d(TAG, "Removed uploaded APK $apkPath (deleted=$it)") }
                .onFailure { usbLogger.w(TAG, "Couldn't remove uploaded APK $apkPath", it) }
        }

        if (reply.result == InstallResult.INSTALLED) {
            progress.finished(progress.text(R.string.update_app_done, name), progress.text(R.string.update_now_version, reply.installedPackage.versionName.ifEmpty { "?" }))
        } else {
            progress.failed(progress.text(R.string.update_app_failed, name), reply.message)
        }
        channel.sendSecure(PackageCommandCodec.encodeInstall(reply))
        usbLogger.i(
            TAG,
            "<<< CMD_INSTALL_PACKAGE reply: ${reply.result} in ${(System.currentTimeMillis() - started) / 1000.0} s, " +
                "now ${reply.installedPackage.versionName} (${reply.installedPackage.versionCode}): ${reply.message}",
        )
        return true
    }

    private class LocalApk(val file: File, val temporary: Boolean)

    /** The APK as a file the installer can read: directly, or copied out of SmartNav's storage provider. */
    private suspend fun localCopy(path: String): LocalApk? = withContext(Dispatchers.IO) {
        if (!SmartNavStorageResolver.isSmartNavPath(path)) {
            val file = AndroidFilePathResolver.resolve(path)
            if (file.isFile && file.canRead()) {
                usbLogger.i(TAG, "Reading APK directly from ${file.path} (${file.length()} bytes)")
                return@withContext LocalApk(file, temporary = false)
            }
            usbLogger.w(TAG, "${file.path} isn't a readable file (exists=${file.exists()}); trying SmartNav's storage provider")
        }
        val input = SmartNavStorageResolver.openInputStream(context, path)
        if (input == null) {
            usbLogger.w(TAG, "SmartNav's storage provider couldn't open $path")
            return@withContext null
        }
        val copy = File(File(context.cacheDir, "install").apply { mkdirs() }, File(path).name.ifEmpty { "update.apk" })
        val copyStarted = System.currentTimeMillis()
        val bytes = input.use { source -> copy.outputStream().use { source.copyTo(it, 1 shl 16) } }
        usbLogger.i(TAG, "Copied $bytes bytes from SmartNav storage to ${copy.path} in ${System.currentTimeMillis() - copyStarted} ms")
        LocalApk(copy, temporary = true)
    }
}
