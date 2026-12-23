package com.accord.hhtransfer.presentation.maps

import com.accord.hhtransfer.domain.model.OfflineMap
import com.accord.hhtransfer.domain.model.OfflineMapFile
import com.accord.hhtransfer.presentation.common.UiText

/**
 * [file] is the map chosen; [map] is set once it has opened. [style] names the theme a vector map is
 * drawn with when it isn't the map's own (a saved theme, or the one being edited).
 */
data class MapViewerUiState(
    val file: OfflineMapFile? = null,
    val style: String? = null,
    val map: OfflineMap? = null,
    val isOpening: Boolean = false,
    val error: UiText? = null,
)
