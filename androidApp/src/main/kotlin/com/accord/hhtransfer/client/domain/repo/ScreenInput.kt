package com.accord.hhtransfer.client.domain.repo

import com.accord.hhtransfer.client.domain.model.mirror.MirrorKey
import com.accord.hhtransfer.client.domain.model.mirror.MirrorPoint
import com.accord.hhtransfer.client.domain.model.mirror.MirrorTouchAction

/** Touches, pinches, scrolls and button presses from the host, as if made on the device. Each says whether it went through. */
interface ScreenInput {
    /** One finger at [at]. */
    fun touch(action: MirrorTouchAction, at: MirrorPoint): Boolean

    /** Two fingers, at [first] and [second]: the host's pinch to zoom. */
    fun pinch(action: MirrorTouchAction, first: MirrorPoint, second: MirrorPoint): Boolean

    /** A mouse wheel turned over [at]: [horizontal] notches right, [vertical] notches up (negative the other way). */
    fun scroll(at: MirrorPoint, horizontal: Float, vertical: Float): Boolean

    fun press(key: MirrorKey): Boolean
}
