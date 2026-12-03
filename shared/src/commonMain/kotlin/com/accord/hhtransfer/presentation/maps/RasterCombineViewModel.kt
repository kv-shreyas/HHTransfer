package com.accord.hhtransfer.presentation.maps

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.accord.hhtransfer.domain.model.CombineLayer
import com.accord.hhtransfer.domain.model.CombineProgress
import com.accord.hhtransfer.domain.model.CombinedMapNames
import com.accord.hhtransfer.domain.model.GeoBounds
import com.accord.hhtransfer.domain.model.LayerVisibility
import com.accord.hhtransfer.domain.model.MapView
import com.accord.hhtransfer.domain.model.OfflineMapFile
import com.accord.hhtransfer.domain.model.visibilityIn
import com.accord.hhtransfer.domain.model.OfflineMapInfo
import com.accord.hhtransfer.domain.model.OfflineMapKind
import com.accord.hhtransfer.domain.repository.RasterMapCombiner
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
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
    /** What the map beside the panel shows now. */
    val view: MapView? = null,
    /** For one view: which maps (by path) have tiles on screen at the level drawn. */
    val tilesCheck: TilesCheck? = null,
    /** The area each map's tiles cover at a zoom level, by path and level; null when it has none there. */
    val levelAreas: Map<Pair<String, Int>, GeoBounds?> = emptyMap(),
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

    /**
     * Whether [file] is drawn in the view: from its area and zoom levels, then, once checked for this
     * view, from whether it really has tiles on screen at the level drawn. Null until both are known.
     */
    fun visibilityOf(file: OfflineMapFile): LayerVisibility? {
        val info = coverage[file.path] ?: return null
        val view = view ?: return null
        val likely = info.visibilityIn(view)
        if (likely != LayerVisibility.Showing) return likely
        val found = tilesCheck?.takeIf { it.view == view }?.found?.get(file.path)
        return if (found == false) LayerVisibility.NoTilesHere else likely
    }

    /** The area to outline for [file]: what its tiles cover at the level drawn, or its whole area. */
    fun outlineOf(file: OfflineMapFile): GeoBounds? {
        val level = view?.let { file.path to it.tileZoom }
        return if (level != null && levelAreas.containsKey(level)) levelAreas[level] ?: coverage[file.path]?.bounds else coverage[file.path]?.bounds
    }
}

/** For [view], whether each map (by path) has any tile on screen at the level drawn. */
data class TilesCheck(val view: MapView, val found: Map<String, Boolean>)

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
    private var checking: Job? = null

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
                checkTiles()
            }
        }
        preview()
        checkTiles()
    }

    /** The map beside the panel was moved or zoomed. */
    fun setView(view: MapView) {
        if (_state.value.view == view) return
        _state.update { it.copy(view = view) }
        checkTiles()
    }

    /**
     * Asks each map that should be drawn in the view whether it really has tiles there, and the area
     * its tiles cover at the level drawn. Waits for the map to settle, so panning asks once, not on
     * every step; until then the panel goes by each map's overall area.
     */
    private fun checkTiles() {
        checking?.cancel()
        checking = viewModelScope.launch {
            delay(CHECK_DELAY_MS)
            val state = _state.value
            val view = state.view ?: return@launch
            val found = mutableMapOf<String, Boolean>()
            val areas = mutableMapOf<Pair<String, Int>, GeoBounds?>()
            for (file in state.selected) {
                val info = state.coverage[file.path] ?: continue
                val level = file.path to view.tileZoom
                if (!state.levelAreas.containsKey(level) && view.tileZoom in info.minZoom..info.maxZoom) {
                    combiner.levelArea(file, view.tileZoom).onSuccess { areas[level] = it }
                }
                if (info.visibilityIn(view) == LayerVisibility.Showing) {
                    combiner.hasTiles(file, view.tileZoom, view.area).onSuccess { found[file.path] = it }
                }
            }
            _state.update { it.copy(tilesCheck = TilesCheck(view, found), levelAreas = it.levelAreas + areas) }
        }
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
        checking?.cancel()
        _state.update { it.copy(isActive = false, selected = emptyList(), view = null, tilesCheck = null) }
        viewer.close()
    }

    fun dismissNotice() = _state.update { it.copy(notice = null) }

    private companion object {
        const val CHECK_DELAY_MS = 250L
    }
}
