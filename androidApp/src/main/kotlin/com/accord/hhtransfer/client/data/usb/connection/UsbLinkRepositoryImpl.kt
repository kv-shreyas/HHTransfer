package com.accord.hhtransfer.client.data.usb.connection

import android.hardware.usb.UsbAccessory
import com.accord.hhtransfer.client.data.logging.UsbLogger
import com.accord.hhtransfer.client.data.usb.broadcast.UsbPermissionBus
import com.accord.hhtransfer.client.data.usb.broadcast.UsbPermissionEvent
import com.accord.hhtransfer.client.data.usb.protocol.AppCommandIds
import com.accord.hhtransfer.client.data.usb.service.ClientServiceController
import com.accord.hhtransfer.client.domain.model.HostAccessory
import com.accord.hhtransfer.client.domain.model.LinkState
import com.accord.hhtransfer.client.domain.model.TransferProgress
import com.accord.hhtransfer.client.domain.repo.UsbLinkRepository
import com.example.secureqt.sdk.channel.SecureChannel
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

private const val TAG = "UsbLinkRepository"

/** How long the user has to answer Android's USB permission prompt. */
private val PERMISSION_PROMPT_TIMEOUT = 60.seconds

/** How long to wait for a permission broadcast before checking the permission again. */
private val PERMISSION_POLL_TIMEOUT = 250.milliseconds

/** Gives the disconnect packet time to leave before the link is closed. */
private val DISCONNECT_FLUSH_DELAY = 50.milliseconds

/**
 * [UsbLinkRepository] over Android's USB accessory API, the client service and the secure channel.
 * The presentation layer only sees [HostAccessory]; the real [UsbAccessory] is looked up again here
 * each time, matched by manufacturer and model (a device is only ever attached to one host).
 */
@Singleton
class UsbLinkRepositoryImpl @Inject constructor(
    private val usbManager: UsbManagerWrapper,
    private val connectionManager: UsbConnectionManager,
    private val channel: SecureChannel,
    private val clientService: ClientServiceController,
    private val logger: UsbLogger,
) : UsbLinkRepository {

    override val linkState: StateFlow<LinkState> get() = clientService.clientUiState

    override val transferProgress: StateFlow<TransferProgress> get() = clientService.clientTransferProgress

    override val isServiceRunning: StateFlow<Boolean> get() = clientService.isServiceRunning

    override fun isClientActive(): Boolean = clientService.isClientActive()

    override fun observeCable(): Flow<Boolean> = usbManager.observeCableState()

    override fun isCableConnected(): Boolean = usbManager.isUsbCablePhysicallyConnected()

    override fun findHost(): HostAccessory? = usbManager.getAccessories()?.firstOrNull()?.toHost()

    override fun hasPermission(host: HostAccessory): Boolean =
        accessoryFor(host)?.let { usbManager.hasPermission(it) } == true

    override suspend fun requestPermission(host: HostAccessory): Boolean {
        val accessory = accessoryFor(host) ?: return false
        usbManager.requestPermission(accessory)
        val granted = withTimeoutOrNull(PERMISSION_PROMPT_TIMEOUT) {
            while (isActive) {
                if (usbManager.hasPermission(accessory)) return@withTimeoutOrNull true
                when (val event = withTimeoutOrNull(PERMISSION_POLL_TIMEOUT) { UsbPermissionBus.flow.firstOrNull() }) {
                    is UsbPermissionEvent.AccessoryGranted -> if (event.accessory.matches(host)) return@withTimeoutOrNull true
                    is UsbPermissionEvent.AccessoryDenied -> if (event.accessory.matches(host)) return@withTimeoutOrNull false
                    null -> Unit
                }
            }
            false
        }
        return granted == true || usbManager.hasPermission(accessory)
    }

    override fun startClient(host: HostAccessory) {
        val accessory = accessoryFor(host)
        if (accessory == null) {
            logger.w(TAG, "startClient: ${host.hostName} is no longer attached", null)
            return
        }
        clientService.startService(accessory)
    }

    override suspend fun sendDisconnectSignal() {
        try {
            withTimeoutOrNull(PERMISSION_POLL_TIMEOUT) {
                channel.sendSecure(byteArrayOf(AppCommandIds.CMD_DISCONNECT))
                delay(DISCONNECT_FLUSH_DELAY)
            }
        } catch (e: Exception) {
            logger.d(TAG, "sendDisconnectSignal: skipped: ${e.message}")
        }
    }

    override fun closeLink() = connectionManager.disconnect()

    override fun resetClient() {
        clientService.reset()
        connectionManager.disconnect()
        channel.disconnect()
    }

    private fun accessoryFor(host: HostAccessory): UsbAccessory? =
        usbManager.getAccessories()?.firstOrNull { it.matches(host) }

    private fun UsbAccessory.matches(host: HostAccessory): Boolean =
        manufacturer == host.manufacturer && model == host.model

    private fun UsbAccessory.toHost() = HostAccessory(manufacturer = manufacturer, model = model, description = description)
}
