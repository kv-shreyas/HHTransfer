package com.accord.hhtransfer.ui.smartnav.map

import androidx.compose.ui.graphics.ImageBitmap

/** Decodes a PNG, JPEG or WebP tile, or returns null if the bytes aren't an image. */
internal expect fun decodeTile(bytes: ByteArray): ImageBitmap?
