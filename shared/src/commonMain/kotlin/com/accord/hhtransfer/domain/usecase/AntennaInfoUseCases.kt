package com.accord.hhtransfer.domain.usecase

import com.accord.hhtransfer.domain.model.AntennaInfo
import com.accord.hhtransfer.domain.repository.AntennaInfoRepository
import kotlinx.coroutines.flow.Flow

/** One handheld's antenna as it changes, like SmartNav's Battery test: read every [intervalMs] (see [watchChanges]). */
class WatchAntennaInfoUseCase(private val repository: AntennaInfoRepository) {
    operator fun invoke(deviceId: String, intervalMs: Long): Flow<Result<AntennaInfo>> =
        watchChanges(intervalMs) { repository.antennaInfo(deviceId) }
}
