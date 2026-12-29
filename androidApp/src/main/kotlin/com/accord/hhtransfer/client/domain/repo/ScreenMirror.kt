package com.accord.hhtransfer.client.domain.repo

import com.accord.hhtransfer.client.domain.model.mirror.MirrorPoll

/** The device's screen, mirrored for the host: pictures of it, sized to at most [start]'s longest side. */
interface ScreenMirror {
    /** Starts mirroring (or keeps it running, at the new size); false if the device wouldn't. */
    fun start(maxSize: Int): Boolean

    /** A picture newer than [afterSeq], waiting up to [waitMs] for the screen to change. */
    suspend fun poll(afterSeq: Int, waitMs: Long): MirrorPoll

    fun stop()
}
