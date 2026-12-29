package com.accord.hhtransfer.domain.model

/** A point on a mirrored screen, [x] and [y] each a fraction (0–1) of the picture's width and height from its top left. */
data class MirrorPoint(val x: Float, val y: Float) {
    /** This point kept on the screen. */
    fun onScreen(): MirrorPoint = MirrorPoint(x.coerceIn(0f, 1f), y.coerceIn(0f, 1f))
}
