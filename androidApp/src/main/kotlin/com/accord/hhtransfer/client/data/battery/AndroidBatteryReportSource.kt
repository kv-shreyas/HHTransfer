package com.accord.hhtransfer.client.data.battery

import com.accord.hhtransfer.client.domain.repo.BatteryRepository
import com.accord.hhtransfer.client.domain.model.battery.BatteryReport
import com.accord.hhtransfer.client.domain.repo.BatteryReportSource
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * The battery as SmartNav_V3's Battery test shows it: the ROM battery service's latest reading first
 * (as its callback last sent it to [BatteryRepository], or read now through [BatteryDataHelper] before
 * the first one), then Android's own readings for anything it hasn't (or on a ROM without it).
 */
@Singleton
class AndroidBatteryReportSource @Inject constructor(
    private val android: AndroidBatteryReader,
    private val batteries: BatteryRepository,
    private val helper: BatteryDataHelper,
) : BatteryReportSource {

    override suspend fun read(): BatteryReport = withContext(Dispatchers.IO) {
        val standard = android.readings()
        val rom = batteries.battery.value ?: helper.getCurrentBatteryData()
        BatteryReport(
            summary = standard.summary,
            temperatureDeciC = rom?.temperature?.times(10) ?: standard.temperatureDeciC,
            voltageMv = rom?.voltage?.takeIf { it > 0 } ?: standard.voltageMv,
            currentMa = rom?.current ?: standard.currentMa,
            averageCurrentMa = rom?.currentAvg ?: standard.averageCurrentMa,
            fullChargeMah = rom?.chargeFull?.takeIf { it > 0 },
            remainingChargeMah = rom?.chargeNow?.takeIf { it >= 0 } ?: standard.remainingChargeMah,
            secondsToFull = rom?.timeToFull?.takeIf { it >= 0 } ?: standard.secondsToFull,
            secondsToEmpty = rom?.timeToEmpty?.takeIf { it >= 0 },
            emptyVoltageMv = rom?.voltageMinDesign?.takeIf { it > 0 },
            processorTemperatureDeciC = rom?.procTemp?.times(10),
            serviceStatus = rom?.status?.takeIf { it.isNotBlank() },
            serviceHealth = rom?.health?.takeIf { it.isNotBlank() },
        )
    }
}
