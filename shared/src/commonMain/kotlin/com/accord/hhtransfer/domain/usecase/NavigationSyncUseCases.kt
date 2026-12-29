package com.accord.hhtransfer.domain.usecase

import com.accord.hhtransfer.domain.model.ValidationProblem
import com.accord.hhtransfer.domain.logging.AppLogger
import com.accord.hhtransfer.domain.logging.NoOpLogger
import com.accord.hhtransfer.domain.model.HostError
import com.accord.hhtransfer.domain.model.MergeSummary
import com.accord.hhtransfer.domain.model.RemotePath
import com.accord.hhtransfer.domain.model.SmartNavDatabase
import com.accord.hhtransfer.domain.model.TransferRequest
import com.accord.hhtransfer.domain.repository.FileTransferRepository
import com.accord.hhtransfer.domain.repository.NavigationDataRepository
import com.accord.hhtransfer.domain.repository.RemoteFileRepository
import kotlin.time.TimeSource

/**
 * Puts the work directory's smartnav.db on a device. The desktop is the master copy, so the device's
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
    private val logger: AppLogger = NoOpLogger,
) {
    suspend operator fun invoke(deviceId: String, dbPath: String): Result<Unit> {
        val started = TimeSource.Monotonic.markNow()
        logger.i(TAG, "[$deviceId] === Push smartnav.db START: $dbPath")
        return push(deviceId, dbPath).also { result ->
            result.fold(
                { logger.i(TAG, "[$deviceId] === Push smartnav.db END in ${started.elapsedNow()}") },
                { logger.e(TAG, "[$deviceId] === Push smartnav.db FAILED after ${started.elapsedNow()}: ${it.message}", it) },
            )
        }
    }

    private suspend fun push(deviceId: String, dbPath: String): Result<Unit> {
        val directory = SmartNavDatabase.REMOTE_DIRECTORY
        val prepared = step(deviceId, "prepare the copy for the device") { database.prepareForDevice(dbPath) }
            .getOrElse { return Result.failure(it) }

        step(deviceId, "upload as ${SmartNavDatabase.INCOMING_NAME}") {
            transfers.execute(deviceId, TransferRequest.SendFile(prepared, directory, SmartNavDatabase.INCOMING_NAME)) {}
        }.getOrElse { return Result.failure(it) }

        val before = step(deviceId, "list $directory") { remote.list(deviceId, directory) }.getOrElse { return Result.failure(it) }
        for (stale in SmartNavDatabase.STALE_SIDE_FILES) {
            if (before.any { it.name == stale }) {
                step(deviceId, "delete stale $stale") { remote.delete(deviceId, RemotePath.join(directory, stale)) }
                    .getOrElse { return Result.failure(it) }
            }
        }

        step(deviceId, "rename ${SmartNavDatabase.INCOMING_NAME} over ${SmartNavDatabase.FILE_NAME}") {
            remote.rename(deviceId, RemotePath.join(directory, SmartNavDatabase.INCOMING_NAME), SmartNavDatabase.FILE_NAME)
        }.getOrElse { return Result.failure(it) }

        // The upload only counts once smartnav.db is the new file and nothing is left beside it.
        val after = step(deviceId, "check the swap") { remote.list(deviceId, directory) }.getOrElse { return Result.failure(it) }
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

    /** Runs one step of the push and logs how long it took, so a stuck push shows where it stopped. */
    private suspend fun <T> step(deviceId: String, name: String, action: suspend () -> Result<T>): Result<T> {
        logger.i(TAG, "[$deviceId] push: $name…")
        val started = TimeSource.Monotonic.markNow()
        return action().also { result ->
            result.fold(
                { logger.i(TAG, "[$deviceId] push: $name done in ${started.elapsedNow()}") },
                { logger.w(TAG, "[$deviceId] push: $name failed after ${started.elapsedNow()}: ${it.message}") },
            )
        }
    }

    private companion object {
        const val TAG = "NavigationPush"
    }
}

/** Makes a device's smartnav.db this computer's master copy, keeping a backup of the one it replaces. */
class PullNavigationDatabaseUseCase(
    private val database: NavigationDataRepository,
    private val transfers: FileTransferRepository,
) {
    suspend operator fun invoke(deviceId: String, dbPath: String): Result<Unit> {
        // The download keeps the device's file name, smartnav.db, so it must not land in the master's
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
 * Puts only some waypoints and routes on a device, keeping everything else the device has. The device's
 * database is copied here, the chosen items are added to that copy (or update the ones with the same
 * name), and the copy is swapped in the same way as a full push.
 */
class PushSelectedNavigationUseCase(
    private val database: NavigationDataRepository,
    private val transfers: FileTransferRepository,
    private val push: PushNavigationDatabaseUseCase,
    private val logger: AppLogger = NoOpLogger,
) {
    suspend operator fun invoke(
        deviceId: String,
        dbPath: String,
        waypointIds: Collection<Long>,
        routeIds: Collection<Long>,
    ): Result<MergeSummary> {
        // Each device gets its own folder: devices are updated at the same time.
        val folder = "${dbPath.substringBeforeLast('/')}/$DEVICE_COPIES/${deviceId.replace(Regex("[^A-Za-z0-9._-]"), "_")}"
        val deviceCopy = "$folder/${SmartNavDatabase.FILE_NAME}"
        val remotePath = RemotePath.join(SmartNavDatabase.REMOTE_DIRECTORY, SmartNavDatabase.FILE_NAME)
        logger.i(TAG, "[$deviceId] push selected: fetching the device's ${SmartNavDatabase.FILE_NAME} (${waypointIds.size} waypoints, ${routeIds.size} routes to add)")
        val started = TimeSource.Monotonic.markNow()
        transfers.execute(deviceId, TransferRequest.FetchFile(remotePath, deviceCopy, SmartNavDatabase.FILE_NAME)) {}
            .getOrElse {
                logger.w(TAG, "[$deviceId] push selected: fetch failed after ${started.elapsedNow()}: ${it.message}")
                return Result.failure(HostError.Invalid(ValidationProblem.DeviceDatabaseMergeFailed(it.message.orEmpty())))
            }
        logger.i(TAG, "[$deviceId] push selected: fetched in ${started.elapsedNow()}; merging")
        val summary = database.mergeInto(dbPath, deviceCopy, waypointIds, routeIds).getOrElse {
            logger.w(TAG, "[$deviceId] push selected: merge failed: ${it.message}")
            return Result.failure(it)
        }
        return push(deviceId, deviceCopy).map { summary }
    }

    private companion object {
        const val DEVICE_COPIES = "devices"
        const val TAG = "NavigationPush"
    }
}
