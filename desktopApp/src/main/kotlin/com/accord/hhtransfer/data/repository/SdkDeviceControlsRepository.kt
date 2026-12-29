package com.accord.hhtransfer.data.repository

import com.accord.hhtransfer.domain.logging.AppLogger
import com.accord.hhtransfer.domain.logging.NoOpLogger
import com.accord.hhtransfer.domain.model.DeviceControl
import com.accord.hhtransfer.domain.model.DeviceControls
import com.accord.hhtransfer.domain.model.ValidationProblem
import com.accord.hhtransfer.domain.repository.DeviceControlsRepository

/**
 * The HHTransfer app's `0x1D` get and `0x1E` set device-control commands (its AppCommandIds and
 * DeviceControlsCommandCodec). The get has no request payload; the set sends `[1: control][1: enabled]`.
 * Both reply `[1: version][1: kiosk][1: usbDebugging]`, each 0 off, 1 on, 2 unknown. `0x1F` opens or
 * closes the app's screen (the device stays connected): request `[1: open (1) or close (0)]`; reply `[1: done]`.
 */
class SdkDeviceControlsRepository(
    private val logger: AppLogger = NoOpLogger,
    private val client: ClientProvider,
    private val links: DeviceLinks = DeviceLinks(client, logger),
) : DeviceControlsRepository {

    override suspend fun controls(deviceId: String): Result<DeviceControls> = sdkResult {
        links.appCommand(
            client, logger, TAG, deviceId, CMD_GET_DEVICE_CONTROLS, "0x1D GET_DEVICE_CONTROLS", TIMEOUT_MS,
            ValidationProblem.DeviceAppTooOldForControls, ::decode,
        )
    }

    override suspend fun setControl(deviceId: String, control: DeviceControl, enabled: Boolean): Result<DeviceControls> = sdkResult {
        links.appCommand(
            client, logger, TAG, deviceId, CMD_SET_DEVICE_CONTROL, "0x1E SET_DEVICE_CONTROL $control=$enabled", TIMEOUT_MS,
            ValidationProblem.DeviceAppTooOldForControls, ::decode, payload = request(control, enabled),
        )
    }

    override suspend fun setAppScreen(deviceId: String, open: Boolean): Result<Boolean> = sdkResult {
        links.appCommand(
            client, logger, TAG, deviceId, CMD_APP_SCREEN, "0x1F APP_SCREEN ${if (open) "open" else "close"}", TIMEOUT_MS,
            ValidationProblem.DeviceAppTooOldForControls, ::decodeDone, payload = byteArrayOf(if (open) 1 else 0),
        )
    }

    internal fun decodeDone(bytes: ByteArray): Boolean {
        require(bytes.isNotEmpty()) { "Expected 1 byte, got none" }
        return bytes[0] == 1.toByte()
    }

    internal fun request(control: DeviceControl, enabled: Boolean): ByteArray =
        byteArrayOf(control.ordinal.toByte(), if (enabled) 1 else 0)

    internal fun decode(bytes: ByteArray): DeviceControls {
        require(bytes.size >= 3) { "Expected 3 bytes, got ${bytes.size}" }
        // bytes[0] is the version: every version so far starts the same way.
        return DeviceControls(kioskEnabled = flag(bytes[1]), usbDebuggingEnabled = flag(bytes[2]))
    }

    private fun flag(value: Byte): Boolean? = when (value.toInt()) {
        0 -> false
        1 -> true
        else -> null
    }

    private companion object {
        const val TAG = "SdkDeviceControls"
        const val CMD_GET_DEVICE_CONTROLS: Byte = 0x1D
        const val CMD_SET_DEVICE_CONTROL: Byte = 0x1E
        const val CMD_APP_SCREEN: Byte = 0x1F

        /** Entering kiosk can take the device a moment longer than a read. */
        const val TIMEOUT_MS = 10_000L
    }
}
