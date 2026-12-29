package com.accord.hhtransfer.domain.model

/** One picture of a device's screen: the [seq]th since mirroring started, [width] × [height] pixels, as a JPEG. */
class MirrorFrame(val seq: Int, val width: Int, val height: Int, val jpeg: ByteArray) {
    override fun toString(): String = "MirrorFrame(#$seq ${width}x$height, ${jpeg.size} bytes)"
}
