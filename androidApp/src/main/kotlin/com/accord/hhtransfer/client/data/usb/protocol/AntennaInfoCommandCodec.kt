package com.accord.hhtransfer.client.data.usb.protocol

import com.accord.hhtransfer.client.domain.model.antenna.AntennaInfo

/**
 * The reply to [AppCommandIds.CMD_GET_ANTENNA_INFO]:
 * `[1: version][1: antennaUsed (AntennaUsed ordinal)][1: internalShorted][1: externalShorted]`, a
 * short being [NO], [YES] or [UNKNOWN]. Fields are only ever added at the end, behind a higher [VERSION].
 */
object AntennaInfoCommandCodec {

    const val VERSION: Byte = 1
    const val NO: Byte = 0
    const val YES: Byte = 1
    const val UNKNOWN: Byte = 2

    fun encode(info: AntennaInfo): ByteArray = byteArrayOf(
        VERSION,
        info.antennaUsed.ordinal.toByte(),
        flag(info.internalShorted),
        flag(info.externalShorted),
    )

    private fun flag(value: Boolean?): Byte = when (value) {
        true -> YES
        false -> NO
        null -> UNKNOWN
    }
}
