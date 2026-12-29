package com.accord.hhtransfer.domain.model

/** An app as installed on a device, or [installed] false when it isn't there. */
data class InstalledApp(val packageName: String, val installed: Boolean, val versionCode: Long = 0, val versionName: String = "")

/**
 * [Restarting]: the HHTransfer app is updating itself and is about to be stopped by Android; the
 * outcome's app is the version being installed. Only a HHTransfer recent enough to say so sends it.
 */
enum class InstallResult { Installed, Rejected, Failed, NeedsUserAction, Restarting }

/** How an install on a device ended, and what is installed now. */
data class InstallOutcome(val result: InstallResult, val message: String, val app: InstalledApp)

/** Where "Update on the Go" puts things on the device. */
object AppUpdateTarget {
    /** SmartNav's package; installed by the HHTransfer app, so SmartNav itself is never changed. */
    const val SMARTNAV_PACKAGE = "com.example.smartnav_v3"

    /** The HHTransfer app's own folder, which it can always read; the APK waits here to be installed. */
    const val INBOX = "${SmartNavLayout.SDCARD_ROOT}/Android/data/com.accord.hhtransfer.client/files/HHTransfer"

    const val APK_NAME = "smartnav_update.apk"

    /** The HHTransfer app itself: it can update itself, restarting as Android replaces it. */
    const val HHTRANSFER_PACKAGE = "com.accord.hhtransfer.client"

    /** The name a HHTransfer update is uploaded under, in [INBOX]. */
    const val HHTRANSFER_APK_NAME = "hhtransfer_update.apk"

    /**
     * Where a pushed HHTransfer APK is copied, under its own name: the device's Download folder, which
     * its Files app shows, so it can be installed there with a tap whenever suits.
     */
    const val HHTRANSFER_PUSH_DIR = "${SmartNavLayout.SDCARD_ROOT}/Download/HHTransfer"

    /** The name the receiver firmware is uploaded under, in [INBOX]. */
    const val FIRMWARE_NAME = "receiver_firmware.bin"
}

/** How a receiver firmware update on a device ended; [firmwareVersion] is what the device read from the file's header. */
data class FirmwareOutcome(val updated: Boolean, val rejected: Boolean, val message: String, val firmwareVersion: String)

/** Where an "Update on the Go" run on one device has got to. */
/** What is being flashed: a receiver firmware step by its code (TRANSFERRING_DATA), or the device's own words for an OS update step. */
sealed interface FlashStage {
    data class Firmware(val step: String) : FlashStage
    data object OsStarting : FlashStage
    data object OsRestarting : FlashStage
    data class Device(val text: String) : FlashStage
}

sealed interface UpdateStep {
    data object Checking : UpdateStep
    data class Uploading(val sentBytes: Long, val totalBytes: Long) : UpdateStep
    data object Installing : UpdateStep

    /** The receiver being flashed, as the device reports it: [percent] is the overall 0..100. */
    data class Flashing(val percent: Int, val stage: FlashStage) : UpdateStep

    /** The HHTransfer app was replaced and is restarting; waiting for the device to reconnect. */
    data object Reconnecting : UpdateStep
}

/**
 * How far a receiver firmware flash has got, as the HHTransfer app reports it while it runs.
 * [step] is the device's step name (SmartNav's FirmwareUpgradeStep, or PREPARING before it starts).
 */
data class FirmwareProgress(val step: String, val percent: Int)

/** How a HHTransfer self-update ended: what was installed before, and what answered after it restarted. */
data class SelfUpdateOutcome(val before: InstalledApp, val after: InstalledApp) {
    /** False when the device came back with the same version, as when the APK was that version too. */
    val changed: Boolean get() = after.versionCode != before.versionCode || after.versionName != before.versionName
}

/** Where "OS Update on the Go" puts the A/B OTA files on the device, as SmartNav's OsUpdateManager expects them. */
object OsUpdateTarget {
    const val DIRECTORY = "${SmartNavLayout.SDCARD_ROOT}/${SmartNavLayout.OS_UPDATE_DIR}"
    const val PAYLOAD = "payload.bin"
    const val PROPERTIES = "payload_properties.txt"
}

/**
 * Whether a device can take an OS update now. [reachable] is false when the HHTransfer app can't reach
 * Android's update_engine ([message] says why); [pendingRestart] when an update is already applied.
 */
data class OsUpdateCheck(val reachable: Boolean, val osVersion: String, val pendingRestart: Boolean, val message: String)

/** How an OS update on a device ended. [applied]: written to the spare slot; [restarted]: the device was told to boot into it. */
data class OsUpdateOutcome(val applied: Boolean, val rejected: Boolean, val message: String, val osVersionBefore: String, val restarted: Boolean = false)

/** How far update_engine has got, as the device reports it: [percent] is the overall 0..100. */
data class OsUpdateProgress(val percent: Int, val label: String)
