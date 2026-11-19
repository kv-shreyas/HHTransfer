// Ported verbatim from SmartNav_V3 domain/useCases/FirmwareUpgradeUseCases.kt (package names only changed).
package com.accord.hhtransfer.client.firmware.usecase

import android.util.Log
import com.accord.hhtransfer.client.firmware.model.FirmwareFile
import com.accord.hhtransfer.client.firmware.model.FirmwareUpgradeResponse
import com.accord.hhtransfer.client.firmware.model.FirmwareUpgradeStep
import com.accord.hhtransfer.client.firmware.manager.FirmwareCommandTransport
import com.accord.hhtransfer.client.firmware.manager.FirmwareImageRepository
import com.accord.hhtransfer.client.firmware.manager.FirmwareResponseDecoder
import com.accord.hhtransfer.client.firmware.protocol.SwugMessageFactory
import com.accord.hhtransfer.client.firmware.protocol.SwugUtils
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject

class FirmwareUpgradeUseCases @Inject constructor(
    val startFirmwareUpgradeUseCase: StartFirmwareUpgradeUseCase,
    val sendSwugRequestUseCase: SendSwugRequestUseCase,
    val enterSwugModeUseCase: EnterSwugModeUseCase,
    val requestCRCInfoUseCase: RequestCRCInfoUseCase,
    val sendCRCInfoUseCase: SendCRCInfoUseCase,
    val sendDataPacketUseCase: SendDataPacketUseCase,
    val compareCRCUseCase: CompareCRCUseCase,
    val calculateProgressUseCase: CalculateProgressUseCase,
    val parseDeviceResponseUseCase: ParseDeviceResponseUseCase,
    val factoryFirmwareLoadUseCase: FactoryFirmwareLoadUseCase
)

// Start Firmware Upgrade Use Case
class StartFirmwareUpgradeUseCase @Inject constructor(
    private val repository: FirmwareImageRepository
) {
    suspend operator fun invoke(filePath: String ): Result<FirmwareFile> {
        return try {
            Log.d("FirmwareUpgradeManager", "Starting upgrade for: $filePath")

            // Validate file
            val fileResult = repository.validateFirmwareFile(filePath)
            if (fileResult.isFailure) {
                return Result.failure(fileResult.exceptionOrNull() ?: Exception("File validation failed"))
            }
            // Return validated file
            fileResult
        } catch (e: Exception) {
            Log.e("FirmwareUpgradeManager", "Error starting upgrade", e)
            Result.failure(e)
        }
    }
}

// Send SWUG Request Use Case
class SendSwugRequestUseCase @Inject constructor(
    private val repository: FirmwareCommandTransport
) {
    private val TAG = "FirmwareUpgradeManager"

    suspend operator fun invoke(
        timeoutMillis: Long = 30000L, // 30 seconds like original
        retryDelayMillis: Long = 200L, // 200ms delay like original
        sendAccsmBeforeFirstRequest: Boolean,
        onSwugInitReceived: () -> Boolean // Callback to check if ACK received
    ): Result<Unit> {
        return try {
            Log.d(TAG, "Starting SWUG request with retry logic")

            // This is equivalent to the original CoroutineScope + withTimeoutOrNull logic
            val result = withTimeoutOrNull(timeoutMillis) {
                var isFirstRequest = true
                while (true) {
                    // A cold start is an entry action, not a retry action. Repeating
                    // it every 200 ms restarts the receiver before it can answer C0.
                    if (isFirstRequest && sendAccsmBeforeFirstRequest) {
                        val resetResult = repository.sendCommand("\$ACCSM\r\n")
                        if (resetResult.isFailure) {
                            Log.e(
                                TAG,
                                "Failed to send ACCSM before SWUG request: ${resetResult.exceptionOrNull()?.message}"
                            )
                            return@withTimeoutOrNull false
                        }
                        Log.d(TAG, "ACCSM reset command sent before initial SWUG request")
                    }

                    val swugRequestCommand = SwugMessageFactory.generateSwugRequest()
                    val sendResult = repository.sendCommand(swugRequestCommand)

                    if (sendResult.isFailure) {
                        Log.e(TAG, "Failed to send SWUG request: ${sendResult.exceptionOrNull()?.message}")
                        return@withTimeoutOrNull false
                    }

                    Log.d(TAG, "SWUG request command sent")
                    isFirstRequest = false

                    // Wait for 200ms (equivalent to delay(200) in original)
                    delay(retryDelayMillis)

                    // Check if ACK received (equivalent to mainService.isSwugInitAckReceived.value == true)
                    if (onSwugInitReceived()) {
                        Log.d(TAG, "SWUG Init ACK received, breaking retry loop")
                        return@withTimeoutOrNull true
                    }
                }
            }

            if (result == true) {
                Result.success(Unit)
            } else {
                // Timeout occurred (equivalent to executeAfterTimeout() in original)
                Log.e(TAG, "SWUG request timeout after ${timeoutMillis}ms")
                Result.failure(Exception("SWUG request timeout"))
            }

        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Error in SWUG request with retry", e)
            Result.failure(e)
        }
    }
}

