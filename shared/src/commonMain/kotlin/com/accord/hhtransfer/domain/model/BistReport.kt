package com.accord.hhtransfer.domain.model

/** A handheld's built-in self-test: every check's result, in SmartNav's order. */
data class BistReport(val results: List<BistResult>) {
    val problems: Int get() = results.count { it.outcome.isProblem }

    /** The device was in standby (SmartNav's power mode), so SmartNav's standby checks are off. */
    val inStandby: Boolean get() = results.any { it.outcome == BistOutcome.Off }

    /** SmartNav's GNSS error code (E01001 L1, E01002 L5, E01003 both), when the receiver has one. */
    val gnssErrorCode: String?
        get() = results.firstOrNull { it.check == BistCheck.GnssReceiver && it.outcome != BistOutcome.Healthy }?.detail
}
