package com.accord.hhtransfer.client.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.accord.hhtransfer.client.domain.model.HostAccessory
import com.accord.hhtransfer.client.domain.model.LinkState
import com.accord.hhtransfer.client.domain.model.SelfUpdateResult
import com.accord.hhtransfer.client.domain.model.TransferProgress
import com.accord.hhtransfer.client.domain.model.UpdateActivity
import com.accord.hhtransfer.client.domain.model.UsbRole
import com.accord.hhtransfer.client.domain.repo.ClientLog
import com.accord.hhtransfer.client.domain.repo.SessionStore
import com.accord.hhtransfer.client.domain.repo.UpdateActivitySource
import com.accord.hhtransfer.client.domain.repo.UsbLinkRepository
import com.accord.hhtransfer.client.domain.usecase.InstallSelfUpdateUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.accord.hhtransfer.client.domain.model.LinkError
import com.accord.hhtransfer.client.domain.model.LinkEvent
import com.accord.hhtransfer.client.domain.model.TransferStatus

/**
 * Presentation ViewModel for Android Client mode.
 * Android functions exclusively as the USB Client (AOA Accessory), receiving
 * and executing commands sent by the Desktop USB Host.
 *
 * It depends only on domain interfaces: the USB link, the saved session, the log, the update
 * snackbar and the self-update installer. All Android USB and SDK details live behind them.
 */
