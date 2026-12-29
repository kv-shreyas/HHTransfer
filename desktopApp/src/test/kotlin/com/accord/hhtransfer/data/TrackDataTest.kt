package com.accord.hhtransfer.data

import com.accord.hhtransfer.data.track.AtfTrackParser
import com.accord.hhtransfer.data.track.CachingTrackRepository
import com.accord.hhtransfer.data.track.FileTrackRemover
import com.accord.hhtransfer.data.track.FileTrackRepository
import com.accord.hhtransfer.domain.model.HostError
import com.accord.hhtransfer.domain.model.Track
import com.accord.hhtransfer.domain.model.TrackFile
import com.accord.hhtransfer.domain.model.TrackPoint
import com.accord.hhtransfer.domain.repository.TrackRepository
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.io.path.createTempDirectory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertSame
import kotlinx.coroutines.runBlocking

private const val T0 = 1_786_000_000_000L

/** One SmartNav track record, laid out as `LoggingUtil.toTrackPoint` reads it. */
private fun record(timestamp: Long, lat: Float, lon: Float): ByteArray =
    ByteBuffer.allocate(AtfTrackParser.RECORD_SIZE).order(ByteOrder.LITTLE_ENDIAN)
        .putLong(timestamp).putFloat(lat).putFloat(lon)
        .putFloat(920f).putFloat(1.1f).putFloat(0.9f).putFloat(4.5f).putFloat(270f)
        .put(12).put(3).put(0).put(0).putChar('N').put(1).put(2).putShort(0)
        .array()

class TrackDataTest {

    @Test
    fun recordsAreReadLikeSmartNavAndUnusableOnesAreSkipped() {
        val bytes = record(T0, 17.25826f, 78.51122f) +
            record(T0 + 1_000, 0f, 0f) + // no fix yet
            record(T0 + 2_000, Float.NaN, 78f) +
            record(T0 + 3_000, 17.25830f, 78.51130f) +
            record(T0 + 4_000, 17.3f, 78.6f).copyOf(30) // cut off mid-write
        val points = AtfTrackParser.parse(bytes)
        assertEquals(listOf(T0, T0 + 3_000), points.map { it.timestampMs })
        assertEquals(17.25826, points[0].latitude, 1e-5)
        assertEquals(78.51122, points[0].longitude, 1e-5)
    }

    @Test
    fun aFileWithNoPositionsIsRefusedWithAReason() = runBlocking {
        val dir = createTempDirectory("tracks").toFile()
        val empty = File(dir, "empty.atf").apply { writeBytes(record(T0, 0f, 0f)) }
        val result = FileTrackRepository().read(TrackFile("empty.atf", empty.path))
        assertIs<HostError.InvalidInput>(result.exceptionOrNull())
        assertIs<HostError.InvalidInput>(FileTrackRepository().read(TrackFile("gone.atf", File(dir, "gone.atf").path)).exceptionOrNull())
        dir.deleteRecursively()
        Unit
    }

    @Test
    fun aTrackIsReadOnceUntilItsFileChanges() = runBlocking {
        val reads = mutableListOf<String>()
        val source = object : TrackRepository {
            override suspend fun read(file: TrackFile): Result<Track> {
                reads += file.path
                return Result.success(Track(file, listOf(TrackPoint(T0, 1.0, 1.0))))
            }
        }
        var version = 100L to 1L
        val cache = CachingTrackRepository(source, capacity = 2) { version }
        val a = TrackFile("a.atf", "/a.atf")
        val first = cache.read(a).getOrThrow()
        assertSame(first, cache.read(a).getOrThrow(), "kept")
        assertEquals(1, reads.size)

        version = 146L to 2L // fetched again: it grew on the device
        cache.read(a)
        assertEquals(2, reads.size, "read again once changed")

        cache.read(TrackFile("b.atf", "/b.atf"))
        cache.read(TrackFile("c.atf", "/c.atf"))
        cache.read(a)
        assertEquals(listOf("/a.atf", "/a.atf", "/b.atf", "/c.atf", "/a.atf"), reads, "only the last two are kept")
    }

    @Test
    fun deletingATrackAlsoRemovesSmartNavsSummaryOfIt() = runBlocking {
        val dir = createTempDirectory("tracks").toFile()
        val a = File(dir, "a.atf").apply { writeBytes(record(T0, 17f, 78f)) }
        val b = File(dir, "b.atf").apply { writeBytes(record(T0, 17f, 78f)) }
        val meta = File(dir, "meta").apply { mkdirs() }
        File(meta, "a.atf.meta").writeText("x")
        File(meta, "b.atf.meta").writeText("x")

        FileTrackRemover().delete(TrackFile("a.atf", a.path)).getOrThrow()
        assertEquals(listOf("b.atf", "meta"), dir.list()!!.sorted())
        assertEquals(listOf("b.atf.meta"), meta.list()!!.toList())

        FileTrackRemover().delete(TrackFile("b.atf", b.path)).getOrThrow()
        assertEquals(emptyList(), dir.list()!!.toList(), "an emptied meta folder goes too")
        FileTrackRemover().delete(TrackFile("b.atf", b.path)).getOrThrow() // already gone: fine
        dir.deleteRecursively()
        Unit
    }
}
