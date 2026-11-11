package com.accord.hhtransfer.presentation.updates

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.accord.hhtransfer.domain.logging.AppLogger
import com.accord.hhtransfer.domain.logging.NoOpLogger
import com.accord.hhtransfer.domain.model.AppUpdateTarget
import com.accord.hhtransfer.domain.model.InstalledApp
import com.accord.hhtransfer.domain.model.UpdateStep
import com.accord.hhtransfer.domain.model.UsbDevice
import com.accord.hhtransfer.domain.repository.AppInstallRepository
import com.accord.hhtransfer.domain.usecase.UpdateFirmwareOnTheGoUseCase
import com.accord.hhtransfer.domain.usecase.UpdateOnTheGoUseCase
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** The three steps every "on the Go" update goes through on a phone, in order. */
enum class UpdateStage { Check, Send, Install }

/** Where an update is on one phone. */
sealed interface PhoneUpdate {
    data object Idle : PhoneUpdate

    /** Only asking the phone which SmartNav it has; no update is running. */
    data object ReadingVersion : PhoneUpdate
    data object Checking : PhoneUpdate

    /** [totalBytes] is 0 until the size is known. */
    data class Uploading(val sentBytes: Long, val totalBytes: Long) : PhoneUpdate {
        /** Null until the size is known. */
        val fraction: Float? get() = totalBytes.takeIf { it > 0 }?.let { (sentBytes.toFloat() / it).coerceIn(0f, 1f) }
    }

    /** Android installing the app, or the receiver being flashed. */
    data object Installing : PhoneUpdate
    data class Updated(val versionName: String) : PhoneUpdate

    /** [at] is the step that failed, or null when it wasn't part of an update (a version check). */
    data class Failed(val reason: String, val at: UpdateStage? = null) : PhoneUpdate

    val isBusy: Boolean get() = this is ReadingVersion || this is Checking || this is Uploading || this is Installing

    /** The step an update is on, or null when no update is running on the phone. */
    val stage: UpdateStage?
        get() = when (this) {
            Checking -> UpdateStage.Check
            is Uploading -> UpdateStage.Send
            Installing -> UpdateStage.Install
            is Failed -> at
            else -> null
        }
}

enum class UpdateKind { App, Firmware }

/** An update waiting for the "are you sure" answer: what, where to, and from which file. */
data class PendingUpdate(val kind: UpdateKind, val devices: List<UsbDevice>, val filePath: String)

data class AppUpdateUiState(
    /** Which SmartNav each phone has, once asked. */
    val installed: Map<String, InstalledApp> = emptyMap(),
    val progress: Map<String, PhoneUpdate> = emptyMap(),
    val firmwareProgress: Map<String, PhoneUpdate> = emptyMap(),
    val confirm: PendingUpdate? = null,
) {
    /** One update at a time: the app and the receiver firmware share the phone's USB link and SmartNav. */
    val isBusy: Boolean get() = progress.values.any { it.isBusy } || firmwareProgress.values.any { it.isBusy }

    fun progressOf(deviceId: String): PhoneUpdate = progress[deviceId] ?: PhoneUpdate.Idle

    fun firmwareProgressOf(deviceId: String): PhoneUpdate = firmwareProgress[deviceId] ?: PhoneUpdate.Idle
}

/**
 * "On the Go" updates: the SmartNav app, or the GNSS receiver firmware, on every ticked phone at
 * once, done by the SecureQT transfer app with no taps on the phones. Each phone has its own USB
 * link, so they run side by side, and each reports its own result.
 */
