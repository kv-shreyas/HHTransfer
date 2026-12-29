package com.accord.hhtransfer.presentation.tools

import com.accord.hhtransfer.domain.model.RemoteFile
import com.accord.hhtransfer.presentation.common.UiText

/** How fetching one device's screenshots went. A device not in the map hasn't been fetched yet. */
sealed interface ScreenshotFetch {
    data object Fetching : ScreenshotFetch

    /** The screenshots found, newest first, and when. */
    data class Fetched(val screenshots: List<RemoteFile>, val atEpochMs: Long) : ScreenshotFetch

    data class Failed(val reason: UiText) : ScreenshotFetch
}
