package com.accord.hhtransfer.client.data.usb.protocol

import java.nio.ByteBuffer

/** An app as installed on the client, or [installed] false when it isn't there. */
data class InstalledPackage(
    val packageName: String,
    val installed: Boolean,
    val versionCode: Long = 0,
    val versionName: String = "",
)

/** How a [AppCommandIds.CMD_INSTALL_PACKAGE] ended. */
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
        fun of(code: Byte) = entries.firstOrNull { it.code == code } ?: FAILED
    }
}

data class InstallReply(val result: InstallResult, val message: String, val installedPackage: InstalledPackage)

/**
 * Replies to the package commands, shared by client and host.
 *
 * Package info: `[1: installed][8: versionCode][4: len][versionName][4: len][packageName]`
 * Install:      `[1: result][4: len][message]` followed by a package-info block.
 */
object PackageCommandCodec {

    fun encodePackage(info: InstalledPackage): ByteArray {
        val name = info.versionName.toByteArray(Charsets.UTF_8)
        val pkg = info.packageName.toByteArray(Charsets.UTF_8)
        return ByteBuffer.allocate(1 + 8 + 4 + name.size + 4 + pkg.size)
            .put(if (info.installed) 1 else 0)
            .putLong(info.versionCode)
            .putInt(name.size).put(name)
            .putInt(pkg.size).put(pkg)
            .array()
    }

    fun decodePackage(buffer: ByteBuffer): InstalledPackage {
        val installed = buffer.get() == 1.toByte()
        val code = buffer.long
        val name = buffer.readString()
        val pkg = buffer.readString()
        return InstalledPackage(pkg, installed, code, name)
    }

    fun encodeInstall(reply: InstallReply): ByteArray {
        val message = reply.message.toByteArray(Charsets.UTF_8)
        val info = encodePackage(reply.installedPackage)
        return ByteBuffer.allocate(1 + 4 + message.size + info.size)
            .put(reply.result.code)
            .putInt(message.size).put(message)
            .put(info)
            .array()
    }

    fun decodeInstall(bytes: ByteArray): InstallReply {
        val buffer = ByteBuffer.wrap(bytes)
        val result = InstallResult.of(buffer.get())
        val message = buffer.readString()
        return InstallReply(result, message, decodePackage(buffer))
    }

    private fun ByteBuffer.readString(): String {
        val length = int
        if (length <= 0) return ""
        return ByteArray(length).also { get(it) }.toString(Charsets.UTF_8)
    }
}
