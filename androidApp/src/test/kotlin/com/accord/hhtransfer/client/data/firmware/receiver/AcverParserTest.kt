package com.accord.hhtransfer.client.data.firmware.receiver

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class AcverParserTest {

    private fun AcverParser.feedText(text: String) = feed(text.toByteArray(Charsets.ISO_8859_1))

    @Test
    fun readsTheSoftwareVersionFromAWholeSentence() {
        val parser = AcverParser()
        assertEquals("3.2.1", parser.feedText("\$GNGGA,1,2*00\r\n\$ACVER,M01,SN123,K5,3.2.1,HW2,20260101,ABCD*5A\r\n"))
    }

    @Test
    fun putsTogetherASentenceSplitAcrossBlocks() {
        val parser = AcverParser()
        assertNull(parser.feedText("noise \$AC"))
        assertNull(parser.feedText("VER,M01,SN123,K5,4.0"))
        assertEquals("4.0.7", parser.feedText(".7,HW2,20260101,ABCD*5A\r\n"))
    }

    @Test
    fun ignoresAReplyWithNoVersion() {
        val parser = AcverParser()
        assertNull(parser.feedText("\$ACVER,M01,SN123,K5,--,HW2,20260101,ABCD*5A\r\n"))
        assertNull(parser.feedText("\$ACVER,M01,SN123*00\r\n"))
    }
}
