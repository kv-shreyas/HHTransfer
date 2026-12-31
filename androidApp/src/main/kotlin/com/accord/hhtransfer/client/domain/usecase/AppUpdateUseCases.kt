package com.accord.hhtransfer.client.domain.usecase

import com.accord.hhtransfer.client.domain.model.SelfUpdateResult
import com.accord.hhtransfer.client.domain.repo.SelfUpdateCleanup
import com.accord.hhtransfer.client.domain.repo.SelfUpdateInstaller
import com.accord.hhtransfer.client.domain.repo.SmartNavUpdateCleanup
import javax.inject.Inject

/** Installs the update of this app the desktop copied to the device (the Install update button). */
class InstallSelfUpdateUseCase @Inject constructor(private val installer: SelfUpdateInstaller) {
    suspend operator fun invoke(): SelfUpdateResult = installer.install()
}

/** Run by the new version as it first starts: deletes the update APKs of this app that are now installed. */
class RemoveInstalledSelfUpdatesUseCase @Inject constructor(private val cleanup: SelfUpdateCleanup) {
    operator fun invoke() = cleanup.removeInstalledUpdates()
}

/** As the app starts: deletes SmartNav update APKs already installed, and those of each later SmartNav update. */
class StartSmartNavUpdateCleanupUseCase @Inject constructor(private val cleanup: SmartNavUpdateCleanup) {
    operator fun invoke() = cleanup.start()
}
