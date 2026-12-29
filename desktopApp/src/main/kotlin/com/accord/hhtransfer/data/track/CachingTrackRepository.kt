package com.accord.hhtransfer.data.track

import com.accord.hhtransfer.domain.model.Track
import com.accord.hhtransfer.domain.model.TrackFile
import com.accord.hhtransfer.domain.repository.TrackRepository
import java.io.File
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Keeps the last [capacity] tracks read, so switching one off and on, or replaying it again, doesn't
 * read and parse the file again. A file changed on disk since (a log fetched again from the device,
 * where the current one keeps growing) is read again.
 */
class CachingTrackRepository(
    private val delegate: TrackRepository,
    private val capacity: Int = 16,
    private val versionOf: (String) -> Pair<Long, Long> = { path -> File(path).let { it.length() to it.lastModified() } },
) : TrackRepository {

    private class Entry(val version: Pair<Long, Long>, val track: Track)

    private val mutex = Mutex()

    // Access order, so the least recently used track is dropped first.
    private val entries = LinkedHashMap<String, Entry>(capacity, 0.75f, true)

    override suspend fun read(file: TrackFile): Result<Track> {
        val version = versionOf(file.path)
        mutex.withLock { entries[file.path]?.takeIf { it.version == version }?.let { return Result.success(it.track) } }
        return delegate.read(file).onSuccess { track ->
            mutex.withLock {
                entries[file.path] = Entry(version, track)
                while (entries.size > capacity) entries.remove(entries.keys.first())
            }
        }
    }
}
