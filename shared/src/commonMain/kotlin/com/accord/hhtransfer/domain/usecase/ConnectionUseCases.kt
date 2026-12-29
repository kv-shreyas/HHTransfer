package com.accord.hhtransfer.domain.usecase

import com.accord.hhtransfer.domain.model.UsbDevice
import com.accord.hhtransfer.domain.repository.ConnectionRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map

/** Every device on USB, connected or not, as they are plugged in, connect and go. */
class ObserveUsbDevicesUseCase(private val connections: ConnectionRepository) {
    operator fun invoke(): StateFlow<List<UsbDevice>> = connections.devices
}

/** The devices connected right now, as they come and go (ones only seen on USB are left out). */
class ObserveConnectedDevicesUseCase(private val connections: ConnectionRepository) {
    operator fun invoke(): Flow<List<UsbDevice>> = connections.devices.map { all -> all.filter { it.isConnected } }
}

/**
 * Opens the secure link to a device on USB. A device that is already connected, or no longer plugged
 * in, is left as it is.
 */
class ConnectDeviceUseCase(private val connections: ConnectionRepository) {
    suspend operator fun invoke(deviceId: String): Result<Unit> {
        val device = connections.devices.value.firstOrNull { it.id == deviceId } ?: return Result.success(Unit)
        if (device.isConnected) return Result.success(Unit)
        return connections.connect(deviceId)
    }
}

/** Closes the link to a device; the device stays listed while it is plugged in. */
class DisconnectDeviceUseCase(private val connections: ConnectionRepository) {
    suspend operator fun invoke(deviceId: String) = connections.disconnect(deviceId)
}
