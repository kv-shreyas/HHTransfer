package com.accord.hhtransfer.client.data.usb.service

import com.example.secureqt.sdk.channel.SecureChannel
import com.accord.hhtransfer.client.data.usb.command.AndroidClientCommandReceiver
import com.accord.hhtransfer.client.data.usb.connection.UsbConnectionManager
import com.example.secureqt.sdk.SecureQtSdk

import android.content.Context
import android.content.Intent
import android.hardware.usb.UsbAccessory
import android.hardware.usb.UsbManager
import androidx.core.content.ContextCompat
import com.accord.hhtransfer.client.data.logging.UsbLogger
import com.accord.hhtransfer.client.domain.model.LinkState
import com.accord.hhtransfer.client.domain.model.TransferProgress
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.accord.hhtransfer.client.data.usb.connection.UsbManagerWrapper
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.Duration.Companion.milliseconds
import com.accord.hhtransfer.client.domain.model.LinkError
import com.accord.hhtransfer.client.domain.model.LinkEvent
import com.accord.hhtransfer.client.domain.model.TransferDirection
import com.accord.hhtransfer.client.domain.model.TransferStatus

@Singleton
class ClientServiceController @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val connectionManager: UsbConnectionManager,
    private val channel: SecureChannel,
    private val commandReceiver: AndroidClientCommandReceiver,
    private val usbLogger: UsbLogger,
    private val usbManagerWrapper: UsbManagerWrapper
) {
    companion object {
        private const val TAG = "ClientServiceController"
        const val ACTION_START_CLIENT = "com.accord.hhtransfer.client.action.START_CLIENT"
        const val ACTION_STOP_CLIENT = "com.accord.hhtransfer.client.action.STOP_CLIENT"

        /** How often the client loop re-checks for an accessory while none is attached. */
        private val ACCESSORY_POLL_INTERVAL = 500.milliseconds

        /** How often the client loop retries while waiting for the host's handshake. */
        private val HANDSHAKE_RETRY_INTERVAL = 200.milliseconds
    }

    val isServiceRunning = MutableStateFlow(false)
    val clientUiState = MutableStateFlow<LinkState>(LinkState.Idle)
    private var remoteDeviceId: String? = null
    val clientTransferProgress = MutableStateFlow(TransferProgress())

    private var clientJob: Job? = null
    private val startLock = Any()
    private var currentReceiveFileName = ""
    private var currentReceiveFileSize = 0L
    private var receiveStartTime = 0L

    /**
     * True while the client loop holds the accessory open: connected to the host, or waiting for its
     * handshake. Anything that would reconnect must leave such a link alone, or it cuts the host off.
     */
    fun isClientActive(): Boolean = clientJob?.isActive == true && connectionManager.isConnected()

    fun startService(accessory: UsbAccessory? = null) {
        try {
            usbLogger.i(TAG, "startService requested for accessory: ${accessory?.model}")
            val intent = Intent(context, UsbClientForegroundService::class.java).apply {
                action = ACTION_START_CLIENT
                if (accessory != null) {
                    putExtra(UsbManager.EXTRA_ACCESSORY, accessory)
                }
            }
            ContextCompat.startForegroundService(context, intent)
        } catch (e: Exception) {
            usbLogger.e(TAG, "Failed to start UsbClientForegroundService", e)
        }
    }

    fun stopService() {
        try {
            usbLogger.i(TAG, "stopService requested. Stopping loop and service...")
            clientJob?.cancel()
            clientJob = null
            connectionManager.disconnect()
            channel.disconnect()
            isServiceRunning.value = false
            remoteDeviceId = null
            currentReceiveFileName = ""
            currentReceiveFileSize = 0L
            receiveStartTime = 0L
            clientUiState.value = LinkState.NoDevice
            clientTransferProgress.value = TransferProgress()

            val intent = Intent(context, UsbClientForegroundService::class.java)
            context.stopService(intent)
        } catch (e: Exception) {
            usbLogger.e(TAG, "Failed to stop UsbClientForegroundService", e)
        }
    }

    fun reset() {
        try {
            usbLogger.i(TAG, "reset: Stopping client service, clearing states and resetting.")
            clientJob?.cancel()
            clientJob = null
            connectionManager.disconnect()
            channel.disconnect()
            isServiceRunning.value = false
            remoteDeviceId = null
            currentReceiveFileName = ""
            currentReceiveFileSize = 0L
            receiveStartTime = 0L
            clientUiState.value = LinkState.Idle
            clientTransferProgress.value = TransferProgress()

            val intent = Intent(context, UsbClientForegroundService::class.java)
            context.stopService(intent)
        } catch (e: Exception) {
            usbLogger.e(TAG, "Failed to reset ClientServiceController", e)
        }
    }

    suspend fun runClientLoop(accessory: UsbAccessory, onStatusUpdate: (ClientServiceStatus) -> Unit) = withContext(Dispatchers.IO) {
        // Check and claim atomically: the attach broadcast and the ViewModel both start the service, so two
        // calls arrive together. A second loop would open the accessory again and cut the first one off.
        synchronized(startLock) {
        if (clientJob?.isActive == true) {
            usbLogger.i(TAG, "runClientLoop: Already running for ${accessory.model}. Ignoring duplicate runClientLoop request.")
            return@withContext
        }
        clientJob = launch {
            try {
                usbLogger.i(TAG, "runClientLoop: Connecting to accessory ${accessory.model}...")
                clientUiState.value = LinkState.Connecting
                onStatusUpdate(ClientServiceStatus.Connecting(accessory.model))

                var connected = false
                for (attempt in 1..30) {
                    if (!isActive) break
                    val usbManager = context.getSystemService(Context.USB_SERVICE) as UsbManager
                    if (usbManager.hasPermission(accessory)) {
                        if (connectionManager.connect(accessory)) {
                            connected = true
                            usbLogger.i(TAG, "runClientLoop: Successfully connected to accessory on attempt $attempt")
                            break
                        } else {
                            usbLogger.d(TAG, "runClientLoop: connectionManager.connect attempt $attempt failed (Host may still be opening pipe). Retrying in 500ms...")
                        }
                    } else {
                        usbLogger.d(TAG, "runClientLoop: Waiting for accessory permission (attempt $attempt)...")
                        if (attempt == 1 || attempt % 6 == 0) {
                            try {
                                usbManagerWrapper.requestPermission(accessory)
                            } catch (e: Exception) {
                                usbLogger.w(TAG, "runClientLoop: Failed to request permission: ${e.message}")
                            }
                        }
                    }
                    kotlinx.coroutines.delay(ACCESSORY_POLL_INTERVAL)
                }

                if (!connected) {
                    usbLogger.e(TAG, "runClientLoop: connectionManager.connect(accessory) failed after 15s of retries.")
                    clientUiState.value = LinkState.Error(LinkError.OpenFailed)
                    onStatusUpdate(ClientServiceStatus.ConnectionFailed)
                    return@launch
                }

                while (isActive && connectionManager.isConnected()) {
                    clientUiState.value = LinkState.WaitingForHost
                    onStatusUpdate(ClientServiceStatus.WaitingForHost)

                    if (channel.performHandshake(isInitiator = false)) {
                        usbLogger.i(TAG, "runClientLoop: Handshake SUCCESS. Secure channel established.")
                        clientUiState.value = LinkState.Success(LinkEvent.Ready, remoteDeviceId)
                        onStatusUpdate(ClientServiceStatus.Listening)

                        commandReceiver.startListening(
                            onReceiveStarted = { fileName, fileSize ->
                                currentReceiveFileName = fileName
                                currentReceiveFileSize = fileSize
                                receiveStartTime = System.currentTimeMillis()
                                val formattedSize = if (fileSize > 0) SecureQtSdk.Utils.formatSize(fileSize) else ""
                                clientUiState.value = LinkState.Receiving(fileName, 0f)
                                clientTransferProgress.value = TransferProgress(
                                    isVisible = true,
                                    isComplete = false,
                                    filename = fileName,
                                    status = TransferStatus.InProgress(TransferDirection.Receiving),
                                    percentage = 0,
                                    total = formattedSize,
                                    transferred = "0 B",
                                    speed = "",
                                    eta = "",
                                    elapsed = "0s",
                                    currentFileIndex = 1,
                                    totalFiles = 1
                                )
                                onStatusUpdate(ClientServiceStatus.Receiving(fileName, formattedSize))
                            },
                            onReceiveProgress = { progress ->
                                val current = clientUiState.value
                                val currentName = if (current is LinkState.Receiving) current.fileName else currentReceiveFileName
                                clientUiState.value = LinkState.Receiving(currentName, progress)
                                val elapsedSec = (System.currentTimeMillis() - receiveStartTime) / 1000L
                                val transferredBytes = (currentReceiveFileSize * progress).toLong()
                                val speedSec = if (elapsedSec > 0) SecureQtSdk.Utils.formatSize(transferredBytes / elapsedSec) + "/s" else ""
                                val etaStr = if (elapsedSec > 0 && progress > 0f) {
                                    val remainingBytes = currentReceiveFileSize - transferredBytes
                                    val speedBps = transferredBytes / elapsedSec
                                    if (speedBps > 0) SecureQtSdk.Utils.formatTime(remainingBytes / speedBps) else ""
                                } else ""

                                clientTransferProgress.value = clientTransferProgress.value.copy(
                                    percentage = (progress * 100).toInt(),
                                    transferred = SecureQtSdk.Utils.formatSize(transferredBytes),
                                    speed = speedSec,
                                    eta = etaStr,
                                    elapsed = SecureQtSdk.Utils.formatTime(elapsedSec)
                                )
                            },
                            onReceiveFinished = {
                                val elapsedSec = (System.currentTimeMillis() - receiveStartTime) / 1000L
                                val finalSizeStr = if (currentReceiveFileSize > 0) SecureQtSdk.Utils.formatSize(currentReceiveFileSize) else ""
                                val finalSpeedStr = if (elapsedSec > 0 && currentReceiveFileSize > 0) "${SecureQtSdk.Utils.formatSize(currentReceiveFileSize / elapsedSec)}/s" else ""
                                clientUiState.value = LinkState.Success(LinkEvent.Received(currentReceiveFileName), remoteDeviceId)
                                clientTransferProgress.value = TransferProgress(
                                    isVisible = true,
                                    filename = currentReceiveFileName,
                                    status = TransferStatus.Completed(TransferDirection.Receiving),
                                    percentage = 100,
                                    isComplete = true,
                                    total = finalSizeStr,
                                    transferred = finalSizeStr,
                                    speed = finalSpeedStr,
                                    eta = "",
                                    elapsed = SecureQtSdk.Utils.formatTime(elapsedSec),
                                    currentFileIndex = 1,
                                    totalFiles = 1
                                )
                                onStatusUpdate(ClientServiceStatus.Received(currentReceiveFileName))
                            },
                            onReceiveCancelled = {
                                clientUiState.value = LinkState.Success(LinkEvent.HostCancelledTransfer, remoteDeviceId)
                                clientTransferProgress.value = clientTransferProgress.value.copy(
                                    isComplete = true,
                                    status = TransferStatus.Cancelled
                                )
                                onStatusUpdate(ClientServiceStatus.Ready)
                            },
                            onReceiveError = { errorMsg ->
                                usbLogger.e(TAG, "runClientLoop error: $errorMsg")
                                clientUiState.value = LinkState.Error(LinkError.Failed(errorMsg))
                                clientTransferProgress.value = clientTransferProgress.value.copy(
                                    isComplete = true,
                                    status = TransferStatus.Failed(errorMsg)
                                )
                                onStatusUpdate(ClientServiceStatus.Failed(errorMsg))
                            },
                            onDisconnectReceived = {
                                usbLogger.i(TAG, "Disconnected command received from remote Host. Entering instant standby...")
                                clientUiState.value = LinkState.WaitingForHost
                                onStatusUpdate(ClientServiceStatus.Standby)
                            },
                            onSetDeviceId = { deviceId ->
                                remoteDeviceId = deviceId
                                usbLogger.i(TAG, "Host set Device ID to: $deviceId")
                                clientUiState.value = LinkState.Success(LinkEvent.Ready, remoteDeviceId)
                                onStatusUpdate(ClientServiceStatus.ConnectedTo(deviceId))
                            }
                        )
                    } else {
                        if (!connectionManager.isConnected()) {
                            usbLogger.i(TAG, "runClientLoop: Accessory physically disconnected.")
                            break
                        }
                        usbLogger.w(TAG, "runClientLoop: Waiting for Host handshake Step 1...")
                        clientUiState.value = LinkState.WaitingForHost
                        onStatusUpdate(ClientServiceStatus.Standby)
                        kotlinx.coroutines.delay(HANDSHAKE_RETRY_INTERVAL)
                    }
                }
            } catch (e: Exception) {
                usbLogger.e(TAG, "runClientLoop exception: ${e.message}", e)
                clientUiState.value = LinkState.Error(LinkError.Failed(e.message.orEmpty()))
                onStatusUpdate(ClientServiceStatus.Failed(e.message.orEmpty()))
            } finally {
                usbLogger.i(TAG, "runClientLoop finished or cancelled.")
            }
        }
        }
    }

}
