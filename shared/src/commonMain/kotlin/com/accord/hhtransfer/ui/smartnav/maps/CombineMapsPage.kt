package com.accord.hhtransfer.ui.smartnav.maps

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Crop
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.accord.hhtransfer.domain.model.LayerVisibility
import com.accord.hhtransfer.domain.model.OfflineMapFile
import com.accord.hhtransfer.domain.model.SmartNavLayout
import com.accord.hhtransfer.presentation.common.asString
import com.accord.hhtransfer.presentation.maps.CombineUiState
import com.accord.hhtransfer.presentation.maps.CombineViewModel
import com.accord.hhtransfer.presentation.maps.MapViewerUiState
import com.accord.hhtransfer.presentation.port.DisplayFormatter
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.combine_drag_rectangle_map_over_part
import com.accord.hhtransfer.resources.combine_n_of_m_drawn
import com.accord.hhtransfer.resources.combine_stop_drawing
import com.accord.hhtransfer.resources.combine_tick_two_more_maps_least
import com.accord.hhtransfer.resources.combine_viewing_level
import com.accord.hhtransfer.resources.count_map
import com.accord.hhtransfer.resources.maps_band_combine
import com.accord.hhtransfer.resources.maps_large_maps_take_moment
import com.accord.hhtransfer.resources.maps_opening
import com.accord.hhtransfer.resources.smartnav_page_map_combine
import com.accord.hhtransfer.ui.components.dialog.ErrorDialog
import com.accord.hhtransfer.ui.components.dialog.SuccessDialog
import com.accord.hhtransfer.ui.smartnav.combine.CombinePanel
import com.accord.hhtransfer.ui.smartnav.combine.combineOutlines
import com.accord.hhtransfer.ui.smartnav.combine.layerColor
import com.accord.hhtransfer.ui.smartnav.common.FormButton
import com.accord.hhtransfer.ui.smartnav.common.FormButtonStyle
import com.accord.hhtransfer.ui.smartnav.common.ZoomLevelStrip
import com.accord.hhtransfer.ui.smartnav.common.countOf
import com.accord.hhtransfer.ui.smartnav.map.MapViewport
import com.accord.hhtransfer.ui.theme.HHTheme
import com.accord.hhtransfer.ui.smartnav.common.BandSummary
import org.jetbrains.compose.resources.stringResource

/** Where combined maps are saved, as the band says it. */
private val RASTER_FOLDER = "${SmartNavLayout.MAPS_DIR}/raster"

/**
 * Maps › Combine maps, as in the design: raster maps, and vector maps drawn into them, saved as one
 * .mbtiles. The combine panel (layers top first, with opacity and zoom levels; resolution; the area to
 * save) docks beside the map, which shows the result as it will be saved, with each map's outline and
 * the area to save. Combining starts when the page opens; when it stops or a map is saved, [onFinished]
 * is told, with the saved map if there is one.
 */
@Composable
internal fun CombineMapsPage(
    maps: List<OfflineMapFile>,
    combine: CombineViewModel,
    /** Combining's own map viewer, apart from Map preview's. */
    viewer: MapViewerUiState,
    dock: DockState,
    formatter: DisplayFormatter,
    /** Reads the staging folder again, after a combined map was saved into it. */
    onMapsChanged: () -> Unit,
    onFinished: (saved: OfflineMapFile?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val combining by combine.state.collectAsState()
    LaunchedEffect(maps) { combine.setMaps(maps) }
    LaunchedEffect(Unit) { combine.start() }
    // Stopping, or a save finishing, ends combining; a save's notice carries the map it made.
    var started by remember { mutableStateOf(false) }
    LaunchedEffect(combining.isActive) {
        if (combining.isActive) {
            started = true
        } else if (started) {
            started = false
            onFinished(combining.notice?.saved)
        }
    }

    DockedLayout(
        dock,
        title = stringResource(Res.string.smartnav_page_map_combine),
        count = combining.selected.size,
        badge = null,
        modifier = modifier,
        panel = { panelModifier ->
            CombinePanel(combining, combine, formatter, onSaved = onMapsChanged, modifier = panelModifier)
        },
    ) {
        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceContainer), contentAlignment = Alignment.Center) {
            val map = viewer.map
            when {
                map != null -> MapViewport(
                    map,
                    Modifier.fillMaxSize(),
                    // Ticking maps changes the map but not where you're looking.
                    viewKey = "combine",
                    onViewChange = combine::setView,
                    // Each map's area in its own colour, dashed when it isn't drawn here.
                    lines = combineOutlines(combining),
                    showMapArea = false,
                    // The part to save, and drawing it when asked.
                    focusArea = combining.crop,
                    onAreaDrawn = if (combining.drawingCrop) combine::setCrop else null,
                    controlsAtBottom = true,
                )
                viewer.isOpening -> ViewportMessage(null, stringResource(Res.string.maps_opening, viewer.file?.name.orEmpty()), stringResource(Res.string.maps_large_maps_take_moment), busy = true)
                else -> ViewportMessage(MapsIcons.Combine, stringResource(Res.string.smartnav_page_map_combine), stringResource(Res.string.combine_tick_two_more_maps_least), HHTheme.colors.mapsTile)
            }
            if (map != null) {
                if (combining.drawingCrop) DrawingBar(combine, Modifier.align(Alignment.TopStart).padding(16.dp))
                if (combining.selected.isNotEmpty()) ViewingCard(combining, Modifier.align(Alignment.BottomStart).padding(16.dp))
            }
        }
    }
}

