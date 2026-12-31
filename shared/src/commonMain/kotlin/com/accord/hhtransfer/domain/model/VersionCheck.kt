package com.accord.hhtransfer.domain.model

/**
 * One version on one device against the one expected. It passes when they are the same, spaces
 * around them and letter case aside; a version the device couldn't read ([actual] null) fails.
 */
data class VersionCheck(val field: VersionField, val expected: String, val actual: String?) {
    val passed: Boolean get() = actual != null && actual.trim().equals(expected.trim(), ignoreCase = true)
}
