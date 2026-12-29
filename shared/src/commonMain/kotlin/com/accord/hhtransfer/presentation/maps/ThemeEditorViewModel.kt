package com.accord.hhtransfer.presentation.maps

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.accord.hhtransfer.domain.model.GeoPoint
import com.accord.hhtransfer.domain.model.MapStyle
import com.accord.hhtransfer.domain.model.OfflineMapFile
import com.accord.hhtransfer.domain.model.OfflineMapKind
import com.accord.hhtransfer.domain.model.SavedTheme
import com.accord.hhtransfer.domain.model.ThemeEdit
import com.accord.hhtransfer.domain.model.themeMapName
import com.accord.hhtransfer.domain.repository.MapThemeRepository
import com.accord.hhtransfer.presentation.common.toUiText
import com.accord.hhtransfer.presentation.common.uiText
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.theme_change_failed_fallback
import com.accord.hhtransfer.resources.theme_change_failed_title
import com.accord.hhtransfer.resources.theme_delete_failed_title
import com.accord.hhtransfer.resources.theme_map_not_staged_preview
import com.accord.hhtransfer.resources.theme_map_not_staged_send
import com.accord.hhtransfer.resources.theme_map_not_staged_title
import com.accord.hhtransfer.resources.theme_none_message
import com.accord.hhtransfer.resources.theme_none_title
import com.accord.hhtransfer.resources.theme_open_failed_fallback
import com.accord.hhtransfer.resources.theme_open_failed_title
import com.accord.hhtransfer.resources.theme_save_failed_fallback
import com.accord.hhtransfer.resources.theme_save_failed_title
import com.accord.hhtransfer.resources.theme_saved_message
import com.accord.hhtransfer.resources.theme_saved_title
import com.accord.hhtransfer.resources.theme_stage_failed_title
import com.accord.hhtransfer.resources.theme_staged_message
import com.accord.hhtransfer.resources.theme_staged_title
import kotlin.math.roundToInt
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * The Map preview's theme editor and theme library. Every edit is made on a copy of the theme and
 * shown on the open map at once; saving puts it in the library in the work directory, and "Use on
 * handhelds" stages it next to its map so the next Clone sends it to the devices.
 */
