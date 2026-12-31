package com.accord.hhtransfer.domain.usecase

import com.accord.hhtransfer.domain.model.DatabaseCheck
import com.accord.hhtransfer.domain.model.DatabaseItemCheck
import com.accord.hhtransfer.domain.model.DatabaseItemKind
import com.accord.hhtransfer.domain.model.DatabaseReadStep
import com.accord.hhtransfer.domain.model.DeviceDataLayout
import com.accord.hhtransfer.domain.model.NavigationData
import com.accord.hhtransfer.domain.model.SmartNavExtras
import com.accord.hhtransfer.domain.repository.LocalFileRepository
import com.accord.hhtransfer.domain.repository.NavigationDataRepository
import com.accord.hhtransfer.domain.repository.SmartNavExtrasRepository

/**
 * Whether the waypoints, routes, grid zones and IGRS zones in the database staged at
 * [stagedPath][invoke] are all in a device's, by name (see [DatabaseCheck]). The device's is fetched
 * into [cacheRoot], Verification's own temporary storage (never Device management's working copy),
 * and deleted once read. It doesn't fail: a database that can't be fetched or read gives a check
 * that couldn't compare, saying why.
 */
class CheckStagedDatabaseOnDeviceUseCase(
    private val fetch: FetchDeviceDatabaseUseCase,
    private val navigation: NavigationDataRepository,
    private val extras: SmartNavExtrasRepository,
    private val localFiles: LocalFileRepository,
    private val cacheRoot: String,
) {
    suspend operator fun invoke(deviceId: String, stagedPath: String): DatabaseCheck {
        val staged = read(stagedPath).getOrElse { return DatabaseCheck.failed(DatabaseReadStep.ReadStaged, it) }
        val copy = fetch(deviceId, cacheRoot).getOrElse { return DatabaseCheck.failed(DatabaseReadStep.FetchDevice, it) }
        return try {
            val device = read(copy).getOrElse { return DatabaseCheck.failed(DatabaseReadStep.ReadDevice, it) }
            DatabaseCheck(
                DatabaseItemKind.entries.map { kind -> DatabaseItemCheck.of(kind, kind.namesIn(staged.first, staged.second), kind.namesIn(device.first, device.second)) },
            )
        } finally {
            localFiles.delete(DeviceDataLayout.deviceFolder(cacheRoot, deviceId))
        }
    }

    private suspend fun read(path: String): Result<Pair<NavigationData, SmartNavExtras>> {
        val data = navigation.load(path).getOrElse { return Result.failure(it) }
        return extras.loadExtras(path).map { data to it }
    }
}
