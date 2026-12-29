package com.accord.hhtransfer.presentation.tools

import com.accord.hhtransfer.presentation.common.UiText

/** How reading one device in a live tool went. A device not in the map hasn't been read yet. */
sealed interface LiveRead<out T> {
    data object Reading : LiveRead<Nothing>

    /** [atEpochMs] is when this computer last saw [value] change. */
    data class Read<T>(val value: T, val atEpochMs: Long) : LiveRead<T>

    data class Failed(val reason: UiText) : LiveRead<Nothing>
}
