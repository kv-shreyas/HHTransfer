package com.accord.hhtransfer.presentation.updates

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
import com.accord.hhtransfer.domain.repository.ConnectionRepository
import com.accord.hhtransfer.domain.usecase.UpdateSecureQtOnTheGoUseCase
import com.accord.hhtransfer.presentation.port.LocalPathPicker
import com.accord.hhtransfer.presentation.transfer.TransferScheduler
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
import com.accord.hhtransfer.resources.stage_check
import com.accord.hhtransfer.resources.stage_send
import com.accord.hhtransfer.resources.stage_install
import com.accord.hhtransfer.resources.stage_reconnect
import com.accord.hhtransfer.resources.update_couldnt_ask
import com.accord.hhtransfer.resources.phone_app_picker_title
import com.accord.hhtransfer.resources.phone_app_not_apk
import com.accord.hhtransfer.resources.update_failed

/** The four steps of a HHTransfer self-update on a phone, in order. */
enum class SelfUpdateStage(val label: StringResource) {
    Check(Res.string.stage_check),
    Send(Res.string.stage_send),
    Install(Res.string.stage_install),
    Reconnect(Res.string.stage_reconnect),
}

/** Where a HHTransfer update is on one phone. */
sealed interface SelfUpdateStatus {
    data object Idle : SelfUpdateStatus
    data object ReadingVersion : SelfUpdateStatus
    data object Checking : SelfUpdateStatus

    /** [totalBytes] is 0 until the size is known. */
    data class Sending(val sentBytes: Long, val totalBytes: Long) : SelfUpdateStatus {
        val fraction: Float? get() = totalBytes.takeIf { it > 0 }?.let { (sentBytes.toFloat() / it).coerceIn(0f, 1f) }
    }

    data object Installing : SelfUpdateStatus

    /** The app was replaced and is starting again; the phone is being reconnected. */
    data object Reconnecting : SelfUpdateStatus

    /** [changed] is false when the phone came back with the version it had before. */
    data class Updated(val from: String, val to: String, val changed: Boolean) : SelfUpdateStatus

    /** [at] is null when it wasn't part of an update (a version check). */
    data class Failed(val reason: UiText, val at: SelfUpdateStage? = null) : SelfUpdateStatus

    val isBusy: Boolean get() = this is ReadingVersion || this is Checking || this is Sending || this is Installing || this is Reconnecting

    val stage: SelfUpdateStage?
        get() = when (this) {
            Checking -> SelfUpdateStage.Check
            is Sending -> SelfUpdateStage.Send
            Installing -> SelfUpdateStage.Install
            Reconnecting -> SelfUpdateStage.Reconnect
            is Failed -> at
            else -> null
        }
}

/** A phone in the list: connected now, or taking part in an update while it restarts. */
data class SelfUpdatePhone(val id: String, val label: String, val connected: Boolean)

data class SecureQtUpdateUiState(
    val connected: List<UsbDevice> = emptyList(),
    /** Every phone seen this session, so one restarting mid-update keeps its name and row. */
    val labels: Map<String, String> = emptyMap(),
    val selected: Set<String> = emptySet(),
    val versions: Map<String, InstalledApp> = emptyMap(),
    val progress: Map<String, SelfUpdateStatus> = emptyMap(),
    val apk: LocalFile? = null,
    val pickError: UiText? = null,
    /** Phones waiting for the "are you sure" answer. */
    val confirm: List<SelfUpdatePhone>? = null,
    /** Phones (by label) that kept the update from starting because they are transferring data; it only explains. */
    val blockedByTransfer: List<String>? = null,
) {
    fun statusOf(id: String): SelfUpdateStatus = progress[id] ?: SelfUpdateStatus.Idle

    val isBusy: Boolean get() = progress.values.any { it.isBusy }

    /** Connected phones, then any that left mid-update or finished one, so their result stays in view. */
    val phones: List<SelfUpdatePhone>
        get() {
            val ids = connected.map { it.id }.toSet()
            val inRun = progress.filter { (id, status) -> id !in ids && (status.stage != null || status is SelfUpdateStatus.Updated) }.keys
            return connected.map { SelfUpdatePhone(it.id, it.label, true) } + inRun.map { SelfUpdatePhone(it, labels[it] ?: it, false) }
        }

    val targets: List<SelfUpdatePhone> get() = phones.filter { it.connected && it.id in selected }
}

/**
 * Updates the HHTransfer app on connected phones from Settings, with no taps on the phones.
 * Phones update side by side; each restarts its app and reconnects on its own.
 */
class SecureQtUpdateViewModel(
    private val update: UpdateSecureQtOnTheGoUseCase,
    private val installs: AppInstallRepository,
    private val picker: LocalPathPicker,
    connections: ConnectionRepository,
    private val logger: AppLogger = NoOpLogger,
    /** The Transfers screen's queue, to tell when a phone is busy; null leaves the check out. */
    private val transfers: TransferScheduler? = null,
) : ViewModel() {

    private val _state = MutableStateFlow(SecureQtUpdateUiState())
    val state: StateFlow<SecureQtUpdateUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch { connections.devices.collect { all -> onDevicesChanged(all.filter { it.isConnected }) } }
    }

    /** New phones are ticked and asked their version; a phone restarting mid-update is left alone. */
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
                        installs.installedApp(id, AppUpdateTarget.SECUREQT_PACKAGE).fold(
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
            val picked = picker.pickFile(getString(Res.string.phone_app_picker_title), setOf(FileExtensions.APK)) ?: return@launch
            if (!picked.name.endsWith(FileExtensions.APK_SUFFIX, ignoreCase = true)) {
                _state.update { it.copy(pickError = uiText(Res.string.phone_app_not_apk, picked.name)) }
                return@launch
            }
            logger.i(TAG, "HHTransfer APK chosen: ${picked.path} (${picked.sizeBytes} bytes)")
            _state.update { it.copy(apk = LocalFile("", picked.name, picked.path, picked.sizeBytes), pickError = null) }
        }
    }

    fun clearApk() {
        if (!_state.value.isBusy) _state.update { it.copy(apk = null, pickError = null) }
    }

    fun askUpdate() {
        val state = _state.value
        if (state.apk == null || state.targets.isEmpty() || state.isBusy) return
        // HHTransfer restarts as it updates, which would cut off a transfer to that phone, so it isn't offered while one runs.
        val busy = state.targets.filter { phone -> transfers?.items?.value.orEmpty().any { it.deviceId == phone.id && !it.status.isFinished } }
        if (busy.isNotEmpty()) {
            logger.w(TAG, "HHTransfer update not started: ${busy.map { it.id }} transferring data")
            _state.update { it.copy(blockedByTransfer = busy.map { phone -> phone.label }) }
            return
        }
        _state.update { it.copy(confirm = state.targets) }
    }

    fun dismissBlockedByTransfer() = _state.update { it.copy(blockedByTransfer = null) }

    fun confirm(accept: Boolean) {
        val phones = _state.value.confirm ?: return
        val apk = _state.value.apk
        _state.update { it.copy(confirm = null) }
        if (!accept || apk == null) return
        logger.i(TAG, "HHTransfer update confirmed: ${apk.path} on ${phones.map { it.id }}")
        viewModelScope.launch {
            coroutineScope { phones.map { phone -> async { run(phone.id, apk.path) } }.awaitAll() }
        }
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
        const val TAG = "SecureQtUpdateVM"
    }
}
