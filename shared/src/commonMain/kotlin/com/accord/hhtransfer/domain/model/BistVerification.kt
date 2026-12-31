package com.accord.hhtransfer.domain.model

/**
 * BIST's overall result on a device. It has no expected value: it passes when no check found a fault
 * (a check that couldn't say, or is off in standby, isn't one). [report] is null when BIST couldn't be run.
 */
data class BistVerification(val report: BistReport?) {
    val passed: Boolean get() = report != null && report.problems == 0
}
