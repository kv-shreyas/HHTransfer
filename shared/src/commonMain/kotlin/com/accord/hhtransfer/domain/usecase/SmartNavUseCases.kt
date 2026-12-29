package com.accord.hhtransfer.domain.usecase

import com.accord.hhtransfer.domain.model.FolderSize
import com.accord.hhtransfer.domain.model.HostError
import com.accord.hhtransfer.domain.model.PlannedFile
import com.accord.hhtransfer.domain.model.RemoteFile
import com.accord.hhtransfer.domain.model.StorageReport
import com.accord.hhtransfer.domain.repository.RemoteFileRepository

/** Finds the planned files that already exist on the device, listing each remote folder once. */
class FindRemoteConflictsUseCase(private val repository: RemoteFileRepository) {
    suspend operator fun invoke(deviceId: String, files: List<PlannedFile>): Result<List<PlannedFile>> {
        val conflicts = mutableListOf<PlannedFile>()
        for ((directory, planned) in files.groupBy { it.remoteDirectory }) {
            val existing = repository.list(deviceId, directory).fold(
                onSuccess = { listing -> listing.filterNot { it.isDirectory }.mapTo(HashSet()) { it.name } },
                // A folder that is not on the device yet cannot hold conflicts. Losing the device can't be ignored.
                onFailure = { error -> if (error.isConnectionError()) return Result.failure(error) else emptySet() },
            )
            planned.filterTo(conflicts) { it.fileName in existing }
        }
        return Result.success(conflicts)
    }
}

/** Adds up the size of every folder directly under a remote root, largest first. */
class CalculateRemoteStorageUseCase(private val repository: RemoteFileRepository) {
    suspend operator fun invoke(deviceId: String, root: String): Result<StorageReport> = runCatchingHost {
        val entries = repository.list(deviceId, root).getOrThrow()
        val folders = entries.filter { it.isDirectory }
            .map { FolderSize(it.name, sizeOf(deviceId, it)) }
            .sortedByDescending { it.sizeBytes }
        val files = entries.filterNot { it.isDirectory }.map { FolderSize(it.name, it.sizeBytes) }
        StorageReport(totalBytes = files.sumOf { it.sizeBytes } + folders.sumOf { it.sizeBytes }, folders = folders, files = files)
    }

    // The USB link handles one request at a time, so walking the tree in parallel would not be faster.
    private suspend fun sizeOf(deviceId: String, directory: RemoteFile): Long =
        repository.list(deviceId, directory.path).getOrThrow().sumOf { if (it.isDirectory) sizeOf(deviceId, it) else it.sizeBytes }
}

internal fun Throwable.isConnectionError() = this is HostError.NotConnected || this is HostError.ConnectionLost

private inline fun <T> runCatchingHost(block: () -> T): Result<T> =
    try {
        Result.success(block())
    } catch (error: HostError) {
        Result.failure(error)
    }
