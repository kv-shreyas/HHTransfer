package com.accord.hhtransfer.presentation.files

import com.accord.hhtransfer.domain.model.RemoteFile
import com.accord.hhtransfer.presentation.common.UiText

/** [deviceId] is the device being browsed, or null when none is connected. */
data class FileBrowserUiState(
    val currentPath: String,
    val deviceId: String? = null,
    val files: List<RemoteFile> = emptyList(),
    val isLoading: Boolean = false,
    val message: UiText? = null,
)
