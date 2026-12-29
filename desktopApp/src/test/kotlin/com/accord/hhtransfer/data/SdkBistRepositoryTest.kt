package com.accord.hhtransfer.data

import com.accord.hhtransfer.data.repository.SdkBistRepository
import com.accord.hhtransfer.domain.model.BistCheck
import com.accord.hhtransfer.domain.model.BistOutcome
import com.accord.hhtransfer.domain.model.BistReport
import com.accord.hhtransfer.domain.model.BistResult
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class SdkBistRepositoryTest {

    private val repository = SdkBistRepository(client = { null })

    @Test
    fun eachCheckReadsBackWithItsDetail() {
        val bytes = byteArrayOf(1, 2, 0, 1, 0, 6) + "E01002".encodeToByteArray() + byteArrayOf(8, 0, 0, 0)
        assertEquals(
            BistReport(
                listOf(
                    BistResult(BistCheck.GnssReceiver, BistOutcome.Unhealthy, "E01002"),
                    BistResult(BistCheck.Processor, BistOutcome.Healthy),
                ),
            ),
            repository.decode(bytes),
        )
    }

    @Test
    fun aCheckFromANewerDeviceIsLeftOutAndANewOutcomeIsUnknown() {
        val report = repository.decode(byteArrayOf(1, 2, 99, 0, 0, 0, 4, 77, 0, 0))
        assertEquals(listOf(BistResult(BistCheck.Barometer, BistOutcome.Unknown)), report.results)
    }

    @Test
    fun aCutShortReplyFails() {
        assertFailsWith<IllegalArgumentException> { repository.decode(byteArrayOf(1)) }
        assertFailsWith<IllegalArgumentException> { repository.decode(byteArrayOf(1, 1, 0, 1, 0, 5, 69)) }
    }
}
