package com.accord.hhtransfer.presentation.maps

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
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

/** [file] is the map chosen; [map] is set once it has opened. */
data class MapViewerUiState(
    val file: OfflineMapFile? = null,
    val map: OfflineMap? = null,
    val isOpening: Boolean = false,
    val error: String? = null,
)

/** Opens one offline map at a time for the Maps screen's preview. */
class MapViewerViewModel(
    private val repository: OfflineMapRepository,
    private val pathPicker: LocalPathPicker,
) : ViewModel() {

    private val _state = MutableStateFlow(MapViewerUiState())
    val state: StateFlow<MapViewerUiState> = _state.asStateFlow()

    fun open(file: OfflineMapFile) {
        val current = _state.value
        if (current.file?.path == file.path && current.error == null) return
        current.map?.close()
        _state.value = MapViewerUiState(file = file, isOpening = true)
        viewModelScope.launch {
            val result = repository.open(file)
            // Another map may have been chosen while this one was opening.
            if (_state.value.file?.path != file.path) {
                result.getOrNull()?.close()
                return@launch
            }
            _state.update { state ->
                result.fold(
                    onSuccess = { state.copy(map = it, isOpening = false) },
                    onFailure = { state.copy(isOpening = false, error = it.message ?: "Couldn't open ${file.name}.") },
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
                _state.update { it.copy(error = "${picked.name} isn't a map. Choose a Mapsforge .map file or an MBTiles .mbtiles file.") }
                return@launch
            }
            open(OfflineMapFile(picked.name, picked.path, kind, location = picked.path.substringBeforeLast('/', "")))
        }
    }

    fun dismissError() = _state.update { it.copy(error = null) }

    fun close() {
        _state.value.map?.close()
        _state.value = MapViewerUiState()
    }

    override fun onCleared() {
        _state.value.map?.close()
    }
}
