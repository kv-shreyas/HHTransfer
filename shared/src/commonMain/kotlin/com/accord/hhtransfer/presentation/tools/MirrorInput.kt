package com.accord.hhtransfer.presentation.tools

import com.accord.hhtransfer.domain.model.MirrorKey
import com.accord.hhtransfer.domain.model.MirrorPoint
import com.accord.hhtransfer.domain.model.MirrorTouchAction

/** A touch, pinch, scroll or button press waiting to be played on a mirrored device. */
internal sealed interface MirrorInput {
    data class Touch(val action: MirrorTouchAction, val at: MirrorPoint) : MirrorInput

    data class Pinch(val action: MirrorTouchAction, val first: MirrorPoint, val second: MirrorPoint) : MirrorInput

    data class Scroll(val at: MirrorPoint, val horizontal: Float, val vertical: Float) : MirrorInput

    data class Press(val key: MirrorKey) : MirrorInput

    /** A move of a touch or a pinch: only the latest of a run of them matters. */
    val isMove: Boolean
        get() = (this is Touch && action == MirrorTouchAction.Move) || (this is Pinch && action == MirrorTouchAction.Move)
}
