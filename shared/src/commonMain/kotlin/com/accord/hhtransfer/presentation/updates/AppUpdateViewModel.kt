package com.accord.hhtransfer.presentation.updates

import com.accord.hhtransfer.presentation.transfer.TransferScheduler
import com.accord.hhtransfer.domain.usecase.UpdateOsOnTheGoUseCase
import com.accord.hhtransfer.domain.repository.OsUpdateRepository
import com.accord.hhtransfer.domain.repository.LocalWorkspaceRepository
import com.accord.hhtransfer.domain.model.OsUpdateTarget
import com.accord.hhtransfer.domain.model.OsUpdateCheck
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.accord.hhtransfer.domain.logging.AppLogger
import com.accord.hhtransfer.domain.logging.NoOpLogger
import com.accord.hhtransfer.domain.model.AppUpdateTarget
import com.accord.hhtransfer.domain.model.InstalledApp
import com.accord.hhtransfer.domain.model.LocalFile
import com.accord.hhtransfer.domain.model.UpdateStep
import com.accord.hhtransfer.domain.model.UsbDevice
import com.accord.hhtransfer.domain.repository.AppInstallRepository
import com.accord.hhtransfer.domain.usecase.UpdateFirmwareOnTheGoUseCase
import com.accord.hhtransfer.domain.usecase.UpdateOnTheGoUseCase
import com.accord.hhtransfer.presentation.port.LocalPathPicker
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import com.accord.hhtransfer.domain.model.FileExtensions
import com.accord.hhtransfer.presentation.common.UiText
import com.accord.hhtransfer.presentation.common.uiText
import com.accord.hhtransfer.presentation.common.toUiText
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.update_kind_app
import com.accord.hhtransfer.resources.update_kind_firmware
import com.accord.hhtransfer.resources.update_kind_os
import com.accord.hhtransfer.resources.update_couldnt_ask
import com.accord.hhtransfer.resources.update_choose_file
import com.accord.hhtransfer.resources.update_wrong_file_type
import com.accord.hhtransfer.resources.update_os_folder_missing
import com.accord.hhtransfer.resources.update_failed
import com.accord.hhtransfer.resources.update_firmware_failed
import com.accord.hhtransfer.resources.update_os_new_restarting
import com.accord.hhtransfer.resources.update_os_new_restart_to_finish
import com.accord.hhtransfer.resources.update_os_failed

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

    /**
     * Android installing the app, or the receiver being flashed. [percent] and [detail] are the
     * phone's own progress, when it reports one (receiver firmware with a current transfer app).
     */
    data class Installing(val percent: Int? = null, val detail: UiText? = null) : PhoneUpdate
    /** [note] stands in for a version when there is none to show, e.g. "the new OS (restarting)". */
    data class Updated(val versionName: String, val note: UiText? = null) : PhoneUpdate

    /** [at] is the step that failed, or null when it wasn't part of an update (a version check). */
    data class Failed(val reason: UiText, val at: UpdateStage? = null) : PhoneUpdate

    val isBusy: Boolean get() = this is ReadingVersion || this is Checking || this is Uploading || this is Installing

    /** The step an update is on, or null when no update is running on the phone. */
    val stage: UpdateStage?
        get() = when (this) {
            Checking -> UpdateStage.Check
            is Uploading -> UpdateStage.Send
            is Installing -> UpdateStage.Install
            is Failed -> at
            else -> null
        }
}

/** What each update installs, and the one file type it takes ([extension] has no dot). */
enum class UpdateKind(val fileLabel: StringResource, val extension: String) {
    App(Res.string.update_kind_app, FileExtensions.APK),
    Firmware(Res.string.update_kind_firmware, FileExtensions.BIN),
    /** An A/B OTA: payload.bin, with payload_properties.txt next to it; chosen as the folder holding both. */
    Os(Res.string.update_kind_os, FileExtensions.BIN),
    ;

    fun accepts(fileName: String): Boolean = fileName.endsWith(".$extension", ignoreCase = true)
}

