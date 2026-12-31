package com.accord.hhtransfer.presentation.updates

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.accord.hhtransfer.domain.logging.AppLogger
import com.accord.hhtransfer.domain.logging.NoOpLogger
import com.accord.hhtransfer.domain.model.AppUpdateTarget
import com.accord.hhtransfer.domain.model.LocalFile
import com.accord.hhtransfer.domain.model.OsUpdateTarget
import com.accord.hhtransfer.domain.model.UpdateStep
import com.accord.hhtransfer.domain.model.UsbDevice
import com.accord.hhtransfer.domain.repository.AppInstallRepository
import com.accord.hhtransfer.domain.repository.LocalWorkspaceRepository
import com.accord.hhtransfer.domain.repository.OsUpdateRepository
import com.accord.hhtransfer.domain.usecase.ClearDeviceFolderUseCase
import com.accord.hhtransfer.domain.usecase.UpdateFirmwareOnTheGoUseCase
import com.accord.hhtransfer.domain.usecase.UpdateOnTheGoUseCase
import com.accord.hhtransfer.domain.usecase.UpdateOsOnTheGoUseCase
import com.accord.hhtransfer.presentation.common.toUiText
import com.accord.hhtransfer.presentation.common.uiText
import com.accord.hhtransfer.presentation.port.LocalPath
import com.accord.hhtransfer.presentation.port.LocalPathPicker
import com.accord.hhtransfer.presentation.transfer.TransferScheduler
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.update_choose_file
import com.accord.hhtransfer.resources.update_couldnt_ask
import com.accord.hhtransfer.resources.update_failed
import com.accord.hhtransfer.resources.update_firmware_failed
import com.accord.hhtransfer.resources.update_os_failed
import com.accord.hhtransfer.resources.update_os_folder_missing
import com.accord.hhtransfer.resources.update_os_new_restart_to_finish
import com.accord.hhtransfer.resources.update_os_new_restarting
import com.accord.hhtransfer.resources.update_wrong_file_type
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString

