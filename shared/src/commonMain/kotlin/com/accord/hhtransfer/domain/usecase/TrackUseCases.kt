package com.accord.hhtransfer.domain.usecase

import com.accord.hhtransfer.domain.model.HostError
import com.accord.hhtransfer.domain.model.Track
import com.accord.hhtransfer.domain.model.TrackFile
import com.accord.hhtransfer.domain.model.TrackLayout
import com.accord.hhtransfer.domain.model.TransferRequest
import com.accord.hhtransfer.domain.model.UsbDevice
import com.accord.hhtransfer.domain.model.ValidationProblem
import com.accord.hhtransfer.domain.model.trackFiles
import com.accord.hhtransfer.domain.repository.LocalWorkspaceRepository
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
                localDirectory = "$workspacePath/${TrackLayout.FOLDER}/${folderNameFor(phone)}",
                directoryName = TrackLayout.FOLDER,
            )
        }

    private fun folderNameFor(phone: UsbDevice): String =
        phone.label.replace(Regex("[^A-Za-z0-9._-]+"), "_").trim('_').ifEmpty { phone.id }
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
