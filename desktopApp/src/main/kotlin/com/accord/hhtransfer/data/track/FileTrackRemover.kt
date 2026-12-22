package com.accord.hhtransfer.data.track

import com.accord.hhtransfer.domain.model.ValidationProblem
import com.accord.hhtransfer.domain.model.HostError
import com.accord.hhtransfer.domain.model.TrackFile
import com.accord.hhtransfer.domain.repository.TrackFileRemover
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Deletes a track log and SmartNav's summary of it (`meta/<name>.meta` beside it), then the `meta`
 * folder if that leaves it empty. A cached copy is dropped on its own: the cache sees the file change.
 */
class FileTrackRemover : TrackFileRemover {

    override suspend fun delete(file: TrackFile): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val track = File(file.path)
            if (track.exists() && !track.delete()) {
                return@withContext Result.failure(HostError.Invalid(ValidationProblem.FileInUse(file.name)))
            }
            val metaDir = File(track.parentFile, "meta")
            File(metaDir, "${track.name}.meta").delete()
            if (metaDir.isDirectory && metaDir.list().isNullOrEmpty()) metaDir.delete()
            Result.success(Unit)
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            Result.failure(HostError.Unexpected(error))
        }
    }
}