/**
 * "On the Go" updates: the SmartNav app, or the GNSS receiver firmware, on every ticked device at
 * once, done by the HHTransfer app with no taps on the devices. Each device has its own USB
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
    /** The Transfers screen's queue, to tell when a device is busy; null leaves the check out. */
    private val transfers: TransferScheduler? = null,
    /** Empties a device's update folder first; null leaves clearing out. */
    private val clearFolder: ClearDeviceFolderUseCase? = null,
) : ViewModel() {

    private val _state = MutableStateFlow(AppUpdateUiState())
    val state: StateFlow<AppUpdateUiState> = _state.asStateFlow()

    /** Asks each device which SmartNav it has. */
    fun checkVersions(devices: List<UsbDevice>) {
        val idle = devices.filterNot { _state.value.progressOf(it.id).isBusy }
        if (idle.isEmpty()) return
        logger.i(TAG, "Checking SmartNav version on ${idle.size} device(s): ${idle.ids()}")
        viewModelScope.launch {
            setApp(idle, DeviceUpdate.ReadingVersion)
            coroutineScope {
                idle.map { device ->
                    async {
                        installs.installedApp(device.id, AppUpdateTarget.SMARTNAV_PACKAGE).fold(
                            onSuccess = { app ->
                                logger.i(TAG, "[${device.id}] SmartNav " + if (app.installed) "${app.versionName} (${app.versionCode})" else "not installed")
                                _state.update { it.copy(installed = it.installed + (device.id to app), progress = it.progress + (device.id to DeviceUpdate.Idle)) }
                            },
                            onFailure = { error ->
                                logger.w(TAG, "[${device.id}] Version check failed: ${error.message}", error)
                                setApp(listOf(device), DeviceUpdate.Failed(error.toUiText(Res.string.update_couldnt_ask)))
                            },
                        )
                    }
                }.awaitAll()
            }
        }
    }

    /** Asks each device which OS it runs and whether the transfer app can reach Android's OS updater. */
    fun checkOs(devices: List<UsbDevice>) {
        val repository = osUpdates ?: return
        val idle = devices.filterNot { _state.value.osProgressOf(it.id).isBusy }
        if (idle.isEmpty()) return
        viewModelScope.launch {
            setOs(idle, DeviceUpdate.ReadingVersion)
            coroutineScope {
                idle.map { device ->
                    async {
                        repository.check(device.id).fold(
                            onSuccess = { check ->
                                logger.i(TAG, "[${device.id}] OS ${check.osVersion}; update_engine reachable=${check.reachable}")
                                _state.update { it.copy(osChecks = it.osChecks + (device.id to check), osProgress = it.osProgress + (device.id to DeviceUpdate.Idle)) }
                            },
                            onFailure = { error -> setOs(listOf(device), DeviceUpdate.Failed(error.toUiText(Res.string.update_couldnt_ask))) },
                        )
                    }
                }.awaitAll()
            }
        }
    }

    fun setRestartWhenDone(restart: Boolean) = _state.update { it.copy(restartWhenDone = restart) }

    fun setClearFirst(on: Boolean) {
        if (!_state.value.isBusy) _state.update { it.copy(clearFirst = on) }
    }

    /** Lets the user pick a file of [kind]'s type from this computer to update with, instead of the staged one. */
    fun chooseFile(kind: UpdateKind) {
        if (_state.value.isBusy) return
        if (kind == UpdateKind.Os) return chooseOsFolder()
        viewModelScope.launch {
            val picked = picker.pickFile(getString(Res.string.update_choose_file, getString(kind.fileLabel)), setOf(kind.extension)) ?: return@launch
            useFile(kind, picked)
        }
    }

    /**
     * Files dragged onto [kind]'s file box take the place of the staged one, checked as a picked file is.
     * For the OS: the update's folder, or its two files (their folder is used).
     */
    fun useDroppedFiles(kind: UpdateKind, dropped: List<LocalPath>) {
        if (_state.value.isBusy || dropped.isEmpty()) return
        if (kind == UpdateKind.Os) {
            val payload = dropped.firstOrNull { it.name == OsUpdateTarget.PAYLOAD }
            val folder = payload?.let { LocalPath(it.path.dropLast(it.name.length + 1), "") } ?: dropped.first()
            val named = if (folder.name.isEmpty()) folder.copy(name = folder.path.substringAfterLast('/').substringAfterLast('\\')) else folder
            viewModelScope.launch { useOsFolder(named) }
            return
        }
        useFile(kind, dropped.firstOrNull { kind.accepts(it.name) } ?: dropped.first())
    }

    private fun useFile(kind: UpdateKind, picked: LocalPath) {
        if (!kind.accepts(picked.name)) {
            logger.w(TAG, "$kind file ${picked.path} refused: not a .${kind.extension} file")
            _state.update { it.copy(pickErrors = it.pickErrors + (kind to uiText(Res.string.update_wrong_file_type, picked.name, kind.extension, uiText(kind.fileLabel)))) }
            return
        }
        logger.i(TAG, "$kind file chosen from this computer: ${picked.path} (${picked.sizeBytes} bytes)")
        val file = LocalFile(relativeDirectory = "", name = picked.name, path = picked.path, sizeBytes = picked.sizeBytes)
        _state.update { it.copy(chosenFiles = it.chosenFiles + (kind to file), pickErrors = it.pickErrors - kind) }
    }

    /** An OS update is two files, so a folder holding payload.bin and payload_properties.txt is chosen. */
    private fun chooseOsFolder() {
        viewModelScope.launch {
            val picked = picker.pickDirectory() ?: return@launch
            useOsFolder(picked)
        }
    }

    private suspend fun useOsFolder(picked: LocalPath) {
        val files = workspace?.readFolder(picked.path)?.getOrNull()?.files?.filter { it.relativeDirectory.isEmpty() }.orEmpty()
        val payload = files.firstOrNull { it.name == OsUpdateTarget.PAYLOAD }
        val missing = listOfNotNull(
            OsUpdateTarget.PAYLOAD.takeIf { payload == null },
            OsUpdateTarget.PROPERTIES.takeIf { files.none { it.name == OsUpdateTarget.PROPERTIES } },
        )
        if (payload == null || missing.isNotEmpty()) {
            _state.update { it.copy(pickErrors = it.pickErrors + (UpdateKind.Os to uiText(Res.string.update_os_folder_missing, picked.name, missing.joinToString(" + ")))) }
            return
        }
        logger.i(TAG, "OS update chosen from this computer: ${picked.path} (payload ${payload.sizeBytes} bytes)")
        _state.update { it.copy(chosenFiles = it.chosenFiles + (UpdateKind.Os to payload), pickErrors = it.pickErrors - UpdateKind.Os) }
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
        // An update mustn't share a device's link with a transfer (SmartNav restarts, the receiver is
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
        logger.i(TAG, "${pending.kind} update confirmed: ${pending.filePath} on ${pending.devices.size} device(s) ${pending.devices.ids()}")
        when (pending.kind) {
            UpdateKind.App -> runApp(pending.devices, pending.filePath)
            UpdateKind.Firmware -> runFirmware(pending.devices, pending.filePath)
            UpdateKind.Os -> runOs(pending.devices, pending.filePath)
        }
    }

    private fun runApp(devices: List<UsbDevice>, apkPath: String) = onEachDevice(UpdateKind.App, devices) { device ->
        updateApp(device.id, apkPath) { setApp(listOf(device), it.toDeviceUpdate()) }
            .onSuccess { outcome ->
                _state.update { it.copy(installed = it.installed + (device.id to outcome.app)) }
                setApp(listOf(device), DeviceUpdate.Updated(outcome.app.versionName))
            }
            .onFailure { error ->
                val at = _state.value.progressOf(device.id).stage ?: UpdateStage.Check
                setApp(listOf(device), DeviceUpdate.Failed(error.toUiText(Res.string.update_failed), at))
            }
    }

    private fun runFirmware(devices: List<UsbDevice>, firmwarePath: String) = onEachDevice(UpdateKind.Firmware, devices) { device ->
        updateFirmware(device.id, firmwarePath) { setFirmware(listOf(device), it.toDeviceUpdate()) }
            .onSuccess { outcome -> setFirmware(listOf(device), DeviceUpdate.Updated(outcome.firmwareVersion)) }
            .onFailure { error ->
                val at = _state.value.firmwareProgressOf(device.id).stage ?: UpdateStage.Check
                setFirmware(listOf(device), DeviceUpdate.Failed(error.toUiText(Res.string.update_firmware_failed), at))
            }
    }

    private fun runOs(devices: List<UsbDevice>, payloadPath: String) {
        val update = updateOs ?: return
        val restart = _state.value.restartWhenDone
        onEachDevice(UpdateKind.Os, devices) { device ->
            update(device.id, payloadPath, restart) { setOs(listOf(device), it.toDeviceUpdate()) }
                .onSuccess { outcome ->
                    setOs(listOf(device), DeviceUpdate.Updated("", uiText(if (outcome.restarted) Res.string.update_os_new_restarting else Res.string.update_os_new_restart_to_finish)))
                }
                .onFailure { error ->
                    val at = _state.value.osProgressOf(device.id).stage ?: UpdateStage.Check
                    setOs(listOf(device), DeviceUpdate.Failed(error.toUiText(Res.string.update_os_failed), at))
                }
        }
    }

    private fun onEachDevice(kind: UpdateKind, devices: List<UsbDevice>, work: suspend (UsbDevice) -> Unit) {
        val clearing = clearFolder?.takeIf { _state.value.clearFirst }
        viewModelScope.launch {
            coroutineScope {
                devices.map { device ->
                    async { if (clearing == null || clearFirst(kind, device, clearing)) work(device) }
                }.awaitAll()
            }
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

    /** Empties [kind]'s folder on [device]; false (its row says why, and the update stops there) when it couldn't. */
    private suspend fun clearFirst(kind: UpdateKind, device: UsbDevice, clear: ClearDeviceFolderUseCase): Boolean {
        val set: (DeviceUpdate) -> Unit = { status ->
            when (kind) {
                UpdateKind.App -> setApp(listOf(device), status)
                UpdateKind.Firmware -> setFirmware(listOf(device), status)
                UpdateKind.Os -> setOs(listOf(device), status)
            }
        }
        set(DeviceUpdate.Clearing)
        return clear(device.id, kind.deviceFolder).fold(
            onSuccess = { true },
            onFailure = { error ->
                set(DeviceUpdate.Failed(error.toUiText(Res.string.update_failed), UpdateStage.Check))
                false
            },
        )
    }

    private fun DeviceUpdate.summary(): String = when (this) {
        is DeviceUpdate.Updated -> "Updated($versionName)"
        is DeviceUpdate.Failed -> "Failed($reason)"
        else -> toString()
    }

    private fun List<UsbDevice>.ids(): String = joinToString(prefix = "[", postfix = "]") { it.id }

    private fun UpdateStep.toDeviceUpdate(): DeviceUpdate = when (this) {
        UpdateStep.Checking -> DeviceUpdate.Checking
        is UpdateStep.Uploading -> DeviceUpdate.Uploading(sentBytes, totalBytes)
        UpdateStep.Installing -> DeviceUpdate.Installing()
        is UpdateStep.Flashing -> DeviceUpdate.Installing(percent.coerceIn(0, 100), stage.toUiText())
        UpdateStep.Reconnecting -> DeviceUpdate.Installing()
    }

    private fun setApp(devices: List<UsbDevice>, status: DeviceUpdate) =
        _state.update { it.copy(progress = it.progress + devices.associate { d -> d.id to status }) }

    private fun setOs(devices: List<UsbDevice>, status: DeviceUpdate) =
        _state.update { it.copy(osProgress = it.osProgress + devices.associate { d -> d.id to status }) }

    private fun setFirmware(devices: List<UsbDevice>, status: DeviceUpdate) =
        _state.update { it.copy(firmwareProgress = it.firmwareProgress + devices.associate { d -> d.id to status }) }

    private companion object {
        const val TAG = "AppUpdateVM"
    }
}
