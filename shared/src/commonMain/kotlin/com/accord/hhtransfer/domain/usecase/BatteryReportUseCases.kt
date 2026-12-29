package com.accord.hhtransfer.domain.usecase

import com.accord.hhtransfer.domain.model.BatteryReport
import com.accord.hhtransfer.domain.model.BatteryReportCsv
import com.accord.hhtransfer.domain.model.NamedBatteryReport
import com.accord.hhtransfer.domain.repository.BatteryReportRepository
import com.accord.hhtransfer.domain.repository.TextFileWriter
import kotlinx.coroutines.flow.Flow

/**
 * One handheld's battery as it changes, like SmartNav's Battery test: read every [intervalMs] (see
 * [watchChanges]). The device app follows its battery service's callback, so each read is its latest reading.
 */
class WatchBatteryReportUseCase(private val repository: BatteryReportRepository) {
    operator fun invoke(deviceId: String, intervalMs: Long): Flow<Result<BatteryReport>> =
        watchChanges(intervalMs) { repository.report(deviceId) }
}

/** Saves the reports as a CSV file at [path] on this computer (see [BatteryReportCsv]). */
class ExportBatteryReportUseCase(private val files: TextFileWriter) {
    suspend operator fun invoke(path: String, reports: List<NamedBatteryReport>): Result<Unit> =
        files.writeText(path, BatteryReportCsv.write(reports))
}
