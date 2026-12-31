package com.accord.hhtransfer.domain.model

/** One device's verification as exported: its name here, when it was checked (as shown), and the result. */
data class VerificationRecord(val device: String, val verifiedAt: String, val verification: DeviceVerification) {
    /** What the row is filed under: the serial number, or the device's name when it couldn't be read. */
    val key: String get() = verification.serialNumber ?: device
}