class AppUpdateViewModel(
    private val updateApp: UpdateOnTheGoUseCase,
    private val updateFirmware: UpdateFirmwareOnTheGoUseCase,
    private val installs: AppInstallRepository,
    private val logger: AppLogger = NoOpLogger,
) : ViewModel() {

    private val _state = MutableStateFlow(AppUpdateUiState())
    val state: StateFlow<AppUpdateUiState> = _state.asStateFlow()

    /** Asks each phone which SmartNav it has. */
    fun checkVersions(devices: List<UsbDevice>) {
        val idle = devices.filterNot { _state.value.progressOf(it.id).isBusy }
        if (idle.isEmpty()) return
        logger.i(TAG, "Checking SmartNav version on ${idle.size} phone(s): ${idle.ids()}")
        viewModelScope.launch {
            setApp(idle, PhoneUpdate.ReadingVersion)
            coroutineScope {
                idle.map { device ->
                    async {
                        installs.installedApp(device.id, AppUpdateTarget.SMARTNAV_PACKAGE).fold(
                            onSuccess = { app ->
                                logger.i(TAG, "[${device.id}] SmartNav " + if (app.installed) "${app.versionName} (${app.versionCode})" else "not installed")
                                _state.update { it.copy(installed = it.installed + (device.id to app), progress = it.progress + (device.id to PhoneUpdate.Idle)) }
                            },
                            onFailure = { error ->
                                logger.w(TAG, "[${device.id}] Version check failed: ${error.message}", error)
                                setApp(listOf(device), PhoneUpdate.Failed(error.message ?: "Couldn't ask the phone."))
                            },
                        )
                    }
                }.awaitAll()
            }
        }
    }

    fun askUpdate(devices: List<UsbDevice>, apkPath: String) = ask(UpdateKind.App, devices, apkPath)

    fun askFirmwareUpdate(devices: List<UsbDevice>, firmwarePath: String) = ask(UpdateKind.Firmware, devices, firmwarePath)

    private fun ask(kind: UpdateKind, devices: List<UsbDevice>, path: String) {
        if (devices.isEmpty()) return
        if (_state.value.isBusy) {
            logger.w(TAG, "$kind update for ${devices.ids()} ignored: another update is still running")
            return
        }
        logger.i(TAG, "$kind update requested: $path -> ${devices.ids()}; waiting for confirmation")
        _state.update { it.copy(confirm = PendingUpdate(kind, devices, path)) }
    }

    fun confirm(accept: Boolean) {
        val pending = _state.value.confirm ?: return
        _state.update { it.copy(confirm = null) }
        if (!accept) {
            logger.i(TAG, "${pending.kind} update cancelled by the user")
            return
        }
        logger.i(TAG, "${pending.kind} update confirmed: ${pending.filePath} on ${pending.devices.size} phone(s) ${pending.devices.ids()}")
        when (pending.kind) {
            UpdateKind.App -> runApp(pending.devices, pending.filePath)
            UpdateKind.Firmware -> runFirmware(pending.devices, pending.filePath)
        }
    }

    private fun runApp(devices: List<UsbDevice>, apkPath: String) = onEachPhone(UpdateKind.App, devices) { device ->
        updateApp(device.id, apkPath) { setApp(listOf(device), it.toPhoneUpdate()) }
            .onSuccess { outcome ->
                _state.update { it.copy(installed = it.installed + (device.id to outcome.app)) }
                setApp(listOf(device), PhoneUpdate.Updated(outcome.app.versionName))
            }
            .onFailure { error ->
                val at = _state.value.progressOf(device.id).stage ?: UpdateStage.Check
                setApp(listOf(device), PhoneUpdate.Failed(error.message ?: "The update failed.", at))
            }
    }

    private fun runFirmware(devices: List<UsbDevice>, firmwarePath: String) = onEachPhone(UpdateKind.Firmware, devices) { device ->
        updateFirmware(device.id, firmwarePath) { setFirmware(listOf(device), it.toPhoneUpdate()) }
            .onSuccess { outcome -> setFirmware(listOf(device), PhoneUpdate.Updated(outcome.firmwareVersion)) }
            .onFailure { error ->
                val at = _state.value.firmwareProgressOf(device.id).stage ?: UpdateStage.Check
                setFirmware(listOf(device), PhoneUpdate.Failed(error.message ?: "The firmware update failed.", at))
            }
    }

    private fun onEachPhone(kind: UpdateKind, devices: List<UsbDevice>, work: suspend (UsbDevice) -> Unit) {
        viewModelScope.launch {
            coroutineScope { devices.map { async { work(it) } }.awaitAll() }
            val results = devices.map { device ->
                val status = if (kind == UpdateKind.App) _state.value.progressOf(device.id) else _state.value.firmwareProgressOf(device.id)
                "${device.id}=${status.summary()}"
            }
            val ok = results.count { it.contains("=Updated") }
            logger.i(TAG, "$kind update batch finished: $ok/${devices.size} updated [${results.joinToString()}]")
        }
    }

    private fun PhoneUpdate.summary(): String = when (this) {
        is PhoneUpdate.Updated -> "Updated($versionName)"
        is PhoneUpdate.Failed -> "Failed($reason)"
        else -> toString()
    }

    private fun List<UsbDevice>.ids(): String = joinToString(prefix = "[", postfix = "]") { it.id }

    private fun UpdateStep.toPhoneUpdate(): PhoneUpdate = when (this) {
        UpdateStep.Checking -> PhoneUpdate.Checking
        is UpdateStep.Uploading -> PhoneUpdate.Uploading(sentBytes, totalBytes)
        UpdateStep.Installing -> PhoneUpdate.Installing
    }

    private fun setApp(devices: List<UsbDevice>, status: PhoneUpdate) =
        _state.update { it.copy(progress = it.progress + devices.associate { d -> d.id to status }) }

    private fun setFirmware(devices: List<UsbDevice>, status: PhoneUpdate) =
        _state.update { it.copy(firmwareProgress = it.firmwareProgress + devices.associate { d -> d.id to status }) }

    private companion object {
        const val TAG = "AppUpdateVM"
    }
}
