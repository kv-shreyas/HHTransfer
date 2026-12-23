package com.accord.hhtransfer.ui.smartnav.map

import com.accord.hhtransfer.ui.theme.cardBorder
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.accord.hhtransfer.domain.model.OfflineMapFile
import com.accord.hhtransfer.presentation.maps.MapViewerUiState
import com.accord.hhtransfer.presentation.maps.MapViewerViewModel
import org.jetbrains.compose.resources.stringResource
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.maps_no_base_map
import com.accord.hhtransfer.resources.maps_opening

/** Which map is drawn underneath: any map in the workspace, or none. */
@Composable
internal fun BaseMapChooser(maps: List<OfflineMapFile>, viewer: MapViewerUiState, mapViewer: MapViewerViewModel) {
    var open by remember { mutableStateOf(false) }
    Box {
        Surface(
            onClick = { open = true },
            shape = MaterialTheme.shapes.small,
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            border = cardBorder(),
            shadowElevation = 2.dp,
        ) {
            Row(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Layers, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.secondary)
                Text(
                    when {
                        viewer.isOpening -> stringResource(Res.string.maps_opening, viewer.file?.name.orEmpty())
                        viewer.map != null -> viewer.map.file.name
                        else -> stringResource(Res.string.maps_no_base_map)
                    },
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
        DropdownMenu(open, onDismissRequest = { open = false }) {
            DropdownMenuItem(text = { Text(stringResource(Res.string.maps_no_base_map)) }, onClick = { open = false; mapViewer.close() })
            maps.forEach { file ->
                DropdownMenuItem(
                    text = { Text(file.name) },
                    leadingIcon = { Icon(Icons.Outlined.Map, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    onClick = { open = false; mapViewer.open(file) },
                )
            }
        }
    }
}
