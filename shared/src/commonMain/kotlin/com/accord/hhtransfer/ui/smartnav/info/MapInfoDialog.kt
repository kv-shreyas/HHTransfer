package com.accord.hhtransfer.ui.smartnav.info

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.accord.hhtransfer.domain.model.MetadataSection
import com.accord.hhtransfer.domain.model.OfflineMapKind
import com.accord.hhtransfer.presentation.common.asString
import com.accord.hhtransfer.presentation.maps.MapInfoUiState
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.common_close
import com.accord.hhtransfer.resources.maps_copied
import com.accord.hhtransfer.resources.maps_copy_all
import com.accord.hhtransfer.resources.maps_raster_map_mbtiles
import com.accord.hhtransfer.resources.maps_reading_file_large_raster_maps
import com.accord.hhtransfer.resources.maps_vector_map_mapsforge
import com.accord.hhtransfer.ui.components.dialog.DialogAction
import com.accord.hhtransfer.ui.components.dialog.DialogKind
import com.accord.hhtransfer.ui.components.dialog.HHDialog
import com.accord.hhtransfer.ui.smartnav.common.InfoCallout
import com.accord.hhtransfer.ui.smartnav.common.Muted
import com.accord.hhtransfer.ui.smartnav.common.Pill
import com.accord.hhtransfer.ui.theme.CodeTextStyle
import com.accord.hhtransfer.ui.theme.HHTheme
import com.accord.hhtransfer.ui.theme.cardBorder
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource

/**
 * A map file's information, in sections. Values can be selected and copied one by one, or all at
 * once as plain text with Copy all.
 */
/** How long "Copied" shows after Copy all. */
private const val COPIED_CONFIRMATION_MS = 1_500L

@Composable
internal fun MapInfoDialog(state: MapInfoUiState, onClose: () -> Unit) {
    val file = state.file ?: return
    val clipboard = LocalClipboardManager.current
    var copied by remember { mutableStateOf(false) }
    LaunchedEffect(copied) {
        if (copied) {
            delay(COPIED_CONFIRMATION_MS)
            copied = false
        }
    }
    HHDialog(
        kind = DialogKind.Info,
        title = file.name,
        message = if (file.kind == OfflineMapKind.Vector) stringResource(Res.string.maps_vector_map_mapsforge) else stringResource(Res.string.maps_raster_map_mbtiles),
        icon = Icons.Outlined.Info,
        onDismissRequest = onClose,
        primary = DialogAction(stringResource(Res.string.common_close), onClick = onClose),
        secondary = state.metadata?.let { metadata ->
            DialogAction(if (copied) stringResource(Res.string.maps_copied) else stringResource(Res.string.maps_copy_all), icon = Icons.Outlined.ContentCopy) {
                clipboard.setText(AnnotatedString(metadata.asText()))
                copied = true
            }
        },
        maxWidth = 720.dp,
    ) {
        when {
            state.isLoading -> Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                Muted(stringResource(Res.string.maps_reading_file_large_raster_maps))
            }
            state.error != null -> InfoCallout(state.error.asString(), tone = HHTheme.colors.danger)
            else -> state.metadata?.let { metadata ->
                SelectionContainer {
                    Column(
                        Modifier.fillMaxWidth().heightIn(max = 520.dp).verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        metadata.sections.forEach { Section(it) }
                    }
                }
            }
        }
    }
}

@Composable
private fun Section(section: MetadataSection) {
    Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceContainerLow, border = cardBorder()) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(section.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                if (section.entries.isNotEmpty()) Pill("${section.entries.size}", HHTheme.colors.neutral)
            }
            section.note?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            if (section.entries.isNotEmpty()) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            section.entries.forEach { entry ->
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(entry.label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(150.dp))
                    Text(
                        entry.value,
                        style = if (entry.code) CodeTextStyle.copy(fontSize = 12.sp, lineHeight = 17.sp) else MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}
