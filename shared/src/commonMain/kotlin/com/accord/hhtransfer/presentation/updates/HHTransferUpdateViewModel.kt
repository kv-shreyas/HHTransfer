package com.accord.hhtransfer.presentation.updates

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.accord.hhtransfer.domain.logging.AppLogger
import com.accord.hhtransfer.domain.logging.NoOpLogger
import com.accord.hhtransfer.domain.model.AppUpdateTarget
import com.accord.hhtransfer.domain.model.FileExtensions
import com.accord.hhtransfer.domain.model.LocalFile
import com.accord.hhtransfer.domain.model.UpdateStep
import com.accord.hhtransfer.domain.model.UsbDevice
import com.accord.hhtransfer.domain.repository.AppInstallRepository
import com.accord.hhtransfer.domain.usecase.ObserveConnectedDevicesUseCase
import com.accord.hhtransfer.domain.usecase.ClearDeviceFolderUseCase
import com.accord.hhtransfer.domain.usecase.PushHHTransferPackageUseCase
import com.accord.hhtransfer.domain.usecase.UpdateHHTransferOnTheGoUseCase
import com.accord.hhtransfer.presentation.common.toUiText
import com.accord.hhtransfer.presentation.common.uiText
import com.accord.hhtransfer.presentation.port.LocalPathPicker
import com.accord.hhtransfer.presentation.transfer.TransferScheduler
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.device_app_not_apk
import com.accord.hhtransfer.resources.device_app_picker_title
import com.accord.hhtransfer.resources.update_couldnt_ask
import com.accord.hhtransfer.resources.update_failed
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
 * Updates the HHTransfer app on connected devices from Settings: on the go, with no taps on the
 * devices (each restarts its app and reconnects on its own), or by pushing the APK to them to be
 * installed there later. Devices go side by side.
 */
