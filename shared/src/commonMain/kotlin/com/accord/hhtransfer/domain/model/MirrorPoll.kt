package com.accord.hhtransfer.domain.model

/** What asking a device for its screen's next picture found. */
sealed interface MirrorPoll {
    /** The device isn't mirroring (it stopped after it wasn't asked for a while). */
    data object NotRunning : MirrorPoll

    /** The screen hasn't changed since the last picture. */
    data object Unchanged : MirrorPoll

    data class Frame(val frame: MirrorFrame) : MirrorPoll
}
