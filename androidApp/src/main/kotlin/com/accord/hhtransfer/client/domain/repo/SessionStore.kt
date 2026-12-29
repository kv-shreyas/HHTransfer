package com.accord.hhtransfer.client.domain.repo

import com.accord.hhtransfer.client.domain.model.UsbRole

/** What this device remembers about its connection between launches. */
interface SessionStore {
    var usbRole: UsbRole?

    /** Forgets everything saved. */
    fun clear()
}
