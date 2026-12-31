package com.accord.hhtransfer.client.domain.model.install

/** An app as installed on this device, or [installed] false when it isn't there. */
data class InstalledApp(
    val packageName: String,
    val installed: Boolean,
    val versionCode: Long = 0,
    val versionName: String = "",
)
