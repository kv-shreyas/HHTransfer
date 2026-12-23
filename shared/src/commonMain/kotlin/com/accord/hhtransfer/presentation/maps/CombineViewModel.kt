package com.accord.hhtransfer.presentation.maps

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.accord.hhtransfer.domain.model.CombineLayer
import com.accord.hhtransfer.domain.model.CombineProgress
import com.accord.hhtransfer.domain.model.CombineRules
import com.accord.hhtransfer.domain.model.CombinedMapNames
import com.accord.hhtransfer.domain.model.GeoBounds
import com.accord.hhtransfer.domain.model.LayerVisibility
import com.accord.hhtransfer.domain.model.MapView
import com.accord.hhtransfer.domain.model.OfflineMapFile
import com.accord.hhtransfer.domain.model.OfflineMapKind
import com.accord.hhtransfer.domain.model.TileResolution
import com.accord.hhtransfer.domain.model.VectorFill
import com.accord.hhtransfer.domain.model.settingsText
import com.accord.hhtransfer.domain.model.visibilityIn
import com.accord.hhtransfer.domain.repository.MapCombiner
import com.accord.hhtransfer.presentation.common.UiText
import com.accord.hhtransfer.presentation.common.toUiText
import com.accord.hhtransfer.presentation.common.uiText
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.combine_failed_fallback
import com.accord.hhtransfer.resources.combine_failed_message
import com.accord.hhtransfer.resources.combine_failed_title
import com.accord.hhtransfer.resources.combine_fill_raster_area
import com.accord.hhtransfer.resources.combine_fill_vector_area
import com.accord.hhtransfer.resources.combine_in_full
import com.accord.hhtransfer.resources.combine_labels_only
import com.accord.hhtransfer.resources.combine_levels
import com.accord.hhtransfer.resources.combine_no_levels
import com.accord.hhtransfer.resources.combine_opacity
import com.accord.hhtransfer.resources.combine_raster
import com.accord.hhtransfer.resources.combine_saved_message
import com.accord.hhtransfer.resources.combine_saved_title
import com.accord.hhtransfer.resources.combine_vector
import com.accord.hhtransfer.resources.time_h_min
import com.accord.hhtransfer.resources.time_min_sec
import com.accord.hhtransfer.resources.time_seconds
import kotlin.time.TimeSource
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Combining maps: tick raster maps (and vector maps to draw into them), put them in order, see them
 * drawn as one, and save them as one new `.mbtiles` in the staging folder for the handhelds. Used by
 * Map preview and by Map generation's Merge tab, each with an instance of its own.
 */
