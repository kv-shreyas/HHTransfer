package com.accord.hhtransfer.client.data.receiver

import com.accord.hhtransfer.client.domain.model.bist.ReceiverBands
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ReceiverSentencesTest {

    private val rmc = "\$GNRMC,123519,A,4807.038,N,01131.000,E,022.4,084.4,230394,003.1,W*74\r\n"
    private val sps = "\$ANCIV,1,2,3*4F\r\n"
    private val rs = "\$ANMIL,1,2,3*5B\r\n"

    @Test
    fun eachBandIsHeardFromItsOwnSentences() {
        val sentences = ReceiverSentences()
        assertEquals(ReceiverBands(l1 = true), sentences.add(rmc.toByteArray()))
        assertEquals(ReceiverBands(l1 = true, l5Sps = true), sentences.add(sps.toByteArray()))
        assertTrue(sentences.add(rs.toByteArray()).all)
    }

    @Test
    fun aSentenceSplitAcrossBlocksStillCounts() {
        val sentences = ReceiverSentences()
        sentences.add(sps.take(8).toByteArray())
        assertEquals(ReceiverBands(l5Sps = true), sentences.add(sps.drop(8).toByteArray()))
    }

    @Test
    fun aBadChecksumDoesNotCount() {
        val sentences = ReceiverSentences()
        assertEquals(ReceiverBands(), sentences.add("\$ANMIL,1,2,3*00\r\n\$GNGGA,no,checksum\r\n".toByteArray()))
    }
}
