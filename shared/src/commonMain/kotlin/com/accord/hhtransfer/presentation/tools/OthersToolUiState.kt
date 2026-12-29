package com.accord.hhtransfer.presentation.tools

import com.accord.hhtransfer.domain.model.DeviceControl
import com.accord.hhtransfer.domain.model.DeviceControls
import com.accord.hhtransfer.presentation.common.UiText

/**
 * The Others tool: each connected device's controls as last read by device id, the switches under way,
 * the devices whose HHTransfer app is being opened or that are being restarted, and what was last said.
 */
data class OthersToolUiState(
    /** Devices asked to open or close the HHTransfer app's screen, until they answer. */
    val appScreen: Set<String> = emptySet(),
    /** Devices asked to restart, until they answer. */
    val restarting: Set<String> = emptySet(),
    val reads: Map<String, LiveRead<DeviceControls>> = emptyMap(),
    val pending: Set<PendingControl> = emptySet(),
    val message: UiText? = null,
) {
    fun isReading(deviceId: String): Boolean = reads[deviceId] == LiveRead.Reading

    fun isSwitching(deviceId: String, control: DeviceControl): Boolean = PendingControl(deviceId, control) in pending
}
