package com.accord.hhtransfer.presentation.tools

import com.accord.hhtransfer.domain.model.MirrorFrame
import com.accord.hhtransfer.presentation.common.UiText

/** Where one device's mirror is up to. */
sealed interface MirrorView {
    data object Starting : MirrorView

    /** Its latest picture, and how many arrived in the last second. */
    data class Showing(val frame: MirrorFrame, val fps: Int) : MirrorView

    data class Failed(val reason: UiText) : MirrorView
}
