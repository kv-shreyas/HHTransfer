package com.accord.hhtransfer.domain.usecase

import com.accord.hhtransfer.domain.logging.AppLogger
import com.accord.hhtransfer.domain.logging.NoOpLogger
import com.accord.hhtransfer.domain.model.HostError
import com.accord.hhtransfer.domain.model.ValidationProblem
import com.accord.hhtransfer.domain.repository.RemoteFileRepository

/**
 * Deletes everything in a folder on a device (files and folders alike), as an update does first when
 * asked to: the folder is left empty, not removed. A folder that isn't there yet has nothing to clear.
 *
 * Returns how many items were deleted; fails with [ValidationProblem.UpdateFolderNotCleared] when any
 * is left, so the update doesn't go ahead on top of them.
 */
class ClearDeviceFolderUseCase(
    private val remoteFiles: RemoteFileRepository,
    private val logger: AppLogger = NoOpLogger,
) {
    suspend operator fun invoke(deviceId: String, folder: String): Result<Int> {
        val entries = remoteFiles.list(deviceId, folder).getOrElse {
            logger.i(TAG, "[$deviceId] Nothing to clear in $folder: ${it.message}")
            return Result.success(0)
        }
        logger.i(TAG, "[$deviceId] Clearing $folder: ${entries.size} item(s)")
        val left = remoteFiles.deleteUpdateFiles(deviceId, entries.map { it.path }, logger, TAG)
        return if (left.isEmpty()) {
            Result.success(entries.size)
        } else {
            Result.failure(HostError.Invalid(ValidationProblem.UpdateFolderNotCleared(folder, left.size)))
        }
    }

    private companion object {
        const val TAG = "ClearDeviceFolder"
    }
}
