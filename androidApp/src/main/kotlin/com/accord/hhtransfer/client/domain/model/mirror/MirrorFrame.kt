package com.accord.hhtransfer.client.domain.model.mirror

/** One picture of the screen: the [seq]th since mirroring started, [width] × [height] pixels, as a JPEG. */
class MirrorFrame(val seq: Int, val width: Int, val height: Int, val jpeg: ByteArray) {
    override fun toString(): String = "MirrorFrame(#$seq ${width}x$height, ${jpeg.size} bytes)"
}
