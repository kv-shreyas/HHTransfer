package com.accord.hhtransfer.data.repository

import com.accord.hhtransfer.domain.logging.AppLogger
import com.accord.hhtransfer.domain.logging.NoOpLogger
import com.accord.hhtransfer.domain.model.ConnectionState
import com.accord.hhtransfer.domain.model.HostError
import com.accord.hhtransfer.domain.model.UsbDevice
import com.accord.hhtransfer.domain.repository.ConnectionRepository
import com.example.secureqt.sdk.client.ISecureTransferClient
import com.example.secureqt.sdk.host.DesktopSessionState
import com.example.secureqt.sdk.host.DesktopSessionStatus
import com.example.secureqt.sdk.host.DesktopUsbSession
import com.example.secureqt.sdk.host.DesktopUsbSessionManager
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.time.Duration.Companion.milliseconds

/**
 * Connects the app to the SDK's session manager, which finds devices, switches them to accessory
 * mode and performs the secure handshake. Each device has its own session, so any number can be
 * connected at once.
 */
class SdkConnectionRepository(
    private val sessions: DesktopUsbSessionManager<DesktopUsbSession, DesktopSessionState>,
    private val logger: AppLogger = NoOpLogger,
) : ConnectionRepository {

    private val _devices = MutableStateFlow<List<UsbDevice>>(emptyList())
    override val devices: StateFlow<List<UsbDevice>> = _devices.asStateFlow()

    // One wrapper per connection. The SDK reuses its client object when a session reconnects, so
    // callers that compare clients to notice a dropped session couldn't tell a reconnect apart.
    // Declared before init: the collector there runs at once (Unconfined) and uses it.
    private val connected = ConcurrentHashMap<String, ConnectedClient>()

    // The last status logged per device. The SDK doesn't log why a connect fails, so its status changes are logged here.
    private val loggedStatus = ConcurrentHashMap<String, String>()

    init {
        CoroutineScope(SupervisorJob() + Dispatchers.Unconfined).launch {
            sessions.sessionsState.collect(::onSessionsChanged)
        }
    }

    /**
     * The client for [deviceId], or null when that device is not connected. It is a new object after
     * every reconnect, so an operation that started on the old connection sees that it ended.
     */
    fun client(deviceId: String): ISecureTransferClient? {
        val sdkClient = sessions.getSession(deviceId)?.takeIf { it.isReady }?.client ?: return null
        return connected.compute(deviceId) { _, current ->
            current?.takeIf { it.sdkClient === sdkClient } ?: ConnectedClient(sdkClient)
        }
    }

    override suspend fun connect(deviceId: String): Result<Unit> {
        val session = sessions.getSession(deviceId) ?: return Result.failure(HostError.ConnectionLost())
        if (session.isConnecting || session.isReady) return Result.success(Unit)
        com.accord.hhtransfer.platform.ProcessConflictHelper.killConflictingUsbProcesses()
        logger.i(TAG, "[$deviceId] connect requested")
        // A reconnect soon after a disconnect can fail at once: a reply the device sent before the
        // disconnect is still on the USB link and gets read as the handshake answer, and the device is
        // then left waiting for the rest of that handshake. Trying again reads past it, and the device
        // goes back to waiting for a fresh handshake.
        for (attempt in 1..CONNECT_ATTEMPTS) {
            val started = System.currentTimeMillis()
            val connected = session.connect()
            val took = (System.currentTimeMillis() - started) / 1000.0
            if (connected) {
                logger.i(TAG, "[$deviceId] connected in $took s (attempt $attempt)")
                return Result.success(Unit)
            }
            logger.w(TAG, "[$deviceId] connect attempt $attempt failed after $took s: ${session.sessionState.value.status}")
            if (attempt == CONNECT_ATTEMPTS || sessions.getSession(deviceId) !== session) break
            delay(CONNECT_RETRY_DELAY_MS.milliseconds)
            if (session.isConnecting || session.isReady) return Result.success(Unit)
        }
        logger.e(TAG, "[$deviceId] couldn't connect")
        return Result.failure(HostError.ConnectionFailed())
    }

    override suspend fun disconnect(deviceId: String) {
        val session = sessions.getSession(deviceId) ?: return
        logger.i(TAG, "[$deviceId] disconnect requested")
        client(deviceId)?.cancelTransfer()
        withContext(Dispatchers.IO) { session.disconnect() }
    }

    internal fun onSessionsChanged(states: Map<String, DesktopSessionState>) {
        // A session that left Ready (or went away) gets a new wrapper when it is Ready again.
        connected.keys.retainAll { id -> states[id]?.status is DesktopSessionStatus.Ready }
        logStatusChanges(states)
        _devices.value = states.values
            .map { state ->
                val device = sessions.getSession(state.deviceId)?.device
                UsbDevice(
                    id = state.deviceId,
                    name = displayName(state.deviceId),
                    isAccessoryMode = state.isAoaMode,
                    connection = state.status.toConnection(),
                    busNumber = busNumber(state.deviceId, device?.busNumber),
                    portPath = portPath(state.deviceId, device?.portNumber),
                )
            }
            .sortedBy { it.id }
    }

    private fun logStatusChanges(states: Map<String, DesktopSessionState>) {
        for ((id, state) in states) {
            val status = state.status.toString()
            if (loggedStatus.put(id, status) != status) logger.i(TAG, "[$id] session status: $status (accessory mode: ${state.isAoaMode})")
        }
        for (id in loggedStatus.keys - states.keys) {
            loggedStatus.remove(id)
            logger.i(TAG, "[$id] session removed")
        }
    }

    private fun DesktopSessionStatus.toConnection(): ConnectionState = when (this) {
        is DesktopSessionStatus.Ready -> ConnectionState.Connected
        is DesktopSessionStatus.Connecting -> ConnectionState.Connecting
        is DesktopSessionStatus.Error -> ConnectionState.Failed(HostError.ConnectionFailed())
        is DesktopSessionStatus.Disconnected -> ConnectionState.Disconnected
    }

    // The SDK's device name is just the USB port, so show the device's USB IDs instead.
    private fun displayName(deviceId: String): String {
        val device = sessions.getSession(deviceId)?.device ?: return deviceId
        return "Device %04x:%04x".format(device.vendorId, device.productId)
    }

    internal fun busNumber(deviceId: String, busNumber: Int?): Int? =
        busNumber ?: deviceId.substringAfter("bus_", "").substringBefore("_port_", "").toIntOrNull()

    /**
     * The port the device is on. The SDK's id ("bus_1_port_1.4") has the whole chain through any
     * hubs, which is what tells two devices of the same model apart; the plain port number is the fallback.
     */
    private companion object {
        const val TAG = "Connection"
        const val CONNECT_ATTEMPTS = 3
        const val CONNECT_RETRY_DELAY_MS = 500L
    }

    internal fun portPath(deviceId: String, portNumber: Int?): String? =
        deviceId.substringAfter("_port_", "").takeIf { it.isNotEmpty() } ?: portNumber?.toString()
}

/** The SDK client for one connection of a device; see [SdkConnectionRepository.client]. */
private class ConnectedClient(val sdkClient: ISecureTransferClient) : ISecureTransferClient by sdkClient
