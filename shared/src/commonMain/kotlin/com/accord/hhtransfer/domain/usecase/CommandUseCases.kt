package com.accord.hhtransfer.domain.usecase

import com.accord.hhtransfer.domain.model.ValidationProblem
import com.accord.hhtransfer.domain.model.HostError
import com.accord.hhtransfer.domain.repository.DeviceCommandRepository

class SendDeviceIdUseCase(private val repository: DeviceCommandRepository) {
    suspend operator fun invoke(deviceId: String, value: String): Result<Unit> {
        if (value.isBlank()) return Result.failure(HostError.Invalid(ValidationProblem.DeviceIdBlank))
        return repository.sendDeviceId(deviceId, value.trim())
    }
}
