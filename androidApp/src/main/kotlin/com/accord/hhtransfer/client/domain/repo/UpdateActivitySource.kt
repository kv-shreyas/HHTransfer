package com.accord.hhtransfer.client.domain.repo

import com.accord.hhtransfer.client.domain.model.UpdateActivity
import kotlinx.coroutines.flow.StateFlow

/** The "on the Go" update the host is running on this device, for the snackbar. */
interface UpdateActivitySource {
    /** The update in progress or just finished; null when there is none. */
    val current: StateFlow<UpdateActivity?>

    /** Takes it off the screen. */
    fun dismiss()
}