/** An update waiting for the "are you sure" answer: what, where to, and from which file. */
data class PendingUpdate(val kind: UpdateKind, val devices: List<UsbDevice>, val filePath: String)

/** A [kind] update that wasn't started because [busy] phones (by label) are transferring data. */
data class UpdateBlockedByTransfer(val kind: UpdateKind, val busy: List<String>)

data class AppUpdateUiState(
    /** Which SmartNav each phone has, once asked. */
    val installed: Map<String, InstalledApp> = emptyMap(),
    val progress: Map<String, PhoneUpdate> = emptyMap(),
    val firmwareProgress: Map<String, PhoneUpdate> = emptyMap(),
    val osProgress: Map<String, PhoneUpdate> = emptyMap(),
    /** Each phone's OS and whether it can take an OS update, once asked. */
    val osChecks: Map<String, OsUpdateCheck> = emptyMap(),
    /** Restart each phone into the new OS as soon as it is applied. */
    val restartWhenDone: Boolean = true,
    val confirm: PendingUpdate? = null,
    /** Shown instead of [confirm] while a target phone is transferring data; it only explains. */
    val blockedByTransfer: UpdateBlockedByTransfer? = null,
    /** A file picked from this computer, used instead of the staged one. */
    val chosenFiles: Map<UpdateKind, LocalFile> = emptyMap(),
    /** Why the last pick wasn't taken, until the next pick. */
    val pickErrors: Map<UpdateKind, UiText> = emptyMap(),
) {
    /** One update at a time: the app and the receiver firmware share the phone's USB link and SmartNav. */
    val isBusy: Boolean
        get() = progress.values.any { it.isBusy } || firmwareProgress.values.any { it.isBusy } || osProgress.values.any { it.isBusy }

    fun progressOf(deviceId: String): PhoneUpdate = progress[deviceId] ?: PhoneUpdate.Idle

    fun firmwareProgressOf(deviceId: String): PhoneUpdate = firmwareProgress[deviceId] ?: PhoneUpdate.Idle

    fun osProgressOf(deviceId: String): PhoneUpdate = osProgress[deviceId] ?: PhoneUpdate.Idle

    /** The file an update would use: the one chosen from this computer, otherwise the staged one. */
    fun fileFor(kind: UpdateKind, staged: LocalFile?): LocalFile? = chosenFiles[kind] ?: staged
}

/**
 * "On the Go" updates: the SmartNav app, or the GNSS receiver firmware, on every ticked phone at
 * once, done by the HHTransfer app with no taps on the phones. Each phone has its own USB
 * link, so they run side by side, and each reports its own result.
 */
