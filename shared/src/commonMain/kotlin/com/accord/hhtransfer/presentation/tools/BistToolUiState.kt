package com.accord.hhtransfer.presentation.tools

import com.accord.hhtransfer.domain.model.BistReport

/** The BIST tool: each connected device's last self-test, by device id. A device not in the map hasn't been tested. */
data class BistToolUiState(val runs: Map<String, LiveRead<BistReport>> = emptyMap()) {
    fun isRunning(deviceId: String): Boolean = runs[deviceId] == LiveRead.Reading

    fun reportOf(deviceId: String): BistReport? = (runs[deviceId] as? LiveRead.Read)?.value
}
