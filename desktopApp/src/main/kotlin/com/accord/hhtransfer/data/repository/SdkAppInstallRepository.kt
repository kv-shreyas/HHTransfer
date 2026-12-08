package com.accord.hhtransfer.data.repository

import com.accord.hhtransfer.domain.logging.AppLogger
import com.accord.hhtransfer.domain.logging.NoOpLogger
import com.accord.hhtransfer.domain.model.HostError
import com.accord.hhtransfer.domain.model.InstallOutcome
import com.accord.hhtransfer.domain.model.InstallResult
import com.accord.hhtransfer.domain.model.InstalledApp
import com.accord.hhtransfer.domain.repository.AppInstallRepository
import java.nio.ByteBuffer
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.withTimeoutOrNull

/**
 * The HHTransfer app's package commands (its AppCommandIds and PackageCommandCodec):
 *
 * - `0x12` package info: request `[4: len][packageName]`,
 *   reply `[1: installed][8: versionCode][4: len][versionName][4: len][packageName]`
 * - `0x13` install: request `[4: len][apkPath][4: len][packageName]`,
 *   reply `[1: result][4: len][message]` then a package-info block. Result 0 installed, 1 rejected,
 *   2 failed, 3 needs someone to confirm on the phone, 4 restarting: the transfer app is installing an
 *   update to itself and Android is about to stop it (the block is the version being installed).
 */
class SdkAppInstallRepository(
    private val logger: AppLogger = NoOpLogger,
    private val client: ClientProvider,
    private val links: DeviceLinks = DeviceLinks(client, logger),
) : AppInstallRepository {

    override suspend fun installedApp(deviceId: String, packageName: String): Result<InstalledApp> = sdkResult {
        logger.d(TAG, "[$deviceId] >>> 0x12 GET_PACKAGE_INFO $packageName (timeout ${INFO_TIMEOUT_MS} ms)")
        val started = System.currentTimeMillis()
        // The timeout starts once it is this command's turn on the link, not while it waits behind a transfer.
        val reply = links.exclusive(deviceId, "0x12 GET_PACKAGE_INFO") {
            withTimeoutOrNull(INFO_TIMEOUT_MS.milliseconds) {
                client.require(deviceId).executeCustomCommand(CMD_GET_PACKAGE_INFO, strings(packageName))
            }
        } ?: run {
            logger.w(TAG, "[$deviceId] 0x12 GET_PACKAGE_INFO: no answer in ${INFO_TIMEOUT_MS} ms; the transfer app is probably too old")
            throw HostError.InvalidInput(
                "The HHTransfer app on this phone doesn't support Update on the Go. Install its latest version on the phone first.",
            )
        }
        logged(deviceId, "0x12 reply", reply) { decodePackage(ByteBuffer.wrap(reply)) }.also {
            logger.d(TAG, "[$deviceId] <<< 0x12 ${reply.size} bytes in ${System.currentTimeMillis() - started} ms: installed=${it.installed} ${it.versionName} (${it.versionCode})")
        }
    }

    override suspend fun install(deviceId: String, apkPath: String, packageName: String): Result<InstallOutcome> = sdkResult {
        // The phone answers once Android has installed the app, which can take a few minutes for a
        // large app. Waiting longer than the phone does means its answer is never left unread.
        logger.i(TAG, "[$deviceId] >>> 0x13 INSTALL_PACKAGE $apkPath as $packageName (timeout ${INSTALL_TIMEOUT_MS / 1000} s)")
        val started = System.currentTimeMillis()
        val reply = links.exclusive(deviceId, "0x13 INSTALL_PACKAGE") {
            withTimeoutOrNull(INSTALL_TIMEOUT_MS.milliseconds) {
                client.require(deviceId).executeCustomCommand(CMD_INSTALL_PACKAGE, strings(apkPath, packageName))
            }
        } ?: run {
            logger.e(TAG, "[$deviceId] 0x13 INSTALL_PACKAGE: no answer from the phone in ${INSTALL_TIMEOUT_MS / 1000} s")
            throw HostError.OperationFailed("install $packageName (no answer from the phone)")
        }
        logged(deviceId, "0x13 reply", reply) {
            val buffer = ByteBuffer.wrap(reply)
            val code = buffer.get().toInt()
            val result = when (code) {
                0 -> InstallResult.Installed
                1 -> InstallResult.Rejected
                3 -> InstallResult.NeedsUserAction
                4 -> InstallResult.Restarting
                else -> InstallResult.Failed
            }
            val message = buffer.readString()
            InstallOutcome(result, message, decodePackage(buffer)).also {
                logger.i(
                    TAG,
                    "[$deviceId] <<< 0x13 result=$code ($result) in ${(System.currentTimeMillis() - started) / 1000.0} s, " +
                        "now ${it.app.versionName} (${it.app.versionCode}): $message",
                )
            }
        }
    }

    private fun strings(vararg values: String): ByteArray {
        val encoded = values.map { it.toByteArray(Charsets.UTF_8) }
        val buffer = ByteBuffer.allocate(encoded.sumOf { 4 + it.size })
        encoded.forEach { buffer.putInt(it.size).put(it) }
        return buffer.array()
    }

    private fun decodePackage(buffer: ByteBuffer): InstalledApp {
        val installed = buffer.get() == 1.toByte()
        val versionCode = buffer.long
        val versionName = buffer.readString()
        val packageName = buffer.readString()
        return InstalledApp(packageName, installed, versionCode, versionName)
    }

    private fun ByteBuffer.readString(): String {
        val length = int
        if (length <= 0) return ""
        return ByteArray(length).also { get(it) }.toString(Charsets.UTF_8)
    }

    private fun ClientProvider.require(deviceId: String) = this(deviceId) ?: run {
        logger.w(TAG, "[$deviceId] not connected")
        throw HostError.NotConnected()
    }

    /** Decodes a reply, logging it in hex when it doesn't match the expected layout. */
    private inline fun <T> logged(deviceId: String, what: String, reply: ByteArray, decode: () -> T): T = try {
        decode()
    } catch (error: Exception) {
        logger.e(TAG, "[$deviceId] Malformed $what (${reply.size} bytes): ${reply.toHex()}", error)
        throw error
    }

    private fun ByteArray.toHex(): String = take(64).joinToString(" ") { "%02x".format(it) } + if (size > 64) " …" else ""

    private companion object {
        const val TAG = "SdkAppInstall"
        const val CMD_GET_PACKAGE_INFO: Byte = 0x12
        const val CMD_INSTALL_PACKAGE: Byte = 0x13

        /** A transfer app that knows the command answers at once; one that doesn't never answers. */
        const val INFO_TIMEOUT_MS = 8_000L

        /** Longer than the phone's own 3 minute limit, plus copying the APK out of storage. */
        const val INSTALL_TIMEOUT_MS = 300_000L
    }
}