// Enter SWUG Mode Use Case
class EnterSwugModeUseCase @Inject constructor(
    private val repository: FirmwareCommandTransport
) {
    suspend operator fun invoke(firmwareFile: FirmwareFile): Result<Unit> {
        return try {
            val swugModeCommand = SwugMessageFactory.generateSwugModeInputCommand(
                enterUpdateMode = true,
                firmwareMajorVersion = firmwareFile.metadata.firmwareMajorVersion,
                firmwareMinorVersion = firmwareFile.metadata.firmwareMinorVersion,
                firmwareMinorSubVersion = firmwareFile.metadata.firmwareMinorSubVersion
            )
            repository.sendCommand(swugModeCommand)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}

// Request CRC Info Use Case
class RequestCRCInfoUseCase @Inject constructor(
    private val repository: FirmwareCommandTransport
) {
    suspend operator fun invoke(): Result<Unit> {
        return try {
            val crcRequestCommand = SwugMessageFactory.generateCRCRequestInputCommand()
            repository.sendCommand(crcRequestCommand)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}

// Send CRC Info Use Case
class SendCRCInfoUseCase @Inject constructor(
    private val repository: FirmwareCommandTransport
) {
    suspend operator fun invoke(
        navChecksum: ByteArray,
        sig1Checksum: ByteArray,
        sig2Checksum: ByteArray
    ): Result<Unit> {
        return try {
            val crcInfoCommand = SwugMessageFactory.generateCRCInfoInput(
                navChecksum,
                sig1Checksum,
                sig2Checksum
            )
            repository.sendCommand(crcInfoCommand)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}

// Send Data Packet Use Case
class SendDataPacketUseCase @Inject constructor(
    private val repository: FirmwareCommandTransport
) {
    suspend operator fun invoke(
        packetNumber: Int,
        totalPackets: Int,
        packetData: ByteArray
    ): Result<Unit> {
        return try {
            val dataPacket = SwugMessageFactory.generateUpgradeDataPacket(
                packetNumber = packetNumber,
                totalPackets = totalPackets,
                upgradeData = packetData
            )
            repository.sendCommand(dataPacket)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}

// Compare CRC Use Case
class CompareCRCUseCase @Inject constructor() {
    operator fun invoke(deviceCRC: ByteArray, fileCRC: ByteArray): Boolean {
        return deviceCRC.contentEquals(fileCRC)
    }
}

// Calculate Progress Use Case
class CalculateProgressUseCase @Inject constructor() {
    operator fun invoke(current: Int, total: Int): Int {
        return SwugUtils.calculateProgressPercentage(current, total).coerceAtMost(99)
    }
}

// Parse Device Response Use Case
class ParseDeviceResponseUseCase @Inject constructor(
    private val responseDecoder: FirmwareResponseDecoder
) {
    operator fun invoke(responseData: ByteArray, currentStep: FirmwareUpgradeStep): FirmwareUpgradeResponse {
        return responseDecoder.decode(responseData, currentStep)
    }
}
