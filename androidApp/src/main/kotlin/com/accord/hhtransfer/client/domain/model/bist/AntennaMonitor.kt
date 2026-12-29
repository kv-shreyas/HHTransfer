package com.accord.hhtransfer.client.domain.model.bist

import com.accord.hhtransfer.client.domain.model.antenna.AntennaUsed

/** The ROM antenna service's state: the antenna in use, and whether each antenna is detected and shorted. */
data class AntennaMonitor(
    val used: AntennaUsed,
    val internalDetected: Boolean,
    val externalDetected: Boolean,
    val internalShorted: Boolean,
    val externalShorted: Boolean,
)
