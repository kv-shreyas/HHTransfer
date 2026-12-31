// Ported verbatim from SmartNav_V3 shared/firmwareUpgrade/misc/SwugFrameDecoder.kt (package names only changed).
package com.accord.hhtransfer.client.data.firmware.protocol

/**
 * Incremental decoder for SWUG responses. USB/UART callbacks are allowed to
 * split a frame or coalesce several frames; callers should feed every raw
 * callback and process the returned complete frames.
 */
class SwugFrameDecoder {
    private var buffer = ByteArray(0)

    fun append(bytes: ByteArray): List<ByteArray> {
        if (bytes.isEmpty()) return emptyList()
        buffer += bytes
        val messages = mutableListOf<ByteArray>()
        while (true) {
            val frameStart = findHeader(buffer)
            val factoryLoadIndicator = findFactoryLoadIndicator(buffer)

            if (factoryLoadIndicator != null &&
                (frameStart < 0 || factoryLoadIndicator.startIndex < frameStart)
            ) {
                messages += buffer.copyOfRange(
                    factoryLoadIndicator.startIndex,
                    factoryLoadIndicator.endExclusive
                )
                buffer = buffer.copyOfRange(factoryLoadIndicator.endExclusive, buffer.size)
                continue
            }

            if (frameStart < 0) {
                // Retain enough data to recognize an ASCII indicator split
                // across receiver callbacks, as well as a partial SWUG header.
                buffer = buffer.takeLast(MAX_PENDING_INDICATOR_BYTES).toByteArray()
                break
            }
            if (frameStart > 0) buffer = buffer.copyOfRange(frameStart, buffer.size)
            if (buffer.size < 4) break
            val type = buffer[3].toInt() and 0xff
            val length = when (type) {
                0xD1 -> 12
                0xD2, 0xD3, 0xD4 -> 10
                0xD5 -> SwugConstants.SWUG_CRC_RESPONSE_SIZE
                else -> {
                    buffer = buffer.copyOfRange(1, buffer.size); continue
                }
            }
            if (buffer.size < length) break
            messages += buffer.copyOfRange(0, length)
            buffer = buffer.copyOfRange(length, buffer.size)
        }
        return messages
    }

    fun clear() {
        buffer = ByteArray(0)
    }

    private fun findHeader(data: ByteArray): Int {
        for (i in 0 until (data.size - 1).coerceAtLeast(0))
            if (data[i] == 0x74.toByte() && data[i + 1] == 0x8B.toByte()) return i
        return -1
    }

    internal data class FactoryLoadIndicator(
        val startIndex: Int,
        val endExclusive: Int,
        val description: String
    )

    internal companion object {
        private val BOOT_FAIL = "BOOT_FAIL".toByteArray(Charsets.US_ASCII)
        private val A07 = "A07".toByteArray(Charsets.US_ASCII)
        private val A17 = "A17".toByteArray(Charsets.US_ASCII)
        private const val A_PATTERN_SIZE = 9
        private const val MAX_PENDING_INDICATOR_BYTES = 8

        /**
         * Finds the erased-flash indications used by the 3.4 command-line and
         * 5.1 desktop reference utilities. The A0X1X2X3X form covers values
         * such as the observed A02152438 without depending on variable digits.
         */
        fun findFactoryLoadIndicator(data: ByteArray): FactoryLoadIndicator? {
            var earliest: FactoryLoadIndicator? = null

            fun consider(startIndex: Int, size: Int, description: String) {
                val current = earliest
                if (startIndex >= 0 && (current == null || startIndex < current.startIndex)) {
                    earliest = FactoryLoadIndicator(
                        startIndex = startIndex,
                        endExclusive = startIndex + size,
                        description = description
                    )
                }
            }

            consider(data.indexOfSequence(BOOT_FAIL), BOOT_FAIL.size, "BOOT_FAIL")
            consider(data.indexOfSequence(A07), A07.size, "A07")
            consider(data.indexOfSequence(A17), A17.size, "A17")

            for (index in 0..data.size - A_PATTERN_SIZE) {
                if (data[index] == 'A'.code.toByte() &&
                    data[index + 1] == '0'.code.toByte() &&
                    data[index + 3] == '1'.code.toByte() &&
                    data[index + 5] == '2'.code.toByte() &&
                    data[index + 7] == '3'.code.toByte()
                ) {
                    consider(index, A_PATTERN_SIZE, "A0X1X2X3X")
                    break
                }
            }
            return earliest
        }

        private fun ByteArray.indexOfSequence(sequence: ByteArray): Int {
            if (sequence.isEmpty() || size < sequence.size) return -1
            for (start in 0..size - sequence.size) {
                if (sequence.indices.all { offset -> this[start + offset] == sequence[offset] }) {
                    return start
                }
            }
            return -1
        }
    }
}
