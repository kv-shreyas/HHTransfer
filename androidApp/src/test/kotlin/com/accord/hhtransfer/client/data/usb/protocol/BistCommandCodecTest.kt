package com.accord.hhtransfer.client.data.usb.protocol

import com.accord.hhtransfer.client.domain.model.bist.BistCheck
import com.accord.hhtransfer.client.domain.model.bist.BistOutcome
import com.accord.hhtransfer.client.domain.model.bist.BistResult
import kotlin.test.Test
import kotlin.test.assertContentEquals

class BistCommandCodecTest {

    @Test
    fun eachCheckIsSentWithItsOutcomeAndDetail() {
        val bytes = BistCommandCodec.encode(
            listOf(
                BistResult(BistCheck.GnssReceiver, BistOutcome.Unhealthy, "E01"),
                BistResult(BistCheck.Processor, BistOutcome.Healthy),
            ),
        )
        assertContentEquals(
            byteArrayOf(1, 2, 0, 1, 0, 3, 'E'.code.toByte(), '0'.code.toByte(), '1'.code.toByte(), 8, 0, 0, 0),
            bytes,
        )
    }
}
