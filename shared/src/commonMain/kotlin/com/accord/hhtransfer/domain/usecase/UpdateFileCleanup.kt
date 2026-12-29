package com.accord.hhtransfer.domain.usecase

import com.accord.hhtransfer.domain.logging.AppLogger
import com.accord.hhtransfer.domain.repository.RemoteFileRepository

/**
 * Deletes the files an "on the Go" update uploaded to a device, once that update has succeeded, so the
 * update folders don't keep a stale APK, firmware or OTA payload (a gigabyte or more) after it.
 *
 * Best effort: the update has already succeeded, so a file that can't be deleted is logged and
 * left behind rather than turning the update into a failure. Every file is tried, even after one fails.
 *
 * @return the paths that could not be deleted (empty when everything was cleared).
 */
internal suspend fun RemoteFileRepository.deleteUpdateFiles(
    deviceId: String,
    paths: List<String>,
    logger: AppLogger,
    tag: String,
): List<String> {
    val left = paths.filter { path ->
        delete(deviceId, path).fold(
            onSuccess = {
                logger.i(tag, "[$deviceId] Cleanup: deleted $path")
                false
            },
            onFailure = {
                logger.w(tag, "[$deviceId] Cleanup: couldn't delete $path: ${it.message}")
                true
            },
        )
    }
    if (left.isNotEmpty()) logger.w(tag, "[$deviceId] Cleanup: ${left.size} of ${paths.size} update file(s) left on the device")
    return left
}
