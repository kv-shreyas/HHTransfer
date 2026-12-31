// Ported verbatim from SmartNav_V3 domain/model/firmwareUpgrade/FirmwareBinaryMetadata.kt (package names only changed).
package com.accord.hhtransfer.client.data.firmware.model

/**
 * Composite binary information-header variants.
 *
 * Only the header size is a property of the marker. The number of non-payload
 * bytes at the end of the file is NOT: 0x6E images exist both without a trailer
 * (Composite_binary.bin) and with the 204-byte one (Composite_binary_4p13.bin),
 * so it is computed from the declared section sizes instead - exactly as
 * `SendDataPktCmd()` derives `g_comp_file_size` in AccSwugUtility.c.
 */
enum class CompositeBinaryFormat(
    val marker: Int,
    val informationHeaderSize: Int
) {
    LEGACY(0x6E, 26),
    VERSION_1_7(0x6F, 27);

    companion object {
        fun fromMarker(marker: Int): CompositeBinaryFormat =
            entries.firstOrNull { it.marker == marker }
                ?: throw IllegalArgumentException(
                    "Unsupported composite binary format: 0x${marker.toString(16)}"
                )
    }
}

data class FirmwareBinaryMetadata(
    val format: CompositeBinaryFormat,
    val firmwareMajorVersion: Byte,
    val firmwareMinorVersion: Byte,
    val firmwareMinorSubVersion: Byte,
    /**
     * Bytes after the firmware payload that must never be transmitted: the 200
     * customer-configuration bytes plus the 4-byte composite CRC (204 total on
     * current images, 0 on the oldest ones). Measured by
     * [com.accord.hhtransfer.client.data.firmware.protocol.FirmwareBinaryMetadataReader].
     */
    val trailerSize: Int = 0
) {
    val informationHeaderSize: Int get() = format.informationHeaderSize
}
