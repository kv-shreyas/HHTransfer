package com.accord.hhtransfer.data

import com.accord.hhtransfer.data.repository.SdkScreenMirrorRepository
import com.accord.hhtransfer.domain.model.MirrorPoll
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs

class SdkScreenMirrorRepositoryTest {

    private val repository = SdkScreenMirrorRepository(client = { null })

    @Test
    fun aPictureReadsBackWithItsNumberSizeAndJpeg() {
        val poll = assertIs<MirrorPoll.Frame>(repository.decodePoll(byteArrayOf(0, 0, 0, 0, 3, 1, 64, 2, -128, 7, 8)))
        assertEquals(3, poll.frame.seq)
        assertEquals(320, poll.frame.width)
        assertEquals(640, poll.frame.height)
        assertContentEquals(byteArrayOf(7, 8), poll.frame.jpeg)
    }

    @Test
    fun theOtherStatusesReadBackAndAnythingElseFails() {
        assertEquals(MirrorPoll.Unchanged, repository.decodePoll(byteArrayOf(1)))
        assertEquals(MirrorPoll.NotRunning, repository.decodePoll(byteArrayOf(2)))
        assertFailsWith<IllegalArgumentException> { repository.decodePoll(byteArrayOf(0, 0, 0)) }
        assertFailsWith<IllegalArgumentException> { repository.decodePoll(byteArrayOf(9)) }
    }

    @Test
    fun requestsAreTheOperationThenItsBody() {
        assertContentEquals(byteArrayOf(0, 4, 0), repository.request(0) { putShort(1024) })
        assertContentEquals(byteArrayOf(2), repository.request(2) {})
        assertEquals(10, repository.request(6) { put(0).putInt(0).putInt(0) }.size)
        assertEquals(true, repository.decodeDone(byteArrayOf(1)))
    }
}
