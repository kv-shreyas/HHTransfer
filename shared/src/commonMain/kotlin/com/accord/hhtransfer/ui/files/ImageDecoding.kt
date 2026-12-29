package com.accord.hhtransfer.ui.files

import androidx.compose.ui.graphics.ImageBitmap

/** An encoded picture (JPEG, PNG…) ready to draw; null when the bytes are not one. */
internal expect fun decodeImage(bytes: ByteArray): ImageBitmap?
