package com.accord.hhtransfer.client.domain.model.mirror

/** A finger touching, moving on, or leaving the screen. In the host's order (sent as ordinals): only ever add at the end. */
enum class MirrorTouchAction { Down, Move, Up }