class CombineViewModel(
    private val combiner: MapCombiner,
    private val viewer: MapViewerViewModel,
) : ViewModel() {

    private val _state = MutableStateFlow(CombineUiState())
    val state: StateFlow<CombineUiState> = _state.asStateFlow()

    private var saving: Job? = null
    private var checking: Job? = null
    private var estimating: Job? = null

    /** The staging folder's maps; only its raster ones can be combined. */
    fun setMaps(maps: List<OfflineMapFile>) {
        val usable = maps.filter { it.kind == OfflineMapKind.Raster } + maps.filter { it.kind == OfflineMapKind.Vector }
        _state.update { state -> state.copy(available = usable, selected = state.selected.filter { chosen -> usable.any { it.path == chosen.path } }) }
    }

    fun start() {
        if (_state.value.isActive) return
        _state.update {
            it.copy(
                isActive = true, selected = emptyList(), opacity = emptyMap(), labelsOnly = emptySet(), zoomRanges = emptyMap(), fills = emptyMap(),
                estimate = null, name = "", nameTyped = false, notice = null, crop = null, drawingCrop = false,
            )
        }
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
        estimateSave()
    }

    /**
     * Works out how many tiles saving means drawing vector maps into. Only the choice of maps changes
     * that, so it is worked out again when maps are added or taken out.
     */
    private fun estimateSave() {
        estimating?.cancel()
        _state.update { it.copy(estimate = null) }
        val layers = _state.value.layers
        if (layers.none { it.isVector } || CombineRules.problem(layers) != null) return
        val tileSize = _state.value.tileSize
        estimating = viewModelScope.launch {
            combiner.estimate(layers, tileSize, _state.value.crop).onSuccess { estimate ->
                _state.update { state -> if (state.selected == layers.map { it.file }) state.copy(estimate = estimate) else state }
            }
        }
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
                val info = state.usedInfoOf(file) ?: continue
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

    /**
     * Uses [file] only at the zoom levels [range], or at every level it has when null. A range that
     * covers every level the map has is the same as none.
     */
    fun setZoomRange(file: OfflineMapFile, range: IntRange?) {
        // For a filling vector map, "every level" means the raster maps' levels: filling needs a range.
        val all = if (_state.value.fillOf(file) != VectorFill.None) _state.value.rasterLevels else _state.value.rangeBoundsOf(file)
        val value = range?.takeIf { it != all && !it.isEmpty() }
        if (_state.value.zoomRanges[file.path] == value) return
        _state.update { it.copy(zoomRanges = if (value == null) it.zoomRanges - file.path else it.zoomRanges + (file.path to value)) }
        if (_state.value.selected.size >= 2) preview()
        checkTiles()
        estimateSave()
    }

    /** Saves only the tiles touching [area], or everything when null; the preview shows just that part. */
    fun setCrop(area: GeoBounds?) {
        val value = area?.takeIf { it.north > it.south && it.east > it.west }
        _state.update { it.copy(crop = value, drawingCrop = false) }
        if (_state.value.selected.size >= 2) preview()
        estimateSave()
    }

    /** The next drag on the map draws the area to save; [drawing] false goes back to moving the map. */
    fun drawCrop(drawing: Boolean) = _state.update { it.copy(drawingCrop = drawing) }

    /** Saves what the map beside the panel shows now. */
    fun cropToView() {
        _state.value.view?.area?.let(::setCrop)
    }

    /** Saves, and previews, tiles at [resolution]. */
    fun setResolution(resolution: TileResolution) {
        if (_state.value.resolution == resolution) return
        _state.update { it.copy(resolution = resolution) }
        if (_state.value.selected.size >= 2) preview()
        estimateSave()
    }

    /**
     * Has the vector map [file] draw tiles of its own at its levels that no raster map has, over [fill]'s
     * area, so it can show alone at some zoom levels.
     */
    fun setFill(file: OfflineMapFile, fill: VectorFill) {
        if (file.kind != OfflineMapKind.Vector || _state.value.fillOf(file) == fill) return
        _state.update { it.copy(fills = if (fill == VectorFill.None) it.fills - file.path else it.fills + (file.path to fill)) }
        if (_state.value.selected.size >= 2) preview()
        checkTiles()
        estimateSave()
    }

    /** Draws the vector map [file] as names and icons only, or in full. */
    fun setLabelsOnly(file: OfflineMapFile, labelsOnly: Boolean) {
        if (file.kind != OfflineMapKind.Vector || (file.path in _state.value.labelsOnly) == labelsOnly) return
        _state.update { it.copy(labelsOnly = if (labelsOnly) it.labelsOnly + file.path else it.labelsOnly - file.path) }
        if (_state.value.selected.size >= 2) preview()
    }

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
        when {
            selected.isEmpty() -> viewer.close()
            // One map, or maps that can't be combined yet (only vector maps): the top one alone.
            selected.size == 1 || CombineRules.problem(layers) != null -> viewer.open(selected.first())
            else -> viewer.show(
                OfflineMapFile(selected.joinToString(" + ") { it.name }, selected.joinToString("+", prefix = "combined:") { it.path }, OfflineMapKind.Raster),
            ) { combiner.open(layers, _state.value.tileSize, _state.value.crop) }
        }
    }

    /** Saves the maps as one; [onSaved] lets the staging folder be read again so the new map is listed. */
    /**
     * Saves the maps as one. A save that fills more than [VectorFill.MAX_TILES] tiles waits in
     * [CombineUiState.largeSave] to be agreed to ([confirmed]) first, as it takes days and a lot of space.
     */
    fun save(onSaved: () -> Unit, confirmed: Boolean = false) {
        val state = _state.value
        if (!state.canSave) return
        val layers = state.layers
        val name = state.name.trim()
        _state.update { it.copy(isSaving = true, largeSave = null, progress = CombineProgress(1, layers.size, layers.first().file.name)) }
        saving = viewModelScope.launch {
            if (!confirmed && layers.any { it.fills }) {
                // The estimate may still be being worked out; then it is worked out now.
                val estimate = state.estimate ?: combiner.estimate(layers, state.tileSize, state.crop).getOrNull()
                if (estimate != null && estimate.isOverLimit) {
                    _state.update { it.copy(isSaving = false, progress = null, largeSave = estimate) }
                    return@launch
                }
            }
            // Timed from here: the check above is quick, and waiting on the dialog isn't saving.
            val started = TimeSource.Monotonic.markNow()
            _state.update { it.copy(saveStartedAt = started) }
            val result = combiner.save(layers, name, state.tileSize, state.crop) { progress -> _state.update { it.copy(progress = progress) } }
            val took = timeTaken(started.elapsedNow().inWholeSeconds)
            result.fold(
                onSuccess = { saved ->
                    _state.update {
                        it.copy(
                            isActive = false, isSaving = false, progress = null, saveStartedAt = null, selected = emptyList(), crop = null, drawingCrop = false,
                            notice = CombineNotice(
                                uiText(Res.string.combine_saved_title, took),
                                uiText(Res.string.combine_saved_message, saved.name, took),
                                saved = saved,
                            ),
                        )
                    }
                    onSaved()
                    viewer.open(saved)
                },
                onFailure = { error ->
                    _state.update {
                        it.copy(isSaving = false, progress = null, saveStartedAt = null, notice = CombineNotice(uiText(Res.string.combine_failed_title), uiText(Res.string.combine_failed_message, error.toUiText(Res.string.combine_failed_fallback), took), isError = true))
                    }
                },
            )
        }
    }

    /** Stops a save in progress (nothing is left behind), or leaves combining. */
    fun cancel() {
        if (_state.value.isSaving) {
            saving?.cancel()
            _state.update { it.copy(isSaving = false, progress = null, saveStartedAt = null) }
            return
        }
        checking?.cancel()
        _state.update { it.copy(isActive = false, selected = emptyList(), view = null, tilesCheck = null, crop = null, drawingCrop = false) }
        viewer.close()
    }

    fun dismissNotice() = _state.update { it.copy(notice = null) }

    /** Calls off a save past the fill warning size, to change the settings instead. */
    fun dismissLargeSave() = _state.update { it.copy(largeSave = null) }

    private companion object {
        const val CHECK_DELAY_MS = 250L
    }
}

