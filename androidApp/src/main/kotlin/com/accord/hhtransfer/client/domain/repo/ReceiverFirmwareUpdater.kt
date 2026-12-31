package com.accord.hhtransfer.client.domain.repo

import com.accord.hhtransfer.client.domain.model.firmware.FirmwareRunResult
import com.accord.hhtransfer.client.domain.model.firmware.FirmwareUpgradeStep

/** Updates the GNSS receiver's firmware from a file on this device; one update at a time. */
interface ReceiverFirmwareUpdater {
    /** Runs the update of [firmwarePath], reporting each step and its percent; the file is deleted once flashed. */
    suspend fun run(firmwarePath: String, onProgress: (step: FirmwareUpgradeStep, percent: Int) -> Unit): FirmwareRunResult
}
