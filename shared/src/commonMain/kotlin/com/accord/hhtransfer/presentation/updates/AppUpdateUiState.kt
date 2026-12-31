package com.accord.hhtransfer.presentation.updates

import com.accord.hhtransfer.domain.model.FileExtensions
import com.accord.hhtransfer.domain.model.InstalledApp
import com.accord.hhtransfer.domain.model.LocalFile
import com.accord.hhtransfer.domain.model.OsUpdateCheck
import com.accord.hhtransfer.domain.model.UsbDevice
import com.accord.hhtransfer.domain.model.AppUpdateTarget
import com.accord.hhtransfer.domain.model.OsUpdateTarget
import com.accord.hhtransfer.presentation.common.UiText
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.update_kind_app
import com.accord.hhtransfer.resources.update_kind_firmware
import com.accord.hhtransfer.resources.update_kind_os
import kotlinx.coroutines.flow.update
import org.jetbrains.compose.resources.StringResource

/** The three steps every "on the Go" update goes through on a device, in order. */
enum class UpdateStage { Check, Send, Install }

/** Where an update is on one device. */
sealed interface DeviceUpdate {
    data object Idle : DeviceUpdate

    /** Only asking the device which SmartNav it has; no update is running. */
    data object ReadingVersion : DeviceUpdate
    data object Checking : DeviceUpdate

    /** Emptying the device's folder for this update first, as chosen. */
    data object Clearing : DeviceUpdate

    /** [totalBytes] is 0 until the size is known. */
    data class Uploading(val sentBytes: Long, val totalBytes: Long) : DeviceUpdate {
        /** Null until the size is known. */
        val fraction: Float? get() = totalBytes.takeIf { it > 0 }?.let { (sentBytes.toFloat() / it).coerceIn(0f, 1f) }
    }

    /**
     * Android installing the app, or the receiver being flashed. [percent] and [detail] are the
     * device's own progress, when it reports one (receiver firmware with a current transfer app).
     */
    data class Installing(val percent: Int? = null, val detail: UiText? = null) : DeviceUpdate
    /** [note] stands in for a version when there is none to show, e.g. "the new OS (restarting)". */
    data class Updated(val versionName: String, val note: UiText? = null) : DeviceUpdate

    /** [at] is the step that failed, or null when it wasn't part of an update (a version check). */
    data class Failed(val reason: UiText, val at: UpdateStage? = null) : DeviceUpdate

    val isBusy: Boolean get() = this is ReadingVersion || this is Checking || this is Clearing || this is Uploading || this is Installing

    /** The step an update is on, or null when no update is running on the device. */
    val stage: UpdateStage?
        get() = when (this) {
            Checking, Clearing -> UpdateStage.Check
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

    /** The folder on the device this update is sent to: the HHTransfer app's inbox, or update_engine's for the OS. */
    val deviceFolder: String
        get() = when (this) {
            App, Firmware -> AppUpdateTarget.INBOX
            Os -> OsUpdateTarget.DIRECTORY
        }
}

/** An update waiting for the "are you sure" answer: what, where to, and from which file. */
data class PendingUpdate(val kind: UpdateKind, val devices: List<UsbDevice>, val filePath: String)

/** A [kind] update that wasn't started because [busy] devices (by label) are transferring data. */
data class UpdateBlockedByTransfer(val kind: UpdateKind, val busy: List<String>)

data class AppUpdateUiState(
    /** Which SmartNav each device has, once asked. */
    val installed: Map<String, InstalledApp> = emptyMap(),
    val progress: Map<String, DeviceUpdate> = emptyMap(),
    val firmwareProgress: Map<String, DeviceUpdate> = emptyMap(),
    val osProgress: Map<String, DeviceUpdate> = emptyMap(),
    /** Each device's OS and whether it can take an OS update, once asked. */
    val osChecks: Map<String, OsUpdateCheck> = emptyMap(),
    /** Restart each device into the new OS as soon as it is applied. */
    val restartWhenDone: Boolean = true,
    /** Empty each device's folder for the update (see [UpdateKind.deviceFolder]) before sending to it; on unless switched off. */
    val clearFirst: Boolean = true,
    val confirm: PendingUpdate? = null,
    /** Shown instead of [confirm] while a target device is transferring data; it only explains. */
    val blockedByTransfer: UpdateBlockedByTransfer? = null,
    /** A file picked from this computer, used instead of the staged one. */
    val chosenFiles: Map<UpdateKind, LocalFile> = emptyMap(),
    /** Why the last pick wasn't taken, until the next pick. */
    val pickErrors: Map<UpdateKind, UiText> = emptyMap(),
) {
    /** One update at a time: the app and the receiver firmware share the device's USB link and SmartNav. */
    val isBusy: Boolean
        get() = progress.values.any { it.isBusy } || firmwareProgress.values.any { it.isBusy } || osProgress.values.any { it.isBusy }

    fun progressOf(deviceId: String): DeviceUpdate = progress[deviceId] ?: DeviceUpdate.Idle

    fun firmwareProgressOf(deviceId: String): DeviceUpdate = firmwareProgress[deviceId] ?: DeviceUpdate.Idle

    fun osProgressOf(deviceId: String): DeviceUpdate = osProgress[deviceId] ?: DeviceUpdate.Idle

    /** The file an update would use: the one chosen from this computer, otherwise the staged one. */
    fun fileFor(kind: UpdateKind, staged: LocalFile?): LocalFile? = chosenFiles[kind] ?: staged
}
