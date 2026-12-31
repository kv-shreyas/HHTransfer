package com.accord.hhtransfer.client.domain.model.firmware

/** How a receiver firmware update ended. [firmwareVersion] is the file's, as its header states it. */
data class FirmwareRunResult(val outcome: Outcome, val message: String, val firmwareVersion: String = "") {
    enum class Outcome { UPDATED, REJECTED, FAILED }
}
