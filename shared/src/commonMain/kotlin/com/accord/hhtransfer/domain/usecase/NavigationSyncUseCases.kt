package com.accord.hhtransfer.domain.usecase

import com.accord.hhtransfer.domain.model.HostError
import com.accord.hhtransfer.domain.model.MergeSummary
import com.accord.hhtransfer.domain.model.RemotePath
import com.accord.hhtransfer.domain.model.SmartNavDatabase
import com.accord.hhtransfer.domain.model.TransferRequest
import com.accord.hhtransfer.domain.repository.FileTransferRepository
import com.accord.hhtransfer.domain.repository.NavigationDataRepository
import com.accord.hhtransfer.domain.repository.RemoteFileRepository

/**
 * Puts the work directory's smartnav.db on a phone. The desktop is the master copy, so the phone's
 * database is replaced, never merged.
 *
 * SmartNav has its database open, so the file is never written in place: it is uploaded next to
 * it as smartnav.db.incoming and then renamed over it. SmartNav notices the new file and reopens
 * its database (DatabaseFolderWatcher). Write-ahead-log side files an older SmartNav may have left
 * are removed first, because SQLite would apply them to the new file.
 */
class PushNavigationDatabaseUseCase(
    private val database: NavigationDataRepository,
    private val transfers: FileTransferRepository,
    private val remote: RemoteFileRepository,
) {
    suspend operator fun invoke(deviceId: String, dbPath: String): Result<Unit> {
        val directory = SmartNavDatabase.REMOTE_DIRECTORY
        val prepared = database.prepareForDevice(dbPath).getOrElse { return Result.failure(it) }

        transfers.execute(deviceId, TransferRequest.SendFile(prepared, directory, SmartNavDatabase.INCOMING_NAME)) {}
            .getOrElse { return Result.failure(it) }

        val before = remote.list(deviceId, directory).getOrElse { return Result.failure(it) }
        for (stale in SmartNavDatabase.STALE_SIDE_FILES) {
            if (before.any { it.name == stale }) {
                remote.delete(deviceId, RemotePath.join(directory, stale)).getOrElse { return Result.failure(it) }
            }
        }

        remote.rename(deviceId, RemotePath.join(directory, SmartNavDatabase.INCOMING_NAME), SmartNavDatabase.FILE_NAME)
            .getOrElse { return Result.failure(it) }

        // The upload only counts once smartnav.db is the new file and nothing is left beside it.
        val after = remote.list(deviceId, directory).getOrElse { return Result.failure(it) }
        val uploaded = before.firstOrNull { it.name == SmartNavDatabase.INCOMING_NAME }?.sizeBytes
        val live = after.firstOrNull { it.name == SmartNavDatabase.FILE_NAME }
        return when {
            after.any { it.name == SmartNavDatabase.INCOMING_NAME } || live == null ->
                Result.failure(HostError.OperationFailed("replace ${SmartNavDatabase.FILE_NAME}"))
            uploaded != null && live.sizeBytes != uploaded ->
                Result.failure(HostError.OperationFailed("replace ${SmartNavDatabase.FILE_NAME} (size differs after the swap)"))
            else -> Result.success(Unit)
        }
    }
}

/** Makes a phone's smartnav.db this computer's master copy, keeping a backup of the one it replaces. */
class PullNavigationDatabaseUseCase(
    private val database: NavigationDataRepository,
    private val transfers: FileTransferRepository,
) {
    suspend operator fun invoke(deviceId: String, dbPath: String): Result<Unit> {
        // The download keeps the phone's file name, smartnav.db, so it must not land in the master's
        // own folder, where it would overwrite the master before it has been checked.
        val downloaded = "${dbPath.substringBeforeLast('/')}/$PULLED_DIR/${SmartNavDatabase.FILE_NAME}"
        val remotePath = RemotePath.join(SmartNavDatabase.REMOTE_DIRECTORY, SmartNavDatabase.FILE_NAME)
        transfers.execute(deviceId, TransferRequest.FetchFile(remotePath, downloaded, SmartNavDatabase.FILE_NAME)) {}
            .getOrElse { return Result.failure(it) }
        return database.importDatabase(downloaded, dbPath, deleteSource = true)
    }

    private companion object {
        const val PULLED_DIR = "pulled"
    }
}

/**
 * Puts only some waypoints and routes on a phone, keeping everything else the phone has. The phone's
 * database is copied here, the chosen items are added to that copy (or update the ones with the same
 * name), and the copy is swapped in the same way as a full push.
 */
class PushSelectedNavigationUseCase(
    private val database: NavigationDataRepository,
    private val transfers: FileTransferRepository,
    private val push: PushNavigationDatabaseUseCase,
) {
    suspend operator fun invoke(
        deviceId: String,
        dbPath: String,
        waypointIds: Collection<Long>,
        routeIds: Collection<Long>,
    ): Result<MergeSummary> {
        // Each phone gets its own folder: phones are updated at the same time.
        val folder = "${dbPath.substringBeforeLast('/')}/$PHONE_COPIES/${deviceId.replace(Regex("[^A-Za-z0-9._-]"), "_")}"
        val phoneCopy = "$folder/${SmartNavDatabase.FILE_NAME}"
        val remotePath = RemotePath.join(SmartNavDatabase.REMOTE_DIRECTORY, SmartNavDatabase.FILE_NAME)
        transfers.execute(deviceId, TransferRequest.FetchFile(remotePath, phoneCopy, SmartNavDatabase.FILE_NAME)) {}
            .getOrElse { return Result.failure(HostError.InvalidInput("Couldn't copy the phone's database to add to it (${it.message}). Push the whole database instead.")) }
        val summary = database.mergeInto(dbPath, phoneCopy, waypointIds, routeIds).getOrElse { return Result.failure(it) }
        return push(deviceId, phoneCopy).map { summary }
    }

    private companion object {
        const val PHONE_COPIES = "phones"
    }
}