/** A time taken, exactly enough to compare saves: "42 s", "12 min 4 s", "3 h 05 min". */
fun timeTaken(seconds: Long): UiText = when {
    seconds < 60 -> uiText(Res.string.time_seconds, seconds)
    seconds < 3_600 -> uiText(Res.string.time_min_sec, seconds / 60, seconds % 60)
    else -> uiText(Res.string.time_h_min, seconds / 3_600, (seconds % 3_600 / 60).toString().padStart(2, '0'))
}

/** How a layer will be used, as [settingsText] says it, worded for the screen. */
fun CombineLayer.settingsUiText(levels: IntRange?): UiText = UiText.Joined(
    listOfNotNull(
        uiText(if (isVector) Res.string.combine_vector else Res.string.combine_raster),
        if (isVector) uiText(if (labelsOnly) Res.string.combine_labels_only else Res.string.combine_in_full) else null,
        if (isSeeThrough) uiText(Res.string.combine_opacity, kotlin.math.round(opacity * 100).toInt()) else null,
        levels?.takeIf { !it.isEmpty() }?.let { uiText(Res.string.combine_levels, it.first, it.last) } ?: uiText(Res.string.combine_no_levels),
        if (fills) {
            when (fill) {
                VectorFill.None -> null
                VectorFill.RasterArea -> uiText(Res.string.combine_fill_raster_area)
                VectorFill.VectorArea -> uiText(Res.string.combine_fill_vector_area)
            }
        } else null,
    ),
    ", ",
)
