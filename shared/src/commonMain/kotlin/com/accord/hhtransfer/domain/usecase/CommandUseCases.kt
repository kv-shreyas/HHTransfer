package com.accord.hhtransfer.domain.usecase

import com.accord.hhtransfer.domain.model.HostError
import com.accord.hhtransfer.domain.repository.DeviceCommandRepository

class SendDeviceIdUseCase(private val repository: DeviceCommandRepository) {
    suspend operator fun invoke(deviceId: String): Result<Unit> {
        if (deviceId.isBlank()) return Result.failure(HostError.InvalidInput("Device ID cannot be empty."))
        return repository.sendDeviceId(deviceId.trim())
    }
}
