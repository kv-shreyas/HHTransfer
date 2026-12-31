package com.accord.hhtransfer.client.domain.model

/** How installing this app's own update, copied over by the desktop host, went. */
sealed interface SelfUpdateResult {
    /** No update package was found; [expectedFile] in [folder] is where the host puts it. */
    data class NotFound(val expectedFile: String, val folder: String) : SelfUpdateResult

    /** Android needs "install unknown apps" allowed first; its settings screen has been opened. */
    data object NeedsInstallPermission : SelfUpdateResult

    /** Installed; Android restarts this app as the new version (this may never be seen). */
    data object Installed : SelfUpdateResult

    /** Android's installer is showing; it takes over from here. */
    data object InstallerOpened : SelfUpdateResult

    /** The installer couldn't be started. [reason] is the system's own message, for the record. */
    data class Failed(val reason: String) : SelfUpdateResult
}
