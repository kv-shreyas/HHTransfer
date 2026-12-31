package com.accord.hhtransfer.client.data.usb.protocol

import com.accord.hhtransfer.client.domain.model.install.AppInstallOutcome
import com.accord.hhtransfer.client.domain.model.install.AppInstallResult
import com.accord.hhtransfer.client.domain.model.install.InstalledApp
import java.nio.ByteBuffer

/** How a [AppCommandIds.CMD_INSTALL_PACKAGE] ended, as its code on the wire. */
enum class InstallResult(val code: Byte) {
    /** Installed; the reply carries the version now on the device. */
    INSTALLED(0),

    /** Not attempted: wrong app, different signing key, older version, or the APK is missing. */
    REJECTED(1),

    /** Android's installer refused or failed. */
    FAILED(2),

    /** Android wants someone to confirm on the device: the client lacks the platform signature. */
    NEEDS_USER_ACTION(3),

    /**
     * The client is installing an update to itself and is about to be stopped by Android. Sent just
     * before the install commits, since no reply can follow it; the package block is the version
     * being installed. The host reconnects and checks that version answers.
     */
    RESTARTING(4),
    ;

    companion object {
        fun of(result: AppInstallResult): InstallResult = when (result) {
            AppInstallResult.Installed -> INSTALLED
            AppInstallResult.Rejected -> REJECTED
            AppInstallResult.Failed -> FAILED
            AppInstallResult.NeedsUserAction -> NEEDS_USER_ACTION
        }
    }
}

/**
 * Replies to the package commands, shared by client and host.
 *
 * Package info: `[1: installed][8: versionCode][4: len][versionName][4: len][packageName]`
 * Install:      `[1: result][4: len][message]` followed by a package-info block.
 */
object PackageCommandCodec {

    fun encodePackage(app: InstalledApp): ByteArray {
        val name = app.versionName.toByteArray(Charsets.UTF_8)
        val pkg = app.packageName.toByteArray(Charsets.UTF_8)
        return ByteBuffer.allocate(1 + 8 + 4 + name.size + 4 + pkg.size)
            .put(if (app.installed) 1 else 0)
            .putLong(app.versionCode)
            .putInt(name.size).put(name)
            .putInt(pkg.size).put(pkg)
            .array()
    }

    fun encodeInstall(outcome: AppInstallOutcome): ByteArray = encodeInstall(InstallResult.of(outcome.result), outcome.message, outcome.app)

    /** [InstallResult.RESTARTING]: this app is about to be replaced by [incoming]. */
    fun encodeRestarting(message: String, incoming: InstalledApp): ByteArray = encodeInstall(InstallResult.RESTARTING, message, incoming)

    private fun encodeInstall(result: InstallResult, message: String, app: InstalledApp): ByteArray {
        val text = message.toByteArray(Charsets.UTF_8)
        val info = encodePackage(app)
        return ByteBuffer.allocate(1 + 4 + text.size + info.size)
            .put(result.code)
            .putInt(text.size).put(text)
            .put(info)
            .array()
    }
}