class ThemeEditorViewModel(
    private val repository: MapThemeRepository,
    private val viewer: MapViewerViewModel,
) : ViewModel() {

    private val _state = MutableStateFlow(ThemeEditorUiState())
    val state: StateFlow<ThemeEditorUiState> = _state.asStateFlow()

    private var workDirectory = ""
    private var applying: Job? = null
    // Counts clicks, so a slow look-up for an earlier click never replaces a later one.
    private var picks = 0

    /** Reads the library again; [maps] are the staging folder's maps. */
    fun refresh(workDirectory: String, maps: List<OfflineMapFile>) {
        this.workDirectory = workDirectory
        val staged = maps.filter { it.kind == OfflineMapKind.Vector }
        _state.update { it.copy(stagedMaps = staged) }
        viewModelScope.launch {
            repository.library(workDirectory, staged).onSuccess { library -> _state.update { it.copy(library = library) } }
        }
    }

    /**
     * Starts editing [map]'s theme: [from] a saved theme, or the theme file the map has now
     * ([themePath]). A map with no theme file is drawn with SmartNav's built-in style, which can't
     * be edited here.
     */
    fun startEditing(map: OfflineMapFile, themePath: String?, from: SavedTheme? = null) {
        val path = from?.path ?: themePath
        if (path == null) {
            _state.update {
                it.copy(notice = ThemeNotice(uiText(Res.string.theme_none_title), uiText(Res.string.theme_none_message, map.name, map.themeMapName), isError = true))
            }
            return
        }
        _state.update { it.copy(isOpening = true) }
        viewModelScope.launch {
            repository.read(path).fold(
                onSuccess = { source ->
                    val name = from?.name ?: path.substringAfterLast('/').substringAfterLast('\\')
                    _state.update {
                        it.copy(
                            isOpening = false,
                            pick = null,
                            session = ThemeSession(map, name, source, source, savedAs = from, savedXml = if (from != null) source.xml else null),
                        )
                    }
                },
                onFailure = { error ->
                    _state.update { it.copy(isOpening = false, notice = ThemeNotice(uiText(Res.string.theme_open_failed_title), error.toUiText(Res.string.theme_open_failed_fallback), isError = true)) }
                },
            )
        }
    }

    fun change(edit: ThemeEdit) {
        val session = _state.value.session ?: return
        updateEdits(merge(session.edits, edit, keepFrom = session.savedEdits.size))
    }

    /**
     * Sets the edits outright: the colour picker tries colours this way and puts the edits back on
     * Cancel. Nothing happens when they are already these.
     */
    fun replaceEdits(edits: List<ThemeEdit>) {
        if (_state.value.session?.edits == edits) return
        updateEdits(edits)
    }

    fun undo() {
        val session = _state.value.session ?: return
        if (session.edits.isEmpty()) return
        updateEdits(session.edits.dropLast(1))
    }

    /** Back to where editing started. */
    fun reset() {
        if (_state.value.session?.edits?.isEmpty() != false) return
        updateEdits(emptyList())
    }

    private fun updateEdits(edits: List<ThemeEdit>) {
        _state.update { state -> state.copy(session = state.session?.copy(edits = edits, isApplying = true)) }
        applying?.cancel()
        applying = viewModelScope.launch {
            // Typing a width or dragging a slider makes edits quickly; draw the last one.
            delay(APPLY_DELAY_MS)
            val session = _state.value.session ?: return@launch
            repository.apply(session.base.xml, edits).fold(
                onSuccess = { source ->
                    _state.update { state ->
                        state.copy(session = state.session?.takeIf { it.edits == edits }?.copy(current = source, isApplying = false) ?: state.session)
                    }
                    viewer.restyle(MapStyle(previewName(session), source.xml))
                },
                onFailure = { error ->
                    _state.update { state ->
                        state.copy(
                            session = state.session?.copy(isApplying = false),
                            notice = ThemeNotice(uiText(Res.string.theme_change_failed_title), error.toUiText(Res.string.theme_change_failed_fallback), isError = true),
                        )
                    }
                },
            )
        }
    }

    private fun previewName(session: ThemeSession) = if (session.edits.isEmpty()) session.baseName else "${session.baseName} (edited)"

    /**
     * Saves the theme as it is now under [name], in the library for its map. A save under the name it
     * already has replaces it.
     */
    fun save(name: String) {
        val session = _state.value.session ?: return
        val edits = session.edits
        _state.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            repository.save(workDirectory, session.map.themeMapName, name, session.current.xml).fold(
                onSuccess = { saved ->
                    _state.update { state ->
                        state.copy(
                            isSaving = false,
                            session = state.session?.copy(savedAs = saved, savedXml = session.current.xml, savedEdits = edits, baseName = saved.name),
                            notice = ThemeNotice(
                                uiText(Res.string.theme_saved_title),
                                uiText(Res.string.theme_saved_message, saved.name, session.map.name),
                                offerHandhelds = saved.takeIf { state.stagedMapFor(it) != null },
                            ),
                        )
                    }
                    viewer.restyle(MapStyle(saved.name, session.current.xml))
                    refresh(workDirectory, _state.value.stagedMaps)
                },
                onFailure = { error ->
                    _state.update { it.copy(isSaving = false, notice = ThemeNotice(uiText(Res.string.theme_save_failed_title), error.toUiText(Res.string.theme_save_failed_fallback), isError = true)) }
                },
            )
        }
    }

    /** Leaves the editor; unsaved changes are dropped and the map goes back to how it looked before. */
    fun stopEditing() {
        val session = _state.value.session ?: return
        applying?.cancel()
        picks++
        _state.update { it.copy(session = null, pick = null) }
        if (session.hasUnsavedChanges || session.isApplying) {
            viewer.restyle(session.savedXml?.let { MapStyle(session.savedAs?.name ?: session.baseName, it) })
        }
    }

    /** Shows [theme] on its map, opening the map if another is shown. */
    fun preview(theme: SavedTheme, openMap: OfflineMapFile?) {
        val map = mapFor(theme, openMap) ?: return
        viewModelScope.launch {
            repository.read(theme.path).fold(
                onSuccess = { viewer.open(map, MapStyle(theme.name, it.xml)) },
                onFailure = { error -> _state.update { it.copy(notice = ThemeNotice(uiText(Res.string.theme_open_failed_title), error.toUiText(Res.string.theme_open_failed_fallback), isError = true)) } },
            )
        }
    }

    /** Shows [theme] on its map and starts editing it. */
    fun editSaved(theme: SavedTheme, openMap: OfflineMapFile?) {
        val map = mapFor(theme, openMap) ?: return
        preview(theme, map)
        startEditing(map, themePath = null, from = theme)
    }

    /** The map [theme] is for: the open one if it is that map, or the staged one. */
    private fun mapFor(theme: SavedTheme, openMap: OfflineMapFile?): OfflineMapFile? {
        val map = openMap?.takeIf { it.themeMapName == theme.mapName } ?: _state.value.stagedMapFor(theme)
        if (map == null) {
            _state.update { it.copy(notice = ThemeNotice(uiText(Res.string.theme_map_not_staged_title), uiText(Res.string.theme_map_not_staged_preview, theme.name, theme.mapName), isError = true)) }
        }
        return map
    }

    /** Stages [theme] next to its map as the theme SmartNav draws it with. */
    fun useOnHandhelds(theme: SavedTheme) {
        val map = _state.value.stagedMapFor(theme)
        if (map == null) {
            _state.update { it.copy(notice = ThemeNotice(uiText(Res.string.theme_map_not_staged_title), uiText(Res.string.theme_map_not_staged_send, theme.mapName), isError = true)) }
            return
        }
        _state.update { it.copy(isSaving = true, notice = null) }
        viewModelScope.launch {
            repository.useOnHandhelds(workDirectory, theme, map).fold(
                onSuccess = {
                    _state.update {
                        it.copy(
                            isSaving = false,
                            notice = ThemeNotice(
                                uiText(Res.string.theme_staged_title),
                                uiText(Res.string.theme_staged_message, theme.name, map.themeMapName),
                            ),
                        )
                    }
                    refresh(workDirectory, _state.value.stagedMaps)
                },
                onFailure = { error ->
                    _state.update { it.copy(isSaving = false, notice = ThemeNotice(uiText(Res.string.theme_stage_failed_title), error.toUiText(), isError = true)) }
                },
            )
        }
    }

    fun delete(theme: SavedTheme) {
        viewModelScope.launch {
            repository.delete(theme).fold(
                onSuccess = {
                    _state.update { state -> state.copy(session = state.session?.let { if (it.savedAs?.path == theme.path) it.copy(savedAs = null) else it }) }
                    refresh(workDirectory, _state.value.stagedMaps)
                },
                onFailure = { error -> _state.update { it.copy(notice = ThemeNotice(uiText(Res.string.theme_delete_failed_title), error.toUiText(), isError = true)) } },
            )
        }
    }

    /**
     * Finds what is at [point] on the map being edited, seen at [zoom], so its styles can be shown
     * without searching for them.
     */
    fun pickAt(point: GeoPoint, zoom: Double) {
        if (_state.value.session == null) return
        val map = viewer.state.value.map ?: return
        val id = ++picks
        _state.update { it.copy(pick = MapPick(point, isLooking = true)) }
        viewModelScope.launch {
            val hits = try {
                map.featuresAt(point, zoom.roundToInt())
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                emptyList()
            }
            if (id == picks) _state.update { it.copy(pick = MapPick(point, hits)) }
        }
    }

    /** Back to the editor's tabs. */
    fun clearPick() {
        picks++
        _state.update { it.copy(pick = null) }
    }

    fun dismissNotice() = _state.update { it.copy(notice = null) }

    companion object {
        private const val APPLY_DELAY_MS = 150L

        /**
         * Adds [edit], folding it into the last one when it changes the same thing again, so undo goes
         * back a whole step rather than one keystroke. Edits up to [keepFrom] are saved and never folded.
         */
        internal fun merge(edits: List<ThemeEdit>, edit: ThemeEdit, keepFrom: Int = 0): List<ThemeEdit> {
            val last = edits.lastOrNull()?.takeIf { edits.size > keepFrom } ?: return edits + edit
            val merged = when {
                last is ThemeEdit.ScaleText && edit is ThemeEdit.ScaleText -> ThemeEdit.ScaleText(last.factor * edit.factor)
                last is ThemeEdit.SetProperty && edit is ThemeEdit.SetProperty && last.ids == edit.ids && last.property == edit.property -> edit
                last is ThemeEdit.Background && edit is ThemeEdit.Background && last.outside == edit.outside -> edit
                else -> return edits + edit
            }
            return edits.dropLast(1) + merged
        }
    }
}
