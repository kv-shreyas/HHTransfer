package com.accord.hhtransfer.client.data.firmware.receiver

/**
 * Picks the receiver's `$ACVER` reply out of its output, as SmartNav_V3's L5MessageParserNew does:
 * `$ACVER,<module id>,<serial>,<model>,<software version>,<hardware version>,<build date>,<crc>*cs`.
 * The sentence can arrive split over blocks, so text is kept until it is complete.
 */
class AcverParser {
    private val pending = StringBuilder()

    /** Feeds one block; returns the software (firmware) version once a whole ACVER sentence is in. */
    fun feed(block: ByteArray): String? {
        pending.append(String(block, Charsets.ISO_8859_1))
        val start = pending.indexOf(HEADER)
        if (start < 0) {
            // Keep only what could still be the start of a header.
            val keep = minOf(pending.length, HEADER.length - 1)
            pending.delete(0, pending.length - keep)
            return null
        }
        if (start > 0) pending.delete(0, start)
        val end = pending.indexOfAny(charArrayOf('*', '\r', '\n'))
        if (end < 0) {
            if (pending.length > MAX_LENGTH) pending.setLength(0)
            return null
        }
        val fields = pending.substring(0, end).split(',')
        pending.delete(0, end + 1)
        if (fields.size < FIELD_COUNT) return null
        return fields[4].trim().takeIf { it.isNotBlank() && it != "--" && it != "-" }
    }

    private companion object {
        const val HEADER = "\$ACVER"
        const val FIELD_COUNT = 8
        const val MAX_LENGTH = 512
    }
}
