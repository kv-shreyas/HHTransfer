package com.accord.hhtransfer.domain.usecase

import com.accord.hhtransfer.domain.model.DeviceDataLayout
import com.accord.hhtransfer.domain.model.DeviceInfo
import com.accord.hhtransfer.domain.model.HostError
import com.accord.hhtransfer.domain.model.RemotePath
import com.accord.hhtransfer.domain.model.SmartNavDatabase
import com.accord.hhtransfer.domain.model.SmartNavLayout
import com.accord.hhtransfer.domain.model.StorageReport
import com.accord.hhtransfer.domain.model.TransferRequest
import com.accord.hhtransfer.domain.model.ValidationProblem
import com.accord.hhtransfer.domain.repository.DeviceInfoRepository
import com.accord.hhtransfer.domain.repository.FileTransferRepository
import com.accord.hhtransfer.domain.repository.LocalFileRepository

/**
 * Fetches a device's smartnav.db into that device's working copy in temporary storage (not the
 * workspace), replacing what was there. The device itself is not changed. Leftover SQLite side
 * files of the old copy are removed first: beside the new file, SQLite would apply them to it.
 */
class FetchDeviceDatabaseUseCase(
    private val transfers: FileTransferRepository,
    private val localFiles: LocalFileRepository,
) {
    /** Returns the path of the working copy. */
    suspend operator fun invoke(deviceId: String, cacheRoot: String): Result<String> {
        val copy = DeviceDataLayout.deviceCopy(cacheRoot, deviceId)
        for (suffix in SIDE_FILES) {
            localFiles.delete(copy + suffix).getOrElse { return Result.failure(it) }
        }
        val remotePath = RemotePath.join(SmartNavDatabase.REMOTE_DIRECTORY, SmartNavDatabase.FILE_NAME)
        transfers.execute(deviceId, TransferRequest.FetchFile(remotePath, copy, SmartNavDatabase.FILE_NAME)) {}
            .getOrElse { error ->
                return Result.failure(HostError.Invalid(ValidationProblem.DeviceDatabaseFetchFailed(error.message.orEmpty())))
            }
        return Result.success(copy)
    }

    private companion object {
        val SIDE_FILES = listOf("-journal", "-wal", "-shm")
    }
}

/**
 * Puts a device's edited working copy back on that device. It is the same swap as pushing the
 * workspace database: uploaded beside the live file, then renamed over it, so SmartNav reopens it.
 */
class SaveDeviceDatabaseUseCase(private val push: PushNavigationDatabaseUseCase) {
    suspend operator fun invoke(deviceId: String, cacheRoot: String): Result<Unit> =
        push(deviceId, DeviceDataLayout.deviceCopy(cacheRoot, deviceId))
}

/** A connected device's details, as SmartNav's About screen shows them: versions, serial and battery. */
class GetDeviceInfoUseCase(private val repository: DeviceInfoRepository) {
    suspend operator fun invoke(deviceId: String): Result<DeviceInfo> = repository.deviceInfo(deviceId)
}

/** How much of a device SmartNav takes: its whole app folder, folder by folder. */
class CalculateDeviceStorageUseCase(private val calculate: CalculateRemoteStorageUseCase) {
    suspend operator fun invoke(deviceId: String): Result<StorageReport> = calculate(deviceId, SmartNavLayout.APP_ROOT)
}
