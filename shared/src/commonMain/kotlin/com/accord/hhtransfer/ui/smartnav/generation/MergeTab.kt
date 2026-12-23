package com.accord.hhtransfer.ui.smartnav.generation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.accord.hhtransfer.domain.model.OfflineMapFile
import com.accord.hhtransfer.presentation.common.asString
import com.accord.hhtransfer.presentation.maps.CombineViewModel
import com.accord.hhtransfer.presentation.maps.MapViewerViewModel
import com.accord.hhtransfer.presentation.port.DisplayFormatter
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.gen_merge_vector_maps
import com.accord.hhtransfer.resources.gen_raster_raster_vector_raster_tick
import com.accord.hhtransfer.resources.gen_tick_maps_left_see_them
import com.accord.hhtransfer.ui.components.dialog.ErrorDialog
import com.accord.hhtransfer.ui.components.dialog.SuccessDialog
import com.accord.hhtransfer.ui.smartnav.combine.CombinePanel
import com.accord.hhtransfer.ui.smartnav.combine.combineOutlines
import com.accord.hhtransfer.ui.smartnav.common.Muted
import com.accord.hhtransfer.ui.smartnav.common.TextAction
import com.accord.hhtransfer.ui.smartnav.map.MapViewport
import com.accord.hhtransfer.ui.theme.HHTheme
import org.jetbrains.compose.resources.stringResource

/**
 * Merging: raster + raster and vector + raster are the Combine panel, beside a live preview; vector +
 * vector is merging their OpenStreetMap data, on the Vector map tab, since finished .map files can't
 * be merged. It has its own combine state and map viewer, apart from Map preview's.
 */
@Composable
internal fun MergeTab(
    combine: CombineViewModel,
    /** The tab's own map viewer, so merging here leaves Map preview as it was. */
    mapViewer: MapViewerViewModel,
    maps: List<OfflineMapFile>,
    formatter: DisplayFormatter,
    onMapsChanged: () -> Unit,
    onUseVector: () -> Unit,
    modifier: Modifier,
) {
    val combining by combine.state.collectAsState()
    val viewer by mapViewer.state.collectAsState()
    LaunchedEffect(maps) { combine.setMaps(maps) }
    LaunchedEffect(Unit) { combine.start() }
    // A save's result stays until Done (or OK) is clicked; then the tab is ready for the next merge.
    combining.notice?.let { notice ->
        val done = {
            combine.dismissNotice()
            combine.start()
        }
        if (notice.isError) ErrorDialog(notice.title.asString(), notice.message.asString(), onDismiss = combine::dismissNotice, buttonsOnly = true)
        else SuccessDialog(notice.title.asString(), notice.message.asString(), onDismiss = done, buttonsOnly = true)
    }

    Column(modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().background(HHTheme.colors.info.container).padding(horizontal = 24.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Outlined.Layers, contentDescription = null, tint = HHTheme.colors.info.content, modifier = Modifier.size(18.dp))
            Text(
                stringResource(Res.string.gen_raster_raster_vector_raster_tick),
                style = MaterialTheme.typography.bodySmall, color = HHTheme.colors.info.content, modifier = Modifier.weight(1f),
            )
            TextAction(stringResource(Res.string.gen_merge_vector_maps), onUseVector)
        }
        Row(Modifier.weight(1f).fillMaxWidth()) {
            val preview = viewer.map?.takeIf { viewer.file?.path?.startsWith("combined:") == true }?.info
            CombinePanel(combining, combine, preview, formatter, onSaved = onMapsChanged, onHide = {}, Modifier.width(400.dp).fillMaxHeight())
            VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Box(Modifier.weight(1f).fillMaxHeight().background(MaterialTheme.colorScheme.surfaceContainer), contentAlignment = Alignment.Center) {
                val map = viewer.map
                if (map != null && combining.isActive) {
                    MapViewport(
                        map, Modifier.fillMaxSize(), viewKey = "combine",
                        onViewChange = combine::setView, lines = combineOutlines(combining), showMapArea = false,
                        // The part to save, and drawing it when asked.
                        focusArea = combining.crop, onAreaDrawn = if (combining.drawingCrop) combine::setCrop else null,
                    )
                } else {
                    Muted(stringResource(Res.string.gen_tick_maps_left_see_them), Modifier.padding(24.dp))
                }
            }
        }
    }
}
