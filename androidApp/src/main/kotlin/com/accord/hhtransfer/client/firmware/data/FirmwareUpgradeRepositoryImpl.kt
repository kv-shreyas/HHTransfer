// Ported from SmartNav_V3 data/repository/FirmwareUpgradeRepositoryImpl.kt; only the file deletion differs.
package com.accord.hhtransfer.client.firmware.data

import android.os.SystemClock
import android.util.Log
import com.accord.hhtransfer.client.firmware.util.ByteUtil
import com.accord.hhtransfer.client.firmware.data.FileFirmwarePacketSource
import com.accord.hhtransfer.client.firmware.model.FirmwareFile
import com.accord.hhtransfer.client.firmware.manager.FactoryLoadTransport
import com.accord.hhtransfer.client.firmware.manager.FirmwareCommandTransport
import com.accord.hhtransfer.client.firmware.manager.FirmwareFileStore
import com.accord.hhtransfer.client.firmware.manager.FirmwareImageRepository
import com.accord.hhtransfer.client.firmware.manager.FirmwareReceiverController
import com.accord.hhtransfer.client.firmware.receiver.ReceiverRepository
import com.accord.hhtransfer.client.firmware.receiver.ReceiverTarget
import com.accord.hhtransfer.client.firmware.protocol.FactoryLoadProtocol
import com.accord.hhtransfer.client.firmware.protocol.FirmwareBinaryMetadataReader
import com.accord.hhtransfer.client.firmware.protocol.SwugConstants
import com.accord.hhtransfer.client.firmware.protocol.SwugUtils
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.withTimeout
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FirmwareUpgradeRepositoryImpl @Inject constructor(
    private val receiverRepository: ReceiverRepository,
) : FirmwareImageRepository,
    FirmwareCommandTransport,
    FirmwareReceiverController,
    FirmwareFileStore,
    FactoryLoadTransport {

    val TAG = "FirmwareUpgradeRepositoryImpl"

    private companion object {
        const val FIRMWARE_RESET_COMMAND = "\$ACCSM\r\n"

        // A 250-byte record takes about 22 ms on an 115200-baud 8N1 UART.
        // The framework API returns after dispatching the write, so pace the
        // records to prevent its UART queue from being overrun.
        const val FACTORY_PACKET_PACING_MILLIS = 25L

        // Source 3.4 waits 25 ms in SendBootcode() and another 50 ms after it.
        const val FACTORY_FINAL_SETTLE_MILLIS = 75L
    }

    override suspend fun validateFirmwareFile(filePath: String): Result<FirmwareFile> {
        return try {
            val sourceFile = File(filePath)
            Log.i(
                SwugConstants.DIAGNOSTIC_TAG,
                "Repository validation start: exists=${sourceFile.exists()}, " +
                        "isFile=${sourceFile.isFile}, size=${sourceFile.length()}, path=$filePath"
            )
            val metadata = FirmwareBinaryMetadataReader.read(filePath)
            Log.i(
                SwugConstants.DIAGNOSTIC_TAG,
                "Metadata accepted: format=${metadata.format}, " +
                        "headerSize=${metadata.informationHeaderSize}, trailerSize=${metadata.trailerSize}, " +
                        "firmwareVersion=${metadata.firmwareMajorVersion.toInt() and 0xFF}." +
                        "${metadata.firmwareMinorVersion.toInt() and 0xFF}." +
                        "${metadata.firmwareMinorSubVersion.toInt() and 0xFF}"
            )
            val isValid = SwugUtils.verifyBinaryFileIntegrity(filePath, metadata)
            if (!isValid) {
                Log.e(SwugConstants.DIAGNOSTIC_TAG, "Integrity validation returned false")
                return Result.failure(Exception("Invalid firmware file"))
            }

            val bootloaderCRC = SwugUtils.readCRCBytesFromBin(filePath, metadata)
            val applicationCRC = ByteArray(0)
            val applicationChecksums = SwugUtils.readApplicationChecksums(filePath, metadata)

            // payloadEnd == g_comp_file_size from SendDataPktCmd(): derived from
            // the declared section sizes, so the trailing configuration and CRC
            // bytes are excluded from every transfer.
            val payloadEnd = sourceFile.length() - metadata.trailerSize
            val fullOffset = metadata.informationHeaderSize.toLong()
            val applicationOffset = SwugUtils.computeBootLoaderSize(filePath, metadata).toLong()
            val fullPacketSource = FileFirmwarePacketSource(
                filePath = filePath,
                fileOffset = fullOffset,
                fileDataLength = payloadEnd - fullOffset,
                prefix = ByteArray(0),
                packetSize = SwugConstants.CHUNK_SIZE,
                padding = SwugConstants.BOOT_MODE_PACKET_PADDING
            )
            val applicationPacketSource = FileFirmwarePacketSource(
                filePath = filePath,
                fileOffset = applicationOffset,
                fileDataLength = payloadEnd - applicationOffset,
                prefix = SwugUtils.createApplicationOnlyHeader(filePath, metadata),
                packetSize = SwugConstants.CHUNK_SIZE,
                padding = SwugConstants.BOOT_MODE_PACKET_PADDING
            )

            val firmwareFile = FirmwareFile(
                filePath = filePath,
                isValid = isValid,
                metadata = metadata,
                bootloaderCRC = bootloaderCRC,
                applicationCRC = applicationCRC,
                navChecksum = applicationChecksums[0],
                sig1Checksum = applicationChecksums[1],
                sig2Checksum = applicationChecksums[2],
                fullPacketSource = fullPacketSource,
                applicationPacketSource = applicationPacketSource
            )

            Result.success(firmwareFile)
        } catch (e: Exception) {
            Log.e(
                SwugConstants.DIAGNOSTIC_TAG,
                "Repository validation threw ${e.javaClass.simpleName}: ${e.message}",
                e
            )
            Result.failure(e)
        }
    }

    override suspend fun sendCommand(command: ByteArray): Result<Unit> {
        return try {
            Log.i(TAG,"sendCommand: ${ByteUtil.byteArrayToHex(command)}")
            receiverRepository.sendRawToReceiver(ReceiverTarget.L5,command)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun sendCommand(command: String): Result<Unit> {
        return try {
            Log.i(TAG, "sendCommand: $command")
            receiverRepository.sendRawCommand(ReceiverTarget.L5, command)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }


    override suspend fun resetReceiver(): Result<Unit> {
        return try {
            Log.i(SwugConstants.DIAGNOSTIC_TAG, "Firmware reset: sending \$ACCSM\\r\\n on L5/UART0")
            check(receiverRepository.sendRawCommand(ReceiverTarget.L5, FIRMWARE_RESET_COMMAND)) {
                "Firmware ACCSM reset write failed"
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override fun beginMaintenanceMode(target: Int) {
        receiverRepository.enableMaintenanceMode(target)
    }

    override fun endMaintenanceMode() {
        receiverRepository.disableMaintenanceMode()
    }

    override suspend fun deleteFirmwareFile(filePath: String): Result<Unit> {
        return try {
            val firmwareFile = File(filePath)
            if (!firmwareFile.exists()) {
                Log.d(TAG, "Firmware file already deleted: $filePath")
                return Result.success(Unit)
            }

            // SmartNav deletes through its scoped-storage manager; this app owns the file.
            val deleted = firmwareFile.delete()
            if (!deleted && firmwareFile.exists()) {
                return Result.failure(Exception("Unable to delete firmware file: $filePath"))
            }

            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override fun observeSwugResponses(): Flow<ByteArray> {
        return receiverRepository.receiverData
            .filterNotNull()
    }

    override suspend fun beginFactoryLoad(): Result<Unit> = suspendResult {
        // Reference order: receiver emits A, host sends 0x6D, receiver emits G,
        // host sends NR, receiver emits S. A failed G/S window returns to A,
        // matching the reference state machine. Subscribe before every write
        // so a fast ROM response cannot be missed.
        Log.i(
            SwugConstants.DIAGNOSTIC_TAG,
            "Factory load: entering A/G/S handshake for up to " +
                    "${FactoryLoadProtocol.INITIAL_READY_TIMEOUT_MILLIS}ms; " +
                    "ACCSM retry=${FactoryLoadProtocol.RESET_RETRY_INTERVAL_MILLIS}ms"
        )
        val deadline = SystemClock.elapsedRealtime() +
                FactoryLoadProtocol.INITIAL_READY_TIMEOUT_MILLIS
        var resetAttempt = 0
        while (SystemClock.elapsedRealtime() < deadline) {
            resetAttempt++
            val remainingMillis = deadline - SystemClock.elapsedRealtime()
            val readyTimeoutMillis = minOf(
                FactoryLoadProtocol.RESET_RETRY_INTERVAL_MILLIS,
                remainingMillis
            )
            if (readyTimeoutMillis <= 0L) break

            val receivedA = awaitFactoryByteAfter(
                expected = FactoryLoadProtocol.READY_A,
                timeoutMillis = readyTimeoutMillis
            ) {
                check(
                    receiverRepository.sendRawCommand(
                        ReceiverTarget.L5,
                        FIRMWARE_RESET_COMMAND
                    )
                ) {
                    "Factory-loader ACCSM reset write failed"
                }
                Log.i(
                    SwugConstants.DIAGNOSTIC_TAG,
                    "Factory load: ACCSM reset attempt $resetAttempt dispatched"
                )
            }
            if (!receivedA) continue

            Log.i(
                SwugConstants.DIAGNOSTIC_TAG,
                "Factory load: received A; sending 0x6D and awaiting G"
            )
            val receivedG = awaitFactoryByteAfter(
                expected = FactoryLoadProtocol.READY_G,
                timeoutMillis = FactoryLoadProtocol.HANDSHAKE_ACK_TIMEOUT_MILLIS
            ) {
                check(
                    receiverRepository.sendRawToReceiver(
                        ReceiverTarget.UART0,
                        FactoryLoadProtocol.BOOTLOADER_SELECT
                    )
                ) { "Factory-loader 0x6D write failed" }
            }
            if (!receivedG) {
                Log.w(
                    SwugConstants.DIAGNOSTIC_TAG,
                    "Factory load: G window expired; restarting handshake at A"
                )
                continue
            }

            Log.i(
                SwugConstants.DIAGNOSTIC_TAG,
                "Factory load: received G; sending NR and awaiting S"
            )
            val receivedS = awaitFactoryByteAfter(
                expected = FactoryLoadProtocol.READY_S,
                timeoutMillis = FactoryLoadProtocol.HANDSHAKE_ACK_TIMEOUT_MILLIS
            ) {
                check(
                    receiverRepository.sendRawToReceiver(
                        ReceiverTarget.UART0,
                        FactoryLoadProtocol.NO_RESTORE_COMMAND
                    )
                ) { "Factory-loader NR write failed" }
            }
            if (!receivedS) {
                Log.w(
                    SwugConstants.DIAGNOSTIC_TAG,
                    "Factory load: S window expired; restarting handshake at A"
                )
                continue
            }

            Log.i(SwugConstants.DIAGNOSTIC_TAG, "Factory load: received S; ROM handshake complete")
            return@suspendResult
        }
        error(
            "Factory loader did not complete A/G/S handshake within " +
                    "${FactoryLoadProtocol.INITIAL_READY_TIMEOUT_MILLIS}ms"
        )
    }

    override suspend fun sendFactoryHandshake(handshake: ByteArray): Result<Unit> = suspendResult {
        require(handshake.size == 36) { "Factory handshake must be 36 bytes" }
        check(receiverRepository.sendRawToReceiver(ReceiverTarget.UART0, handshake)) {
            "Factory-loader handshake write failed"
        }
    }

    override suspend fun sendFactoryPacket(packet: ByteArray): Result<Unit> = suspendResult {
        require(packet.isNotEmpty() && packet.size <= FactoryLoadProtocol.ROM_PACKET_SIZE) {
            "Factory-loader packet must contain 1..${FactoryLoadProtocol.ROM_PACKET_SIZE} bytes"
        }
        check(receiverRepository.sendRawToReceiver(ReceiverTarget.UART0, packet)) {
            "Factory-loader packet write failed"
        }
        delay(FACTORY_PACKET_PACING_MILLIS)
    }

    override suspend fun finishFactoryLoad(): Result<Unit> = suspendResult {
        // Packet-level pacing keeps the framework queue close to empty. Retain
        // the reference utility's combined 75 ms post-transfer settle before
        // asking the downloaded bootloader to enter SWUG.
        Log.i(
            SwugConstants.DIAGNOSTIC_TAG,
            "Factory load: waiting ${FACTORY_FINAL_SETTLE_MILLIS}ms after paced UART0 transfer"
        )
        delay(FACTORY_FINAL_SETTLE_MILLIS)
    }

    /** Subscribes before the write/reset and accepts only the expected ROM byte. */
    private suspend fun awaitFactoryByteAfter(
        expected: Byte,
        timeoutMillis: Long,
        action: () -> Unit
    ): Boolean =
        coroutineScope {
            val response = async(start = CoroutineStart.UNDISPATCHED) {
                Log.i(
                    SwugConstants.DIAGNOSTIC_TAG,
                    "Factory load: subscribed for ${expected.toInt().toChar()} (0x${
                        "%02X".format(
                            expected
                        )
                    })"
                )
                withTimeout(timeoutMillis) {
                    receiverRepository.receiverData
                        .drop(1)
                        .filterNotNull()
                        .onEach { bytes ->
                            Log.i(
                                SwugConstants.DIAGNOSTIC_TAG,
                                "Factory load callback while awaiting " +
                                        "${expected.toInt().toChar()}: size=${bytes.size}, " +
                                        "data=${ByteUtil.byteArrayToHex(bytes)}"
                            )
                        }
                        .first { bytes ->
                            // PrepareForFreshUpgrade() accepts an A at the end
                            // of a read buffer (for example FF 41). G and S
                            // remain single-byte acknowledgements.
                            if (expected == FactoryLoadProtocol.READY_A) {
                                bytes.lastOrNull() == expected
                            } else {
                                bytes.size == 1 && bytes[0] == expected
                            }
                        }
                }
            }
            action()
            try {
                response.await()
                true
            } catch (_: TimeoutCancellationException) {
                // A response-window expiry is a normal factory state-machine
                // transition. Let beginFactoryLoad retry from A; do not cancel
                // the parent factoryLoadJob and strand the UI in a factory-load stage.
                false
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                false
            }
        }

    private suspend fun <T> suspendResult(block: suspend () -> T): Result<T> = try {
        Result.success(block())
    } catch (error: CancellationException) {
        throw error
    } catch (error: Exception) {
        Result.failure(error)
    }
}
