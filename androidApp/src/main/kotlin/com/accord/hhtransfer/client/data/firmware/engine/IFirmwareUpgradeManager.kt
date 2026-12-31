// Ported verbatim from SmartNav_V3 domain/repository/firmwareUpgrade/IFirmwareUpgradeManager.kt (package names only changed).
package com.accord.hhtransfer.client.data.firmware.engine

import com.accord.hhtransfer.client.data.firmware.model.FirmwareUpgradeState
import kotlinx.coroutines.flow.StateFlow

interface IFirmwareUpgradeManager {
    val state: StateFlow<FirmwareUpgradeState>
    suspend fun startUpgrade(filePath: String): Result<Unit>
    suspend fun handleDeviceResponse(responseData: ByteArray): Result<Unit>
    suspend fun stopUpgrade(): Result<Unit>
    suspend fun resetUpgrade(): Result<Unit>
}
