package com.accord.hhtransfer.client.domain.repo

import com.accord.hhtransfer.client.domain.model.install.AppInstallOutcome
import com.accord.hhtransfer.client.domain.model.install.InstalledApp

/** Installs and updates apps on this device, and says what is installed. */
interface AppInstaller {
    fun installedApp(packageName: String): InstalledApp

    /**
     * Checks the APK at [apkPath] is [expectedPackage] (any, when empty), signed like the installed copy
     * and not older, then installs it. [beforeSelfReplace] runs, with the version coming in, just before
     * an update to this app itself commits: Android stops the app then, so nothing after it runs.
     */
    suspend fun install(
        apkPath: String,
        expectedPackage: String,
        beforeSelfReplace: suspend (InstalledApp) -> Unit = {},
    ): AppInstallOutcome
}
