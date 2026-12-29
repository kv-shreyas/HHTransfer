package com.accord.hhtransfer.client.domain.repo

import com.accord.hhtransfer.client.domain.model.battery.BatteryReport

/** Reads this handheld's battery as SmartNav_V3's Battery test does. */
interface BatteryReportSource {
    suspend fun read(): BatteryReport
}
