package com.accord.hhtransfer.presentation.tools

import com.accord.hhtransfer.domain.model.DeviceVerification
import com.accord.hhtransfer.domain.model.UsbDevice
import com.accord.hhtransfer.domain.model.VerificationPlan
import com.accord.hhtransfer.presentation.common.UiText

/**
 * The Verification tool: what is to be checked (the versions entered, and BIST), and each device's last
 * check, by device id. A device not in [runs] hasn't been checked. [verifiedAgainst] is what the last
 * Verify used: the results stay with it while the plan is edited, and a device ticked later is checked
 * against it. Export adds the results to [runningFile] (an Excel workbook) by default.
 */
data class VerificationToolUiState(
    val plan: VerificationPlan = VerificationPlan(),
    val runs: Map<String, LiveRead<DeviceVerification>> = emptyMap(),
    val verifiedAgainst: VerificationPlan? = null,
    /** Where Export adds the results, as chosen the first time; null until then. */
    val runningFile: String? = null,
    val isExporting: Boolean = false,
    /** How the last export went, until dismissed. */
    val message: UiText? = null,
) {
    fun isRunning(deviceId: String): Boolean = runs[deviceId] == LiveRead.Reading

    fun resultOf(deviceId: String): DeviceVerification? = (runs[deviceId] as? LiveRead.Read)?.value

    val canVerify: Boolean get() = !plan.isEmpty

    /** The plan no longer says what the results were checked against. */
    val isOutdated: Boolean get() = verifiedAgainst != null && verifiedAgainst != plan

    /** The running file's name, as shown. */
    val runningFileName: String? get() = runningFile?.let(::fileNameOf)

    /** Whether any of [devices] has a result to export. */
    fun canExport(devices: List<UsbDevice>): Boolean = !isExporting && devices.any { resultOf(it.id) != null }

    fun passedOf(devices: List<UsbDevice>): Int = devices.count { resultOf(it.id)?.passed == true }

    /** Failed a check, or couldn't be read. */
    fun failedOf(devices: List<UsbDevice>): Int = devices.count { device ->
        when (val run = runs[device.id]) {
            is LiveRead.Read -> !run.value.passed
            is LiveRead.Failed -> true
            else -> false
        }
    }
}

/** The last part of [path], on any system's separators. */
internal fun fileNameOf(path: String): String = path.substringAfterLast('/').substringAfterLast('\\')
