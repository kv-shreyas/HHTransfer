package com.accord.hhtransfer.presentation.maps

import com.accord.hhtransfer.domain.model.GeoPoint
import com.accord.hhtransfer.domain.model.MapHit
import com.accord.hhtransfer.domain.model.MapTheme
import com.accord.hhtransfer.domain.model.OfflineMapFile
import com.accord.hhtransfer.domain.model.SavedTheme
import com.accord.hhtransfer.domain.model.ThemeEdit
import com.accord.hhtransfer.domain.model.ThemeSource
import com.accord.hhtransfer.domain.model.themeMapName
import com.accord.hhtransfer.presentation.common.UiText

/**
 * Editing one vector map's theme. [base] is where editing started (the map's own theme file or a
 * saved theme); [current] is it with [edits] made. [savedXml] is what the map looked like before
 * editing or at the last save, to go back to when unsaved changes are dropped.
 */
data class ThemeSession(
    val map: OfflineMapFile,
    val baseName: String,
    val base: ThemeSource,
    val current: ThemeSource,
    val edits: List<ThemeEdit> = emptyList(),
    /** The saved theme this session writes to, once it has one. */
    val savedAs: SavedTheme? = null,
    val savedXml: ByteArray? = null,
    /** [edits] as they were when it was last saved (or opened). */
    val savedEdits: List<ThemeEdit> = emptyList(),
    val isApplying: Boolean = false,
) {
    val theme: MapTheme get() = current.theme
    val hasUnsavedChanges: Boolean get() = edits != savedEdits
    val textScale: Double get() = edits.filterIsInstance<ThemeEdit.ScaleText>().fold(1.0) { scale, edit -> scale * edit.factor }

    /** A name for the next save: the saved theme's, or a new one. */
    val suggestedName: String get() = savedAs?.name ?: "${map.themeMapName} custom"
}

/** Something to tell the person after an action, with what they might do next. */
data class ThemeNotice(
    val title: UiText,
    val message: UiText,
    val isError: Boolean = false,
    /** A theme that was just saved, offered for the handhelds. */
    val offerHandhelds: SavedTheme? = null,
)

/**
 * A spot clicked on the map while editing, and what the map file has there ([hits], nearest first),
 * so the editor can show the styles that draw it.
 */
data class MapPick(val point: GeoPoint, val hits: List<MapHit> = emptyList(), val isLooking: Boolean = false)

data class ThemeEditorUiState(
    val library: List<SavedTheme> = emptyList(),
    val session: ThemeSession? = null,
    val pick: MapPick? = null,
    val isOpening: Boolean = false,
    val isSaving: Boolean = false,
    val notice: ThemeNotice? = null,
    /** Vector maps in the staging folder: the ones a saved theme can go to the handhelds with. */
    val stagedMaps: List<OfflineMapFile> = emptyList(),
) {
    fun stagedMapFor(theme: SavedTheme): OfflineMapFile? = stagedMaps.firstOrNull { it.themeMapName == theme.mapName }
}