/** While the area to save is drawn: Stop drawing, and how to draw it. */
@Composable
private fun DrawingBar(combine: CombineViewModel, modifier: Modifier) {
    FloatingCard(RoundedCornerShape(12.dp), modifier, elevation = 6.dp) {
        Row(
            Modifier.padding(start = 6.dp, top = 6.dp, end = 12.dp, bottom = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FormButton(stringResource(Res.string.combine_stop_drawing), { combine.drawCrop(false) }, icon = Icons.Outlined.Crop, style = FormButtonStyle.Dark)
            Text(
                stringResource(Res.string.combine_drag_rectangle_map_over_part),
                fontSize = 12.5.sp,
                color = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.widthIn(max = 440.dp),
            )
        }
    }
}

/**
 * The level being viewed, how many of the maps are drawn at it, and each map's zoom levels with that
 * level marked, so it's plain why one shows or doesn't.
 */
@Composable
private fun ViewingCard(state: CombineUiState, modifier: Modifier) {
    val view = state.view ?: return
    FloatingCard(RoundedCornerShape(12.dp), modifier.width(360.dp), elevation = 6.dp) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(stringResource(Res.string.combine_viewing_level, view.tileZoom), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Text(
                    stringResource(Res.string.combine_n_of_m_drawn, state.selected.count { state.visibilityOf(it) == LayerVisibility.Showing }, state.selected.size),
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            state.selected.forEachIndexed { index, file ->
                val info = state.coverage[file.path] ?: return@forEachIndexed
                val has = info.minZoom..info.maxZoom
                val used = state.usedInfoOf(file)?.let { it.minZoom..it.maxZoom } ?: has
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(14.dp).background(layerColor(index), RoundedCornerShape(4.dp)), contentAlignment = Alignment.Center) {
                        Text("${index + 1}", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                    ZoomLevelStrip(has, used, view.tileZoom, label = file.name, modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

/** The band's summary on Combine maps: "3 maps · into maps/raster". */
@Composable
internal fun CombineSummary(combine: CombineViewModel) {
    val combining by combine.state.collectAsState()
    val count = countOf(Res.plurals.count_map, combining.selected.size)
    BandSummary(stringResource(Res.string.maps_band_combine, count, RASTER_FOLDER), count, RASTER_FOLDER)
}

/**
 * What a save did, kept on screen until Done (or OK) is clicked, so a stray click doesn't lose it. Shown
 * by the Maps pages, as a finished save goes back to Map preview.
 */
@Composable
internal fun CombineNoticeDialog(combine: CombineViewModel) {
    val combining by combine.state.collectAsState()
    val notice = combining.notice ?: return
    if (notice.isError) ErrorDialog(notice.title.asString(), notice.message.asString(), onDismiss = combine::dismissNotice, buttonsOnly = true)
    else SuccessDialog(notice.title.asString(), notice.message.asString(), onDismiss = combine::dismissNotice, buttonsOnly = true)
}
