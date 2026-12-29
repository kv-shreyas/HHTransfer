package com.accord.hhtransfer.data.preview

/**
 * Which way up a JPEG was taken, from its EXIF Orientation tag (1 to 8; 1 when there is none). Phones
 * store most photos sideways and set this tag rather than turn the pixels round.
 */
internal object JpegOrientation {

    fun of(bytes: ByteArray): Int {
        if (bytes.size < 4 || bytes.u8(0) != 0xFF || bytes.u8(1) != 0xD8) return NORMAL
        var at = 2
        while (at + 4 <= bytes.size) {
            if (bytes.u8(at) != 0xFF) return NORMAL
            val marker = bytes.u8(at + 1)
            // The picture data starts (or the file ends) before any EXIF: there is none.
            if (marker == 0xDA || marker == 0xD9) return NORMAL
            val length = bytes.u16(at + 2, littleEndian = false)
            if (length < 2) return NORMAL
            if (marker == 0xE1 && isExif(bytes, at + 4)) return fromTiff(bytes, at + 10, minOf(bytes.size, at + 2 + length))
            at += 2 + length
        }
        return NORMAL
    }

    private fun isExif(bytes: ByteArray, at: Int): Boolean =
        at + 6 <= bytes.size && EXIF_HEADER.indices.all { bytes[at + it] == EXIF_HEADER[it] }

    private fun fromTiff(bytes: ByteArray, start: Int, end: Int): Int {
        if (start + 8 > end) return NORMAL
        val little = when {
            bytes[start] == 'I'.code.toByte() && bytes[start + 1] == 'I'.code.toByte() -> true
            bytes[start] == 'M'.code.toByte() && bytes[start + 1] == 'M'.code.toByte() -> false
            else -> return NORMAL
        }
        val firstDirectory = start + bytes.u32(start + 4, little)
        if (firstDirectory < start || firstDirectory + 2 > end) return NORMAL
        val entries = bytes.u16(firstDirectory, little)
        for (index in 0 until entries) {
            val entry = firstDirectory + 2 + index * 12
            if (entry + 12 > end) break
            if (bytes.u16(entry, little) == ORIENTATION_TAG) return bytes.u16(entry + 8, little).takeIf { it in 1..8 } ?: NORMAL
        }
        return NORMAL
    }

    private fun ByteArray.u8(at: Int): Int = this[at].toInt() and 0xFF

    private fun ByteArray.u16(at: Int, littleEndian: Boolean): Int =
        if (littleEndian) u8(at) or (u8(at + 1) shl 8) else (u8(at) shl 8) or u8(at + 1)

    private fun ByteArray.u32(at: Int, littleEndian: Boolean): Int =
        if (littleEndian) u16(at, true) or (u16(at + 2, true) shl 16) else (u16(at, false) shl 16) or u16(at + 2, false)

    const val NORMAL = 1
    private const val ORIENTATION_TAG = 0x0112
    private val EXIF_HEADER = byteArrayOf('E'.code.toByte(), 'x'.code.toByte(), 'i'.code.toByte(), 'f'.code.toByte(), 0, 0)
}
