package com.accord.hhtransfer.client.data.battery

import com.accord.hhtransfer.client.domain.model.deviceinfo.BatteryInfo

/** What standard Android says about the battery; null where it doesn't. Units as [com.accord.hhtransfer.client.domain.model.battery.BatteryReport]. */
data class StandardBatteryReadings(
    val summary: BatteryInfo,
    val temperatureDeciC: Int?,
    val voltageMv: Int?,
    val currentMa: Int?,
    val averageCurrentMa: Int?,
    val remainingChargeMah: Int?,
    val secondsToFull: Int?,
)
