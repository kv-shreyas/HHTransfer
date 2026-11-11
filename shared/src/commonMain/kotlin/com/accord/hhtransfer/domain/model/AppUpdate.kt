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

/** How a receiver firmware update on a phone ended; [firmwareVersion] is what the phone read from the file's header. */
data class FirmwareOutcome(val updated: Boolean, val rejected: Boolean, val message: String, val firmwareVersion: String)

/** Where an "Update on the Go" run on one phone has got to. */
sealed interface UpdateStep {
    data object Checking : UpdateStep
    data class Uploading(val sentBytes: Long, val totalBytes: Long) : UpdateStep
    data object Installing : UpdateStep

    /** The receiver being flashed, as the phone reports it: [percent] is the overall 0..100. */
    data class Flashing(val percent: Int, val label: String) : UpdateStep
}

/**
 * How far a receiver firmware flash has got, as the SecureQT transfer app reports it while it runs.
 * [step] is the phone's step name (SmartNav's FirmwareUpgradeStep, or PREPARING before it starts).
 */
data class FirmwareProgress(val step: String, val percent: Int) {
    val label: String get() = STEP_LABELS[step] ?: step.lowercase().replace('_', ' ').replaceFirstChar { it.uppercase() }

    private companion object {
        val STEP_LABELS = mapOf(
            "IDLE" to "Starting",
            "PREPARING" to "Closing SmartNav and preparing the receiver",
            "VALIDATING_FILE" to "Checking the firmware file",
            "INITIALIZING" to "Preparing the receiver",
            "FACTORY_CONNECTING" to "Connecting to the receiver",
            "FACTORY_LOADING" to "Loading the receiver's updater",
            "REQUESTING_UPGRADE" to "Requesting the update",
            "ENTERING_SWUG_MODE" to "Entering update mode",
            "REQUESTING_CRC" to "Reading the receiver's checksums",
            "SENDING_CRC" to "Sending the configuration",
            "TRANSFERRING_DATA" to "Writing the firmware",
            "COMPLETING" to "Verifying after the receiver restarts",
            "SUCCESS" to "Done",
            "FAILED" to "Failed",
        )
    }
}
