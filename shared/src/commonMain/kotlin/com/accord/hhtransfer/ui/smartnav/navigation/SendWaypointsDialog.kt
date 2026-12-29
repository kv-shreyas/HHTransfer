package com.accord.hhtransfer.ui.smartnav.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Upload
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.accord.hhtransfer.domain.model.UsbDevice
import com.accord.hhtransfer.domain.model.WaypointMatch
import com.accord.hhtransfer.presentation.navigation.NavigationDataViewModel
import com.accord.hhtransfer.presentation.navigation.NavigationTab
import com.accord.hhtransfer.presentation.navigation.NavigationUiState
import com.accord.hhtransfer.presentation.navigation.SendMode
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.common_cancel
import com.accord.hhtransfer.resources.common_clear
import com.accord.hhtransfer.resources.count_device
import com.accord.hhtransfer.resources.count_route
import com.accord.hhtransfer.resources.count_waypoint
import com.accord.hhtransfer.resources.rt_with_waypoints
import com.accord.hhtransfer.resources.smartnav_no_devices
import com.accord.hhtransfer.resources.wp_add_update
import com.accord.hhtransfer.resources.wp_add_update_detail
import com.accord.hhtransfer.resources.wp_and_more
import com.accord.hhtransfer.resources.wp_close
import com.accord.hhtransfer.resources.wp_how
import com.accord.hhtransfer.resources.wp_note_differ
import com.accord.hhtransfer.resources.wp_note_new
import com.accord.hhtransfer.resources.wp_note_not_checked
import com.accord.hhtransfer.resources.wp_note_up_to_date
import com.accord.hhtransfer.resources.wp_replace
import com.accord.hhtransfer.resources.wp_replace_detail
import com.accord.hhtransfer.resources.wp_replace_warning
import com.accord.hhtransfer.resources.wp_search_devices
import com.accord.hhtransfer.resources.wp_select_all_n
import com.accord.hhtransfer.resources.wp_send_all_title
import com.accord.hhtransfer.resources.wp_send_title
import com.accord.hhtransfer.resources.wp_send_to
import com.accord.hhtransfer.resources.wp_target_devices
import com.accord.hhtransfer.resources.wp_tick_device
import com.accord.hhtransfer.ui.components.TooltipIconButton
import com.accord.hhtransfer.ui.smartnav.common.FormButton
import com.accord.hhtransfer.ui.smartnav.common.FormButtonStyle
import com.accord.hhtransfer.ui.smartnav.common.ListCaption
import com.accord.hhtransfer.ui.smartnav.common.WarningNote
import com.accord.hhtransfer.ui.smartnav.common.countOf
import com.accord.hhtransfer.ui.theme.brandHeadingFont
import org.jetbrains.compose.resources.stringResource

/** How many names the dialog's subtitle lists before "and N more". */
private const val NAMES_SHOWN = 3

/**
 * Sends the ticked waypoints, or on the Routes tab the ticked routes with their waypoints (all of them
 * when none is ticked), to the devices chosen here: added and updated by name, or replacing everything. It is the confirmation itself; [targets] start ticked.
 */