class AppUpdateViewModel(
    private val updateApp: UpdateOnTheGoUseCase,
    private val updateFirmware: UpdateFirmwareOnTheGoUseCase,
    private val installs: AppInstallRepository,
    private val picker: LocalPathPicker,
    private val logger: AppLogger = NoOpLogger,
    private val updateOs: UpdateOsOnTheGoUseCase? = null,
    private val osUpdates: OsUpdateRepository? = null,
    private val workspace: LocalWorkspaceRepository? = null,
    /** The Transfers screen's queue, to tell when a phone is busy; null leaves the check out. */
    private val transfers: TransferScheduler? = null,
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
                                setApp(listOf(device), PhoneUpdate.Failed(error.toUiText(Res.string.update_couldnt_ask)))
                            },
                        )
                    }
                }.awaitAll()
            }
        }
    }

    /** Asks each phone which OS it runs and whether the transfer app can reach Android's OS updater. */
    fun checkOs(devices: List<UsbDevice>) {
        val repository = osUpdates ?: return
        val idle = devices.filterNot { _state.value.osProgressOf(it.id).isBusy }
        if (idle.isEmpty()) return
        viewModelScope.launch {
            setOs(idle, PhoneUpdate.ReadingVersion)
            coroutineScope {
                idle.map { device ->
                    async {
                        repository.check(device.id).fold(
                            onSuccess = { check ->
                                logger.i(TAG, "[${device.id}] OS ${check.osVersion}; update_engine reachable=${check.reachable}")
                                _state.update { it.copy(osChecks = it.osChecks + (device.id to check), osProgress = it.osProgress + (device.id to PhoneUpdate.Idle)) }
                            },
                            onFailure = { error -> setOs(listOf(device), PhoneUpdate.Failed(error.toUiText(Res.string.update_couldnt_ask))) },
                        )
                    }
                }.awaitAll()
            }
        }
    }

    fun setRestartWhenDone(restart: Boolean) = _state.update { it.copy(restartWhenDone = restart) }

    /** Lets the user pick a file of [kind]'s type from this computer to update with, instead of the staged one. */
    fun chooseFile(kind: UpdateKind) {
        if (_state.value.isBusy) return
        if (kind == UpdateKind.Os) return chooseOsFolder()
        viewModelScope.launch {
            val picked = picker.pickFile(getString(Res.string.update_choose_file, getString(kind.fileLabel)), setOf(kind.extension)) ?: return@launch
            if (!kind.accepts(picked.name)) {
                logger.w(TAG, "$kind file ${picked.path} refused: not a .${kind.extension} file")
                _state.update { it.copy(pickErrors = it.pickErrors + (kind to uiText(Res.string.update_wrong_file_type, picked.name, kind.extension, uiText(kind.fileLabel)))) }
                return@launch
            }
            logger.i(TAG, "$kind file chosen from this computer: ${picked.path} (${picked.sizeBytes} bytes)")
            val file = LocalFile(relativeDirectory = "", name = picked.name, path = picked.path, sizeBytes = picked.sizeBytes)
            _state.update { it.copy(chosenFiles = it.chosenFiles + (kind to file), pickErrors = it.pickErrors - kind) }
        }
    }

    /** An OS update is two files, so a folder holding payload.bin and payload_properties.txt is chosen. */
    private fun chooseOsFolder() {
        viewModelScope.launch {
            val picked = picker.pickDirectory() ?: return@launch
            val files = workspace?.readFolder(picked.path)?.getOrNull()?.files?.filter { it.relativeDirectory.isEmpty() }.orEmpty()
            val payload = files.firstOrNull { it.name == OsUpdateTarget.PAYLOAD }
            val missing = listOfNotNull(
                OsUpdateTarget.PAYLOAD.takeIf { payload == null },
                OsUpdateTarget.PROPERTIES.takeIf { files.none { it.name == OsUpdateTarget.PROPERTIES } },
            )
            if (payload == null || missing.isNotEmpty()) {
                _state.update { it.copy(pickErrors = it.pickErrors + (UpdateKind.Os to uiText(Res.string.update_os_folder_missing, picked.name, missing.joinToString(" + ")))) }
                return@launch
            }
            logger.i(TAG, "OS update chosen from this computer: ${picked.path} (payload ${payload.sizeBytes} bytes)")
            _state.update { it.copy(chosenFiles = it.chosenFiles + (UpdateKind.Os to payload), pickErrors = it.pickErrors - UpdateKind.Os) }
        }
    }

    /** Goes back to the staged file for [kind]. */
    fun clearChosenFile(kind: UpdateKind) {
        if (_state.value.isBusy) return
        _state.update { it.copy(chosenFiles = it.chosenFiles - kind, pickErrors = it.pickErrors - kind) }
    }

    fun askUpdate(devices: List<UsbDevice>, apkPath: String) = ask(UpdateKind.App, devices, apkPath)

    fun askFirmwareUpdate(devices: List<UsbDevice>, firmwarePath: String) = ask(UpdateKind.Firmware, devices, firmwarePath)

    fun askOsUpdate(devices: List<UsbDevice>, payloadPath: String) = ask(UpdateKind.Os, devices, payloadPath)

    private fun ask(kind: UpdateKind, devices: List<UsbDevice>, path: String) {
        if (devices.isEmpty()) return
        if (!kind.accepts(path)) {
            logger.w(TAG, "$kind update with $path refused: not a .${kind.extension} file")
            return
        }
        if (_state.value.isBusy) {
            logger.w(TAG, "$kind update for ${devices.ids()} ignored: another update is still running")
            return
        }
        // An update mustn't share a phone's link with a transfer (SmartNav restarts, the receiver is
        // flashed, update_engine writes the OS), so it isn't offered while one runs.
        val busy = devices.filter { device -> transfers?.items?.value.orEmpty().any { it.deviceId == device.id && !it.status.isFinished } }
        if (busy.isNotEmpty()) {
            logger.w(TAG, "$kind update for ${devices.ids()} not started: ${busy.ids()} transferring data")
            _state.update { it.copy(blockedByTransfer = UpdateBlockedByTransfer(kind, busy.map { d -> d.label })) }
            return
        }
        logger.i(TAG, "$kind update requested: $path -> ${devices.ids()}; waiting for confirmation")
        _state.update { it.copy(confirm = PendingUpdate(kind, devices, path)) }
    }

    fun dismissBlockedByTransfer() = _state.update { it.copy(blockedByTransfer = null) }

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
            UpdateKind.Os -> runOs(pending.devices, pending.filePath)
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
                setApp(listOf(device), PhoneUpdate.Failed(error.toUiText(Res.string.update_failed), at))
            }
    }

    private fun runFirmware(devices: List<UsbDevice>, firmwarePath: String) = onEachPhone(UpdateKind.Firmware, devices) { device ->
        updateFirmware(device.id, firmwarePath) { setFirmware(listOf(device), it.toPhoneUpdate()) }
            .onSuccess { outcome -> setFirmware(listOf(device), PhoneUpdate.Updated(outcome.firmwareVersion)) }
            .onFailure { error ->
                val at = _state.value.firmwareProgressOf(device.id).stage ?: UpdateStage.Check
                setFirmware(listOf(device), PhoneUpdate.Failed(error.toUiText(Res.string.update_firmware_failed), at))
            }
    }

    private fun runOs(devices: List<UsbDevice>, payloadPath: String) {
        val update = updateOs ?: return
        val restart = _state.value.restartWhenDone
        onEachPhone(UpdateKind.Os, devices) { device ->
            update(device.id, payloadPath, restart) { setOs(listOf(device), it.toPhoneUpdate()) }
                .onSuccess { outcome ->
                    setOs(listOf(device), PhoneUpdate.Updated("", uiText(if (outcome.restarted) Res.string.update_os_new_restarting else Res.string.update_os_new_restart_to_finish)))
                }
                .onFailure { error ->
                    val at = _state.value.osProgressOf(device.id).stage ?: UpdateStage.Check
                    setOs(listOf(device), PhoneUpdate.Failed(error.toUiText(Res.string.update_os_failed), at))
                }
        }
    }

    private fun onEachPhone(kind: UpdateKind, devices: List<UsbDevice>, work: suspend (UsbDevice) -> Unit) {
        viewModelScope.launch {
            coroutineScope { devices.map { async { work(it) } }.awaitAll() }
            val results = devices.map { device ->
                val status = when (kind) {
                    UpdateKind.App -> _state.value.progressOf(device.id)
                    UpdateKind.Firmware -> _state.value.firmwareProgressOf(device.id)
                    UpdateKind.Os -> _state.value.osProgressOf(device.id)
                }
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
        UpdateStep.Installing -> PhoneUpdate.Installing()
        is UpdateStep.Flashing -> PhoneUpdate.Installing(percent.coerceIn(0, 100), stage.toUiText())
        UpdateStep.Reconnecting -> PhoneUpdate.Installing()
    }

    private fun setApp(devices: List<UsbDevice>, status: PhoneUpdate) =
        _state.update { it.copy(progress = it.progress + devices.associate { d -> d.id to status }) }

    private fun setOs(devices: List<UsbDevice>, status: PhoneUpdate) =
        _state.update { it.copy(osProgress = it.osProgress + devices.associate { d -> d.id to status }) }

    private fun setFirmware(devices: List<UsbDevice>, status: PhoneUpdate) =
        _state.update { it.copy(firmwareProgress = it.firmwareProgress + devices.associate { d -> d.id to status }) }

    private companion object {
        const val TAG = "AppUpdateVM"
    }
}
