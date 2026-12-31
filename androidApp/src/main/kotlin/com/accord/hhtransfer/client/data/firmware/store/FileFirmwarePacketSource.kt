// Ported verbatim from SmartNav_V3 data/firmware/FileFirmwarePacketSource.kt (package names only changed).
package com.accord.hhtransfer.client.data.firmware.store

import com.accord.hhtransfer.client.data.firmware.model.FirmwarePacketSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.RandomAccessFile

class FileFirmwarePacketSource(
    private val filePath: String,
    private val fileOffset: Long,
    private val fileDataLength: Long,
    private val prefix: ByteArray,
    private val packetSize: Int,
    private val padding: Byte
) : FirmwarePacketSource {

    private val totalLength = prefix.size.toLong() + fileDataLength

    override val packetCount: Int =
        ((totalLength + packetSize - 1) / packetSize).toInt()

    override suspend fun readPacket(index: Int): ByteArray = withContext(Dispatchers.IO) {
        require(index in 0 until packetCount) { "Invalid firmware packet index: $index" }
        val packet = ByteArray(packetSize) { padding }
        val packetStart = index.toLong() * packetSize
        val packetEnd = minOf(packetStart + packetSize, totalLength)

        val prefixStart = packetStart.coerceAtMost(prefix.size.toLong()).toInt()
        val prefixEnd = packetEnd.coerceAtMost(prefix.size.toLong()).toInt()
        if (prefixEnd > prefixStart) {
            prefix.copyInto(packet, 0, prefixStart, prefixEnd)
        }

        val dataStart = maxOf(packetStart, prefix.size.toLong()) - prefix.size
        val dataEnd = packetEnd - prefix.size
        if (dataEnd > dataStart) {
            val destinationOffset = (maxOf(packetStart, prefix.size.toLong()) - packetStart).toInt()
            RandomAccessFile(filePath, "r").use { file ->
                file.seek(fileOffset + dataStart)
                file.readFully(packet, destinationOffset, (dataEnd - dataStart).toInt())
            }
        }
        packet
    }
}
