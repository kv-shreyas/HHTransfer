package com.accord.hhtransfer.presentation.devicemanagement

import com.accord.hhtransfer.domain.model.DeviceInfo
import com.accord.hhtransfer.presentation.common.UiText

/** Device info for each connected phone that has been asked, by device ID. */
data class DeviceInfoUiState(
    val phones: Map<String, PhoneInfoState> = emptyMap(),
)

/** One phone's details: [info] as last read (kept while a refresh runs), or why it couldn't be read. */
data class PhoneInfoState(
    val isLoading: Boolean = false,
    val info: DeviceInfo? = null,
    val error: UiText? = null,
)
