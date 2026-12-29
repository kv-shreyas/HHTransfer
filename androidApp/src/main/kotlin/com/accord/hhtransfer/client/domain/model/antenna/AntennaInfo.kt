package com.accord.hhtransfer.client.domain.model.antenna

/**
 * The Antenna section of SmartNav_V3's Battery test: the antenna in use, and whether each antenna is
 * shorted. A short is null where the ROM's antenna service couldn't say.
 */
data class AntennaInfo(
    val antennaUsed: AntennaUsed,
    val internalShorted: Boolean?,
    val externalShorted: Boolean?,
)
