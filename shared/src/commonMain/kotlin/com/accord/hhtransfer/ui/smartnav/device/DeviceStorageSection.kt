package com.accord.hhtransfer.ui.smartnav.device

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.InsertDriveFile
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.accord.hhtransfer.domain.model.StorageReport
import com.accord.hhtransfer.presentation.common.asString
import com.accord.hhtransfer.presentation.port.DisplayFormatter
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.devices_0_b_128_gb
import com.accord.hhtransfer.resources.devices_0_b_128_gb_used
import com.accord.hhtransfer.resources.devices_0_b_128_gb_used_2
import com.accord.hhtransfer.resources.devices_128_gb
import com.accord.hhtransfer.resources.devices_128_gb_total
import com.accord.hhtransfer.resources.devices_128_gb_used_available
import com.accord.hhtransfer.resources.devices_128_gb_used_available_2
import com.accord.hhtransfer.resources.devices_available
import com.accord.hhtransfer.resources.devices_couldnt_read_device
import com.accord.hhtransfer.resources.devices_device_storage
import com.accord.hhtransfer.resources.devices_files_root
import com.accord.hhtransfer.resources.devices_not_calculated_yet_can_take
import com.accord.hhtransfer.resources.devices_occupied_smartnav
import com.accord.hhtransfer.resources.devices_other_smartnav
import com.accord.hhtransfer.resources.devices_recalculate
import com.accord.hhtransfer.resources.devices_smartnav_root_has_no_folders
import com.accord.hhtransfer.resources.devices_storage_calculating
import com.accord.hhtransfer.resources.devices_storage_description
import com.accord.hhtransfer.resources.devices_storage_hide_details
import com.accord.hhtransfer.resources.devices_storage_show_details
import com.accord.hhtransfer.resources.devices_total_device_storage
import com.accord.hhtransfer.ui.components.TooltipIconButton
import com.accord.hhtransfer.ui.components.describedAs
import com.accord.hhtransfer.ui.smartnav.common.Muted
import com.accord.hhtransfer.ui.smartnav.common.SecondaryButton
import com.accord.hhtransfer.ui.smartnav.common.Tile
import com.accord.hhtransfer.ui.theme.HHTheme
import org.jetbrains.compose.resources.stringResource

/**
 * The Info tab's storage section: how much of the chosen device SmartNav takes against its 128 GB. It is
 * read when Connected devices first shows the device (Recalculate reads it again). Collapsed, it shows
 * the total and the bar; the arrow opens the folder-by-folder details. What was last read for each
 * device stays shown, but can't be read again, once the device is unplugged.
 */
@Composable
internal fun StorageSection(device: DeviceStorage, formatter: DisplayFormatter) {
    val storage = device.state
    val calculating = storage?.isCalculating == true
    val report = storage?.report
    val hasDetails = report != null && (report.folders.isNotEmpty() || report.files.isNotEmpty())
    // Closed for each device until opened; a view choice only, so it lives here rather than in a ViewModel.
    var expanded by rememberSaveable(device.label) { mutableStateOf(false) }
    InfoSection(
        stringResource(Res.string.devices_device_storage),
        actions = {
            SecondaryButton(
                stringResource(Res.string.devices_recalculate),
                { device.onCalculate?.invoke() },
                enabled = device.onCalculate != null && !calculating,
                icon = Icons.Outlined.Refresh,
            )
            if (hasDetails) ExpandButton(expanded) { expanded = !expanded }
        },
    ) {
        Column(Modifier.fillMaxWidth().padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Muted(stringResource(Res.string.devices_128_gb_total, device.label))
            if (calculating) {
                LinearProgressIndicator(Modifier.fillMaxWidth())
                if (report == null) Muted(stringResource(Res.string.devices_storage_calculating))
            }
            when {
                report == null && storage?.error == null -> if (!calculating) {
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Tile(Icons.Outlined.Storage, HHTheme.colors.logsTile, size = 44.dp)
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(stringResource(Res.string.devices_0_b_128_gb), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            Muted(stringResource(Res.string.devices_not_calculated_yet_can_take))
                        }
                    }
                }
                report == null -> Text(
                    stringResource(Res.string.devices_couldnt_read_device, storage?.error?.asString().orEmpty()),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                )
                !hasDetails && report.totalBytes == 0L -> Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(Res.string.devices_0_b_128_gb_used_2), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Muted("· " + stringResource(Res.string.devices_0_b_128_gb_used))
                    }
                    Muted(stringResource(Res.string.devices_smartnav_root_has_no_folders))
                }
                else -> {
                    StorageSummary(report, formatter)
                    AnimatedVisibility(expanded, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
                        StorageDetails(report, formatter)
                    }
                }
            }
        }
    }
}

/** The down arrow that opens the details; it points up while they are open. */
@Composable
private fun ExpandButton(expanded: Boolean, onToggle: () -> Unit) = TooltipIconButton(
    if (expanded) Icons.Outlined.KeyboardArrowUp else Icons.Outlined.KeyboardArrowDown,
    stringResource(if (expanded) Res.string.devices_storage_hide_details else Res.string.devices_storage_show_details),
    onToggle,
    tint = MaterialTheme.colorScheme.onSurface,
)

private const val TOTAL_DEVICE_STORAGE_BYTES = 128L * 1024L * 1024L * 1024L // 128 GB

