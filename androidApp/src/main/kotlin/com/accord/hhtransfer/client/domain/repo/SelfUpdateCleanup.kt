package com.accord.hhtransfer.client.domain.repo

/**
 * Deletes the update packages of this app left on the device once they are installed: Android stops
 * the app as an update commits, so this runs in the new version, as it first starts.
 */
interface SelfUpdateCleanup {
    fun removeInstalledUpdates()
}
