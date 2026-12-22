package com.accord.hhtransfer.presentation.maps

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.accord.hhtransfer.domain.model.MapStyle
import com.accord.hhtransfer.domain.model.OfflineMap
import com.accord.hhtransfer.domain.model.OfflineMapFile
import com.accord.hhtransfer.domain.model.OfflineMapKind
import com.accord.hhtransfer.domain.repository.OfflineMapRepository
import com.accord.hhtransfer.presentation.port.LocalPathPicker
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import com.accord.hhtransfer.presentation.common.UiText
import com.accord.hhtransfer.presentation.common.toUiText
import com.accord.hhtransfer.presentation.common.uiText
import com.accord.hhtransfer.presentation.common.asUiText
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.map_couldnt_open
import com.accord.hhtransfer.resources.map_not_a_map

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

/** Opens one offline map at a time for the Maps screen's preview. */
class MapViewerViewModel(
    private val repository: OfflineMapRepository,
    private val pathPicker: LocalPathPicker,
) : ViewModel() {

    private val _state = MutableStateFlow(MapViewerUiState())
    val state: StateFlow<MapViewerUiState> = _state.asStateFlow()

    // Counts opens, so one that finishes after a newer one was asked for is closed, not shown.
    private var request = 0

    /** Opens [file], drawn with [style] instead of its own theme when given. */
    fun open(file: OfflineMapFile, style: MapStyle? = null) {
        val current = _state.value
        if (style == null && current.style == null && current.file?.path == file.path && current.error == null) return
        current.map?.close()
        _state.value = MapViewerUiState(file = file, style = style?.name, isOpening = true)
        load(file, style)
    }

    /**
     * Draws the open vector map with [style], or its own theme again when null. The map stays on
     * screen until the new look is ready, so editing a theme doesn't make the map flash.
     */
    fun restyle(style: MapStyle?) {
        val file = _state.value.file ?: return
        _state.update { it.copy(style = style?.name, isOpening = true, error = null) }
        load(file, style)
    }

    /**
     * Shows a map opened another way, such as several raster maps combined, named [file]. The map on
     * screen stays until it is ready.
     */
    fun show(file: OfflineMapFile, open: suspend () -> Result<OfflineMap>) {
        _state.update { it.copy(file = file, style = null, isOpening = true, error = null) }
        load(file, open)
    }

    private fun load(file: OfflineMapFile, style: MapStyle?) =
        load(file) { if (style == null) repository.open(file) else repository.openStyled(file, style) }

    private fun load(file: OfflineMapFile, open: suspend () -> Result<OfflineMap>) {
        val id = ++request
        viewModelScope.launch {
            val result = open()
            if (id != request) {
                result.getOrNull()?.close()
                return@launch
            }
            // The map that stayed on screen while this one opened.
            _state.value.map?.close()
            _state.update { state ->
                result.fold(
                    onSuccess = { state.copy(map = it, isOpening = false) },
                    onFailure = { state.copy(map = null, isOpening = false, error = it.toUiText(uiText(Res.string.map_couldnt_open, file.name))) },
                )
            }
        }
    }

    /** Opens a map that is not in the workspace. */
    fun openFromDisk() {
        viewModelScope.launch {
            val picked = pathPicker.pickFile() ?: return@launch
            val kind = OfflineMapKind.of(picked.name)
            if (kind == null) {
                _state.update { it.copy(error = uiText(Res.string.map_not_a_map, picked.name)) }
                return@launch
            }
            open(OfflineMapFile(picked.name, picked.path, kind, location = picked.path.substringBeforeLast('/', "")))
        }
    }

    fun dismissError() = _state.update { it.copy(error = null) }

    fun close() {
        request++
        _state.value.map?.close()
        _state.value = MapViewerUiState()
    }

    override fun onCleared() {
        _state.value.map?.close()
    }
}
