package com.accord.hhtransfer.presentation.maps

import com.accord.hhtransfer.domain.model.MapMetadata
import com.accord.hhtransfer.domain.model.OfflineMapFile
import com.accord.hhtransfer.presentation.common.UiText

/** [file] is the map whose information is shown; [metadata] is set once it has been read. */
data class MapInfoUiState(
    val file: OfflineMapFile? = null,
    val metadata: MapMetadata? = null,
    val isLoading: Boolean = false,
    val error: UiText? = null,
)
