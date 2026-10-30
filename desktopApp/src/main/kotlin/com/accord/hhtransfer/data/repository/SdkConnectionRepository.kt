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
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Connects the app to the SDK's session manager, which finds devices, switches them to accessory
 * mode and performs the secure handshake. This app works with one device at a time.
 */
class SdkConnectionRepository(
    private val sessions: DesktopUsbSessionManager<DesktopUsbSession, DesktopSessionState>,
) : ConnectionRepository {

    private val _state = MutableStateFlow<ConnectionState>(ConnectionState.Disconnected)
    override val state: StateFlow<ConnectionState> = _state.asStateFlow()

    @Volatile
    private var activeId: String? = null

    /** The connected device's client, or null when nothing is connected. */
    val activeClient: ISecureTransferClient?
        get() = activeSession()?.takeIf { it.isReady }?.client

    init {
        CoroutineScope(SupervisorJob() + Dispatchers.Unconfined).launch {
            sessions.sessionsState.collect(::onSessionsChanged)
        }
    }

    override fun observeDevices(): Flow<List<UsbDevice>> =
        sessions.sessionsState
            .map { states ->
                states.values
                    .map { UsbDevice(it.deviceId, displayName(it.deviceId), it.isAoaMode) }
                    .sortedBy { it.id }
            }
            .distinctUntilChanged()

    override suspend fun connect(deviceId: String): Result<Unit> {
        val session = sessions.getSession(deviceId) ?: return Result.failure(HostError.ConnectionLost())
        if (session.isConnecting || session.isReady) return Result.success(Unit)
        activeId = deviceId
        return if (session.connect()) Result.success(Unit) else Result.failure(HostError.ConnectionFailed())
    }

    override suspend fun disconnect() {
        val session = activeSession() ?: return
        activeClient?.cancelTransfer()
        withContext(Dispatchers.IO) { session.disconnect() }
    }

    internal fun onSessionsChanged(states: Map<String, DesktopSessionState>) {
        // A device already in accessory mode connects by itself, so follow it when nothing else is active.
        val id = activeId ?: states.values.firstOrNull { it.status.isActive }?.deviceId ?: return
        val status = states[id]?.status
        activeId = id.takeIf { status?.isActive == true }
        _state.value = when (status) {
            null -> ConnectionState.Failed(HostError.ConnectionLost())
            is DesktopSessionStatus.Ready -> ConnectionState.Connected(id)
            is DesktopSessionStatus.Connecting -> ConnectionState.Connecting
            is DesktopSessionStatus.Error -> ConnectionState.Failed(HostError.ConnectionFailed())
            is DesktopSessionStatus.Disconnected -> ConnectionState.Disconnected
        }
    }

    // The SDK's device name is just the USB port, so show the IDs the phone first appeared with.
    private fun displayName(deviceId: String): String {
        val device = sessions.getSession(deviceId)?.device ?: return deviceId
        return "Phone %04x:%04x".format(device.vendorId, device.productId)
    }

    private fun activeSession(): DesktopUsbSession? = activeId?.let(sessions::getSession)

    private val DesktopSessionStatus.isActive: Boolean
        get() = this is DesktopSessionStatus.Ready || this is DesktopSessionStatus.Connecting
}
