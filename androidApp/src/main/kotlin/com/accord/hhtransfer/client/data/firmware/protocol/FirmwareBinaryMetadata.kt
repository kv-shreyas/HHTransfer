// Ported verbatim from SmartNav_V3 shared/firmwareUpgrade/misc/FirmwareBinaryMetadata.kt (package names only changed).
package com.accord.hhtransfer.client.data.firmware.protocol

import android.util.Log
import com.accord.hhtransfer.client.data.firmware.model.CompositeBinaryFormat
import com.accord.hhtransfer.client.data.firmware.model.FirmwareBinaryMetadata
import java.io.File
import java.io.FileInputStream
import java.io.RandomAccessFile

object FirmwareBinaryMetadataReader {
    private const val MIN_HEADER_SIZE = 26
    private const val EXTENDED_HEADER_SIZE = 27

    /** 'N', 'I', no_of_modules, binaries bitmask (M_SWUG_FOURBYTES_HEADERS). */
    private const val NI_INFO_SIZE = 4

    /** 4 x u32 size/address fields of a processor descriptor. */
    private const val BIN_ADDRESS_FIELD_BYTES = 16

    /** M_P2_BIN1_BYTES - the processor 2 descriptor. */
    private const val P2_BIN1_DESCRIPTOR_BYTES = 16

    fun read(filePath: String): FirmwareBinaryMetadata {
        val file = File(filePath)
        require(file.length() >= MIN_HEADER_SIZE) { "Firmware file header is incomplete" }
        val header = ByteArray(EXTENDED_HEADER_SIZE)
        val bytesRead = FileInputStream(file).use { input ->
            var total = 0
            while (total < header.size) {
                val count = input.read(header, total, header.size - total)
                if (count < 0) break
                total += count
            }
            total
        }
        Log.i(
            SwugConstants.DIAGNOSTIC_TAG,
            "Binary header read: bytesRead=$bytesRead, header=" +
                    header.take(bytesRead.coerceAtMost(header.size)).joinToString("") {
                        "%02X".format(it.toInt() and 0xFF)
                    }
        )
        require(bytesRead >= MIN_HEADER_SIZE) { "Firmware file header is incomplete" }
        require(
            header[0] == 0x4E.toByte() &&
                    header[1] == 0x49.toByte() &&
                    header[2] == 0x3D.toByte()
        ) { "Invalid composite binary header" }
        val format = CompositeBinaryFormat.fromMarker(header[3].toInt() and 0xFF)
        require(bytesRead >= format.informationHeaderSize) {
            "Firmware file header does not match ${format.name} format"
        }
        val trailerSize = detectTrailerSize(file, format.informationHeaderSize)
        return when (format) {
            CompositeBinaryFormat.LEGACY -> FirmwareBinaryMetadata(
                format, header[14], header[15], 0, trailerSize
            )

            CompositeBinaryFormat.VERSION_1_7 -> FirmwareBinaryMetadata(
                format, header[15], header[16], header[14], trailerSize
            )
        }
    }

    /**
     * Returns the bytes at the end of the composite that are not firmware
     * payload, computed exactly the way `SendDataPktCmd()` in
     * `Source_3.4/AccSwugUtility.c` derives `g_comp_file_size`:
     *
     * ```c
     * g_comp_file_size = g_data.P1_bin1_size + bl_skip_initial_bytes
     *                  + g_data.P2_bin1_size + M_P2_BIN1_BYTES
     *                  + g_data.P2_bin2_size;
     * // excluding binary file CRC bytes present at last 4 bytes
     * ```
     *
     * with `bl_skip_initial_bytes = binfile_hdr_size + 4 + 16` (46 or 47) and
     * `M_P2_BIN1_BYTES = 16`.
     *
     * The reference never derives the transfer length from the file size, so
     * the 200 customer-configuration bytes and the 4-byte composite CRC that
     * follow the payload are excluded structurally and are never transmitted.
     * They must not be inferred from the 0x6E/0x6F marker either: 0x6E images
     * exist both without the trailer (Composite_binary.bin) and with it
     * (Composite_binary_4p13.bin).
     */
    private fun detectTrailerSize(file: File, informationHeaderSize: Int): Int = try {
        RandomAccessFile(file, "r").use { image ->
            // Processor 1 (bootloader) descriptor: 4 x u32 after the NI info.
            image.seek(informationHeaderSize.toLong() + NI_INFO_SIZE)
            val p1Bin1Size = readU32(image)

            // bl_skip_initial_bytes = header + NI info + 4 x u32
            val blSkipInitialBytes = informationHeaderSize + NI_INFO_SIZE + BIN_ADDRESS_FIELD_BYTES

            // Processor 2 descriptor sits after the processor 1 bin1 body. The
            // declared size already covers the u16 encryption + u32 CRC pair.
            image.seek(blSkipInitialBytes + p1Bin1Size)
            val p2Bin1Size = readU32(image)
            image.skipBytes(4) // P2 bin1 RAM address
            val p2Bin2Size = readU32(image)

            val payloadEnd = p1Bin1Size + blSkipInitialBytes +
                    p2Bin1Size + P2_BIN1_DESCRIPTOR_BYTES + p2Bin2Size

            val remaining = image.length() - payloadEnd
            require(remaining >= 0L) { "Composite payload overruns the file" }
            Log.i(
                SwugConstants.DIAGNOSTIC_TAG,
                "Composite extent: p1Bin1=$p1Bin1Size, p2Bin1=$p2Bin1Size, " +
                        "p2Bin2=$p2Bin2Size, payloadEnd=$payloadEnd, " +
                        "fileSize=${image.length()}, nonPayloadTrailer=$remaining"
            )
            remaining.toInt()
        }
    } catch (error: Exception) {
        Log.w(
            SwugConstants.DIAGNOSTIC_TAG,
            "Composite extent computation failed (${error.message}); assuming no trailer"
        )
        0
    }

    private fun readU32(image: RandomAccessFile): Long {
        var value = 0L
        repeat(4) { shift ->
            val byte = image.read()
            require(byte >= 0) { "Composite section header is truncated" }
            value = value or ((byte.toLong() and 0xFF) shl (shift * 8))
        }
        return value
    }
}
