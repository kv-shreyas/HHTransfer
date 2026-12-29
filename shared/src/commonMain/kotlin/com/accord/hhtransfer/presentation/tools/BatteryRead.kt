package com.accord.hhtransfer.presentation.tools

import com.accord.hhtransfer.domain.model.BatteryReport
import com.accord.hhtransfer.presentation.common.UiText

/** How reading one device's battery went. A device not in the map hasn't been read yet. */
sealed interface BatteryRead {
    data object Reading : BatteryRead

    /** [atEpochMs] is when this computer last saw the report change. */
    data class Read(val report: BatteryReport, val atEpochMs: Long) : BatteryRead

    data class Failed(val reason: UiText) : BatteryRead
}
