package com.accord.hhtransfer.client.domain.model.bist

/**
 * Which of the GNSS receiver's bands were heard from, as SmartNav_V3's receiver status has it: L1 (a
 * valid RMC, GGA, GSA or GSV sentence), and L5's NavIC SPS ($ANCIV) and RS ($ANMIL).
 */
data class ReceiverBands(val l1: Boolean = false, val l5Sps: Boolean = false, val l5Rs: Boolean = false) {
    /** SmartNav counts L5 as working only when both of its signals are heard. */
    val l5: Boolean get() = l5Sps && l5Rs
    val all: Boolean get() = l1 && l5
}
