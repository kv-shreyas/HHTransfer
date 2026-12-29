package com.accord.hhtransfer.domain.model

/** A finger touching, moving on, or leaving a mirrored screen. In the device's order (sent as ordinals): only ever add at the end. */
enum class MirrorTouchAction { Down, Move, Up }