class HHTransferUpdateViewModel(
    private val update: UpdateHHTransferOnTheGoUseCase,
    private val push: PushHHTransferPackageUseCase,
    private val clearFolder: ClearDeviceFolderUseCase,
    private val installs: AppInstallRepository,
    private val picker: LocalPathPicker,
    observeConnectedDevices: ObserveConnectedDevicesUseCase,
    private val logger: AppLogger = NoOpLogger,
    /** The Transfers screen's queue, to tell when a device is busy; null leaves the check out. */
    private val transfers: TransferScheduler? = null,
) : ViewModel() {

    private val _state = MutableStateFlow(HHTransferUpdateUiState())
    val state: StateFlow<HHTransferUpdateUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch { observeConnectedDevices().collect(::onDevicesChanged) }
    }

    /** New devices are ticked and asked their version; a device restarting mid-update is left alone. */
    private fun onDevicesChanged(connected: List<UsbDevice>) {
        val before = _state.value.connected.map { it.id }.toSet()
        val fresh = connected.filter { it.id !in before }
        _state.update { state ->
            state.copy(
                connected = connected,
                labels = state.labels + connected.associate { it.id to it.label },
                selected = (state.selected intersect connected.map { it.id }.toSet()) + fresh.map { it.id },
            )
        }
        val toAsk = fresh.filterNot { _state.value.statusOf(it.id).isBusy }
        if (toAsk.isNotEmpty()) readVersions(toAsk.map { it.id })
    }

    fun toggle(id: String) = _state.update { it.copy(selected = if (id in it.selected) it.selected - id else it.selected + id) }

    fun selectAll() = _state.update { it.copy(selected = it.connected.map { d -> d.id }.toSet()) }

    fun clearSelection() = _state.update { it.copy(selected = emptySet()) }

    fun checkVersions() = readVersions(_state.value.connected.map { it.id }.filterNot { _state.value.statusOf(it).isBusy })

    private fun readVersions(ids: List<String>) {
        if (ids.isEmpty()) return
        viewModelScope.launch {
            set(ids, SelfUpdateStatus.ReadingVersion)
            coroutineScope {
                ids.map { id ->
                    async {
                        installs.installedApp(id, AppUpdateTarget.HHTRANSFER_PACKAGE).fold(
                            onSuccess = { app -> _state.update { it.copy(versions = it.versions + (id to app), progress = it.progress + (id to SelfUpdateStatus.Idle)) } },
                            onFailure = { error -> set(listOf(id), SelfUpdateStatus.Failed(error.toUiText(Res.string.update_couldnt_ask))) },
                        )
                    }
                }.awaitAll()
            }
        }
    }

    fun chooseApk() {
        if (_state.value.isBusy) return
        viewModelScope.launch {
            val picked = picker.pickFile(getString(Res.string.device_app_picker_title), setOf(FileExtensions.APK)) ?: return@launch
            if (!picked.name.endsWith(FileExtensions.APK_SUFFIX, ignoreCase = true)) {
                _state.update { it.copy(pickError = uiText(Res.string.device_app_not_apk, picked.name)) }
                return@launch
            }
            logger.i(TAG, "HHTransfer APK chosen: ${picked.path} (${picked.sizeBytes} bytes)")
            _state.update { it.copy(apk = LocalFile("", picked.name, picked.path, picked.sizeBytes), pickError = null) }
        }
    }

    fun clearApk() {
        if (!_state.value.isBusy) _state.update { it.copy(apk = null, pickError = null) }
    }

    /** Install on the go, or only push; not while a run is going. */
    fun setMethod(method: UpdateMethod) {
        if (!_state.value.isBusy) _state.update { it.copy(method = method) }
    }

    fun setClearFirst(on: Boolean) {
        if (!_state.value.isBusy) _state.update { it.copy(clearFirst = on) }
    }

    fun askUpdate() {
        val state = _state.value
        if (state.apk == null || state.targets.isEmpty() || state.isBusy) return
        // HHTransfer restarts as it updates, which would cut off a transfer to that device; a push would
        // queue behind it on the cable. Either way it isn't offered while one runs.
        val busy = state.targets.filter { device -> transfers?.items?.value.orEmpty().any { it.deviceId == device.id && !it.status.isFinished } }
        if (busy.isNotEmpty()) {
            logger.w(TAG, "HHTransfer update not started: ${busy.map { it.id }} transferring data")
            _state.update { it.copy(blockedByTransfer = busy.map { device -> device.label }) }
            return
        }
        _state.update { it.copy(confirm = state.targets) }
    }

    fun dismissBlockedByTransfer() = _state.update { it.copy(blockedByTransfer = null) }

    fun confirm(accept: Boolean) {
        val devices = _state.value.confirm ?: return
        val apk = _state.value.apk
        _state.update { it.copy(confirm = null) }
        if (!accept || apk == null) return
        val method = _state.value.method
        val clearFirst = _state.value.clearFirst
        logger.i(TAG, "HHTransfer ${method.name} confirmed: ${apk.path} on ${devices.map { it.id }}" + if (clearFirst) ", clearing ${AppUpdateTarget.INBOX} first" else "")
        _state.update { it.copy(runMethod = method) }
        viewModelScope.launch {
            coroutineScope {
                devices.map { device ->
                    async {
                        if (clearFirst && !clear(device.id)) return@async
                        when (method) {
                            UpdateMethod.OnTheGo -> run(device.id, apk.path)
                            UpdateMethod.Push -> runPush(device.id, apk)
                        }
                    }
                }.awaitAll()
            }
        }
    }

    /** Empties the update folder both methods send the APK to; false (the device's row says why) when it couldn't. */
    private suspend fun clear(id: String): Boolean {
        set(listOf(id), SelfUpdateStatus.Clearing)
        return clearFolder(id, AppUpdateTarget.INBOX).fold(
            onSuccess = { true },
            onFailure = { error ->
                set(listOf(id), SelfUpdateStatus.Failed(error.toUiText(Res.string.update_failed), SelfUpdateStage.Check))
                false
            },
        )
    }

    /** Copies the APK to the device's self-update folder; the app there keeps running. */
    private suspend fun runPush(id: String, apk: LocalFile) {
        set(listOf(id), SelfUpdateStatus.Sending(0, 0))
        push(id, apk.path) { sent, total -> set(listOf(id), SelfUpdateStatus.Sending(sent, total)) }
            .onSuccess { path -> set(listOf(id), SelfUpdateStatus.Pushed(path)) }
            .onFailure { error -> set(listOf(id), SelfUpdateStatus.Failed(error.toUiText(Res.string.update_failed), SelfUpdateStage.Send)) }
    }

    private suspend fun run(id: String, apkPath: String) {
        update(id, apkPath) { step -> set(listOf(id), step.toStatus()) }
            .onSuccess { outcome ->
                _state.update { it.copy(versions = it.versions + (id to outcome.after)) }
                set(listOf(id), SelfUpdateStatus.Updated(outcome.before.versionName, outcome.after.versionName, outcome.changed))
            }
            .onFailure { error ->
                val at = _state.value.statusOf(id).stage ?: SelfUpdateStage.Check
                set(listOf(id), SelfUpdateStatus.Failed(error.toUiText(Res.string.update_failed), at))
            }
    }

    private fun UpdateStep.toStatus(): SelfUpdateStatus = when (this) {
        UpdateStep.Checking -> SelfUpdateStatus.Checking
        is UpdateStep.Uploading -> SelfUpdateStatus.Sending(sentBytes, totalBytes)
        UpdateStep.Installing, is UpdateStep.Flashing -> SelfUpdateStatus.Installing
        UpdateStep.Reconnecting -> SelfUpdateStatus.Reconnecting
    }

    private fun set(ids: List<String>, status: SelfUpdateStatus) =
        _state.update { it.copy(progress = it.progress + ids.associateWith { status }) }

    private companion object {
        const val TAG = "HHTransferUpdateVM"
    }
}
