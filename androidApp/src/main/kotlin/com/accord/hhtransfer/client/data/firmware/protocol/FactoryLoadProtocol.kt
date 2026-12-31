// Ported verbatim from SmartNav_V3 shared/firmwareUpgrade/misc/FactoryLoadProtocol.kt (package names only changed).
package com.accord.hhtransfer.client.data.firmware.protocol

import java.io.RandomAccessFile

/** Low level, unframed factory-loader protocol used by the ROM boot loader.
 *
 * The ROM loader is deliberately kept separate from SWUG: it accepts ASCII
 * mode commands and fixed 250-byte binary records on UART0.  Callers should
 * wait for the documented acknowledgement/re-enumeration between steps.
 */
object FactoryLoadProtocol {
    const val ROM_PACKET_SIZE = 250

    // Source 5.1 defines the A -> 0x6D -> G -> NR -> S sequence. Its factory
    // state machine retains a 2-second handshake timeout and restarts from A
    // after a failed initialization. Keep one 30-second bounded entry window
    // so those retries cannot run indefinitely on Android.
    const val INITIAL_READY_TIMEOUT_MILLIS = 30_000L
    const val HANDSHAKE_ACK_TIMEOUT_MILLIS = 2_000L
    const val RESET_RETRY_INTERVAL_MILLIS = 2_000L

    /** 4 x u32 size/address fields + u16 encryption + u32 CRC. */
    private const val BIN_FIELD_BYTES = 16 + 2 + 4
    const val READY_A: Byte = 'A'.code.toByte()
    const val READY_G: Byte = 'G'.code.toByte()
    const val READY_S: Byte = 'S'.code.toByte()
    val BOOTLOADER_SELECT = byteArrayOf(0x6D)
    val NO_RESTORE_COMMAND = byteArrayOf('N'.code.toByte(), 'R'.code.toByte())

    data class FactoryImage(
        val handshake: ByteArray,
        val packets: List<ByteArray>
    ) {
        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other !is FactoryImage) return false
            if (!handshake.contentEquals(other.handshake)) return false
            if (packets.size != other.packets.size) return false
            return packets.indices.all { index ->
                packets[index].contentEquals(other.packets[index])
            }
        }

        override fun hashCode(): Int {
            var result = handshake.contentHashCode()
            result = 31 * result + packets.fold(1) { hash, packet ->
                31 * hash + packet.contentHashCode()
            }
            return result
        }
    }

    fun readBootloaderImage(path: String): FactoryImage {
        val metadata = FirmwareBinaryMetadataReader.read(path)
        return RandomAccessFile(path, "r").use { file ->
            val payloadStart = metadata.informationHeaderSize +
                    SwugConstants.HEADER_INFO_SIZE + BIN_FIELD_BYTES
            file.seek((metadata.informationHeaderSize + SwugConstants.HEADER_INFO_SIZE).toLong())
            val declaredSize = readU32(file)
            require(declaredSize >= 6) { "Composite image has no bootloader payload" }
            val ramAddress = readU32(file)
            val secondSize = readU32(file)
            val secondAddress = readU32(file)
            require(secondSize == 0L) { "Factory bootloader must contain one binary" }
            val encryption = readU16(file)
            val crc = readU32(file)
            val payloadSize = declaredSize - 6
            require(payloadSize <= Int.MAX_VALUE) { "Bootloader payload is too large" }
            // The 0x6F composite ends with a 204-byte trailer (200 customer
            // configuration bytes + 4 CRC bytes). Those bytes belong to the C2
            // configuration command, never to the ROM loader, so the bootloader
            // payload must stay strictly inside the file body.
            val payloadLimit = file.length() - metadata.trailerSize
            require(payloadStart + payloadSize <= payloadLimit) {
                "Bootloader payload would overrun the ${metadata.trailerSize}-byte " +
                        "configuration trailer"
            }
            val payload = ByteArray(payloadSize.toInt())
            file.readFully(payload)

            val fields = longArrayOf(
                1, payloadSize, ramAddress, crc,
                0, secondAddress, 0, encryption
            )
            val checksum = fields.fold(0L) { sum, value -> (sum + value) and 0xFFFF_FFFFL }
            val handshake = ByteArray(9 * 4)
            (fields + checksum).forEachIndexed { index, value ->
                writeU32(handshake, index * 4, value)
            }
            FactoryImage(
                handshake = handshake,
                packets = payload.asList().chunked(ROM_PACKET_SIZE).map { it.toByteArray() }
            )
        }
    }

    private fun readU16(file: RandomAccessFile): Long {
        val b0 = file.read()
        val b1 = file.read()
        require(b1 >= 0) { "Factory image is truncated" }
        return (b0 or (b1 shl 8)).toLong() and 0xFFFF
    }

    private fun readU32(file: RandomAccessFile): Long {
        var value = 0L
        repeat(4) { shift ->
            val byte = file.read()
            require(byte >= 0) { "Factory image is truncated" }
            value = value or ((byte.toLong() and 0xFF) shl (shift * 8))
        }
        return value
    }

    private fun writeU32(target: ByteArray, offset: Int, value: Long) {
        repeat(4) { shift -> target[offset + shift] = (value ushr (shift * 8)).toByte() }
    }

}