@HiltViewModel
class UsbTransferViewModel @Inject constructor(
    private val link: UsbLinkRepository,
    private val session: SessionStore,
    val usbLogger: ClientLog,
    private val updates: UpdateActivitySource,
    private val installSelfUpdate: InstallSelfUpdateUseCase,
) : ViewModel() {

    /** An update the desktop is running on this device, for the snackbar; null when there is none. */
    val updateActivity: StateFlow<UpdateActivity?> = updates.current

    fun dismissUpdate() = updates.dismiss()

    companion object {
        private const val TAG = "UsbTransferVM"
    }

    private val _uiState = MutableStateFlow<LinkState>(LinkState.Idle)
    val uiState: StateFlow<LinkState> = _uiState

    private val _isCablePhysicallyConnected = MutableStateFlow(false)
    val isCablePhysicallyConnected: StateFlow<Boolean> = _isCablePhysicallyConnected

    private val _usbRole = MutableStateFlow<UsbRole?>(session.usbRole)
    val usbRole: StateFlow<UsbRole?> = _usbRole

    private val _progressState = MutableStateFlow(TransferProgress())
    val progressState: StateFlow<TransferProgress> = _progressState.asStateFlow()

    /** The outcome of the last self-update attempt, for the screen to report once; see [consumeSelfUpdateResult]. */
    private val _selfUpdateResult = MutableStateFlow<SelfUpdateResult?>(null)
    val selfUpdateResult: StateFlow<SelfUpdateResult?> = _selfUpdateResult.asStateFlow()

    val logLines: StateFlow<List<String>> = usbLogger.logLines
    fun clearLogs() = usbLogger.clearLogs()
    fun getLogFilePath() = usbLogger.getLogFilePath()

    /** Installs the update package the desktop host copied to this device; the result lands in [selfUpdateResult]. */
    fun installAppUpdate() {
        viewModelScope.launch {
            _selfUpdateResult.value = installSelfUpdate()
        }
    }

    fun consumeSelfUpdateResult() {
        _selfUpdateResult.value = null
    }

    init {
        usbLogger.i(TAG, "ViewModel initialized. Role: ${_usbRole.value}")
        if (link.isServiceRunning.value) {
            val savedRole = session.usbRole
            if (savedRole is UsbRole.Client) {
                _usbRole.value = savedRole
            }
        }
        startCableMonitor()
        viewModelScope.launch {
            link.linkState.collect { state ->
                if (link.isServiceRunning.value || state is LinkState.NoDevice || state is LinkState.Idle) {
                    _uiState.value = state
                }
                if (state is LinkState.Success && !state.deviceId.isNullOrBlank()) {
                    val currentRole = _usbRole.value as? UsbRole.Client
                    if (currentRole?.connectedHostName != state.deviceId) {
                        _usbRole.value = UsbRole.Client(connectedHostName = state.deviceId)
                        session.usbRole = _usbRole.value
                    }
                }
            }
        }
        viewModelScope.launch {
            link.transferProgress.collect { progress ->
                if (link.isServiceRunning.value) {
                    _progressState.value = progress
                }
            }
        }
    }

    private var currentHost: HostAccessory? = null
    private var commandJob: Job? = null
    private var connectJob: Job? = null
    private var cableMonitorJob: Job? = null

    private fun startCableMonitor() {
        cableMonitorJob?.cancel()
        cableMonitorJob = viewModelScope.launch {
            link.observeCable().collect { isConnected ->
                val wasConnected = _isCablePhysicallyConnected.value
                if (wasConnected != isConnected) {
                    usbLogger.i(TAG, "Physical cable connection state changed: $isConnected")
                    _isCablePhysicallyConnected.value = isConnected
                }

                if (!isConnected) {
                    if (wasConnected || currentHost != null || _uiState.value !is LinkState.NoDevice) {
                        usbLogger.i(TAG, "USB cable physically unplugged! Triggering disconnect and setting NoDevice state.")
                        disconnect(sendSignal = false)
                    } else {
                        _uiState.value = LinkState.NoDevice
                    }
                } else {
                    val hasHost = link.findHost() != null
                    if (!wasConnected) {
                        usbLogger.i(TAG, "USB cable physically plugged in! Detecting accessory...")
                        detectAndConnect()
                    } else if (hasHost && currentHost == null && !isBusyOrConnected()) {
                        usbLogger.i(TAG, "USB Accessory detected! Desktop Host initialized AOA mode. Auto-connecting...")
                        detectAndConnect()
                    } else if (_uiState.value is LinkState.NoDevice && !isBusyOrConnected()) {
                        detectAndConnect()
                    }
                }
            }
        }
    }

    fun detectDevice() {
        usbLogger.d(TAG, "detectDevice: Scanning for USB accessories...")
        val host = link.findHost()

        if (host != null) {
            usbLogger.i(TAG, "detectDevice: Found USB Accessory - ${host.model} (Host: ${host.hostName})")
            currentHost = host
            _uiState.value = LinkState.DeviceDetected(name = host.hostName)
        } else {
            usbLogger.w(TAG, "detectDevice: No USB accessory detected.", null)
            currentHost = null
            _uiState.value = if (_isCablePhysicallyConnected.value) LinkState.Idle else LinkState.NoDevice
        }
    }

    private fun isBusyOrConnected(): Boolean {
        val state = _uiState.value
        val isBusyState = state is LinkState.Connecting || state is LinkState.WaitingForHost || state is LinkState.Transferring ||
            state is LinkState.Receiving || state is LinkState.Success ||
            state is LinkState.RequestingPermission ||
            (state is LinkState.DeviceDetected && (
                state.name.contains("Waiting", ignoreCase = true) ||
                state.name.contains("Checking", ignoreCase = true) ||
                state.name.contains("Switching", ignoreCase = true) ||
                state.name.contains("Establishing", ignoreCase = true) ||
                state.name.contains("⏳", ignoreCase = true) ||
                state.name.contains("Connecting", ignoreCase = true)
            ))
        return isBusyState || connectJob?.isActive == true || commandJob?.isActive == true
    }

    fun detectAndConnect() {
        if (adoptActiveClient("detectAndConnect")) return
        if (_uiState.value is LinkState.RequestingPermission) {
            val host = currentHost
            if (host != null && link.hasPermission(host)) {
                usbLogger.i(TAG, "detectAndConnect: Received intent/broadcast while in RequestingPermission and permission is now GRANTED! Proceeding immediately...")
            } else {
                usbLogger.d(TAG, "detectAndConnect: Actively requesting permission (state: ${_uiState.value}). Ignoring redundant check.")
                return
            }
        } else if (isBusyOrConnected()) {
            usbLogger.d(TAG, "detectAndConnect: Already actively connecting or checking (state: ${_uiState.value}, connectJob=${connectJob?.isActive}). Ignoring redundant intent/broadcast.")
            return
        }

        val wasError = _uiState.value is LinkState.Error
        detectDevice()
        val host = currentHost

        if (wasError) {
            usbLogger.d(TAG, "detectAndConnect: In Error state after previous connection attempt. Waiting for user interaction or physical re-plug.")
            return
        }

        if (host != null) {
            usbLogger.i(TAG, "detectAndConnect: UsbAccessory detected (${host.hostName}). Desktop Host initialized AOA mode. Auto-connecting as Client...")
            _usbRole.value = UsbRole.Client(connectedHostName = host.hostName)
            session.usbRole = _usbRole.value
            requestPermissionAndConnect()
        } else {
            usbLogger.d(TAG, "detectAndConnect: No USB accessory found. Waiting for Desktop Host to initiate AOA connection.")
        }
    }

    /**
     * A screen opened while the client service already holds the link (opened by hand, or after an
     * update) shows that connection instead of starting another: reconnecting would disconnect the
     * accessory under the service and cut the host off mid-session.
     */
    private fun adoptActiveClient(caller: String): Boolean {
        if (!link.isClientActive()) return false
        usbLogger.i(TAG, "$caller: the client service is already connected or waiting for the host; showing it instead of reconnecting")
        val savedRole = session.usbRole
        if (savedRole is UsbRole.Client) _usbRole.value = savedRole
        _uiState.value = link.linkState.value
        return true
    }

    fun requestPermissionAndConnect() {
        if (adoptActiveClient("requestPermissionAndConnect")) return
        if (currentHost == null) {
            detectDevice()
        }
        val host = currentHost
        val hasPerm = host != null && link.hasPermission(host)
        if (isBusyOrConnected() && !(_uiState.value is LinkState.RequestingPermission && hasPerm)) {
            usbLogger.d(TAG, "requestPermissionAndConnect: Already actively connecting or checking (state: ${_uiState.value}, connectJob=${connectJob?.isActive}). Ignoring redundant request.")
            return
        }

        if (host == null) {
            usbLogger.d(TAG, "requestPermissionAndConnect: No accessory available. Physical cable connected: ${_isCablePhysicallyConnected.value}")
            _uiState.value = if (_isCablePhysicallyConnected.value) LinkState.Idle else LinkState.NoDevice
            return
        }

        _uiState.value = LinkState.Connecting
        connectJob = viewModelScope.launch {
            commandJob?.cancel()
            commandJob = null

            link.closeLink()

            if (!link.hasPermission(host)) {
                usbLogger.d(TAG, "requestPermissionAndConnect: Requesting permission for accessory ${host.model}")
                _uiState.value = LinkState.RequestingPermission
                if (link.requestPermission(host)) {
                    usbLogger.i(TAG, "requestPermissionAndConnect: Permission GRANTED for accessory ${host.model}")
                    proceedWithHost(host)
                } else {
                    usbLogger.w(TAG, "requestPermissionAndConnect: Permission denied or timed out for accessory ${host.model}", null)
                    _uiState.value = LinkState.Error(LinkError.PermissionDenied)
                }
            } else {
                usbLogger.d(TAG, "requestPermissionAndConnect: Already have permission for accessory ${host.model}")
                proceedWithHost(host)
            }
        }
    }

    private fun proceedWithHost(host: HostAccessory) {
        usbLogger.d(TAG, "proceedWithHost: Starting client foreground service for accessory: ${host.hostName}...")
        _uiState.value = LinkState.Connecting
        _usbRole.value = UsbRole.Client(connectedHostName = host.hostName)
        session.usbRole = _usbRole.value
        link.startClient(host)
    }

    fun cancelTransfer() {
        commandJob?.cancel()
        commandJob = null
        _progressState.value = _progressState.value.copy(status = TransferStatus.Cancelled, isComplete = true)
        _uiState.value = LinkState.Success(LinkEvent.TransferCancelled)
    }

    fun dismissProgress() {
        _progressState.value = TransferProgress()
    }

    fun resetConnection() {
        usbLogger.i(TAG, "resetConnection: User requested full reset. Resetting connection, role, and all state to start fresh.")
        connectJob?.cancel()
        connectJob = null
        commandJob?.cancel()
        commandJob = null

        viewModelScope.launch(Dispatchers.IO) {
            link.sendDisconnectSignal()

            withContext(Dispatchers.Main) {
                // Stop the service and close the accessory and the secure session.
                link.resetClient()
                currentHost = null

                // Forget the saved session, the role and the last transfer.
                session.clear()
                session.usbRole = null
                _usbRole.value = null
                dismissProgress()

                // Check physical cable and reset UI state to Idle so client is ready
                val isCable = link.isCableConnected()
                _isCablePhysicallyConnected.value = isCable
                _uiState.value = if (isCable) LinkState.Idle else LinkState.NoDevice

                usbLogger.i(TAG, "resetConnection: Reset complete. Ready for Desktop Host connection.")
            }
        }
    }

    fun disconnect(sendSignal: Boolean = true) {
        usbLogger.d(TAG, "disconnect: Resetting connection and state (sendSignal=$sendSignal, role=${_usbRole.value})")
        connectJob?.cancel()
        connectJob = null
        commandJob?.cancel()
        commandJob = null

        viewModelScope.launch(Dispatchers.IO) {
            if (sendSignal) link.sendDisconnectSignal()

            withContext(Dispatchers.Main) {
                link.resetClient()
                currentHost = null

                if (!sendSignal || !_isCablePhysicallyConnected.value || !link.isCableConnected()) {
                    usbLogger.i(TAG, "disconnect: Cable unplugged or remote disconnect. Clearing role and setting state to NoDevice.")
                    _usbRole.value = null
                    session.usbRole = null
                    _uiState.value = LinkState.NoDevice
                    dismissProgress()
                } else {
                    detectDevice()
                }
            }
        }
    }

    // The screen going (closed by hand, swiped from Recents, or closed by the desktop's Others tool) leaves
    // the USB link alone: it is the client service's, and the desktop stays connected. Only this screen's
    // own work stops.
    override fun onCleared() {
        super.onCleared()
        usbLogger.d(TAG, "onCleared: Screen closed; cancelling its jobs and keeping the USB link.")
        connectJob?.cancel()
        connectJob = null
        commandJob?.cancel()
        commandJob = null
    }
}
