package com.accord.hhtransfer.presentation.maps

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.accord.hhtransfer.domain.model.MapMetadata
import com.accord.hhtransfer.domain.model.OfflineMapFile
import com.accord.hhtransfer.domain.repository.MapMetadataReader
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** [file] is the map whose information is shown; [metadata] is set once it has been read. */
data class MapInfoUiState(
    val file: OfflineMapFile? = null,
    val metadata: MapMetadata? = null,
    val isLoading: Boolean = false,
    val error: String? = null,
)

/** The Map preview's "Map information": what a raster or vector map file says about itself. */
class MapInfoViewModel(private val reader: MapMetadataReader) : ViewModel() {

    private val _state = MutableStateFlow(MapInfoUiState())
    val state: StateFlow<MapInfoUiState> = _state.asStateFlow()

    private var reading: Job? = null

    /** Reads [file] afresh, so a file changed on disk shows as it is now. */
    fun show(file: OfflineMapFile) {
        reading?.cancel()
        _state.value = MapInfoUiState(file = file, isLoading = true)
        reading = viewModelScope.launch {
            val result = reader.read(file)
            _state.update { state ->
                if (state.file?.path != file.path) return@update state
                result.fold(
                    onSuccess = { state.copy(metadata = it, isLoading = false) },
                    onFailure = { state.copy(isLoading = false, error = it.message ?: "${file.name} couldn't be read.") },
                )
            }
        }
    }

    fun close() {
        reading?.cancel()
        _state.value = MapInfoUiState()
    }
}
