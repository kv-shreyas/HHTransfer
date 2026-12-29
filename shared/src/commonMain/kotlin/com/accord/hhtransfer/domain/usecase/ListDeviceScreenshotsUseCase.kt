package com.accord.hhtransfer.domain.usecase

import com.accord.hhtransfer.domain.model.FileKind
import com.accord.hhtransfer.domain.model.RemoteFile
import com.accord.hhtransfer.domain.model.ScreenshotFolders
import com.accord.hhtransfer.domain.model.SmartNavLayout
import com.accord.hhtransfer.domain.repository.RemoteFileRepository

/**
 * The screenshots saved on a device, newest first: the pictures in SmartNav's [ScreenshotFolders.PATH].
 * A device that has never taken one has no such folder, which is not an error; only a device that
 * can't be read at all is.
 */
class ListDeviceScreenshotsUseCase(private val files: RemoteFileRepository) {

    suspend operator fun invoke(deviceId: String): Result<List<RemoteFile>> {
        val listing = files.list(deviceId, ScreenshotFolders.PATH)
        val found = listing.getOrElse {
            // The folder couldn't be listed: missing, or a device that isn't answering?
            return files.list(deviceId, SmartNavLayout.SDCARD_ROOT).map { emptyList() }
        }
        return Result.success(
            found.filter { FileKind.of(it) == FileKind.Image }
                .sortedWith(compareByDescending<RemoteFile> { it.lastModifiedEpochMs }.thenByDescending { it.name }),
        )
    }
}
