package com.accord.hhtransfer.presentation.maps

import com.accord.hhtransfer.domain.model.CombineEstimate
import com.accord.hhtransfer.domain.model.CombineLayer
import com.accord.hhtransfer.domain.model.CombineProgress
import com.accord.hhtransfer.domain.model.CombineRules
import com.accord.hhtransfer.domain.model.CombinedMapNames
import com.accord.hhtransfer.domain.model.GeoBounds
import com.accord.hhtransfer.domain.model.LayerVisibility
import com.accord.hhtransfer.domain.model.MapView
import com.accord.hhtransfer.domain.model.OfflineMapFile
import com.accord.hhtransfer.domain.model.OfflineMapInfo
import com.accord.hhtransfer.domain.model.OfflineMapKind
import com.accord.hhtransfer.domain.model.TileResolution
import com.accord.hhtransfer.domain.model.ValidationProblem
import com.accord.hhtransfer.domain.model.VectorFill
import com.accord.hhtransfer.domain.model.formatLevels
import com.accord.hhtransfer.domain.model.hasLevels
import com.accord.hhtransfer.domain.model.limitedTo
import com.accord.hhtransfer.domain.model.spanOf
import com.accord.hhtransfer.domain.model.vectorGaps
import com.accord.hhtransfer.domain.model.visibilityIn
import com.accord.hhtransfer.presentation.common.UiText
import com.accord.hhtransfer.presentation.common.uiText
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.combine_gap_warning
import com.accord.hhtransfer.resources.combine_layer_line
import kotlin.time.TimeMark

/** What to tell the person once a save has finished or failed. [saved] is the new map. */
data class CombineNotice(val title: UiText, val message: UiText, val isError: Boolean = false, val saved: OfflineMapFile? = null)

/**
 * Combining raster maps. [selected] is in priority order: where two maps overlap, the one earlier in
 * the list wins. [available] are the staging folder's raster maps.
 */
data class CombineUiState(
    val isActive: Boolean = false,
    /** The staging folder's raster maps, then its vector maps. */
    val available: List<OfflineMapFile> = emptyList(),
    val selected: List<OfflineMapFile> = emptyList(),
    /** Each chosen map's opacity (0 to 1) by path, where it lies over a map below; 1 when not set. */
    val opacity: Map<String, Float> = emptyMap(),
    /** Paths of the chosen vector maps drawn as names and icons only. */
    val labelsOnly: Set<String> = emptySet(),
    /** The zoom levels chosen for each map, by path; a map without one is used at every level it has. */
    val zoomRanges: Map<String, IntRange> = emptyMap(),
    /** Where each vector map (by path) fills levels without raster tiles; not there means it doesn't. */
    val fills: Map<String, VectorFill> = emptyMap(),
    /** What saving will take, when vector maps have to be drawn; null while it is worked out. */
    val estimate: CombineEstimate? = null,
    /** How big the saved tiles are when a vector map is drawn in; High keeps text sharp on the handhelds. */
    val resolution: TileResolution = TileResolution.High,
    /** The area to save, or null for all of it. Tiles touching its edge are kept whole. */
    val crop: GeoBounds? = null,
    /** Whether a drag on the map draws the area to save, rather than moving the map. */
    val drawingCrop: Boolean = false,
    /** A save past the fill warning size, waiting to be agreed to or called off. */
    val largeSave: CombineEstimate? = null,
    /** When the save in progress started, to show how long it has run. */
    val saveStartedAt: TimeMark? = null,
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
    val nameProblem: ValidationProblem? get() = if (selected.size < 2) null else CombinedMapNames.problem(name, available)
    /** Why the chosen maps can't be combined yet, or null when they can. */
    val selectionProblem: ValidationProblem? get() = if (selected.isEmpty()) null else CombineRules.problem(layers)
    val canSave: Boolean get() = selected.size >= 2 && selectionProblem == null && nameProblem == null && !isSaving
    val hasVector: Boolean get() = selected.any { it.kind == OfflineMapKind.Vector }
    val unselected: List<OfflineMapFile> get() = available.filter { file -> selected.none { it.path == file.path } }
    val layers: List<CombineLayer> get() = selected.map {
        CombineLayer(it, opacityOf(it), labelsOnly = it.path in labelsOnly, zoomRange = zoomRanges[it.path], fill = fillOf(it))
    }

    fun fillOf(file: OfflineMapFile): VectorFill = fills[file.path] ?: VectorFill.None

    /** Each saved tile's size, in pixels, for the maps chosen. */
    val tileSize: Int get() = resolution.tileSizeFor(layers)

    /** [file]'s info within the zoom levels chosen for it, once read. */
    fun usedInfoOf(file: OfflineMapFile): OfflineMapInfo? = coverage[file.path]?.limitedTo(zoomRanges[file.path])

    private val rasters: List<OfflineMapFile> get() = selected.filter { it.kind == OfflineMapKind.Raster }

    /** The levels the saved map will have: from the lowest to the highest the raster maps are used at. */
    val rasterLevels: IntRange? get() = spanOf(rasters.mapNotNull { file -> usedInfoOf(file)?.takeIf { it.hasLevels }?.let { it.minZoom..it.maxZoom } })

    /**
     * The levels [file]'s zoom slider runs over: a raster map's own levels; for a vector map, the raster
     * maps' levels, as it is only ever drawn there.
     */
    fun rangeBoundsOf(file: OfflineMapFile): IntRange? = when {
        // Filling, it can show where no raster map does, so at any level.
        file.kind == OfflineMapKind.Vector && fillOf(file) != VectorFill.None -> 0..VectorFill.MAX_LEVEL
        file.kind == OfflineMapKind.Vector -> rasterLevels
        else -> coverage[file.path]?.let { it.minZoom..it.maxZoom }
    }

    /** The levels [file] is drawn at in the saved map, or null when none are left. */
    fun levelsUsedBy(file: OfflineMapFile): IntRange? {
        if (file.kind == OfflineMapKind.Raster) return usedInfoOf(file)?.takeIf { it.hasLevels }?.let { it.minZoom..it.maxZoom }
        val raster = rasterLevels ?: return null
        val range = zoomRanges[file.path] ?: return raster
        // A filling vector map is drawn at all its levels, with the raster maps or without.
        if (fillOf(file) != VectorFill.None) return range
        return (maxOf(raster.first, range.first)..minOf(raster.last, range.last)).takeIf { !it.isEmpty() }
    }

    /** How each chosen map will be used, top first, one line each: shown under Save before saving. */
    val summary: List<UiText> get() = layers.map { layer -> uiText(Res.string.combine_layer_line, layer.file.name, layer.settingsUiText(levelsUsedBy(layer.file))) }

    /** A vector map left out of some of the raster levels, which is easy to set by accident; null when none is. */
    val gapWarning: UiText?
        get() = vectorGaps(layers, rasterLevels).takeIf { it.isNotEmpty() }?.let { gaps ->
            UiText.Joined(gaps.map { (layer, levels) -> uiText(Res.string.combine_gap_warning, layer.file.name, formatLevels(levels)) })
        }
    /** Whether saving will mix tiles, which takes longer than copying them. */
    val blends: Boolean get() = layers.dropLast(1).any { it.isSeeThrough }

    fun opacityOf(file: OfflineMapFile): Float = opacity[file.path] ?: 1f

    /**
     * Whether [file] is drawn in the view: from its area and zoom levels, then, once checked for this
     * view, from whether it really has tiles on screen at the level drawn. Null until both are known.
     */
    fun visibilityOf(file: OfflineMapFile): LayerVisibility? {
        val info = usedInfoOf(file) ?: return null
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
