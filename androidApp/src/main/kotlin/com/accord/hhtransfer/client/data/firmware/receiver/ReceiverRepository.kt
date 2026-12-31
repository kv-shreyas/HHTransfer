package com.accord.hhtransfer.client.data.firmware.receiver

import kotlinx.coroutines.flow.StateFlow

/** The part of SmartNav_V3's ReceiverRepository the ported firmware code uses, with the same meaning. */
interface ReceiverRepository {
    /** Every receiver callback, as SmartNav keeps it: the latest block, replayed to new collectors. */
    val receiverData: StateFlow<ByteArray?>

    fun sendRawToReceiver(target: ReceiverTarget, data: ByteArray): Boolean

    /** Adds CR LF when missing, as SmartNav's ReceiverHelper does. */
    fun sendRawCommand(target: ReceiverTarget, command: String): Boolean

    fun enableMaintenanceMode(target: Int)

    fun disableMaintenanceMode()
}

/** SmartNav_V3 domain/repository/sdk/ReceiverTarget, unchanged. */
enum class ReceiverTarget(val target: Int) {
    L1(0),
    L5(1),

    /** ROM factory loader is physically on UART0 (the L5 maintenance channel). */
    UART0(1),
}
