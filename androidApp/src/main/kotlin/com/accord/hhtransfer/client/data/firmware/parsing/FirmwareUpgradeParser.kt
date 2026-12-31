// Ported verbatim from SmartNav_V3 data/modules/parsing/FirmwareUpgradeParser.kt (package names only changed).
package com.accord.hhtransfer.client.data.firmware.parsing

import android.util.Log
import com.accord.hhtransfer.client.data.firmware.util.ByteUtil
import com.accord.hhtransfer.client.domain.model.firmware.FirmwareUpgradeStep
import com.accord.hhtransfer.client.data.firmware.engine.IFirmwareUpgradeManager
import com.accord.hhtransfer.client.data.firmware.protocol.SwugFrameDecoder
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FirmwareUpgradeParser @Inject constructor(
    private val firmwareUpgradeManager: IFirmwareUpgradeManager
) {

    private val TAG = "FirmwareUpgradeParser"
    private val frameDecoder = SwugFrameDecoder()
    private val decoderMutex = Mutex()


    suspend fun parseBinaryMessage(binaryData: ByteArray) {
        try {

            // Receiver callbacks can arrive on different dispatcher threads.
            // Decode and dispatch as one ordered stream.
            decoderMutex.withLock { handleFirmwareMessage(binaryData) }
        } catch (e: Exception) {
            Log.e(TAG, "Error parsing binary message for firmware upgrade", e)
        }
    }

    private suspend fun handleFirmwareMessage(messageBytes: ByteArray) {
        Log.d(TAG, "Handling firmware message: ${ByteUtil.byteArrayToHex(messageBytes)}")
        frameDecoder.append(messageBytes).forEach { frame ->
            val result = firmwareUpgradeManager.handleDeviceResponse(frame)
            if (result.isFailure) {
                Log.e(
                    TAG,
                    "Failed to handle firmware message: ${result.exceptionOrNull()?.message}"
                )
            }
        }
    }

    fun isUpgradeInProgress(): Boolean {
        val currentStep = firmwareUpgradeManager.state.value.currentStep
        return currentStep != FirmwareUpgradeStep.IDLE &&
                currentStep != FirmwareUpgradeStep.SUCCESS &&
                currentStep != FirmwareUpgradeStep.FAILED
    }

    fun getCurrentStep(): FirmwareUpgradeStep {
        return firmwareUpgradeManager.state.value.currentStep
    }

    suspend fun reset() {
        decoderMutex.withLock {
            frameDecoder.clear()
            firmwareUpgradeManager.resetUpgrade()
        }
        Log.d(TAG, "Firmware upgrade parser reset")
    }
}
