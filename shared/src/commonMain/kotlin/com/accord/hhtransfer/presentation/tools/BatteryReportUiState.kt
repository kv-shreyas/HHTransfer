package com.accord.hhtransfer.presentation.tools

import com.accord.hhtransfer.domain.model.BatteryRefreshRate
import com.accord.hhtransfer.domain.model.BatteryReport
import com.accord.hhtransfer.presentation.common.UiText

/**
 * The Battery report tool: each device's latest read by device id, the devices being watched for
 * changes and how often, and what was last said.
 */
data class BatteryReportUiState(
    val reads: Map<String, BatteryRead> = emptyMap(),
    val watching: Set<String> = emptySet(),
    /** How often each watched device is read. */
    val refreshRate: BatteryRefreshRate = BatteryRefreshRate.DEFAULT,
    val message: UiText? = null,
) {
    fun reportOf(deviceId: String): BatteryReport? = (reads[deviceId] as? BatteryRead.Read)?.report

    fun isReading(deviceId: String): Boolean = reads[deviceId] == BatteryRead.Reading

    /** Shown as it changes: read, and still watched. */
    fun isLive(deviceId: String): Boolean = deviceId in watching && reads[deviceId] is BatteryRead.Read
}
