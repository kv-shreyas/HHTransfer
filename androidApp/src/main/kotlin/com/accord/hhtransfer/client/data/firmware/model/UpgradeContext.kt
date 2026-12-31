// Ported verbatim from SmartNav_V3 domain/model/firmwareUpgrade/UpgradeContext.kt (package names only changed).
package com.accord.hhtransfer.client.data.firmware.model

data class UpgradeContext(
    val firmwareFile: FirmwareFile? = null,
    val currentPacketIndex: Int = 0,
    val useApplicationOnly: Boolean = false,
    val factoryLoadCompleted: Boolean = false,
    val pendingFactoryLoadIndicator: String? = null,
    val bootloaderCRC: ByteArray? = null,
    val protocolState: FirmwareProtocolState = FirmwareProtocolState.Inactive
) {
    fun reset() = copy(
        firmwareFile = null,
        currentPacketIndex = 0,
        useApplicationOnly = false,
        factoryLoadCompleted = false,
        pendingFactoryLoadIndicator = null,
        bootloaderCRC = null,
        protocolState = FirmwareProtocolState.Inactive
    )

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false

        other as UpgradeContext

        if (currentPacketIndex != other.currentPacketIndex) return false
        if (useApplicationOnly != other.useApplicationOnly) return false
        if (factoryLoadCompleted != other.factoryLoadCompleted) return false
        if (pendingFactoryLoadIndicator != other.pendingFactoryLoadIndicator) return false
        if (firmwareFile != other.firmwareFile) return false
        if (!bootloaderCRC.contentEquals(other.bootloaderCRC)) return false
        if (protocolState != other.protocolState) return false

        return true
    }

    override fun hashCode(): Int {
        var result = currentPacketIndex
        result = 31 * result + useApplicationOnly.hashCode()
        result = 31 * result + factoryLoadCompleted.hashCode()
        result = 31 * result + (pendingFactoryLoadIndicator?.hashCode() ?: 0)
        result = 31 * result + (firmwareFile?.hashCode() ?: 0)
        result = 31 * result + (bootloaderCRC?.contentHashCode() ?: 0)
        result = 31 * result + protocolState.hashCode()
        return result
    }
}
