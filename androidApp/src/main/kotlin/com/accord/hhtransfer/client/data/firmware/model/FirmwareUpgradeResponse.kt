// Ported verbatim from SmartNav_V3 domain/model/firmwareUpgrade/FirmwareUpgradeResponse.kt (package names only changed).
package com.accord.hhtransfer.client.data.firmware.model

sealed class FirmwareUpgradeResponse {
    data object SwugInitAck : FirmwareUpgradeResponse()
    data class FactoryLoadRequired(val indicator: String) : FirmwareUpgradeResponse()
    data object SwugModeAck : FirmwareUpgradeResponse()

    data class CRCInfo(
        val crcBytes: ByteArray,
        val navCrc: ByteArray = crcBytes,
        val sig1Crc: ByteArray = ByteArray(4),
        val sig2Crc: ByteArray = ByteArray(4),
        val binaryCrcs: List<ByteArray> = emptyList(),
        val firmwareVersion: ByteArray = ByteArray(3)
    ) : FirmwareUpgradeResponse() {
        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other !is CRCInfo) return false
            return crcBytes.contentEquals(other.crcBytes) &&
                    navCrc.contentEquals(other.navCrc) &&
                    sig1Crc.contentEquals(other.sig1Crc) &&
                    sig2Crc.contentEquals(other.sig2Crc) &&
                    binaryCrcs.contentEquals(other.binaryCrcs) &&
                    firmwareVersion.contentEquals(other.firmwareVersion)
        }

        override fun hashCode(): Int {
            var result = crcBytes.contentHashCode()
            result = 31 * result + navCrc.contentHashCode()
            result = 31 * result + sig1Crc.contentHashCode()
            result = 31 * result + sig2Crc.contentHashCode()
            result = 31 * result + binaryCrcs.fold(1) { hash, crc ->
                31 * hash + crc.contentHashCode()
            }
            result = 31 * result + firmwareVersion.contentHashCode()
            return result
        }

        private fun List<ByteArray>.contentEquals(other: List<ByteArray>): Boolean =
            size == other.size && indices.all { index -> this[index].contentEquals(other[index]) }
    }

    data object PositiveAck : FirmwareUpgradeResponse()
    data object NegativeAck : FirmwareUpgradeResponse()
    data object LastPacketAck : FirmwareUpgradeResponse()
    data object CRCAck : FirmwareUpgradeResponse()
    data object Unknown : FirmwareUpgradeResponse()
}
