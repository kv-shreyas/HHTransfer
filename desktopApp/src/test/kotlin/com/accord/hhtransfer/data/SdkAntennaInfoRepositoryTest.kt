package com.accord.hhtransfer.data

import com.accord.hhtransfer.data.repository.SdkAntennaInfoRepository
import com.accord.hhtransfer.domain.model.AntennaInfo
import com.accord.hhtransfer.domain.model.AntennaUsed
import kotlin.test.Test
import kotlin.test.assertEquals

class SdkAntennaInfoRepositoryTest {

    @Test
    fun theDevicesReplyReadsBackWithAnUnknownShortAsNull() {
        val repository = SdkAntennaInfoRepository(client = { null })
        assertEquals(AntennaInfo(AntennaUsed.External, internalShorted = true, externalShorted = false), repository.decode(byteArrayOf(1, 2, 1, 0)))
        assertEquals(AntennaInfo(AntennaUsed.Unknown, internalShorted = null, externalShorted = null), repository.decode(byteArrayOf(1, 0, 2, 2)))
    }
}