@Composable
internal fun SendWaypointsDialog(
    state: NavigationUiState,
    viewModel: NavigationDataViewModel,
    devices: List<UsbDevice>,
    targets: List<UsbDevice>,
    onDismiss: () -> Unit,
) {
    var ticked by remember { mutableStateOf(targets.map { it.id }.toSet().ifEmpty { devices.map { it.id }.toSet() }) }
    var mode by remember { mutableStateOf(SendMode.AddAndUpdate) }
    var query by remember { mutableStateOf("") }
    val routes = state.tab == NavigationTab.Routes
    // What goes, by id and name: the ticked waypoints (or routes), or all of them when none is ticked.
    val ticks = if (routes) state.checkedRoutes else state.checkedWaypoints
    val sending: List<Pair<Long, String>> =
        if (routes) state.routes.filter { ticks.isEmpty() || it.id in ticks }.map { it.id to it.name }
        else state.waypoints.filter { ticks.isEmpty() || it.id in ticks }.map { it.id to it.name }
    val colors = MaterialTheme.colorScheme

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = colors.surfaceContainerLowest,
            shadowElevation = 24.dp,
            modifier = Modifier.widthIn(max = 520.dp).fillMaxWidth(),
        ) {
            Column {
                // Title
                Row(Modifier.fillMaxWidth().padding(start = 24.dp, end = 16.dp, top = 22.dp, bottom = 16.dp), verticalAlignment = Alignment.Top) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        val count = countOf(if (routes) Res.plurals.count_route else Res.plurals.count_waypoint, sending.size)
                        Text(
                            if (ticks.isEmpty()) stringResource(Res.string.wp_send_all_title, count) else stringResource(Res.string.wp_send_title, count),
                            fontFamily = brandHeadingFont(),
                            fontSize = 22.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                        val shown = sending.take(NAMES_SHOWN).joinToString { it.second }
                        val names = if (sending.size > NAMES_SHOWN) stringResource(Res.string.wp_and_more, shown, sending.size - NAMES_SHOWN) else shown
                        Text(
                            if (routes) stringResource(Res.string.rt_with_waypoints, names) else names,
                            fontSize = 13.sp,
                            color = colors.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    TooltipIconButton(Icons.Outlined.Close, stringResource(Res.string.wp_close), onDismiss)
                }
                Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
                    // Target devices
                    Column(Modifier.padding(start = 24.dp, end = 24.dp, bottom = 18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.weight(1f)) { ListCaption(stringResource(Res.string.wp_target_devices)) }
                            if (devices.size > 1) {
                                val all = ticked.size == devices.size
                                LinkText(if (all) stringResource(Res.string.common_clear) else stringResource(Res.string.wp_select_all_n, devices.size)) {
                                    ticked = if (all) emptySet() else devices.map { it.id }.toSet()
                                }
                            }
                        }
                        if (devices.isEmpty()) Text(stringResource(Res.string.smartnav_no_devices), fontSize = 13.sp, color = colors.onSurfaceVariant)
                        if (devices.size > 4) DeviceSearch(query, stringResource(Res.string.wp_search_devices, devices.size)) { query = it }
                        Column(Modifier.heightIn(max = 300.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            devices.filter { it.label.contains(query.trim(), ignoreCase = true) }.forEach { device ->
                                val on = device.id in ticked
                                TargetRow(device.label, deviceNote(state, device.id, sending.map { it.first }, routes), on) {
                                    ticked = if (on) ticked - device.id else ticked + device.id
                                }
                            }
                        }
                    }
                    // How
                    Column(Modifier.padding(start = 24.dp, end = 24.dp, bottom = 20.dp).selectableGroup(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        ListCaption(stringResource(Res.string.wp_how))
                        ModeOption(stringResource(Res.string.wp_add_update), stringResource(Res.string.wp_add_update_detail), mode == SendMode.AddAndUpdate) { mode = SendMode.AddAndUpdate }
                        ModeOption(stringResource(Res.string.wp_replace), stringResource(Res.string.wp_replace_detail), mode == SendMode.ReplaceEverything) { mode = SendMode.ReplaceEverything }
                        if (mode == SendMode.ReplaceEverything) WarningNote(stringResource(Res.string.wp_replace_warning))
                    }
                }
                // Footer
                val line = colors.outlineVariant
                Row(
                    Modifier.fillMaxWidth()
                        .background(colors.surfaceContainerLow)
                        .drawBehind { drawLine(line, Offset(0f, 0.5f), Offset(size.width, 0.5f), 1.dp.toPx()) }
                        .padding(horizontal = 24.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                ) {
                    FormButton(stringResource(Res.string.common_cancel), onDismiss, height = 44.dp)
                    val chosen = devices.filter { it.id in ticked }
                    FormButton(
                        if (chosen.isEmpty()) stringResource(Res.string.wp_tick_device) else stringResource(Res.string.wp_send_to, countOf(Res.plurals.count_device, chosen.size)),
                        {
                            viewModel.send(chosen, mode)
                            onDismiss()
                        },
                        icon = Icons.Outlined.Upload,
                        enabled = chosen.isNotEmpty() && !state.isBusy,
                        style = FormButtonStyle.Dark,
                        height = 44.dp,
                    )
                }
            }
        }
    }
}

