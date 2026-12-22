package com.accord.hhtransfer.client.domain.repo

import com.accord.hhtransfer.client.domain.model.SelfUpdateResult

/** Installs the update package of this app that the desktop host copied to the phone. */
interface SelfUpdateInstaller {
    suspend fun install(): SelfUpdateResult
}
