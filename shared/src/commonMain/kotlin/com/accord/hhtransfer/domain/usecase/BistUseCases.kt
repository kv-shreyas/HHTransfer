package com.accord.hhtransfer.domain.usecase

import com.accord.hhtransfer.domain.model.BistReport
import com.accord.hhtransfer.domain.repository.BistRepository

/** Runs SmartNav's built-in self-test on a connected handheld. */
class RunBistUseCase(private val repository: BistRepository) {
    suspend operator fun invoke(deviceId: String): Result<BistReport> = repository.runBist(deviceId)
}
