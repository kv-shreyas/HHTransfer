// Ported verbatim from SmartNav_V3 domain/useCases/FactoryFirmwareLoadUseCase.kt (package names only changed).
package com.accord.hhtransfer.client.firmware.usecase

import android.util.Log
import com.accord.hhtransfer.client.firmware.manager.FactoryLoadTransport
import com.accord.hhtransfer.client.firmware.protocol.FactoryLoadProtocol
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import javax.inject.Inject

/** Executes the ROM factory load. Progress/UI policy remains with the caller. */
class FactoryFirmwareLoadUseCase @Inject constructor(
    private val repository: FactoryLoadTransport
) {
    suspend operator fun invoke(
        filePath: String,
        waitForSwugExit: Boolean = false,
        onBootloaderTransferStarted: () -> Unit = {}
    ): Result<Int> = try {
        val image = FactoryLoadProtocol.readBootloaderImage(filePath)
        check(image.packets.isNotEmpty()) { "Factory bootloader image is empty" }
        Log.i(
            TAG,
            "Factory image prepared: handshakeBytes=${image.handshake.size}, " +
                    "packets=${image.packets.size}, payloadBytes=${image.packets.sumOf { it.size }}, " +
                    "lastPacketBytes=${image.packets.last().size}"
        )
        if (waitForSwugExit) {
            // This settle applies only when the receiver was already in SWUG
            // and a CRC mismatch redirects the normal flow to factory load.
            // An erased-flash indication enters factory load immediately.
            Log.i(
                TAG,
                "Waiting ${SWUG_TO_FACTORY_TRANSITION_MILLIS}ms before factory entry " +
                        "because SWUG was already active"
            )
            delay(SWUG_TO_FACTORY_TRANSITION_MILLIS)
        }
        repository.beginFactoryLoad().getOrThrow()
        repository.sendFactoryHandshake(image.handshake).getOrThrow()
        Log.i(TAG, "Factory-loader handshake dispatched")
        onBootloaderTransferStarted()
        image.packets.forEachIndexed { index, packet ->
            repository.sendFactoryPacket(packet).getOrThrow()
            if (index == 0 || index == image.packets.lastIndex || (index + 1) % 25 == 0) {
                Log.i(
                    TAG,
                    "Factory boot packet dispatched: ${index + 1}/${image.packets.size}, bytes=${packet.size}"
                )
            }
        }
        Log.i(TAG, "Factory bootloader payload dispatched; waiting for ROM loader to settle")
        repository.finishFactoryLoad().getOrThrow()
        Result.success(image.packets.size)
    } catch (error: CancellationException) {
        throw error
    } catch (error: Exception) {
        Result.failure(error)
    }

    private companion object {
        const val TAG = "FactoryFirmwareLoad"
        const val SWUG_TO_FACTORY_TRANSITION_MILLIS = 5_000L
    }
}
