package com.accord.hhtransfer.domain.usecase

import com.accord.hhtransfer.domain.model.BatteryRefreshRate
import com.accord.hhtransfer.domain.model.BatteryReportCsv
import com.accord.hhtransfer.domain.model.NamedBatteryReport
import com.accord.hhtransfer.domain.repository.BatteryReportPreferencesRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import com.accord.hhtransfer.domain.model.BatteryReport
import com.accord.hhtransfer.domain.repository.BatteryReportRepository
import com.accord.hhtransfer.domain.repository.TextFileWriter

/**
 * One handheld's battery as it changes, like SmartNav's Battery test: reads it now, then again every
 * [intervalMs], and gives each report that differs from the last. The device app follows its battery
 * service's callback, so each read is its latest reading. A failed read is given and ends the watch
 * (a device app too old for the command would only time out again); collecting again starts over.
 */
class WatchBatteryReportUseCase(private val repository: BatteryReportRepository) {
    operator fun invoke(deviceId: String, intervalMs: Long): Flow<Result<BatteryReport>> = flow {
        var last: BatteryReport? = null
        while (true) {
            val result = repository.report(deviceId)
            val report = result.getOrNull()
            if (report == null) {
                emit(result)
                return@flow
            }
            if (report != last) emit(result)
            last = report
            delay(intervalMs)
        }
    }
}

/** How often the Battery report reads each device: as last chosen, or [BatteryRefreshRate.DEFAULT]. */
class LoadBatteryRefreshRateUseCase(private val preferences: BatteryReportPreferencesRepository) {
    operator fun invoke(): BatteryRefreshRate = preferences.refreshRate() ?: BatteryRefreshRate.DEFAULT
}

class SaveBatteryRefreshRateUseCase(private val preferences: BatteryReportPreferencesRepository) {
    operator fun invoke(rate: BatteryRefreshRate) = preferences.saveRefreshRate(rate)
}

/** Saves the reports as a CSV file at [path] on this computer (see [BatteryReportCsv]). */
class ExportBatteryReportUseCase(private val files: TextFileWriter) {
    suspend operator fun invoke(path: String, reports: List<NamedBatteryReport>): Result<Unit> =
        files.writeText(path, BatteryReportCsv.write(reports))
}
