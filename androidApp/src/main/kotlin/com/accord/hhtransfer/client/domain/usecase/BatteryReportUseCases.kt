package com.accord.hhtransfer.client.domain.usecase

import com.accord.hhtransfer.client.domain.model.antenna.AntennaInfo
import com.accord.hhtransfer.client.domain.repo.AntennaInfoSource
import com.accord.hhtransfer.client.domain.model.battery.BatteryReport
import com.accord.hhtransfer.client.domain.repo.BatteryRepository
import com.accord.hhtransfer.client.domain.repo.BatteryReportSource
import javax.inject.Inject

/** This handheld's battery for the host's Battery report: charge, health, the readings and the last day. */
class GetBatteryReportUseCase @Inject constructor(private val source: BatteryReportSource) {
    suspend operator fun invoke(): BatteryReport = source.read()
}

/**
 * Starts following the ROM battery service's callback, as SmartNav_V3's StartBatteryMonitoringUseCase:
 * as the app starts, so each host read gets the latest reading.
 */
class StartBatteryMonitoringUseCase @Inject constructor(private val repository: BatteryRepository) {
    operator fun invoke() {
        if (repository.isAvailable()) repository.start()
    }
}

/** This handheld's antenna for the host's Battery report: the antenna in use and any short. */
class GetAntennaInfoUseCase @Inject constructor(private val source: AntennaInfoSource) {
    operator fun invoke(): AntennaInfo = source.read()
}
