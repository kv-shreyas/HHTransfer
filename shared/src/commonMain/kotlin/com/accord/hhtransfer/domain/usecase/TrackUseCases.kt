package com.accord.hhtransfer.domain.usecase

import com.accord.hhtransfer.domain.model.DeviceTrack
import com.accord.hhtransfer.domain.model.HostError
import com.accord.hhtransfer.domain.model.Track
import com.accord.hhtransfer.domain.model.TrackFile
import com.accord.hhtransfer.domain.model.TrackLayout
import com.accord.hhtransfer.domain.model.TransferRequest
import com.accord.hhtransfer.domain.model.UsbDevice
import com.accord.hhtransfer.domain.model.ValidationProblem
import com.accord.hhtransfer.domain.model.trackFiles
import com.accord.hhtransfer.domain.repository.LocalWorkspaceRepository
import com.accord.hhtransfer.domain.repository.RemoteFileRepository
import com.accord.hhtransfer.domain.repository.TrackFileRemover
import com.accord.hhtransfer.domain.repository.TrackRepository

/** The track logs in a workspace's `tracks` folder; none when it has no such folder. */
class ListWorkspaceTracksUseCase(private val workspace: LocalWorkspaceRepository) {
    suspend operator fun invoke(workspacePath: String): List<TrackFile> =
        workspace.listFolders(workspacePath).getOrNull()
            ?.firstOrNull { it.name == TrackLayout.FOLDER }
            ?.trackFiles()
            .orEmpty()
}

/** Reads one track log. */
class LoadTrackUseCase(private val tracks: TrackRepository) {
    suspend operator fun invoke(file: TrackFile): Result<Track> = tracks.read(file)
}

/** What a delete did: the files removed, and why any others weren't. */
data class TrackDeletion(val deleted: List<TrackFile>, val failed: Map<TrackFile, Throwable>)

/**
 * Deletes track logs from the workspace. Only files inside its `tracks` folder are touched; anything
 * else (a track opened from elsewhere on disk) is refused, so this never deletes the user's own files.
 */
class DeleteWorkspaceTracksUseCase(private val remover: TrackFileRemover) {
    suspend operator fun invoke(workspacePath: String, files: List<TrackFile>): TrackDeletion {
        val root = "${workspacePath.trimEnd('/')}/${TrackLayout.FOLDER}/"
        val deleted = mutableListOf<TrackFile>()
        val failed = mutableMapOf<TrackFile, Throwable>()
        for (file in files) {
            if (!file.path.startsWith(root) || file.path.contains("/../")) {
                failed[file] = HostError.Invalid(ValidationProblem.TrackOutsideWorkspace(file.name))
                continue
            }
            remover.delete(file).fold(
                onSuccess = { deleted += file },
                onFailure = { failed[file] = it },
            )
        }
        return TrackDeletion(deleted, failed)
    }
}

/**
 * The downloads that copy SmartNav's track logs from each phone into the workspace: one folder per
 * phone under `tracks`, so logs with the same name from different phones don't overwrite each other.
 */
class PlanTrackFetchUseCase {
    operator fun invoke(workspacePath: String, phones: List<UsbDevice>): List<Pair<String, TransferRequest>> =
        phones.map { phone ->
            phone.id to TransferRequest.FetchDirectory(
                remotePath = TrackLayout.REMOTE_PATH,
                localDirectory = "$workspacePath/${TrackLayout.FOLDER}/${TrackLayout.deviceFolder(phone)}",
                directoryName = TrackLayout.FOLDER,
            )
        }

    /** The downloads that copy just [tracks] from [phone] into its folder in the workspace. */
    fun tracks(workspacePath: String, phone: UsbDevice, tracks: List<DeviceTrack>): List<Pair<String, TransferRequest>> {
        val folder = "$workspacePath/${TrackLayout.FOLDER}/${TrackLayout.deviceFolder(phone)}"
        return tracks.map { phone.id to TransferRequest.FetchFile(it.remotePath, "$folder/${it.name}", it.name) }
    }
}

/**
 * The track logs on a device, newest first. A device with no `tracks` folder yet has none; losing
 * the device is an error.
 */
class ListDeviceTracksUseCase(private val remote: RemoteFileRepository) {
    suspend operator fun invoke(deviceId: String): Result<List<DeviceTrack>> =
        remote.list(deviceId, TrackLayout.REMOTE_PATH).fold(
            onSuccess = { files ->
                Result.success(
                    files.filter { !it.isDirectory && TrackLayout.isTrack(it.name) }
                        .map { DeviceTrack(it.name, it.path, it.sizeBytes, it.lastModifiedEpochMs) }
                        .sortedByDescending { it.modifiedAtMs },
                )
            },
            onFailure = { error -> if (error.isConnectionError()) Result.failure(error) else Result.success(emptyList()) },
        )
}

/**
 * SmartNav's replay timing (TrackReplayViewModel): the wait before moving from a point to the next is
 * the recorded gap divided by the speed, never shorter than [MIN_STEP_MS].
 */
object TrackReplayTiming {
    val SPEEDS = listOf(1, 5, 10)
    const val MIN_STEP_MS = 100L

    fun delayAfter(track: Track, index: Int, speed: Int): Long {
        require(speed > 0) { "Speed must be positive" }
        if (index >= track.lastIndex) return 0
        val gap = track.points[index + 1].timestampMs - track.points[index].timestampMs
        return maxOf(gap / speed, MIN_STEP_MS)
    }
}
