package com.accord.hhtransfer.domain.usecase

import com.accord.hhtransfer.domain.model.BistVerification
import com.accord.hhtransfer.domain.model.DeviceVerification
import com.accord.hhtransfer.domain.model.HostError
import com.accord.hhtransfer.domain.model.StagedFilesCheck
import com.accord.hhtransfer.domain.model.StagedGroup
import com.accord.hhtransfer.domain.model.ValidationProblem
import com.accord.hhtransfer.domain.model.VerificationSheet
import com.accord.hhtransfer.domain.model.VerificationExportMode
import com.accord.hhtransfer.domain.model.VerificationPlan
import com.accord.hhtransfer.domain.model.VerificationSources
import com.accord.hhtransfer.domain.model.VerificationRecord
import com.accord.hhtransfer.domain.model.VersionCheck
import com.accord.hhtransfer.domain.repository.BistRepository
import com.accord.hhtransfer.domain.repository.DeviceInfoRepository
import com.accord.hhtransfer.domain.repository.VerificationWorkbookRepository
import com.accord.hhtransfer.domain.repository.VerificationPreferencesRepository

/**
 * Checks a connected device against a [VerificationPlan]: reads its details (its serial number, and
 * its versions, each checked against the expected one), then (when chosen) checks the maps and
 * passwords staged in [sources] are on it at the same size and that its database holds every staged
 * waypoint, route and zone, then runs BIST. When versions are
 * given, a device whose details can't be read fails as a whole; otherwise it is still checked, its
 * serial unknown. Staged files that can't be listed, or a BIST that can't be run, fail just that check.
 */
class VerifyDeviceUseCase(
    private val deviceInfo: DeviceInfoRepository,
    private val bist: BistRepository,
    private val findStaged: FindStagedFilesUseCase,
    private val checkStaged: CheckStagedFilesOnDeviceUseCase,
    private val checkDatabase: CheckStagedDatabaseOnDeviceUseCase,
) {
    suspend operator fun invoke(deviceId: String, plan: VerificationPlan, sources: VerificationSources): Result<DeviceVerification> {
        if (plan.isEmpty) return Result.failure(HostError.Invalid(ValidationProblem.NoExpectedVersions))
        val expected = plan.versions
        val info = deviceInfo.deviceInfo(deviceId).getOrElse { error ->
            if (!expected.isEmpty) return Result.failure(error)
            null
        }
        val checks = if (info == null) emptyList() else expected.checked.map { field -> VersionCheck(field, expected.of(field).trim(), field.of(info)) }
        val stagedResult = if (plan.stagedFiles) {
            val staged = findStaged(sources).getOrNull()
            val problems = staged?.let { checkStaged(deviceId, it).getOrNull() }
            // What the database holds, once it is there and not empty.
            val database = staged?.firstOrNull { it.group == StagedGroup.Database }
                ?.takeIf { db -> problems != null && problems.none { it.file == db } }
                ?.let { checkDatabase(deviceId, it.localPath) }
            StagedFilesCheck(staged.orEmpty(), problems, database)
        } else {
            null
        }
        val bistResult = if (plan.bist) BistVerification(bist.runBist(deviceId).getOrNull()) else null
        return Result.success(DeviceVerification(checks, bistResult, info?.serialNumber?.takeIf { it.isNotBlank() }, stagedResult))
    }
}

/** What Verification was last set to check; the versions blank and BIST on at first. */
class LoadVerificationPlanUseCase(private val repository: VerificationPreferencesRepository) {
    operator fun invoke(): VerificationPlan = repository.plan() ?: VerificationPlan()
}

/** Remembers what Verification checks, for the next run of the app. */
class SaveVerificationPlanUseCase(private val repository: VerificationPreferencesRepository) {
    operator fun invoke(plan: VerificationPlan) = repository.savePlan(plan)
}

/**
 * Saves verification results as an Excel workbook (see [VerificationSheet]) at [path] on this
 * computer: into the running file, keeping the devices already in it, or as a file of their own.
 * Gives how many devices the file holds. A running file that is there but can't be read is left as it is.
 */
class ExportVerificationUseCase(private val workbooks: VerificationWorkbookRepository) {
    suspend operator fun invoke(path: String, records: List<VerificationRecord>, mode: VerificationExportMode): Result<Int> {
        val existing = when (mode) {
            VerificationExportMode.AddToRunningFile -> workbooks.read(path).getOrElse { return Result.failure(it) }
            VerificationExportMode.NewFile -> null
        }
        val rows = VerificationSheet.merge(existing, records)
        return workbooks.write(path, rows).map { VerificationSheet.deviceCount(rows) }
    }
}

/** The file verification results are added to, chosen the first time; null until then. */
class LoadVerificationRunningFileUseCase(private val repository: VerificationPreferencesRepository) {
    operator fun invoke(): String? = repository.runningFile()
}

/** Makes [path] the file verification results are added to from now on. */
class SaveVerificationRunningFileUseCase(private val repository: VerificationPreferencesRepository) {
    operator fun invoke(path: String) = repository.saveRunningFile(path)
}
