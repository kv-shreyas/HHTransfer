package com.accord.hhtransfer.presentation.tools

import com.accord.hhtransfer.domain.model.BatteryReport
import com.accord.hhtransfer.presentation.common.UiText

/** The Battery report tool: its devices' live battery reads, and what was last said. */
data class BatteryReportUiState(
    val live: LiveToolState<BatteryReport> = LiveToolState(),
    val message: UiText? = null,
)
