package com.accord.hhtransfer.data.track

import com.accord.hhtransfer.domain.model.ValidationProblem
import com.accord.hhtransfer.domain.model.HostError
import com.accord.hhtransfer.domain.model.Track
import com.accord.hhtransfer.domain.model.TrackFile
import com.accord.hhtransfer.domain.repository.TrackRepository
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Reads track logs from disk, off the main thread. */
class FileTrackRepository : TrackRepository {

    override suspend fun read(file: TrackFile): Result<Track> = withContext(Dispatchers.IO) {
        try {
            val source = File(file.path)
            if (!source.isFile) return@withContext Result.failure(HostError.Invalid(ValidationProblem.FileGone(file.name)))
            val points = AtfTrackParser.parse(source.readBytes())
            if (points.isEmpty()) {
                return@withContext Result.failure(HostError.Invalid(ValidationProblem.TrackHasNoPositions(file.name)))
            }
            Result.success(Track(file, points))
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            Result.failure(HostError.Unexpected(error))
        }
    }
}
