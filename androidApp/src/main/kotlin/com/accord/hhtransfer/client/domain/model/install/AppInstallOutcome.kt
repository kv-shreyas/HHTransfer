package com.accord.hhtransfer.client.domain.model.install

/** An install's [result], why ([message], for people), and [app] as it is on the device afterwards. */
data class AppInstallOutcome(
    val result: AppInstallResult,
    val message: String,
    val app: InstalledApp,
)
