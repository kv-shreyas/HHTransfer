package com.accord.hhtransfer.data.track

import com.accord.hhtransfer.domain.model.TrackPoint
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * SmartNav's track log format (`TrackLogger` / `LoggingUtil.toTrackPoint`): fixed 46-byte
 * little-endian records, one per fix, with no header:
 *
 * `[8: timestamp ms][4: lat][4: lon][4: alt][4: vdop][4: hdop][4: speed][4: heading]`
 * `[1: satellites][1: fix][1: jam][1: spoof][2: navigation id][1: nav status][1: mode][2: reserved]`
 */
object AtfTrackParser {
    const val RECORD_SIZE = 46

    /**
     * The positions in a track file. A short last record (a log cut off mid-write) is ignored, and so
     * are records with no fix (0, 0) or an impossible position, which SmartNav never draws either.
     */
    fun parse(bytes: ByteArray): List<TrackPoint> {
        val buffer = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        val count = bytes.size / RECORD_SIZE
        val points = ArrayList<TrackPoint>(count)
        for (record in 0 until count) {
            val at = record * RECORD_SIZE
            val latitude = buffer.getFloat(at + 8).toDouble()
            val longitude = buffer.getFloat(at + 12).toDouble()
            if (latitude.isNaN() || longitude.isNaN()) continue
            if (latitude !in -90.0..90.0 || longitude !in -180.0..180.0) continue
            if (latitude == 0.0 && longitude == 0.0) continue
            points += TrackPoint(buffer.getLong(at), latitude, longitude)
        }
        return points
    }
}
