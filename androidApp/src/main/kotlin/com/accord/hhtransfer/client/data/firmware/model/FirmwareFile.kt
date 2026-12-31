// Ported verbatim from SmartNav_V3 domain/model/firmwareUpgrade/FirmwareFile.kt (package names only changed).
package com.accord.hhtransfer.client.data.firmware.model

data class FirmwareFile(
    val filePath: String,
    val isValid: Boolean,
    val metadata: FirmwareBinaryMetadata,
    val bootloaderCRC: ByteArray,
    val applicationCRC: ByteArray,
    val navChecksum: ByteArray = ByteArray(4),
    val sig1Checksum: ByteArray = ByteArray(4),
    val sig2Checksum: ByteArray = ByteArray(4),
    val fullPacketSource: FirmwarePacketSource,
    val applicationPacketSource: FirmwarePacketSource
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false

        other as FirmwareFile

        if (isValid != other.isValid) return false
        if (filePath != other.filePath) return false
        if (metadata != other.metadata) return false
        if (!bootloaderCRC.contentEquals(other.bootloaderCRC)) return false
        if (!applicationCRC.contentEquals(other.applicationCRC)) return false
        if (!navChecksum.contentEquals(other.navChecksum)) return false
        if (!sig1Checksum.contentEquals(other.sig1Checksum)) return false
        if (!sig2Checksum.contentEquals(other.sig2Checksum)) return false
        if (fullPacketSource !== other.fullPacketSource) return false
        if (applicationPacketSource !== other.applicationPacketSource) return false

        return true
    }

    override fun hashCode(): Int {
        var result = isValid.hashCode()
        result = 31 * result + filePath.hashCode()
        result = 31 * result + metadata.hashCode()
        result = 31 * result + bootloaderCRC.contentHashCode()
        result = 31 * result + applicationCRC.contentHashCode()
        result = 31 * result + navChecksum.contentHashCode()
        result = 31 * result + sig1Checksum.contentHashCode()
        result = 31 * result + sig2Checksum.contentHashCode()
        result = 31 * result + System.identityHashCode(fullPacketSource)
        result = 31 * result + System.identityHashCode(applicationPacketSource)
        return result
    }
}
