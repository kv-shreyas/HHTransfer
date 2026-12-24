package com.accord.hhtransfer.presentation.devicemanagement

import com.accord.hhtransfer.domain.model.StorageReport
import com.accord.hhtransfer.presentation.common.UiText

/** How much of each connected phone SmartNav takes, by device ID, for the phones that have been read. */
data class DeviceStorageUiState(
    val phones: Map<String, PhoneStorageState> = emptyMap(),
) {
    /** The one phone's SmartNav total, when exactly one has been read (the Overview's Device tile). */
    val singleUsedBytes: Long? get() = phones.values.mapNotNull { it.report }.singleOrNull()?.totalBytes
}

/** One phone's storage: [report] as last read (kept while it is read again), or why it couldn't be read. */
data class PhoneStorageState(
    val isCalculating: Boolean = false,
    val report: StorageReport? = null,
    val error: UiText? = null,
)
