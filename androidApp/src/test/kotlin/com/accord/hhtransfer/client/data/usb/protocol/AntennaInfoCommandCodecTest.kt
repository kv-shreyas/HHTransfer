package com.accord.hhtransfer.client.data.usb.protocol

import com.accord.hhtransfer.client.domain.model.antenna.AntennaInfo
import com.accord.hhtransfer.client.domain.model.antenna.AntennaUsed
import kotlin.test.Test
import kotlin.test.assertContentEquals

class AntennaInfoCommandCodecTest {

    @Test
    fun theAntennaThenEachShortAsNoYesOrUnknown() {
        assertContentEquals(
            byteArrayOf(1, 2, 1, 0),
            AntennaInfoCommandCodec.encode(AntennaInfo(AntennaUsed.External, internalShorted = true, externalShorted = false)),
        )
        assertContentEquals(
            byteArrayOf(1, 0, 2, 2),
            AntennaInfoCommandCodec.encode(AntennaInfo(AntennaUsed.Unknown, internalShorted = null, externalShorted = null)),
        )
    }
}
