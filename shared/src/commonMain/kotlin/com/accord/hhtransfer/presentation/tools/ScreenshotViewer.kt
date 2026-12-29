package com.accord.hhtransfer.presentation.tools

import com.accord.hhtransfer.presentation.files.FileViewer

/** A screenshot looked at large, and the device it is on. */
data class ScreenshotViewer(val deviceId: String, val viewer: FileViewer)
