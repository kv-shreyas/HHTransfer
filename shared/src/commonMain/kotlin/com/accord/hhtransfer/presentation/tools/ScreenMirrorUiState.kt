package com.accord.hhtransfer.presentation.tools

/**
 * The Screen mirror tool: each mirrored device's mirror, by device id, and the device whose mirror fills
 * the page, if one does.
 */
data class ScreenMirrorUiState(
    val mirrors: Map<String, MirrorView> = emptyMap(),
    val maximized: String? = null,
) {
    fun isStarting(deviceId: String): Boolean = mirrors[deviceId] == MirrorView.Starting
}
