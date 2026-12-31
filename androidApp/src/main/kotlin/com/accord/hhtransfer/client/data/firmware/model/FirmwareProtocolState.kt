// Ported verbatim from SmartNav_V3 domain/model/firmwareUpgrade/FirmwareProtocolState.kt (package names only changed).
package com.accord.hhtransfer.client.data.firmware.model

/** The single receiver response currently permitted by the firmware session. */
sealed interface FirmwareProtocolState {
    data object Inactive : FirmwareProtocolState
    data class WaitingForSwugInit(
        val postResetVerification: Boolean
    ) : FirmwareProtocolState

    data class WaitingForCrc(val postResetVerification: Boolean) : FirmwareProtocolState
    data object FactoryLoading : FirmwareProtocolState
    data object WaitingForSwugMode : FirmwareProtocolState
    data class WaitingForPacketAck(
        val packetIndex: Int,
        val attempt: Int,
        val isLastPacket: Boolean
    ) : FirmwareProtocolState

    data object Restarting : FirmwareProtocolState
    data object Complete : FirmwareProtocolState
    data object Failed : FirmwareProtocolState
}
