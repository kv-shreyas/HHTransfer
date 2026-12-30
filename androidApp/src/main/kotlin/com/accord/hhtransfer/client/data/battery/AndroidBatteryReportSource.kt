package com.accord.hhtransfer.client.data.battery

import com.accord.hhtransfer.client.domain.model.battery.BatteryReport
import com.accord.hhtransfer.client.domain.repo.BatteryReportSource
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** The battery as SmartNav_V3's Battery test shows it: the ROM battery service's latest reading ([LatestBatteryData]). */
@Singleton
class AndroidBatteryReportSource @Inject constructor(
    private val latest: LatestBatteryData,
) : BatteryReportSource {

    override suspend fun read(): BatteryReport = withContext(Dispatchers.IO) {
        val rom = latest.read()
        BatteryReport(
            summary = LatestBatteryData.summaryOf(rom),
            temperatureDeciC = rom?.temperature?.times(10),
            voltageMv = rom?.voltage?.takeIf { it > 0 },
            currentMa = rom?.current,
            averageCurrentMa = rom?.currentAvg,
            fullChargeMah = rom?.chargeFull?.takeIf { it > 0 },
            remainingChargeMah = rom?.chargeNow?.takeIf { it >= 0 },
            secondsToFull = rom?.timeToFull?.takeIf { it >= 0 },
            secondsToEmpty = rom?.timeToEmpty?.takeIf { it >= 0 },
            emptyVoltageMv = rom?.voltageMinDesign?.takeIf { it > 0 },
            processorTemperatureDeciC = rom?.procTemp?.times(10),
            serviceStatus = rom?.status?.takeIf { it.isNotBlank() },
            serviceHealth = rom?.health?.takeIf { it.isNotBlank() },
        )
    }
}
