package com.accord.hhtransfer.client.domain.repo

import com.accord.hhtransfer.client.domain.model.HostAccessory
import com.accord.hhtransfer.client.domain.model.LinkState
import com.accord.hhtransfer.client.domain.model.TransferProgress
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

/** The USB link to the desktop host: the cable, the accessory, its permission, and the client service. */
interface UsbLinkRepository {
    /** What the client service reports about the link. */
    val linkState: StateFlow<LinkState>

    /** The transfer the host is running on this device, if any. */
    val transferProgress: StateFlow<TransferProgress>

    val isServiceRunning: StateFlow<Boolean>

    /** Whether the service already holds an open link, so the screen should show it rather than reconnect. */
    fun isClientActive(): Boolean

    /** Emits whenever the cable is plugged in or out. */
    fun observeCable(): Flow<Boolean>

    fun isCableConnected(): Boolean

    /** The host on the cable, once it has switched this device into accessory mode; null before that. */
    fun findHost(): HostAccessory?

    fun hasPermission(host: HostAccessory): Boolean

    /** Asks the user for access to [host] and waits for the answer; true when it was granted. */
    suspend fun requestPermission(host: HostAccessory): Boolean

    /** Starts the client service on [host]; [linkState] follows its progress. */
    fun startClient(host: HostAccessory)

    /** Tells the host this device is going away. Best effort: a failure is ignored. */
    suspend fun sendDisconnectSignal()

    /** Closes the accessory without stopping the service. */
    fun closeLink()

    /** Stops the service and closes the accessory and the secure session. */
    fun resetClient()
}
