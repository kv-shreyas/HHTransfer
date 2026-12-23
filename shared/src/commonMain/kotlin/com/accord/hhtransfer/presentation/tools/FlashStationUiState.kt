package com.accord.hhtransfer.presentation.tools

import com.accord.hhtransfer.presentation.common.UiText
import com.accord.hhtransfer.presentation.port.ToolUnavailable

/**
 * [unavailableReason] is null when the Flash Station can be started on this computer. [message] is a
 * one-off note for the sidebar (it stopped with an error, or it is already open), cleared after a while.
 */
data class FlashStationUiState(
    val unavailableReason: ToolUnavailable? = null,
    val isRunning: Boolean = false,
    val message: UiText? = null,
    val isError: Boolean = false,
) {
    val isAvailable: Boolean get() = unavailableReason == null
}
