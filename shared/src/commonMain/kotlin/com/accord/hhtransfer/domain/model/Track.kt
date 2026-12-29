package com.accord.hhtransfer.domain.model

import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/** Where SmartNav keeps track logs and what they are called. */
object TrackLayout {
    const val EXTENSION = "atf"

    /** SmartNav's folder for track logs, on the device and in the workspace alike. */
    const val FOLDER = "tracks"

    const val REMOTE_PATH = "${SmartNavLayout.APP_ROOT}/$FOLDER"

    fun isTrack(fileName: String): Boolean = fileName.endsWith(".$EXTENSION", ignoreCase = true)

    /**
     * The folder under `tracks` in the workspace that [device]'s logs are fetched into, one per device,
     * so logs with the same name from different devices don't overwrite each other.
     */
    fun deviceFolder(device: UsbDevice): String = device.label.replace(Regex("[^A-Za-z0-9._-]+"), "_").trim('_').ifEmpty { device.id }

    /**
     * Whether [track] from the device whose folder is [deviceFolder] is already among [workspace]'s
     * tracks: one of the same name anywhere in that device's folder.
     */
    fun isOnComputer(track: DeviceTrack, deviceFolder: String, workspace: List<TrackFile>): Boolean {
        val root = "$FOLDER/$deviceFolder"
        return workspace.any { it.name == track.name && (it.location == root || it.location.startsWith("$root/")) }
    }
}

/** A SmartNav track log (`.atf`) in the workspace or elsewhere on disk. */
data class TrackFile(val name: String, val path: String, val sizeBytes: Long = 0, val location: String = "") {
    /** The name without `.atf`, as SmartNav shows it. */
    val title: String get() = if (TrackLayout.isTrack(name)) name.dropLast(TrackLayout.EXTENSION.length + 1) else name
}

/** One logged position: [timestampMs] since the epoch. */
data class TrackPoint(val timestampMs: Long, val latitude: Double, val longitude: Double)

/**
 * A track read from its file, with what SmartNav shows about it. Immutable, so it can be shared
 * between threads and compared by identity.
 */
class Track(val file: TrackFile, val points: List<TrackPoint>) {
    init {
        require(points.isNotEmpty()) { "A track has at least one point" }
    }

    val lastIndex: Int get() = points.lastIndex
    val startedAtMs: Long get() = points.first().timestampMs
    val endedAtMs: Long get() = points.last().timestampMs

    /** SmartNav adds a second, so a track of one point lasts a second. */
    val durationMs: Long get() = endedAtMs - startedAtMs + 1_000

    /** Time from the first point to the last: the replay's length. */
    val replayLengthMs: Long get() = endedAtMs - startedAtMs

    /** Great-circle length along the points, as SmartNav's `haversineDistanceV2` adds it up. */
    val distanceMeters: Double = run {
        var total = 0.0
        for (i in 1 until points.size) total += haversineMeters(points[i - 1], points[i])
        total
    }

    /** Time from the first point to the point at [index], for the replay clock. */
    fun elapsedAt(index: Int): Long = points[index.coerceIn(0, lastIndex)].timestampMs - startedAtMs

    /** The area the track covers. */
    val bounds: GeoBounds = GeoBounds(
        south = points.minOf { it.latitude },
        west = points.minOf { it.longitude },
        north = points.maxOf { it.latitude },
        east = points.maxOf { it.longitude },
    )
}

/** The track logs anywhere in a workspace folder, by name. */
fun LocalFolder.trackFiles(): List<TrackFile> =
    files.filter { TrackLayout.isTrack(it.name) }
        .map { file ->
            val location = if (file.relativeDirectory.isEmpty()) name else "$name/${file.relativeDirectory}"
            TrackFile(file.name, file.path, file.sizeBytes, location)
        }
        .sortedBy { it.name.lowercase() }

private fun haversineMeters(a: TrackPoint, b: TrackPoint): Double {
    val earthRadius = 6_371_000.0
    fun rad(degrees: Double) = degrees * PI / 180.0
    val dLat = rad(b.latitude - a.latitude)
    val dLon = rad(b.longitude - a.longitude)
    val h = sin(dLat / 2).pow(2) + cos(rad(a.latitude)) * cos(rad(b.latitude)) * sin(dLon / 2).pow(2)
    return earthRadius * 2 * atan2(sqrt(h), sqrt(1 - h))
}
