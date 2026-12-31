package com.accord.hhtransfer.client.domain.model.install

/** How installing an APK on this device ended. */
enum class AppInstallResult {
    /** Installed; the outcome carries the version now on the device. */
    Installed,

    /** Not attempted: wrong app, different signing key, older version, or the APK is missing. */
    Rejected,

    /** Android's installer refused or failed. */
    Failed,

    /** Android wants someone to confirm on the device: this app lacks the platform signature. */
    NeedsUserAction,
}
