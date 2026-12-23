package com.accord.hhtransfer.presentation.updates

import com.accord.hhtransfer.domain.model.FileExtensions
import com.accord.hhtransfer.domain.model.InstalledApp
import com.accord.hhtransfer.domain.model.LocalFile
import com.accord.hhtransfer.domain.model.OsUpdateCheck
import com.accord.hhtransfer.domain.model.UsbDevice
import com.accord.hhtransfer.presentation.common.UiText
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.update_kind_app
import com.accord.hhtransfer.resources.update_kind_firmware
import com.accord.hhtransfer.resources.update_kind_os
import kotlinx.coroutines.flow.update
import org.jetbrains.compose.resources.StringResource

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
