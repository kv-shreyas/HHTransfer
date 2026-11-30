package com.accord.hhtransfer.data.repository

import com.accord.hhtransfer.domain.model.ConnectionState
import com.accord.hhtransfer.domain.model.HostError
import com.accord.hhtransfer.domain.model.UsbDevice
import com.accord.hhtransfer.domain.repository.ConnectionRepository
import com.example.secureqt.sdk.client.ISecureTransferClient
import com.example.secureqt.sdk.host.DesktopSessionState
import com.example.secureqt.sdk.host.DesktopSessionStatus
import com.example.secureqt.sdk.host.DesktopUsbSession
import com.example.secureqt.sdk.host.DesktopUsbSessionManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Connects the app to the SDK's session manager, which finds devices, switches them to accessory
 * mode and performs the secure handshake. Each phone has its own session, so any number can be
 * connected at once.
 */
class SdkConnectionRepository(
    private val sessions: DesktopUsbSessionManager<DesktopUsbSession, DesktopSessionState>,
) : ConnectionRepository {

    private val _devices = MutableStateFlow<List<UsbDevice>>(emptyList())
    override val devices: StateFlow<List<UsbDevice>> = _devices.asStateFlow()

    init {
        CoroutineScope(SupervisorJob() + Dispatchers.Unconfined).launch {
            sessions.sessionsState.collect(::onSessionsChanged)
        }
    }

    /** The client for [deviceId], or null when that device is not connected. */
    fun client(deviceId: String): ISecureTransferClient? =
        sessions.getSession(deviceId)?.takeIf { it.isReady }?.client

    override suspend fun connect(deviceId: String): Result<Unit> {
        val session = sessions.getSession(deviceId) ?: return Result.failure(HostError.ConnectionLost())
        if (session.isConnecting || session.isReady) return Result.success(Unit)
        com.accord.hhtransfer.platform.ProcessConflictHelper.killConflictingUsbProcesses()
        return if (session.connect()) Result.success(Unit) else Result.failure(HostError.ConnectionFailed())
    }

    override suspend fun disconnect(deviceId: String) {
        val session = sessions.getSession(deviceId) ?: return
        client(deviceId)?.cancelTransfer()
        withContext(Dispatchers.IO) { session.disconnect() }
    }

    internal fun onSessionsChanged(states: Map<String, DesktopSessionState>) {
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

    private fun DesktopSessionStatus.toConnection(): ConnectionState = when (this) {
        is DesktopSessionStatus.Ready -> ConnectionState.Connected
        is DesktopSessionStatus.Connecting -> ConnectionState.Connecting
        is DesktopSessionStatus.Error -> ConnectionState.Failed(HostError.ConnectionFailed())
        is DesktopSessionStatus.Disconnected -> ConnectionState.Disconnected
    }

    // The SDK's device name is just the USB port, so show the phone's USB IDs instead.
    private fun displayName(deviceId: String): String {
        val device = sessions.getSession(deviceId)?.device ?: return deviceId
        return "Phone %04x:%04x".format(device.vendorId, device.productId)
    }

    internal fun busNumber(deviceId: String, busNumber: Int?): Int? =
        busNumber ?: deviceId.substringAfter("bus_", "").substringBefore("_port_", "").toIntOrNull()

    /**
     * The port the phone is on. The SDK's id ("bus_1_port_1.4") has the whole chain through any
     * hubs, which is what tells two phones of the same model apart; the plain port number is the fallback.
     */
    internal fun portPath(deviceId: String, portNumber: Int?): String? =
        deviceId.substringAfter("_port_", "").takeIf { it.isNotEmpty() } ?: portNumber?.toString()
}
