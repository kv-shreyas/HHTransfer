// Ported verbatim from SmartNav_V3 domain/model/firmwareUpgrade/FirmwarePacketSource.kt (package names only changed).
package com.accord.hhtransfer.client.data.firmware.model

/** Random-access packet source so retries can reread one packet without loading the image twice. */
interface FirmwarePacketSource {
    val packetCount: Int
    suspend fun readPacket(index: Int): ByteArray
}