/** What a send would change on a device read before: "1 differs, 2 new", "Up to date" or "Not checked". */
@Composable
private fun deviceNote(state: NavigationUiState, deviceId: String, sending: List<Long>, routes: Boolean): String {
    val matches = if (routes) {
        val comparison = state.routeComparisons[deviceId] ?: return stringResource(Res.string.wp_note_not_checked)
        sending.mapNotNull { comparison[it]?.match }
    } else {
        val comparison = state.comparisons[deviceId] ?: return stringResource(Res.string.wp_note_not_checked)
        sending.mapNotNull { comparison[it]?.match }
    }
    val differ = matches.count { it == WaypointMatch.Differs }
    val new = matches.count { it == WaypointMatch.Missing }
    return listOfNotNull(
        differ.takeIf { it > 0 }?.let { stringResource(Res.string.wp_note_differ, it) },
        new.takeIf { it > 0 }?.let { stringResource(Res.string.wp_note_new, it) },
    ).joinToString(", ").ifEmpty { stringResource(Res.string.wp_note_up_to_date) }
}

@Composable
internal fun TargetRow(name: String, note: String, on: Boolean, onToggle: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(12.dp)
    Row(
        Modifier.fillMaxWidth()
            .clip(shape)
            .background(if (on) colors.primaryContainer.copy(alpha = 0.5f) else colors.surfaceContainerLowest)
            .border(if (on) 1.5.dp else 1.dp, if (on) colors.primary else colors.outlineVariant, shape)
            .toggleable(on, role = Role.Checkbox) { onToggle() }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TickBox(on)
        Icon(Icons.Outlined.PhoneAndroid, contentDescription = null, tint = colors.secondary, modifier = Modifier.size(17.dp))
        Text(name, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        Text(note, fontSize = 12.sp, color = colors.onSurfaceVariant, maxLines = 1)
    }
}

/** A radio card: the choice's name and what it does, ringed in the accent when chosen. */
@Composable
private fun ModeOption(title: String, detail: String, selected: Boolean, onSelect: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(12.dp)
    Row(
        Modifier.fillMaxWidth()
            .clip(shape)
            .border(if (selected) 2.dp else 1.dp, if (selected) colors.primary else colors.surfaceContainerHighest, shape)
            .selectable(selected, role = Role.RadioButton, onClick = onSelect)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            Modifier.padding(top = 1.dp).size(18.dp).border(2.dp, if (selected) colors.primary else colors.outline, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            if (selected) Box(Modifier.size(8.dp).background(colors.primary, CircleShape))
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Text(detail, fontSize = 12.sp, color = colors.onSurfaceVariant)
        }
    }
}

@Composable
private fun DeviceSearch(query: String, placeholder: String, onChange: (String) -> Unit) {
    val colors = MaterialTheme.colorScheme
    val style = TextStyle(fontSize = 13.sp, color = colors.onSurface)
    BasicTextField(
        query,
        onChange,
        Modifier.fillMaxWidth().semantics { contentDescription = placeholder },
        singleLine = true,
        textStyle = style,
        cursorBrush = SolidColor(colors.primary),
        decorationBox = { field ->
            Row(
                Modifier.fillMaxWidth().height(36.dp).border(1.dp, colors.surfaceContainerHighest, RoundedCornerShape(10.dp)).padding(horizontal = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Outlined.Search, contentDescription = null, tint = colors.onSurfaceVariant, modifier = Modifier.size(15.dp))
                Box(Modifier.weight(1f)) {
                    if (query.isEmpty()) Text(placeholder, style = style.copy(color = colors.onSurfaceVariant), maxLines = 1)
                    field()
                }
            }
        },
    )
}
