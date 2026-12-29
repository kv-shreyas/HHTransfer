package com.accord.hhtransfer.ui.smartnav.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.accord.hhtransfer.domain.model.NavigationData
import com.accord.hhtransfer.domain.model.UsbDevice
import com.accord.hhtransfer.domain.model.WaypointMatch
import com.accord.hhtransfer.presentation.common.asString
import com.accord.hhtransfer.presentation.navigation.DeviceCopy
import com.accord.hhtransfer.presentation.navigation.NavigationDataViewModel
import com.accord.hhtransfer.presentation.navigation.NavigationUiState
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.common_clear
import com.accord.hhtransfer.resources.common_select_all
import com.accord.hhtransfer.resources.wp_device_state_a11y
import com.accord.hhtransfer.resources.wp_more_devices
import com.accord.hhtransfer.resources.wp_more_devices_a11y
import com.accord.hhtransfer.resources.wp_n_shown
import com.accord.hhtransfer.resources.wp_not_read
import com.accord.hhtransfer.resources.wp_read_again
import com.accord.hhtransfer.resources.wp_read_failed
import com.accord.hhtransfer.resources.wp_reading
import com.accord.hhtransfer.resources.wp_reading_device
import com.accord.hhtransfer.resources.wp_search
import com.accord.hhtransfer.resources.wp_select_all_n
import com.accord.hhtransfer.resources.wp_source
import com.accord.hhtransfer.resources.wp_this_computer
import com.accord.hhtransfer.resources.wp_try_again
import com.accord.hhtransfer.resources.wp_viewing_read_only
import com.accord.hhtransfer.ui.smartnav.common.WarningNote
import org.jetbrains.compose.resources.stringResource

/** How many devices get a tab of their own before the rest go under "+N more". */
private const val DEVICE_TABS = 2

// ---- Whose list: this computer's or a device's

/** This computer ([computerCount] items), then a tab for each of the first devices, the rest under "+N more". */
@Composable
internal fun SourceTabs(state: NavigationUiState, devices: List<UsbDevice>, computerCount: Int, count: (NavigationData) -> Int, onSelect: (String?) -> Unit) {
    val line = MaterialTheme.colorScheme.outlineVariant
    val label = stringResource(Res.string.wp_source)
    // The device being viewed keeps its tab even when it is one of the rest.
    val tabbed = devices.take(DEVICE_TABS).let { first -> if (state.source != null && first.none { it.id == state.source }) first + devices.filter { it.id == state.source } else first }
    val rest = devices.filter { it !in tabbed }
    Row(
        Modifier.fillMaxWidth()
            .drawBehind { drawLine(line, Offset(0f, size.height - 0.5f), Offset(size.width, size.height - 0.5f), 1.dp.toPx()) }
            .padding(start = 16.dp, end = 16.dp, top = 12.dp)
            .selectableGroup()
            .semantics { contentDescription = label },
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        SourceTab(stringResource(Res.string.wp_this_computer), computerCount.toString(), selected = state.source == null, dot = false) { onSelect(null) }
        tabbed.forEach { device ->
            SourceTab(device.label, copyDetail(state.deviceCopies[device.id], count), selected = state.source == device.id, dot = true) { onSelect(device.id) }
        }
        if (rest.isNotEmpty()) MoreDevices(rest, onSelect)
    }
}

@Composable
private fun copyDetail(copy: DeviceCopy?, count: (NavigationData) -> Int): String = when (copy) {
    null -> stringResource(Res.string.wp_not_read)
    DeviceCopy.Reading -> stringResource(Res.string.wp_reading)
    is DeviceCopy.Failed -> stringResource(Res.string.wp_read_failed)
    is DeviceCopy.Read -> count(copy.navigation.data).toString()
}

