// Ported verbatim from SmartNav_V3 shared/firmwareUpgrade/misc/SwugUtils.kt (package names only changed).
package com.accord.hhtransfer.client.data.firmware.protocol

import android.util.Log
import com.accord.hhtransfer.client.data.firmware.model.FirmwareBinaryMetadata
import java.io.File
import java.io.FileInputStream
import java.io.InputStream
import java.io.RandomAccessFile
import kotlin.experimental.and

class SwugUtils {
    companion object {
        fun calculateChecksum(data: ByteArray): Byte {
            var checksum: Byte = 0
            for (byte in data) {
                checksum = (checksum + byte).toByte()
            }
            return (checksum and 0xFF.toByte())
        }

        fun readAndChunkFileForCompleteUpgrade(
            filePath: String,
            chunkSize: Int,
            offset: Int
        ): List<ByteArray> {
            val file = File(filePath)
            val fileSize = (file.length() - offset - trailerSizeFor(file)).coerceAtLeast(0)
            val fileData = ByteArray(fileSize.toInt())
            FileInputStream(file).use { inputStream ->
                inputStream.skip(offset.toLong())
                inputStream.read(fileData)
            }

            val totalPackets = (fileSize + chunkSize - 1) / chunkSize
            val chunks = mutableListOf<ByteArray>()

            for (i in 0 until totalPackets) {
                val startIdx = (i * chunkSize).toInt()
                val endIdx = minOf(((i + 1) * chunkSize).toInt(), fileSize.toInt())
                val chunk = ByteArray(chunkSize) { SwugConstants.BOOT_MODE_PACKET_PADDING }
                System.arraycopy(fileData, startIdx, chunk, 0, endIdx - startIdx)

                chunks.add(chunk)
            }

            return chunks
        }


        fun readAndChunkFileForApplicationUpgrade(
            filePath: String,
            chunkSize: Int,
            offset: Int
        ): List<ByteArray> {
            val file = File(filePath)
            val fileSize = (file.length() - offset - trailerSizeFor(file)).coerceAtLeast(0)
            val fileData = ByteArray(fileSize.toInt())
            FileInputStream(file).use { inputStream ->
                inputStream.skip(offset.toLong())
                inputStream.read(fileData)
            }

            // Append the provided byte array after the offset
            val headerBytes = createApplicationOnlyHeader(filePath)
            val totalSizeWithHeader = fileSize + headerBytes.size
            val dataWithHeader = ByteArray(totalSizeWithHeader.toInt())
            System.arraycopy(headerBytes, 0, dataWithHeader, 0, headerBytes.size)
            System.arraycopy(fileData, 0, dataWithHeader, headerBytes.size, fileData.size)

            val totalPackets = (totalSizeWithHeader + chunkSize - 1) / chunkSize
            val chunks = mutableListOf<ByteArray>()

            for (i in 0 until totalPackets) {
                val startIdx = (i * chunkSize).toInt()
                val endIdx = ((i + 1) * chunkSize).toInt().coerceAtMost(totalSizeWithHeader.toInt())
                val chunk = ByteArray(chunkSize) { SwugConstants.BOOT_MODE_PACKET_PADDING }
                System.arraycopy(dataWithHeader, startIdx, chunk, 0, endIdx - startIdx)

                chunks.add(chunk)
            }

            return chunks
        }


        fun readCRCBytesFromBin(
            filePath: String,
            metadata: FirmwareBinaryMetadata = FirmwareBinaryMetadataReader.read(filePath)
        ): ByteArray {
            val file = File(filePath)
            val inputStream: InputStream = file.inputStream()

            inputStream.use { inputStream ->
                val bootloaderCrcOffset = metadata.informationHeaderSize + 22
                inputStream.skip(bootloaderCrcOffset.toLong())

                val byteArray = ByteArray(4)
                require(inputStream.read(byteArray) == byteArray.size) {
                    "Firmware bootloader CRC is incomplete"
                }

                return byteArray
            }
        }

        fun readAndChunkFileForFirmwareUpgrade(
            filePath: String,
            chunkSize: Int,
            excludeBootloader: Boolean,
            metadata: FirmwareBinaryMetadata = FirmwareBinaryMetadataReader.read(filePath)
        ): List<ByteArray> {
            val offset =
                if (excludeBootloader) {
                    computeBootLoaderSize(filePath, metadata)
                } else {
                    metadata.informationHeaderSize
                }
            val file = File(filePath)
            // The extended composite format carries configuration (200 bytes) and
            // the composite CRC (4 bytes) after the image payload.  Neither is a
            // C3/C4 data packet; they are sent by the protocol's metadata phase.
            val fileSize = (file.length() - offset - metadata.trailerSize).coerceAtLeast(0)
            val fileData = ByteArray(fileSize.toInt())
            FileInputStream(file).use { inputStream ->
                inputStream.skip(offset.toLong())
                inputStream.read(fileData)
            }

            val headerBytes = if (excludeBootloader) {
                createApplicationOnlyHeader(filePath, metadata)
            } else {
                byteArrayOf()
            }
            val totalSizeWithHeader = fileSize + headerBytes.size
            val dataWithHeader = ByteArray(totalSizeWithHeader.toInt())
            System.arraycopy(headerBytes, 0, dataWithHeader, 0, headerBytes.size)
            System.arraycopy(fileData, 0, dataWithHeader, headerBytes.size, fileData.size)

            val totalPackets = (totalSizeWithHeader + chunkSize - 1) / chunkSize
            val chunks = mutableListOf<ByteArray>()

            for (i in 0 until totalPackets) {
                val startIdx = (i * chunkSize).toInt()
                val endIdx = ((i + 1) * chunkSize).toInt().coerceAtMost(totalSizeWithHeader.toInt())
                val chunk = ByteArray(chunkSize) { SwugConstants.BOOT_MODE_PACKET_PADDING }
                System.arraycopy(dataWithHeader, startIdx, chunk, 0, endIdx - startIdx)

                chunks.add(chunk)
            }

            return chunks
        }

        /** Returns the bytes following the image payload (configuration + CRC). */
        // Note: the 200 customer-configuration bytes and the 4-byte composite
        // CRC that trail the payload are deliberately never read or sent.
        // AccSwugUtility.c has no configuration command at all, and the 5.1
        // utility's SendCustConfigCommand() replays a buffer backed up from the
        // *device*, not bytes taken from the composite binary.

        /**
         * Computes the three C2 checksums exactly as the 5.1 utility does:
         * encryption-info + stored CRC + binary bytes for each module. Binary
         * sizes in the composite include the six encryption/CRC bytes.
         */
        fun readApplicationChecksums(
            filePath: String,
            metadata: FirmwareBinaryMetadata = FirmwareBinaryMetadataReader.read(filePath)
        ): List<ByteArray> = RandomAccessFile(filePath, "r").use { file ->
            val applicationHeaderOffset = computeBootLoaderSize(filePath, metadata)
            file.seek(metadata.informationHeaderSize.toLong())
            val moduleCount = readCompositeModuleCount(file)
            file.seek(applicationHeaderOffset.toLong())
            MutableList(3) { ByteArray(4) }.also { checksums ->
                repeat(moduleCount) { moduleIndex ->
                    val bin1Size = readLittleEndianInt(file)
                    file.skipBytes(4) // Bin1 RAM address
                    val bin2Size = readLittleEndianInt(file)
                    file.skipBytes(4) // Bin2 RAM address
                    var sum = 0L
                    sum += addBinaryChecksumRegion(file, bin1Size)
                    sum += addBinaryChecksumRegion(file, bin2Size)
                    checksums[moduleIndex] = littleEndian32(sum)
                }
            }
        }

        /**
         * C2 always contains NAV, SIG1, and SIG2 checksum slots, but a composite
         * image only stores descriptors for the processors it includes. The 5.1
         * utility reads one descriptor for NAV-only images and three only when a
         * SIG binary bit is set in the composite header.
         */
        private fun readCompositeModuleCount(file: RandomAccessFile): Int {
            val header1 = file.read()
            val header2 = file.read()
            val info = file.read()
            val binaryInfo = file.read()
            require(binaryInfo >= 0) { "Composite binary header is truncated" }
            require(header1 == 'N'.code && header2 == 'I'.code) {
                "Invalid composite binary header"
            }

            return when (info) {
                0xAA -> if ((binaryInfo and 0x3C) != 0) 3 else 1
                0xBB, 0x01 -> 1
                0x03 -> 3
                else -> throw IllegalArgumentException(
                    "Unsupported composite binary info: 0x${info.toString(16)}"
                )
            }
        }

        private fun addBinaryChecksumRegion(file: RandomAccessFile, declaredSize: Int): Long {
            if (declaredSize == 0) return 0
            require(declaredSize >= 6) { "Invalid composite binary size: $declaredSize" }
            var sum = 0L
            repeat(declaredSize) {
                val value = file.read()
                require(value >= 0) { "Composite binary is truncated" }
                sum = (sum + value) and 0xFFFF_FFFFL
            }
            return sum
        }

        private fun readLittleEndianInt(file: RandomAccessFile): Int {
            val b0 = file.read()
            val b1 = file.read()
            val b2 = file.read()
            val b3 = file.read()
            require(b3 >= 0) { "Composite binary descriptor is truncated" }
            return b0 or (b1 shl 8) or (b2 shl 16) or (b3 shl 24)
        }

        private fun littleEndian32(value: Long): ByteArray = byteArrayOf(
            value.toByte(),
            (value ushr 8).toByte(),
            (value ushr 16).toByte(),
            (value ushr 24).toByte()
        )

        private fun trailerSizeFor(file: File): Int = try {
            FirmwareBinaryMetadataReader.read(file.path).trailerSize
        } catch (_: Exception) {
            0
        }

        fun calculateProgressPercentage(currentPacketNumber: Int, totalPackets: Int): Int {
            if (totalPackets == 0) {
                return 100
            }

            val progress = (currentPacketNumber.toDouble() / totalPackets.toDouble()) * 100.0
            return progress.toInt()
        }


        fun calculate32BitChecksum(filePath: String, offset: Int): ByteArray {
            val file = File(filePath)
            val inputStream: InputStream = FileInputStream(file)
            inputStream.skip(offset.toLong())

            val buffer = ByteArray(1024)
            var checksum: Long = 0

            inputStream.use { stream ->
                var bytesRead: Int
                while (stream.read(buffer).also { bytesRead = it } != -1) {
                    for (i in 0 until bytesRead) {
                        checksum += buffer[i].toLong()
                    }
                }
            }

            // Truncate to 32 bits
            checksum = checksum and 0xFFFFFFFF

            // Convert the checksum to a byte array
            val checksumBytes = ByteArray(4)
            checksumBytes[0] = (checksum shr 24).toByte()
            checksumBytes[1] = (checksum shr 16).toByte()
            checksumBytes[2] = (checksum shr 8).toByte()
            checksumBytes[3] = checksum.toByte()

            return checksumBytes
        }


        fun verifyBinaryFileIntegrity(
            filePath: String,
            metadata: FirmwareBinaryMetadata? = null
        ): Boolean {
            try {
                val resolvedMetadata = metadata ?: FirmwareBinaryMetadataReader.read(filePath)
                val bootloaderSizeOffset =
                    resolvedMetadata.informationHeaderSize + SwugConstants.HEADER_INFO_SIZE
                val bootloaderSizeBytes = readBytesFromFile(filePath, bootloaderSizeOffset, 4)
                val bootloaderSize = convertBytesToInt(bootloaderSizeBytes)
                // Read binary size from an offset after the bootloader size
                val applicationHeaderOffset = computeBootLoaderSize(filePath, resolvedMetadata)
                val bin1SizeBytes = readBytesFromFile(filePath, applicationHeaderOffset, 4)
                val bin1Size = convertBytesToInt(bin1SizeBytes)
                // Read bin 2 size from an offset after BOOTLOADER_BIN_OFFSET by 8 bytes
                val bin2SizeOffset = applicationHeaderOffset + 8
                val bin2SizeBytes = readBytesFromFile(filePath, bin2SizeOffset, 4)
                val bin2Size = convertBytesToInt(bin2SizeBytes)
                // Calculate expected file size
                val expectedFileSize =
                    bootloaderSize + bin1Size + bin2Size +
                            resolvedMetadata.informationHeaderSize +
                            SwugConstants.HEADER_INFO_SIZE +
                            SwugConstants.BIN1_INFO +
                            SwugConstants.BIN2_INFO +
                            resolvedMetadata.trailerSize
                // Get actual file size
                val actualFileSize = File(filePath).length()
                Log.i(
                    SwugConstants.DIAGNOSTIC_TAG,
                    "Integrity layout: format=${resolvedMetadata.format}, " +
                            "bootloaderSizeOffset=$bootloaderSizeOffset, bootloaderSize=$bootloaderSize, " +
                            "applicationHeaderOffset=$applicationHeaderOffset, bin1Size=$bin1Size, " +
                            "bin2Size=$bin2Size, trailerSize=${resolvedMetadata.trailerSize}, " +
                            "expectedFileSize=$expectedFileSize, actualFileSize=$actualFileSize"
                )
                // Compare expected and actual file sizes
                return expectedFileSize.toLong() == actualFileSize
            } catch (e: Exception) {
                Log.e(
                    SwugConstants.DIAGNOSTIC_TAG,
                    "Integrity validation exception: ${e.message}",
                    e
                )
                return false
            }
        }

        private fun readBytesFromFile(filePath: String, offset: Int, length: Int): ByteArray {
            val file = File(filePath)
            val inputStream = FileInputStream(file)
            val bytes = ByteArray(length)
            inputStream.use {
                it.skip(offset.toLong())
                it.read(bytes)
            }
            return bytes
        }

        fun createApplicationOnlyHeader(
            filePath: String,
            metadata: FirmwareBinaryMetadata = FirmwareBinaryMetadataReader.read(filePath)
        ): ByteArray {
            val compositeAppHeader = readBytesFromFile(
                filePath,
                metadata.informationHeaderSize,
                SwugConstants.HEADER_INFO_SIZE
            )
            return byteArrayOf(
                compositeAppHeader[0],
                compositeAppHeader[1],
                SwugConstants.APPLICATION_ONLY_INFO,
                compositeAppHeader[3]
            )
        }

        private fun convertBytesToInt(bytes: ByteArray): Int {
            val byte1 = bytes[0].toInt() and 0xFF
            val byte2 = bytes[1].toInt() and 0xFF
            val byte3 = bytes[2].toInt() and 0xFF
            val byte4 = bytes[3].toInt() and 0xFF

            return (byte4 shl 24) or (byte3 shl 16) or (byte2 shl 8) or byte1
        }

        fun computeBootLoaderSize(
            filePath: String,
            metadata: FirmwareBinaryMetadata = FirmwareBinaryMetadataReader.read(filePath)
        ): Int {
            val bootloaderSizeOffset =
                metadata.informationHeaderSize + SwugConstants.HEADER_INFO_SIZE
            val bootloaderSizeBytes = readBytesFromFile(filePath, bootloaderSizeOffset, 4)
            val bootloaderSize = convertBytesToInt(bootloaderSizeBytes)
            val applicationHeaderOffset =
                bootloaderSize + metadata.informationHeaderSize + 20
            Log.d(
                "Ksat_swug",
                "computeBootLoaderSize: $applicationHeaderOffset"
            )

            return applicationHeaderOffset
        }
    }
}
