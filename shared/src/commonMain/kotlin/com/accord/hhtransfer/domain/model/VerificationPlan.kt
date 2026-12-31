package com.accord.hhtransfer.domain.model

/**
 * What Verification checks on each device: the [versions] given; when [stagedFiles] is on, that the
 * staged database, maps and passwords are on it at the same size; and when [bist] is on, that BIST
 * finds it healthy.
 */
data class VerificationPlan(
    val versions: ExpectedVersions = ExpectedVersions(),
    val stagedFiles: Boolean = true,
    val bist: Boolean = true,
) {
    val isEmpty: Boolean get() = versions.isEmpty && !stagedFiles && !bist
}