@Composable
private fun SourceTab(title: String, detail: String, selected: Boolean, dot: Boolean, onClick: () -> Unit) {
    val primary = MaterialTheme.colorScheme.primary
    Column(
        Modifier.clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
            .selectable(selected, role = Role.Tab, onClick = onClick)
            .drawBehind { if (selected) drawLine(primary, Offset(0f, size.height - 1.dp.toPx()), Offset(size.width, size.height - 1.dp.toPx()), 2.dp.toPx()) }
            .alpha(if (selected) 1f else 0.75f)
            .padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 10.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            if (dot) Box(Modifier.size(7.dp).background(primary, CircleShape))
            Text(title, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Text(detail, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
    }
}

@Composable
private fun MoreDevices(rest: List<UsbDevice>, onSelect: (String?) -> Unit) {
    var open by remember { mutableStateOf(false) }
    val a11y = stringResource(Res.string.wp_more_devices_a11y, rest.size)
    Box {
        Column(
            Modifier.clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                .clickable(role = Role.DropdownList) { open = true }
                .semantics { contentDescription = a11y }
                .alpha(0.75f)
                .padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(Res.string.wp_more_devices, rest.size), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                Icon(Icons.Outlined.ExpandMore, contentDescription = null, modifier = Modifier.size(14.dp))
            }
            Text(
                if (rest.size == 1) rest.single().label else "${rest.first().label}–${rest.last().label}",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        DropdownMenu(open, onDismissRequest = { open = false }) {
            rest.forEach { device ->
                DropdownMenuItem(text = { Text(device.label, maxLines = 1, overflow = TextOverflow.Ellipsis) }, onClick = { open = false; onSelect(device.id) })
            }
        }
    }
}

/** Under a device's tab: that it is read-only, still being read, or couldn't be read. */
@Composable
internal fun SourceNote(state: NavigationUiState, device: UsbDevice, viewModel: NavigationDataViewModel) {
    val box = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp)
    when (val copy = state.deviceCopies[device.id]) {
        is DeviceCopy.Failed -> WarningNote(copy.reason.asString(), box) {
            LinkText(stringResource(Res.string.wp_try_again)) { viewModel.readDevice(device.id) }
        }
        is DeviceCopy.Read -> InfoNote(box, busy = false) {
            val text = stringResource(Res.string.wp_viewing_read_only, device.label)
            Text(
                buildAnnotatedString {
                    append(text)
                    val at = text.indexOf(device.label)
                    if (at >= 0) addStyle(SpanStyle(fontWeight = FontWeight.SemiBold), at, at + device.label.length)
                },
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.weight(1f),
            )
            LinkText(stringResource(Res.string.wp_read_again), enabled = !state.isBusy) { viewModel.readDevice(device.id) }
        }
        else -> InfoNote(box, busy = true) {
            Text(stringResource(Res.string.wp_reading_device, device.label), fontSize = 13.sp, color = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun InfoNote(modifier: Modifier, busy: Boolean, content: @Composable RowScope.() -> Unit) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier.fillMaxWidth().background(colors.primaryContainer, RoundedCornerShape(12.dp)).padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (busy) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = colors.onPrimaryContainer)
        else Icon(Icons.Outlined.Visibility, contentDescription = null, tint = colors.onPrimaryContainer, modifier = Modifier.size(16.dp))
        content()
    }
}

/** A text button in the accent, as the design's inline actions ("Select all", "Clear"). */
@Composable
internal fun LinkText(text: String, enabled: Boolean = true, fontSize: Int = 12, onClick: () -> Unit) {
    Text(
        text,
        fontSize = fontSize.sp,
        fontWeight = FontWeight.SemiBold,
        color = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        modifier = Modifier.clip(RoundedCornerShape(6.dp)).clickable(enabled = enabled, role = Role.Button, onClick = onClick).padding(horizontal = 4.dp, vertical = 4.dp),
    )
}

/** What the dots mean, and whose dot is whose: the devices in the dots' order. */
@Composable
internal fun Legend(compared: List<UsbDevice>) {
    Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
        WaypointMatch.entries.forEach { match ->
            val label = matchLabel(match)
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                SyncDot(match, label)
                Text(label, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Text(
            compared.joinToString(" · ") { it.label },
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
            textAlign = TextAlign.End,
        )
    }
}

@Composable
internal fun SearchBox(query: String, placeholder: String, onChange: (String) -> Unit) {
    val colors = MaterialTheme.colorScheme
    val label = stringResource(Res.string.wp_search)
    val style = TextStyle(fontSize = 14.sp, color = colors.onSurface)
    BasicTextField(
        query,
        onChange,
        Modifier.fillMaxWidth().semantics { contentDescription = label },
        singleLine = true,
        textStyle = style,
        cursorBrush = SolidColor(colors.primary),
        decorationBox = { field ->
            Row(
                Modifier.fillMaxWidth().height(38.dp)
                    .border(1.dp, colors.surfaceContainerHighest, RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Outlined.Search, contentDescription = null, tint = colors.onSurfaceVariant, modifier = Modifier.size(16.dp))
                Box(Modifier.weight(1f)) {
                    if (query.isEmpty()) Text(placeholder, style = style.copy(color = colors.onSurfaceVariant), maxLines = 1)
                    field()
                }
            }
        },
    )
}

/** The tick box for all shown, the count, and select all or clear. */
@Composable
internal fun SelectAllBar(total: Int, shown: Int, checkedShown: Int, onAll: () -> Unit, onClear: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val line = colors.outlineVariant
    val all = shown > 0 && checkedShown == shown
    Row(
        Modifier.fillMaxWidth()
            .background(colors.surfaceContainerLow)
            .drawBehind { drawLine(line, Offset(0f, size.height - 0.5f), Offset(size.width, size.height - 0.5f), 1.dp.toPx()) }
            .padding(horizontal = 20.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val label = stringResource(Res.string.common_select_all)
        TickBox(
            all,
            Modifier.clip(RoundedCornerShape(6.dp))
                .toggleable(all, enabled = shown > 0, role = Role.Checkbox) { if (all) onClear() else onAll() }
                .semantics { contentDescription = label },
            partly = checkedShown in 1 until shown,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(total.toString(), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            if (shown != total) Text(stringResource(Res.string.wp_n_shown, shown), fontSize = 12.sp, color = colors.onSurfaceVariant)
        }
        Spacer(Modifier.weight(1f))
        when {
            all -> LinkText(stringResource(Res.string.common_clear), onClick = onClear)
            shown > 0 -> LinkText(stringResource(Res.string.wp_select_all_n, shown), onClick = onAll)
        }
    }
}

/**
 * A row of the list: its tick box, [tile], [title] over [detail], and one dot per device ([dots]: the
 * device's name and how the item stands there). The open one is raised on grey.
 */
@Composable
internal fun NavListRow(
    title: String,
    detail: String,
    tile: @Composable (selected: Boolean) -> Unit,
    selected: Boolean,
    checked: Boolean,
    dots: List<Pair<String, WaypointMatch>>,
    onCheck: () -> Unit,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(12.dp)
    Row(
        Modifier.fillMaxWidth()
            .clip(shape)
            .background(if (selected) colors.surfaceContainer else Color.Transparent)
            .border(1.dp, if (selected) colors.outline.copy(alpha = 0.35f) else Color.Transparent, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 9.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TickBox(checked, Modifier.clip(RoundedCornerShape(6.dp)).toggleable(checked, role = Role.Checkbox) { onCheck() }.semantics { contentDescription = title })
        tile(selected)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(detail, fontSize = 12.sp, color = colors.onSurfaceVariant, maxLines = 1)
        }
        if (dots.isNotEmpty()) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                dots.forEach { (device, match) -> SyncDot(match, stringResource(Res.string.wp_device_state_a11y, device, matchLabel(match))) }
            }
        }
    }
}

/** Under the list: how many are ticked (in bold when some are) with Clear, then [buttons]. */
@Composable
internal fun SelectionFooter(summary: String, strong: Boolean, onClear: (() -> Unit)?, buttons: @Composable ColumnScope.() -> Unit) {
    val colors = MaterialTheme.colorScheme
    val line = colors.outlineVariant
    Column(
        Modifier.fillMaxWidth()
            .background(colors.surfaceContainerLow)
            .drawBehind { drawLine(line, Offset(0f, 0.5f), Offset(size.width, 0.5f), 1.dp.toPx()) }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                summary,
                fontSize = 14.sp,
                fontWeight = if (strong) FontWeight.SemiBold else FontWeight.Normal,
                color = if (strong) colors.onSurface else colors.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            onClear?.let { LinkText(stringResource(Res.string.common_clear), fontSize = 13, onClick = it) }
        }
        buttons()
    }
}