/** What SmartNav takes of the device's 128 GB: the total, a bar of the largest folders, and its legend. */
@Composable
private fun StorageSummary(report: StorageReport, formatter: DisplayFormatter) {
    val totalDeviceBytes = TOTAL_DEVICE_STORAGE_BYTES
    val occupiedBytes = report.totalBytes
    val availableBytes = (totalDeviceBytes - occupiedBytes).coerceAtLeast(0L)

    val primary = MaterialTheme.colorScheme.primary
    val teal = HHTheme.colors.mapsTile.content
    val other = MaterialTheme.colorScheme.outline
    val availableColor = MaterialTheme.colorScheme.surfaceContainerHighest

    val top = report.folders.take(2)
    val otherSmartNavBytes = (occupiedBytes - top.sumOf { it.sizeBytes }).coerceAtLeast(0L)

    val segments = mutableListOf<Triple<String, Long, Color>>()
    top.forEachIndexed { i, f ->
        segments.add(Triple(f.name, f.sizeBytes, if (i == 0) primary else teal))
    }
    if (otherSmartNavBytes > 0) {
        segments.add(Triple(stringResource(Res.string.devices_other_smartnav), otherSmartNavBytes, other))
    }
    segments.add(Triple(stringResource(Res.string.devices_available), availableBytes, availableColor))

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(Res.string.devices_128_gb, formatter.size(occupiedBytes)), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Muted(stringResource(Res.string.devices_128_gb_used_available, formatter.size(occupiedBytes), formatter.size(availableBytes)))
            }
        }
        Row(
            Modifier.fillMaxWidth().height(12.dp).clip(RoundedCornerShape(6.dp)).background(MaterialTheme.colorScheme.surfaceContainer)
                .describedAs(stringResource(Res.string.devices_storage_description, formatter.size(occupiedBytes), formatter.size(availableBytes))),
        ) {
            segments.filter { it.second > 0 }.forEach { (_, size, color) ->
                Box(Modifier.weight((size.toDouble() / totalDeviceBytes).toFloat()).height(12.dp).background(color))
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            segments.forEach { (name, size, color) ->
                Legend("$name (${formatter.size(size)})", color)
            }
        }
    }
}

/** Each folder (and the loose files) against SmartNav's total, then SmartNav against the device's 128 GB. */
@Composable
private fun StorageDetails(report: StorageReport, formatter: DisplayFormatter) {
    val totalDeviceBytes = TOTAL_DEVICE_STORAGE_BYTES
    val occupiedBytes = report.totalBytes
    val availableBytes = (totalDeviceBytes - occupiedBytes).coerceAtLeast(0L)
    val primary = MaterialTheme.colorScheme.primary
    val teal = HHTheme.colors.mapsTile.content
    val other = MaterialTheme.colorScheme.outline
    Column {
        report.folders.forEachIndexed { index, folder ->
            if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.surfaceContainer)
            Row(Modifier.fillMaxWidth().heightIn(min = 38.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Row(Modifier.width(180.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Folder, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                    Text(folder.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                LinearProgressIndicator(
                    progress = { (folder.sizeBytes.toFloat() / occupiedBytes.coerceAtLeast(1L)).coerceIn(0f, 1f) },
                    modifier = Modifier.weight(1f),
                    color = if (index == 0) primary else if (index == 1) teal else other,
                    trackColor = MaterialTheme.colorScheme.surfaceContainer,
                    drawStopIndicator = {},
                    gapSize = 0.dp,
                )
                Text(formatter.size(folder.sizeBytes), style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.End, modifier = Modifier.width(80.dp))
            }
        }
        val rootFilesSize = report.files.sumOf { it.sizeBytes }
        if (rootFilesSize > 0) {
            if (report.folders.isNotEmpty()) HorizontalDivider(color = MaterialTheme.colorScheme.surfaceContainer)
            Row(Modifier.fillMaxWidth().heightIn(min = 38.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Row(Modifier.width(180.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.AutoMirrored.Outlined.InsertDriveFile, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                    Text(stringResource(Res.string.devices_files_root), style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                LinearProgressIndicator(
                    progress = { (rootFilesSize.toFloat() / occupiedBytes.coerceAtLeast(1L)).coerceIn(0f, 1f) },
                    modifier = Modifier.weight(1f),
                    color = other,
                    trackColor = MaterialTheme.colorScheme.surfaceContainer,
                    drawStopIndicator = {},
                    gapSize = 0.dp,
                )
                Text(formatter.size(rootFilesSize), style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.End, modifier = Modifier.width(80.dp))
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Row(
            Modifier.fillMaxWidth().heightIn(min = 38.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(Modifier.width(180.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Folder, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                Text(stringResource(Res.string.devices_occupied_smartnav), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            LinearProgressIndicator(
                progress = { (occupiedBytes.toDouble() / totalDeviceBytes).toFloat() },
                modifier = Modifier.weight(1f),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceContainer,
                drawStopIndicator = {},
                gapSize = 0.dp,
            )
            Text(formatter.size(occupiedBytes), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.End, modifier = Modifier.width(80.dp))
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Row(
            Modifier.fillMaxWidth().heightIn(min = 40.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(Modifier.width(180.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Storage, contentDescription = null, tint = primary, modifier = Modifier.size(16.dp))
                Text(stringResource(Res.string.devices_total_device_storage), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Box(Modifier.weight(1f)) {
                Text(
                    stringResource(Res.string.devices_128_gb_used_available_2, formatter.size(occupiedBytes), formatter.size(availableBytes)),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(stringResource(Res.string.devices_128_gb, formatter.size(occupiedBytes)), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, textAlign = TextAlign.End, modifier = Modifier.width(120.dp))
        }
    }
}

@Composable
private fun Legend(name: String, color: Color) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(8.dp).background(color, CircleShape))
        Text(name, style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp), color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
