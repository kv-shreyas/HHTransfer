package com.accord.hhtransfer.domain.model

/** An app as installed on a phone, or [installed] false when it isn't there. */
data class InstalledApp(val packageName: String, val installed: Boolean, val versionCode: Long = 0, val versionName: String = "")

enum class InstallResult { Installed, Rejected, Failed, NeedsUserAction }

/** How an install on a phone ended, and what is installed now. */
data class InstallOutcome(val result: InstallResult, val message: String, val app: InstalledApp)

/** Where "Update on the Go" puts things on the phone. */
object AppUpdateTarget {
    /** SmartNav's package; installed by the SecureQT transfer app, so SmartNav itself is never changed. */
    const val SMARTNAV_PACKAGE = "com.example.smartnav_v3"

    /** The SecureQT transfer app's own folder, which it can always read; the APK waits here to be installed. */
    const val INBOX = "/sdcard/Android/data/com.example.securequicktransferapp/files/HHTransfer"

    const val APK_NAME = "smartnav_update.apk"

    /** The name the receiver firmware is uploaded under, in [INBOX]. */
    const val FIRMWARE_NAME = "receiver_firmware.bin"
}

/** How a receiver firmware update on a phone ended; [firmwareVersion] is the file's. */
data class FirmwareOutcome(val updated: Boolean, val rejected: Boolean, val message: String, val firmwareVersion: String)

/** Where an "Update on the Go" run on one phone has got to. */
sealed interface UpdateStep {
    data object Checking : UpdateStep
    data class Uploading(val sentBytes: Long, val totalBytes: Long) : UpdateStep
    data object Installing : UpdateStep
}
