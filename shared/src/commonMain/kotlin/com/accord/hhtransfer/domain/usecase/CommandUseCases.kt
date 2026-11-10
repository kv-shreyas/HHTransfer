package com.accord.hhtransfer.domain.usecase

import com.accord.hhtransfer.domain.model.HostError
import com.accord.hhtransfer.domain.repository.DeviceCommandRepository

class SendDeviceIdUseCase(private val repository: DeviceCommandRepository) {
    suspend operator fun invoke(deviceId: String, value: String): Result<Unit> {
        if (value.isBlank()) return Result.failure(HostError.InvalidInput("Device ID cannot be empty."))
        return repository.sendDeviceId(deviceId, value.trim())
    }
}
