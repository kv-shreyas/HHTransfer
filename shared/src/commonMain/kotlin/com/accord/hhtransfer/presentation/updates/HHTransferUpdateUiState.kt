package com.accord.hhtransfer.presentation.updates

import com.accord.hhtransfer.domain.model.InstalledApp
import com.accord.hhtransfer.domain.model.LocalFile
import com.accord.hhtransfer.domain.model.UsbDevice
import com.accord.hhtransfer.presentation.common.UiText
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.stage_check
import com.accord.hhtransfer.resources.stage_install
import com.accord.hhtransfer.resources.stage_reconnect
import com.accord.hhtransfer.resources.stage_send
import kotlinx.coroutines.flow.update
import org.jetbrains.compose.resources.StringResource

/** The four steps of a HHTransfer self-update on a device, in order. */
enum class SelfUpdateStage(val label: StringResource) {
    Check(Res.string.stage_check),
    Send(Res.string.stage_send),
    Install(Res.string.stage_install),
    Reconnect(Res.string.stage_reconnect),
}

/** Where a HHTransfer update is on one device. */
sealed interface SelfUpdateStatus {
    data object Idle : SelfUpdateStatus
    data object ReadingVersion : SelfUpdateStatus
    data object Checking : SelfUpdateStatus

    /** Emptying the device's update folder first, as chosen. */
    data object Clearing : SelfUpdateStatus

    /** [totalBytes] is 0 until the size is known. */
    data class Sending(val sentBytes: Long, val totalBytes: Long) : SelfUpdateStatus {
        val fraction: Float? get() = totalBytes.takeIf { it > 0 }?.let { (sentBytes.toFloat() / it).coerceIn(0f, 1f) }
    }

    data object Installing : SelfUpdateStatus

    /** The app was replaced and is starting again; the device is being reconnected. */
    data object Reconnecting : SelfUpdateStatus

    /** [changed] is false when the device came back with the version it had before. */
    data class Updated(val from: String, val to: String, val changed: Boolean) : SelfUpdateStatus

    /** A push finished: the APK is at [path] on the device, waiting to be installed there. */
    data class Pushed(val path: String) : SelfUpdateStatus

    /** [at] is null when it wasn't part of an update (a version check). */
    data class Failed(val reason: UiText, val at: SelfUpdateStage? = null) : SelfUpdateStatus

    val isBusy: Boolean get() = this is ReadingVersion || this is Checking || this is Clearing || this is Sending || this is Installing || this is Reconnecting

    val stage: SelfUpdateStage?
        get() = when (this) {
            Checking, Clearing -> SelfUpdateStage.Check
            is Sending -> SelfUpdateStage.Send
            Installing -> SelfUpdateStage.Install
            Reconnecting -> SelfUpdateStage.Reconnect
            is Failed -> at
            else -> null
        }
}

/** A device in the list: connected now, or taking part in an update while it restarts. */
data class SelfUpdateDevice(val id: String, val label: String, val connected: Boolean)

data class HHTransferUpdateUiState(
    val connected: List<UsbDevice> = emptyList(),
    /** Every device seen this session, so one restarting mid-update keeps its name and row. */
    val labels: Map<String, String> = emptyMap(),
    val selected: Set<String> = emptySet(),
    val versions: Map<String, InstalledApp> = emptyMap(),
    val progress: Map<String, SelfUpdateStatus> = emptyMap(),
    val apk: LocalFile? = null,
    /** Whether the APK is installed on the go or only pushed, as chosen. */
    val method: UpdateMethod = UpdateMethod.OnTheGo,
    /** How the last run went on, so its rows show its own steps after the choice changes. */
    val runMethod: UpdateMethod = UpdateMethod.OnTheGo,
    /** Whether each device's update folder is emptied before anything is sent to it; on unless unticked. */
    val clearFirst: Boolean = true,
    val pickError: UiText? = null,
    /** Devices waiting for the "are you sure" answer. */
    val confirm: List<SelfUpdateDevice>? = null,
    /** Devices (by label) that kept the update from starting because they are transferring data; it only explains. */
    val blockedByTransfer: List<String>? = null,
) {
    fun statusOf(id: String): SelfUpdateStatus = progress[id] ?: SelfUpdateStatus.Idle

    val isBusy: Boolean get() = progress.values.any { it.isBusy }

    /** Connected devices, then any that left mid-update or finished one, so their result stays in view. */
    val devices: List<SelfUpdateDevice>
        get() {
            val ids = connected.map { it.id }.toSet()
            val inRun = progress.filter { (id, status) -> id !in ids && (status.stage != null || status is SelfUpdateStatus.Updated || status is SelfUpdateStatus.Pushed) }.keys
            return connected.map { SelfUpdateDevice(it.id, it.label, true) } + inRun.map { SelfUpdateDevice(it, labels[it] ?: it, false) }
        }

    val targets: List<SelfUpdateDevice> get() = devices.filter { it.connected && it.id in selected }
}
