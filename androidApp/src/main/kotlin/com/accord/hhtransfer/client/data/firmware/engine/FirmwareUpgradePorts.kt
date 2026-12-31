// Ported verbatim from SmartNav_V3 domain/repository/firmwareUpgrade/FirmwareUpgradePorts.kt (package names only changed).
package com.accord.hhtransfer.client.data.firmware.engine

import com.accord.hhtransfer.client.data.firmware.model.FirmwareFile
import com.accord.hhtransfer.client.data.firmware.model.FirmwareUpgradeResponse
import com.accord.hhtransfer.client.domain.model.firmware.FirmwareUpgradeStep
import kotlinx.coroutines.flow.Flow

interface FirmwareImageRepository {
    suspend fun validateFirmwareFile(filePath: String): Result<FirmwareFile>
}

interface FirmwareCommandTransport {
    suspend fun sendCommand(command: ByteArray): Result<Unit>
    suspend fun sendCommand(command: String): Result<Unit>
    fun observeSwugResponses(): Flow<ByteArray>
}

interface FirmwareReceiverController {
    suspend fun resetReceiver(): Result<Unit>
    fun beginMaintenanceMode(target: Int)
    fun endMaintenanceMode()
}

interface FirmwareFileStore {
    suspend fun deleteFirmwareFile(filePath: String): Result<Unit>
}

interface FactoryLoadTransport {
    suspend fun beginFactoryLoad(): Result<Unit>
    suspend fun sendFactoryHandshake(handshake: ByteArray): Result<Unit>
    suspend fun sendFactoryPacket(packet: ByteArray): Result<Unit>
    suspend fun finishFactoryLoad(): Result<Unit>
}

interface FirmwareResponseDecoder {
    fun decode(data: ByteArray, currentStep: FirmwareUpgradeStep): FirmwareUpgradeResponse
}

interface FirmwareUpgradeLauncher {
    fun start(filePath: String)
    fun stop()
}
