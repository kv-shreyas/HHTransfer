package com.accord.hhtransfer.domain.model

/**
 * A handheld's antenna as SmartNav's Battery test shows it: the antenna in use, and whether each
 * antenna is shorted. A short is null where the device couldn't say.
 */
data class AntennaInfo(
    val antennaUsed: AntennaUsed,
    val internalShorted: Boolean?,
    val externalShorted: Boolean?,
) {
    val anyShorted: Boolean get() = internalShorted == true || externalShorted == true
}
