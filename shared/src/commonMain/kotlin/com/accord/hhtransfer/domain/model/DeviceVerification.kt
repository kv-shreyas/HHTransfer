package com.accord.hhtransfer.domain.model

/**
 * A device checked against a [VerificationPlan]: its versions against the expected ones, [staged]
 * and [bist] (each null when not part of the plan). It passes when every check does. [serialNumber]
 * tells which handheld it was: null when the device couldn't read it.
 */
data class DeviceVerification(
    val checks: List<VersionCheck>,
    val bist: BistVerification? = null,
    val serialNumber: String? = null,
    val staged: StagedFilesCheck? = null,
) {
    val passed: Boolean
        get() = (checks.isNotEmpty() || staged != null || bist != null) &&
            checks.all { it.passed } && staged?.passed != false && bist?.passed != false

    val failures: Int get() = checks.count { !it.passed } + listOf(staged?.passed, bist?.passed).count { it == false }
}
