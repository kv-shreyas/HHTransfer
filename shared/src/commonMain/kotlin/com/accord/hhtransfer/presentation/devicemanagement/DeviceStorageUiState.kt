package com.accord.hhtransfer.presentation.devicemanagement

import com.accord.hhtransfer.domain.model.StorageReport
import com.accord.hhtransfer.presentation.common.UiText

/** How much of each connected device SmartNav takes, by device ID, for the devices that have been read. */
data class DeviceStorageUiState(
    val devices: Map<String, DeviceStorageState> = emptyMap(),
) {
    /** The one device's SmartNav total, when exactly one has been read (the Overview's Device tile). */
    val singleUsedBytes: Long? get() = devices.values.mapNotNull { it.report }.singleOrNull()?.totalBytes
}

/** One device's storage: [report] as last read (kept while it is read again), or why it couldn't be read. */
data class DeviceStorageState(
    val isCalculating: Boolean = false,
    val report: StorageReport? = null,
    val error: UiText? = null,
)
