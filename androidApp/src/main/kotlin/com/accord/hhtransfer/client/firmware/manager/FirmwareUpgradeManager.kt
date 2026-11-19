// Ported verbatim from SmartNav_V3 domain/repository/firmwareUpgrade/FirmwareUpgradeManager.kt (package names only changed).
package com.accord.hhtransfer.client.firmware.manager

import android.util.Log
import com.accord.hhtransfer.client.firmware.util.ByteUtil
import com.accord.hhtransfer.client.firmware.model.FirmwareProtocolState
import com.accord.hhtransfer.client.firmware.model.FirmwareUpgradeResponse
import com.accord.hhtransfer.client.firmware.model.FirmwareUpgradeState
import com.accord.hhtransfer.client.firmware.model.FirmwareUpgradeStep
import com.accord.hhtransfer.client.firmware.model.UpgradeContext
import com.accord.hhtransfer.client.firmware.usecase.FirmwareUpgradeUseCases
import com.accord.hhtransfer.client.firmware.manager.DisablePowerButtonUseCase
import com.accord.hhtransfer.client.firmware.manager.EnablePowerButtonUseCase
import com.accord.hhtransfer.client.firmware.protocol.SwugConstants
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FirmwareUpgradeManager @Inject constructor(
    private val firmwareUpgradeUseCases: FirmwareUpgradeUseCases,
    private val enablePowerButtonUseCase: EnablePowerButtonUseCase,
    private val disablePowerButtonUseCase: DisablePowerButtonUseCase,
    private val firmwareTransport: FirmwareCommandTransport,
    private val receiverController: FirmwareReceiverController,
    private val firmwareFileStore: FirmwareFileStore
) : IFirmwareUpgradeManager {

    companion object {
        private const val TAG = "FirmwareUpgradeManager"

        private const val RETRY_TIMEOUT_MILLIS = 8_000L
        private const val RETRY_DELAY_MILLIS = 200L

        private const val OVERALL_UPGRADE_TIMEOUT_MILLIS = 3 * 60 * 1_000L
        private const val PACKET_ACK_TIMEOUT_MILLIS = 8_000L

        private const val FINAL_PACKET_ACK_TIMEOUT_MILLIS = 30_000L
        private const val MAX_PACKET_ATTEMPTS = 1
        private const val PHASE_RESPONSE_TIMEOUT_MILLIS = 8_000L
        private const val MAX_PHASE_ATTEMPTS = 3
        private const val POST_D4_VERIFICATION_DELAY_MILLIS = 5_000L

        private const val FILE_VALIDATION_PROGRESS = 2
        private const val SWUG_REQUEST_PROGRESS = 10
        private const val CRC_CHECK_PROGRESS = 15
        private const val ENTER_SWUG_PROGRESS = 25
        private const val FACTORY_LOAD_PROGRESS = 30
        private const val SENDING_CONFIGURATION_PROGRESS = 35
        private const val TRANSFER_START_PROGRESS = 40
        private const val TRANSFER_END_PROGRESS = 95
        private const val POST_TRANSFER_VERIFICATION_PROGRESS = 98
    }


    private val _upgradeState = MutableStateFlow(FirmwareUpgradeState())

    override val state: StateFlow<FirmwareUpgradeState> = _upgradeState.asStateFlow()

    private fun getCurrentState(): FirmwareUpgradeState = _upgradeState.value


    @Volatile
    private var context = UpgradeContext()
    private val responseMutex = Mutex()
    private val managerScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var overallTimeoutJob: Job? = null

    @Volatile
    private var packetAckTimeoutJob: Job? = null

    @Volatile
    private var swugRequestJob: Job? = null

    @Volatile
    private var factoryLoadJob: Job? = null

    @Volatile
    private var phaseTimeoutJob: Job? = null

    private fun FirmwareUpgradeState.isActive(): Boolean =
        currentStep !in setOf(
            FirmwareUpgradeStep.IDLE,
            FirmwareUpgradeStep.SUCCESS,
            FirmwareUpgradeStep.FAILED
        )

    private fun ByteArray.toHexLog(): String = ByteUtil.byteArrayToHex(this)

    private data class UpgradeInitialization(
        val firmwareFile: com.accord.hhtransfer.client.firmware.model.FirmwareFile,
        val pendingFactoryLoadIndicator: String?
    )

    override suspend fun startUpgrade(filePath: String): Result<Unit> = runCatching {
        val initialState = getCurrentState()
        if (initialState.isActive()) {
            Log.w(
                TAG,
                "startUpgrade ignored: upgrade already in progress (step=${getCurrentState().currentStep})"
            )
            return Result.failure(IllegalStateException("Firmware upgrade already in progress"))
        }

        val claimedState = initialState.copy(
            currentStep = FirmwareUpgradeStep.VALIDATING_FILE,
            isInProgress = true,
            error = null,
            progress = FILE_VALIDATION_PROGRESS,
            firmwareProgress = null
        )
        // Claim the attempt and reset its protocol context under the response
        // mutex. Once VALIDATING_FILE is visible, an incoming erased-flash
        // indicator can be queued without being lost to a later reset.
        val attemptClaimed = responseMutex.withLock {
            if (!_upgradeState.compareAndSet(initialState, claimedState)) {
                return@withLock false
            }
            context = context.reset()
            true
        }
        if (!attemptClaimed) {
            return Result.failure(IllegalStateException("Firmware upgrade state changed while starting"))
        }

        Log.d(TAG, "Starting firmware upgrade for file: $filePath")
        Log.i(
            SwugConstants.DIAGNOSTIC_TAG,
            "Manager start: path=$filePath, currentStep=${getCurrentState().currentStep}"
        )
        disablePowerButton()
        startOverallUpgradeTimeout()

        val firmwareFile = firmwareUpgradeUseCases.startFirmwareUpgradeUseCase(filePath)
            .getOrElse { error ->
                Log.e(
                    SwugConstants.DIAGNOSTIC_TAG,
                    "Firmware validation failed before receiver reset: ${error.message}",
                    error
                )
                handleUpgradeFailure(
                    errorMessage = "Invalid firmware file: ${error.message}"
                )
                return Result.failure(error)
            }

        // Publish a fresh context atomically vs response handlers so no handler
        // observes a half-initialized state.
        val initialization = responseMutex.withLock {
            if (!getCurrentState().isActive()) {
                return@withLock null
            }
            val pendingFactoryLoadIndicator = context.pendingFactoryLoadIndicator
            context = context.copy(
                firmwareFile = firmwareFile,
                bootloaderCRC = firmwareFile.bootloaderCRC,
                currentPacketIndex = 0,
                useApplicationOnly = false,
                factoryLoadCompleted = false,
                pendingFactoryLoadIndicator = null,
                protocolState = FirmwareProtocolState.Inactive
            )
            updateState {
                copy(
                    currentStep = FirmwareUpgradeStep.INITIALIZING,
                    progress = maxOf(progress, SWUG_REQUEST_PROGRESS)
                )
            }
            UpgradeInitialization(firmwareFile, pendingFactoryLoadIndicator)
        }
        if (initialization == null) {
            Log.w(TAG, "Firmware validation completed after the upgrade had already terminated")
            return Result.failure(IllegalStateException("Firmware upgrade is no longer active"))
        }

        initialization.pendingFactoryLoadIndicator?.let { indicator ->
            startFactoryLoad(
                firmwareFile = initialization.firmwareFile,
                reason = "pending receiver indicator $indicator"
            )
        } ?: run {
            // Must run OUTSIDE the mutex: the SWUG retry loop waits for an ack
            // flag set by a response handler which itself needs the mutex.
            launchUpgradeInitialization()
        }
    }.onFailure { error ->
        if (error is CancellationException) throw error
        Log.e(SwugConstants.DIAGNOSTIC_TAG, "Manager start failed unexpectedly", error)
        handleUpgradeFailure(
            errorMessage = "Failed to start upgrade: ${error.message}"
        )
    }

    private fun launchUpgradeInitialization(
        sendAccsmBeforeFirstRequest: Boolean = !context.factoryLoadCompleted
    ) {
        swugRequestJob?.cancel()
        val postResetVerification = context.protocolState is FirmwareProtocolState.Restarting
        context = context.copy(
            protocolState = FirmwareProtocolState.WaitingForSwugInit(postResetVerification)
        )
        swugRequestJob = managerScope.launch {
            updateState {
                copy(
                    currentStep = FirmwareUpgradeStep.REQUESTING_UPGRADE,
                    progress = maxOf(progress, SWUG_REQUEST_PROGRESS)
                )
            }
            val retryResult = firmwareUpgradeUseCases.sendSwugRequestUseCase(
                timeoutMillis = RETRY_TIMEOUT_MILLIS,
                retryDelayMillis = RETRY_DELAY_MILLIS,
                sendAccsmBeforeFirstRequest = sendAccsmBeforeFirstRequest,
                onSwugInitReceived = {
                    context.protocolState !is FirmwareProtocolState.WaitingForSwugInit
                }
            )
            retryResult.onFailure { handleUpgradeTimeout() }
        }
    }

    override suspend fun handleDeviceResponse(responseData: ByteArray): Result<Unit> = runCatching {
        responseMutex.withLock {
            val currentStep = getCurrentState().currentStep
            if (currentStep == FirmwareUpgradeStep.IDLE ||
                currentStep == FirmwareUpgradeStep.SUCCESS ||
                currentStep == FirmwareUpgradeStep.FAILED
            ) {
                return@withLock
            }
            Log.d(TAG, "📥 Handling device response: ${responseData.toHexLog()}")

            val response = firmwareUpgradeUseCases.parseDeviceResponseUseCase(
                responseData,
                currentStep
            )

            when (response) {
                is FirmwareUpgradeResponse.SwugInitAck -> handleSwugInitAck()
                is FirmwareUpgradeResponse.FactoryLoadRequired -> {
                    handleFactoryLoadRequired(response)
                }
                is FirmwareUpgradeResponse.SwugModeAck -> handleSwugModeAck()
                is FirmwareUpgradeResponse.CRCInfo -> handleCRCInfo(response)
                is FirmwareUpgradeResponse.CRCAck -> handleCRCAck()
                is FirmwareUpgradeResponse.PositiveAck -> handlePositiveAck()
                is FirmwareUpgradeResponse.NegativeAck -> handleNegativeAck()
                is FirmwareUpgradeResponse.LastPacketAck -> handleLastPacketAck()
                is FirmwareUpgradeResponse.Unknown -> handleUnknownResponse()
            }
        }
    }.onFailure { error ->
        if (error is CancellationException) throw error
        Log.e(TAG, "❌ Error handling device response", error)
        handleUpgradeFailure("Error processing device response: ${error.message}")
    }

    private suspend fun handleSwugInitAck() {
        Log.d(TAG, "✅ Upgrade Command: upgradeInitReceived")
        val waiting = context.protocolState as? FirmwareProtocolState.WaitingForSwugInit
        if (waiting == null) {
            Log.w(TAG, "Ignoring D1 while protocolState=${context.protocolState}")
            return
        }


        updateState {
            copy(
                currentStep = FirmwareUpgradeStep.REQUESTING_CRC,
                progress = maxOf(progress, CRC_CHECK_PROGRESS)
            )
        }
        sendCrcRequest(attempt = 1, postResetVerification = waiting.postResetVerification)
    }

    private suspend fun handleFactoryLoadRequired(
        response: FirmwareUpgradeResponse.FactoryLoadRequired
    ) {
        if (context.protocolState is FirmwareProtocolState.FactoryLoading) {
            Log.d(TAG, "Ignoring repeated ${response.indicator}; factory load is already active")
            return
        }
        if (getCurrentState().currentStep == FirmwareUpgradeStep.VALIDATING_FILE) {
            context = context.copy(pendingFactoryLoadIndicator = response.indicator)
            Log.i(
                SwugConstants.DIAGNOSTIC_TAG,
                "Queued erased-flash indicator ${response.indicator} until validation completes"
            )
            return
        }

        val waiting = context.protocolState as? FirmwareProtocolState.WaitingForSwugInit
        if (waiting == null) {
            Log.w(
                TAG,
                "Ignoring ${response.indicator} while protocolState=${context.protocolState}"
            )
            return
        }
        if (context.factoryLoadCompleted) {
            handleUpgradeFailure("Receiver still reports erased flash after factory load")
            return
        }

        val firmwareFile = context.firmwareFile ?: run {
            handleUpgradeFailure("Firmware metadata is unavailable")
            return
        }
        startFactoryLoad(
            firmwareFile = firmwareFile,
            reason = if (waiting.postResetVerification) {
                "post-upgrade receiver indicator ${response.indicator}"
            } else {
                "receiver indicator ${response.indicator}"
            }
        )
    }

    private suspend fun handleSwugModeAck() {
        cancelPhaseTimeout()
        Log.d(TAG, "SWUG D2 received; sending C2, then firmware packets")
        if (context.protocolState !is FirmwareProtocolState.WaitingForSwugMode) {
            Log.w(TAG, "Ignoring D2 while protocolState=${context.protocolState}")
            return
        }
        val firmwareFile = context.firmwareFile ?: run {
            handleUpgradeFailure("Firmware metadata is unavailable")
            return
        }

        updateState {
            copy(
                currentStep = FirmwareUpgradeStep.SENDING_CRC,
                progress = maxOf(progress, SENDING_CONFIGURATION_PROGRESS)
            )
        }
        firmwareUpgradeUseCases.sendCRCInfoUseCase(
            firmwareFile.navChecksum,
            firmwareFile.sig1Checksum,
            firmwareFile.sig2Checksum
        ).getOrElse { error ->
            handleUpgradeFailure("Failed to send C2 checksum information: ${error.message}")
            return
        }

        startDataTransfer()
    }

    private suspend fun handleCRCInfo(response: FirmwareUpgradeResponse.CRCInfo) {
        cancelPhaseTimeout()
        val deviceCRC = response.crcBytes
        val bootloaderCRC = context.bootloaderCRC ?: return

        val waitingForCrc = context.protocolState as? FirmwareProtocolState.WaitingForCrc
        if (waitingForCrc == null) {
            Log.w(TAG, "Ignoring D5 while protocolState=${context.protocolState}")
            return
        }
        if (waitingForCrc.postResetVerification) {
            verifyCompletedUpgrade(response)
            return
        }

        Log.d(TAG, "sendCRCInfo: ${deviceCRC.toHexLog()}")  
        Log.d(TAG, "bin CRC${bootloaderCRC.toHexLog()}")

        val bootloaderMatches = firmwareUpgradeUseCases.compareCRCUseCase(deviceCRC, bootloaderCRC)
            .also { result ->
                if (result) {
                    Log.d(TAG, "sendCRCInfo: same bootloader")  
                } else {
                    Log.d(TAG, "sendCRCInfo: diff bootloader")  
                }
            }

        val firmwareFile = context.firmwareFile ?: run {
            handleUpgradeFailure("Firmware metadata is unavailable")
            return
        }

        if (!bootloaderMatches && !context.factoryLoadCompleted) {
            startFactoryLoad(
                firmwareFile = firmwareFile,
                reason = "bootloader CRC mismatch",
                waitForSwugExit = true
            )
            return
        }

        // After factory load the complete composite must be installed. A normal
        // matching bootloader path transfers application data only.
        context = context.copy(
            useApplicationOnly = bootloaderMatches && !context.factoryLoadCompleted
        )
        updateState {
            copy(
                currentStep = FirmwareUpgradeStep.ENTERING_SWUG_MODE,
                progress = maxOf(progress, ENTER_SWUG_PROGRESS)
            )
        }
        sendEnterSwugMode(firmwareFile, attempt = 1)
    }

    private fun startFactoryLoad(
        firmwareFile: com.accord.hhtransfer.client.firmware.model.FirmwareFile,
        reason: String,
        waitForSwugExit: Boolean = false
    ) {
        Log.i(
            SwugConstants.DIAGNOSTIC_TAG,
            "Starting automatic UART0 factory load: $reason"
        )
        swugRequestJob?.cancel()
        swugRequestJob = null
        cancelPhaseTimeout()
        updateState {
            copy(
                currentStep = FirmwareUpgradeStep.FACTORY_CONNECTING,
                progress = maxOf(progress, FACTORY_LOAD_PROGRESS)
            )
        }
        context = context.copy(
            pendingFactoryLoadIndicator = null,
            protocolState = FirmwareProtocolState.FactoryLoading
        )
        factoryLoadJob?.cancel()
        factoryLoadJob = managerScope.launch {
            val result = firmwareUpgradeUseCases.factoryFirmwareLoadUseCase(
                filePath = firmwareFile.filePath,
                waitForSwugExit = waitForSwugExit,
                onBootloaderTransferStarted = {
                    updateState {
                        if (isInProgress && currentStep == FirmwareUpgradeStep.FACTORY_CONNECTING) {
                            copy(currentStep = FirmwareUpgradeStep.FACTORY_LOADING)
                        } else {
                            this
                        }
                    }
                }
            )
            responseMutex.withLock {
                if (!getCurrentState().isActive()) return@withLock
                result.getOrElse { error ->
                    handleUpgradeFailure("Factory load failed: ${error.message}")
                    return@withLock
                }
                context = context.copy(
                    factoryLoadCompleted = true,
                    useApplicationOnly = false,
                    protocolState = FirmwareProtocolState.Inactive
                )
                Log.i(
                    SwugConstants.DIAGNOSTIC_TAG,
                    "Factory load complete; entering SWUG with C0 without another ACCSM reset"
                )
                launchUpgradeInitialization()
            }
            factoryLoadJob = null
        }
    }

    private suspend fun sendCrcRequest(attempt: Int, postResetVerification: Boolean) {
        context = context.copy(
            protocolState = FirmwareProtocolState.WaitingForCrc(postResetVerification)
        )
        firmwareUpgradeUseCases.requestCRCInfoUseCase().getOrElse { error ->
            handleUpgradeFailure("Failed to request receiver CRC information: ${error.message}")
            return
        }
        startPhaseTimeout(FirmwareUpgradeStep.REQUESTING_CRC, attempt) {
            sendCrcRequest(it, postResetVerification)
        }
    }

    private suspend fun sendEnterSwugMode(
        firmwareFile: com.accord.hhtransfer.client.firmware.model.FirmwareFile,
        attempt: Int
    ) {
        context = context.copy(protocolState = FirmwareProtocolState.WaitingForSwugMode)
        firmwareUpgradeUseCases.enterSwugModeUseCase(firmwareFile).getOrElse { error ->
            handleUpgradeFailure("Failed to enter SWUG mode: ${error.message}")
            return
        }
        startPhaseTimeout(FirmwareUpgradeStep.ENTERING_SWUG_MODE, attempt) {
            sendEnterSwugMode(firmwareFile, it)
        }
    }

    private suspend fun verifyCompletedUpgrade(response: FirmwareUpgradeResponse.CRCInfo) {
        val firmwareFile = context.firmwareFile ?: run {
            handleUpgradeFailure("Firmware metadata is unavailable during verification")
            return
        }
        val bootloaderMatches = response.crcBytes.contentEquals(firmwareFile.bootloaderCRC)
        Log.i(
            SwugConstants.DIAGNOSTIC_TAG,
            "Post-reset verification: bootloaderMatches=$bootloaderMatches, " +
                    "D5 reservedBytes=${response.firmwareVersion.toHexLog()} (not a firmware version)"
        )

        if (!bootloaderMatches) {
            handleUpgradeFailure("Receiver firmware verification failed after restart")
            return
        }
        finalizeUpgradeSuccess()
    }

    private fun handleCRCAck() {
        Log.w(TAG, "Ignoring legacy C2 ACK; the documented protocol starts C3/C4 immediately")
    }

    private suspend fun handlePositiveAck() {
        val step = getCurrentState().currentStep
        if (step != FirmwareUpgradeStep.TRANSFERRING_DATA) {
            Log.w(TAG, "Ignoring stray PositiveAck in step=$step")
            return
        }

        val packetSource = getPacketSource()
        if (packetSource == null || packetSource.packetCount == 0) {
            Log.w(TAG, "PositiveAck received but no packets available")
            return
        }

        val ackedIndex = context.currentPacketIndex
        val waiting = context.protocolState as? FirmwareProtocolState.WaitingForPacketAck
        if (waiting == null || waiting.packetIndex != ackedIndex || waiting.isLastPacket ||
            ackedIndex >= packetSource.packetCount - 1
        ) {
            Log.w(
                TAG,
                "Ignoring stale/unexpected D3 (idx=$ackedIndex, protocolState=${context.protocolState})"
            )
            return
        }

        Log.d(TAG, "packet ackReceived idx=$ackedIndex")
        cancelPacketAckTimeout()
        cancelPhaseTimeout()
        context = context.copy(
            currentPacketIndex = ackedIndex + 1,
            protocolState = FirmwareProtocolState.Inactive
        )
        val firmwareProgress = firmwareUpgradeUseCases.calculateProgressUseCase(
            ackedIndex + 1,
            packetSource.packetCount
        )
        updateState {
            copy(
                progress = maxOf(
                    progress,
                    calculateTransferProgress(firmwareProgress)
                ),
                firmwareProgress = firmwareProgress
            )
        }
        sendNextDataPacket()
    }

    private suspend fun handleNegativeAck() {
        Log.e(TAG, "negative ack received")  
        handleUpgradeFailure("Device rejected data packet")
    }

    private suspend fun handleLastPacketAck() {
        val packetSource = getPacketSource()
        val lastIndex = packetSource?.packetCount?.minus(1)
        val waiting = context.protocolState as? FirmwareProtocolState.WaitingForPacketAck
        if (getCurrentState().currentStep != FirmwareUpgradeStep.TRANSFERRING_DATA ||
            packetSource == null || packetSource.packetCount == 0 ||
            context.currentPacketIndex != lastIndex ||
            waiting == null || !waiting.isLastPacket || waiting.packetIndex != lastIndex
        ) {
            Log.w(
                TAG,
                "Ignoring unexpected D4 in step=${getCurrentState().currentStep}, index=${context.currentPacketIndex}"
            )
            return
        }
        Log.d(TAG, "Last packet D4 received")
        cancelPacketAckTimeout()
        cancelPhaseTimeout()
        context = context.copy(
            currentPacketIndex = packetSource.packetCount,
            protocolState = FirmwareProtocolState.Restarting
        )
        updateState {
            copy(
                currentStep = FirmwareUpgradeStep.COMPLETING,
                progress = POST_TRANSFER_VERIFICATION_PROGRESS,
                firmwareProgress = 100,
                isInProgress = true
            )
        }
        // Allow the receiver to finish final D4 processing before the cold
        // start used for the app's post-transfer D1/D5 verification.
        Log.i(
            SwugConstants.DIAGNOSTIC_TAG,
            "D4 accepted; waiting ${POST_D4_VERIFICATION_DELAY_MILLIS}ms before " +
                    "post-transfer ACCSM/C0 verification"
        )
        delay(POST_D4_VERIFICATION_DELAY_MILLIS)
        receiverController.resetReceiver().getOrElse { error ->
            handleUpgradeFailure("Firmware transferred but receiver reset failed: ${error.message}")
            return
        }
        Log.i(
            SwugConstants.DIAGNOSTIC_TAG,
            "Post-D4 ACCSM reset sent; immediately sending C0 for D1/D5 verification"
        )
        launchUpgradeInitialization(sendAccsmBeforeFirstRequest = false)
    }

    private fun handleUnknownResponse() {
        Log.w(TAG, "Unknown response received in step: ${getCurrentState().currentStep}")
    }


    private fun getPacketSource() = context.firmwareFile?.let { file ->
        if (context.useApplicationOnly) file.applicationPacketSource else file.fullPacketSource
    }

    private suspend fun startDataTransfer() {
        updateState {
            copy(
                currentStep = FirmwareUpgradeStep.TRANSFERRING_DATA,
                progress = maxOf(progress, TRANSFER_START_PROGRESS),
                firmwareProgress = 0
            )
        }
        context = context.copy(
            currentPacketIndex = 0,
            protocolState = FirmwareProtocolState.Inactive
        )
        sendNextDataPacket()
    }

    private suspend fun sendNextDataPacket() {
        sendDataPacket(context.currentPacketIndex, attempt = 1)
    }

    private fun calculateTransferProgress(transferPercent: Int): Int {
        return TRANSFER_START_PROGRESS +
                ((TRANSFER_END_PROGRESS - TRANSFER_START_PROGRESS) * transferPercent / 100)
    }

    private suspend fun sendDataPacket(index: Int, attempt: Int) {
        val step = getCurrentState().currentStep
        if (step != FirmwareUpgradeStep.TRANSFERRING_DATA) {
            Log.w(TAG, "sendNextDataPacket skipped: not in TRANSFERRING_DATA (step=$step)")
            return
        }

        val packetSource = getPacketSource()
        if (packetSource == null || packetSource.packetCount == 0) {
            handleUpgradeFailure("No firmware packets available to send")
            return
        }

        if (index != context.currentPacketIndex) {
            Log.w(TAG, "Packet $index send skipped; current index is ${context.currentPacketIndex}")
            return
        }
        if (index >= packetSource.packetCount) {
            Log.w(
                TAG,
                "sendNextDataPacket skipped: index $index >= total ${packetSource.packetCount}"
            )
            return
        }

        if (context.protocolState is FirmwareProtocolState.WaitingForPacketAck) {
            Log.w(TAG, "Packet $index send suppressed while awaiting its response")
            return
        }
        val packetData = try {
            packetSource.readPacket(index)
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            handleUpgradeFailure("Failed to read firmware packet $index: ${error.message}")
            return
        }
        val result = firmwareUpgradeUseCases.sendDataPacketUseCase(
            packetNumber = index,
            totalPackets = packetSource.packetCount,
            packetData = packetData
        )

        result.fold(
            onSuccess = {
                Log.d(
                    TAG,
                    "Sent packet idx=$index attempt=$attempt; awaiting ${if (index == packetSource.packetCount - 1) "D4" else "D3"}"
                )
                context = context.copy(
                    protocolState = FirmwareProtocolState.WaitingForPacketAck(
                        packetIndex = index,
                        attempt = attempt,
                        isLastPacket = index == packetSource.packetCount - 1
                    )
                )
                startPacketAckTimeout(index, attempt)
            },
            onFailure = { error ->
                handleUpgradeFailure("Failed to send data packet: ${error.message}")
            }
        )
    }

    private suspend fun finalizeUpgradeSuccess() {
        Log.i(TAG, "upgradePostProcessing: receiver accepted final D4")
        context = context.copy(protocolState = FirmwareProtocolState.Complete)
        val activeJob = currentCoroutineContext()[Job]
        packetAckTimeoutJob?.takeIf { it !== activeJob }?.cancel()
        packetAckTimeoutJob = null
        phaseTimeoutJob?.takeIf { it !== activeJob }?.cancel()
        phaseTimeoutJob = null
        overallTimeoutJob?.takeIf { it !== activeJob }?.cancel()
        overallTimeoutJob = null
        swugRequestJob?.takeIf { it !== activeJob }?.cancel()
        swugRequestJob = null
        factoryLoadJob?.cancel()
        factoryLoadJob = null
        enablePowerButton()
        updateState {
            copy(
                currentStep = FirmwareUpgradeStep.SUCCESS,
                progress = 100,
                firmwareProgress = 100,
                isInProgress = false
            )
        }


        context.firmwareFile?.filePath?.takeIf { it.isNotBlank() }?.let { path ->
            firmwareFileStore.deleteFirmwareFile(path)
                .onSuccess { Log.i(TAG, "Firmware image deleted after successful upgrade: $path") }
                .onFailure { error ->
                    // Cleanup failure must not turn a completed firmware update
                    // into a protocol failure.
                    Log.w(TAG, "Unable to delete firmware image after success: ${error.message}")
                }
        }
    }

    private suspend fun handleUpgradeFailure(
        errorMessage: String
    ) {
        Log.e(TAG, "upgradePostProcessing: Upgrade failed")
        context = context.copy(protocolState = FirmwareProtocolState.Failed)
        val activeJob = currentCoroutineContext()[Job]
        overallTimeoutJob?.takeIf { it !== activeJob }?.cancel()
        overallTimeoutJob = null
        packetAckTimeoutJob?.takeIf { it !== activeJob }?.cancel()
        packetAckTimeoutJob = null
        phaseTimeoutJob?.takeIf { it !== activeJob }?.cancel()
        phaseTimeoutJob = null
        swugRequestJob?.takeIf { it !== activeJob }?.cancel()
        swugRequestJob = null
        factoryLoadJob?.takeIf { it !== activeJob }?.cancel()
        factoryLoadJob = null
        enablePowerButton()

        updateState {
            copy(
                currentStep = FirmwareUpgradeStep.FAILED,
                error = errorMessage,
                isInProgress = false
            )
        }

        // Retain the image after failure so support can inspect and retry it.
    }

    private suspend fun handleUpgradeTimeout() {
        handleUpgradeFailure("Upgrade timeout - device did not respond within expected time")
    }

    private fun startOverallUpgradeTimeout() {
        cancelOverallUpgradeTimeout()
        overallTimeoutJob = managerScope.launch {
            delay(OVERALL_UPGRADE_TIMEOUT_MILLIS)
            overallTimeoutJob = null
            responseMutex.withLock {
                if (getCurrentState().isActive()) {
                    Log.e(TAG, "Overall firmware upgrade timeout fired after 3 minutes")
                    handleUpgradeFailure("Firmware upgrade timed out after 3 minutes")
                }
            }
        }
    }

    private fun cancelOverallUpgradeTimeout() {
        overallTimeoutJob?.cancel()
        overallTimeoutJob = null
    }

    private fun startPhaseTimeout(
        expectedStep: FirmwareUpgradeStep,
        attempt: Int,
        resend: suspend (Int) -> Unit
    ) {
        cancelPhaseTimeout()
        phaseTimeoutJob = managerScope.launch {
            delay(PHASE_RESPONSE_TIMEOUT_MILLIS)
            phaseTimeoutJob = null
            responseMutex.withLock {
                if (getCurrentState().currentStep != expectedStep) return@withLock
                if (attempt >= MAX_PHASE_ATTEMPTS) {
                    handleUpgradeFailure(
                        "Receiver did not respond during $expectedStep after $MAX_PHASE_ATTEMPTS attempts"
                    )
                } else {
                    Log.w(TAG, "$expectedStep response timeout; retrying attempt ${attempt + 1}")
                    // Keep the state check and resend in one critical section.
                    // A D2/D5 response cannot advance the state between them.
                    resend(attempt + 1)
                }
            }
        }
    }

    private fun cancelPhaseTimeout() {
        phaseTimeoutJob?.cancel()
        phaseTimeoutJob = null
    }

    private fun startPacketAckTimeout(packetIndex: Int, attempt: Int) {
        cancelPacketAckTimeout()
        val isLastPacket = getPacketSource()?.packetCount?.minus(1) == packetIndex
        val timeoutMillis = if (isLastPacket) {
            FINAL_PACKET_ACK_TIMEOUT_MILLIS
        } else {
            PACKET_ACK_TIMEOUT_MILLIS
        }
        packetAckTimeoutJob = managerScope.launch {
            if (isLastPacket) {
                Log.i(TAG, "Final packet $packetIndex sent; allowing ${timeoutMillis}ms for D4")
            }
            delay(timeoutMillis)
            packetAckTimeoutJob = null
            responseMutex.withLock {
                if (getCurrentState().currentStep == FirmwareUpgradeStep.TRANSFERRING_DATA &&
                    context.currentPacketIndex == packetIndex &&
                    context.protocolState == FirmwareProtocolState.WaitingForPacketAck(
                        packetIndex = packetIndex,
                        attempt = attempt,
                        isLastPacket = getPacketSource()?.packetCount?.minus(1) == packetIndex
                    )
                ) {
                    if (attempt < MAX_PACKET_ATTEMPTS) {
                        Log.w(
                            TAG,
                            "Packet $packetIndex ACK timeout; retrying attempt ${attempt + 1}"
                        )
                        context = context.copy(protocolState = FirmwareProtocolState.Inactive)
                        // The retry is serialized with response handling so a
                        // stop/terminal transition cannot interleave write.
                        sendDataPacket(packetIndex, attempt + 1)
                    } else {
                        handleUpgradeFailure(
                            "Receiver did not acknowledge packet $packetIndex after $MAX_PACKET_ATTEMPTS attempts"
                        )
                    }
                }
            }
        }
    }

    private fun cancelPacketAckTimeout() {
        packetAckTimeoutJob?.cancel()
        packetAckTimeoutJob = null
    }

    override suspend fun stopUpgrade(): Result<Unit> = runCatching {
        Log.d(TAG, "Stopping firmware upgrade")

        // Serialize teardown against in-flight response handlers / packet sends.
        responseMutex.withLock {
            if (!getCurrentState().isActive()) {
                Log.d(TAG, "Stop ignored because no firmware upgrade is active")
                return@withLock
            }
            // Cancellation is not success: retain the selected image for retry.
            handleUpgradeFailure("Upgrade stopped by user")
        }
    }

    override suspend fun resetUpgrade(): Result<Unit> = runCatching {
        Log.d(TAG, "Resetting firmware upgrade")
        responseMutex.withLock {
            cancelOverallUpgradeTimeout()
            cancelPacketAckTimeout()
            cancelPhaseTimeout()
            swugRequestJob?.cancel()
            swugRequestJob = null
            factoryLoadJob?.cancel()
            factoryLoadJob = null
            enablePowerButton()
            receiverController.endMaintenanceMode()
            _upgradeState.value = FirmwareUpgradeState()
            context = context.reset()
        }
    }


    private inline fun updateState(crossinline transform: FirmwareUpgradeState.() -> FirmwareUpgradeState) {
        _upgradeState.update { state -> state.transform() }
    }

    suspend fun disablePowerButton() {
        disablePowerButtonUseCase.invoke()
    }

    suspend fun enablePowerButton() {
        enablePowerButtonUseCase.invoke()
    }
}
