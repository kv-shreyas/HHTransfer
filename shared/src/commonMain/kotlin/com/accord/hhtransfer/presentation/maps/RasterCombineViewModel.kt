package com.accord.hhtransfer.presentation.maps

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.accord.hhtransfer.domain.model.CombineLayer
import com.accord.hhtransfer.domain.model.CombineProgress
import com.accord.hhtransfer.domain.model.CombinedMapNames
import com.accord.hhtransfer.domain.model.OfflineMapFile
import com.accord.hhtransfer.domain.model.OfflineMapInfo
import com.accord.hhtransfer.domain.model.OfflineMapKind
import com.accord.hhtransfer.domain.repository.RasterMapCombiner
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** What to tell the person once a save has finished or failed. [saved] is the new map. */
data class CombineNotice(val title: String, val message: String, val isError: Boolean = false, val saved: OfflineMapFile? = null)

/**
 * Combining raster maps. [selected] is in priority order: where two maps overlap, the one earlier in
 * the list wins. [available] are the staging folder's raster maps.
 */
data class CombineUiState(
    val isActive: Boolean = false,
    val available: List<OfflineMapFile> = emptyList(),
    val selected: List<OfflineMapFile> = emptyList(),
    /** Each chosen map's opacity (0 to 1) by path, where it lies over a map below; 1 when not set. */
    val opacity: Map<String, Float> = emptyMap(),
    /** Each chosen map's area and zoom levels by path, once read, to show where and when it is drawn. */
    val coverage: Map<String, OfflineMapInfo> = emptyMap(),
    val name: String = "",
    /** Once the name is typed, it is no longer suggested from the maps chosen. */
    val nameTyped: Boolean = false,
    val progress: CombineProgress? = null,
    val isSaving: Boolean = false,
    val notice: CombineNotice? = null,
) {
    val nameProblem: String? get() = if (selected.size < 2) null else CombinedMapNames.problem(name, available)
    val canSave: Boolean get() = selected.size >= 2 && nameProblem == null && !isSaving
    val unselected: List<OfflineMapFile> get() = available.filter { file -> selected.none { it.path == file.path } }
    val layers: List<CombineLayer> get() = selected.map { CombineLayer(it, opacityOf(it)) }
    /** Whether saving will mix tiles, which takes longer than copying them. */
    val blends: Boolean get() = layers.dropLast(1).any { it.isSeeThrough }

    fun opacityOf(file: OfflineMapFile): Float = opacity[file.path] ?: 1f
}

/**
 * The Map preview's "Combine raster maps": tick maps, put them in order, see them drawn as one, and
 * save them as one new `.mbtiles` in the staging folder for the handhelds.
 */
class RasterCombineViewModel(
    private val combiner: RasterMapCombiner,
    private val viewer: MapViewerViewModel,
) : ViewModel() {

    private val _state = MutableStateFlow(CombineUiState())
    val state: StateFlow<CombineUiState> = _state.asStateFlow()

    private var saving: Job? = null

    /** The staging folder's maps; only its raster ones can be combined. */
    fun setMaps(maps: List<OfflineMapFile>) {
        val rasters = maps.filter { it.kind == OfflineMapKind.Raster }
        _state.update { state -> state.copy(available = rasters, selected = state.selected.filter { chosen -> rasters.any { it.path == chosen.path } }) }
    }

    fun start() {
        if (_state.value.isActive) return
        _state.update { it.copy(isActive = true, selected = emptyList(), opacity = emptyMap(), name = "", nameTyped = false, notice = null) }
    }

    /** Adds [file] at the bottom of the list (lowest priority), or takes it out. */
    fun toggle(file: OfflineMapFile) {
        _state.update { state ->
            val selected = if (state.selected.any { it.path == file.path }) state.selected.filterNot { it.path == file.path } else state.selected + file
            state.withSelection(selected)
        }
        if (file.path !in _state.value.coverage && _state.value.selected.any { it.path == file.path }) {
            viewModelScope.launch {
                combiner.describe(file).onSuccess { info -> _state.update { it.copy(coverage = it.coverage + (file.path to info)) } }
            }
        }
        preview()
    }

    /** Moves [file] up ([by] < 0) or down the list. Higher wins where maps overlap. */
    fun move(file: OfflineMapFile, by: Int) {
        _state.update { state ->
            val from = state.selected.indexOfFirst { it.path == file.path }
            if (from < 0) return@update state
            val to = (from + by).coerceIn(0, state.selected.lastIndex)
            if (to == from) return@update state
            val list = state.selected.toMutableList().apply { add(to, removeAt(from)) }
            state.withSelection(list)
        }
        preview()
    }

    fun rename(name: String) = _state.update { it.copy(name = name, nameTyped = true) }

    /** How see-through [file] is where it lies over the maps below it: 0 (not shown) to 1 (covers them). */
    fun setOpacity(file: OfflineMapFile, opacity: Float) {
        val value = opacity.coerceIn(0f, 1f)
        if (_state.value.opacityOf(file) == value) return
        _state.update { it.copy(opacity = it.opacity + (file.path to value)) }
        if (_state.value.selected.size >= 2) preview()
    }

    private fun CombineUiState.withSelection(selected: List<OfflineMapFile>) =
        copy(selected = selected, name = if (nameTyped) name else CombinedMapNames.suggest(selected))

    /** Shows the maps as they would be saved: one map alone, or all of them drawn as one. */
    private fun preview() {
        val layers = _state.value.layers
        val selected = _state.value.selected
        when (selected.size) {
            0 -> viewer.close()
            1 -> viewer.open(selected.single())
            else -> viewer.show(
                OfflineMapFile("${selected.size} maps combined", selected.joinToString("+", prefix = "combined:") { it.path }, OfflineMapKind.Raster),
            ) { combiner.open(layers) }
        }
    }

    /** Saves the maps as one; [onSaved] lets the staging folder be read again so the new map is listed. */
    fun save(onSaved: () -> Unit) {
        val state = _state.value
        if (!state.canSave) return
        val layers = state.layers
        val name = state.name.trim()
        _state.update { it.copy(isSaving = true, progress = CombineProgress(1, layers.size, layers.first().file.name)) }
        saving = viewModelScope.launch {
            val result = combiner.save(layers, name) { progress -> _state.update { it.copy(progress = progress) } }
            result.fold(
                onSuccess = { saved ->
                    _state.update {
                        it.copy(
                            isActive = false, isSaving = false, progress = null, selected = emptyList(),
                            notice = CombineNotice(
                                "Combined map saved",
                                "${saved.name} and its .json are in the staging folder next to the other raster maps. Clone the maps to send it to the handhelds.",
                                saved = saved,
                            ),
                        )
                    }
                    onSaved()
                    viewer.open(saved)
                },
                onFailure = { error ->
                    _state.update {
                        it.copy(isSaving = false, progress = null, notice = CombineNotice("Couldn't save the combined map", error.message ?: "The maps couldn't be combined.", isError = true))
                    }
                },
            )
        }
    }

    /** Stops a save in progress (nothing is left behind), or leaves combining. */
    fun cancel() {
        if (_state.value.isSaving) {
            saving?.cancel()
            _state.update { it.copy(isSaving = false, progress = null) }
            return
        }
        _state.update { it.copy(isActive = false, selected = emptyList()) }
        viewer.close()
    }

    fun dismissNotice() = _state.update { it.copy(notice = null) }
}
