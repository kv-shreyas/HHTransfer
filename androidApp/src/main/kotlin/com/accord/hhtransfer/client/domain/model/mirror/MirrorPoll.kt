package com.accord.hhtransfer.client.domain.model.mirror

/** What asking for the screen's next picture found. */
sealed interface MirrorPoll {
    /** Mirroring isn't running (never started, or stopped after the host stopped asking). */
    data object NotRunning : MirrorPoll

    /** The screen hasn't changed since the host's last picture. */
    data object Unchanged : MirrorPoll

    data class Frame(val frame: MirrorFrame) : MirrorPoll
}
