package com.accord.hhtransfer.ui.smartnav.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Route
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.accord.hhtransfer.domain.model.NavigationRules
import com.accord.hhtransfer.domain.model.UsbDevice
import com.accord.hhtransfer.domain.model.Waypoint
import com.accord.hhtransfer.domain.model.WaypointCategory
import com.accord.hhtransfer.domain.model.WaypointMatch
import com.accord.hhtransfer.presentation.common.asString
import com.accord.hhtransfer.presentation.common.labelRes
import com.accord.hhtransfer.presentation.common.toUiText
import com.accord.hhtransfer.presentation.navigation.DeviceCopy
import com.accord.hhtransfer.presentation.navigation.NavigationDataViewModel
import com.accord.hhtransfer.presentation.navigation.NavigationTab
import com.accord.hhtransfer.presentation.navigation.NavigationUiState
import com.accord.hhtransfer.presentation.navigation.WaypointDraft
import com.accord.hhtransfer.presentation.navigation.coordinate
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.count_route
import com.accord.hhtransfer.resources.navpage_altitude_m
import com.accord.hhtransfer.resources.navpage_close_without_saving
import com.accord.hhtransfer.resources.navpage_latitude
import com.accord.hhtransfer.resources.navpage_longitude
import com.accord.hhtransfer.resources.navpage_moving_re_measures_them
import com.accord.hhtransfer.resources.navpage_name
import com.accord.hhtransfer.resources.navpage_new_waypoint
import com.accord.hhtransfer.resources.navpage_note
import com.accord.hhtransfer.resources.navpage_save
import com.accord.hhtransfer.resources.navpage_show_smartnavs_map
import com.accord.hhtransfer.resources.wp_close
import com.accord.hhtransfer.resources.wp_copy_this
import com.accord.hhtransfer.resources.wp_delete
import com.accord.hhtransfer.resources.wp_drag_or_type
import com.accord.hhtransfer.resources.wp_in_routes
import com.accord.hhtransfer.resources.wp_on_devices
import com.accord.hhtransfer.resources.wp_on_map_detail
import com.accord.hhtransfer.resources.wp_open_in_routes
import com.accord.hhtransfer.resources.wp_read
import com.accord.hhtransfer.resources.wp_read_only_note
import com.accord.hhtransfer.resources.wp_reading
import com.accord.hhtransfer.resources.wp_route_point
import com.accord.hhtransfer.resources.wp_save_changes
import com.accord.hhtransfer.resources.wp_state_differs
import com.accord.hhtransfer.resources.wp_state_missing
import com.accord.hhtransfer.resources.wp_state_not_read
import com.accord.hhtransfer.resources.wp_state_same
import com.accord.hhtransfer.resources.wp_symbol_of
import com.accord.hhtransfer.resources.wp_waypoint
import com.accord.hhtransfer.ui.components.TooltipIconButton
import com.accord.hhtransfer.ui.smartnav.common.CheckRow
import com.accord.hhtransfer.ui.smartnav.common.FieldLabel
import com.accord.hhtransfer.ui.smartnav.common.FormButton
import com.accord.hhtransfer.ui.smartnav.common.FormButtonStyle
import com.accord.hhtransfer.ui.smartnav.common.FormField
import com.accord.hhtransfer.ui.smartnav.common.HelpText
import com.accord.hhtransfer.ui.smartnav.common.ListCaption
import com.accord.hhtransfer.ui.smartnav.common.countOf
import com.accord.hhtransfer.ui.theme.HHTheme
import com.accord.hhtransfer.ui.theme.brandHeadingFont
import org.jetbrains.compose.resources.stringResource

/** The waypoint being added or edited, beside the map: its fields, routes and how it stands on each device. */
@Composable
internal fun WaypointEditPanel(draft: WaypointDraft, state: NavigationUiState, viewModel: NavigationDataViewModel, devices: List<UsbDevice>, modifier: Modifier = Modifier) {
    val problem = viewModel.waypointProblem(draft)?.toUiText()?.asString()
    val nameProblem = NavigationRules.nameProblem(draft.name, state.takenWaypointNames(draft.id))?.toUiText()?.asString()
    PanelFrame(modifier) {
        PanelHeader(
            if (draft.isNew) stringResource(Res.string.navpage_new_waypoint) else stringResource(Res.string.wp_waypoint),
            draft.name.ifBlank { stringResource(Res.string.navpage_new_waypoint) },
            stringResource(Res.string.navpage_close_without_saving),
            viewModel::closeEditor,
        )
        PanelBody {
            FormField(stringResource(Res.string.navpage_name), draft.name, { v -> viewModel.updateWaypointDraft { it.copy(name = v) } }, Modifier.fillMaxWidth(), error = nameProblem.takeIf { draft.name.isNotEmpty() })
            SymbolPicker(
                draft.category, draft.subCategory,
                onCategory = { c -> viewModel.updateWaypointDraft { it.copy(category = c, subCategory = c.subCategories.first()) } },
                onSymbol = { s -> viewModel.updateWaypointDraft { it.copy(subCategory = s) } },
            )
            Position(
                draft.latitude, draft.longitude, draft.altitude,
                onLatitude = { v -> viewModel.updateWaypointDraft { it.copy(latitude = v) } },
                onLongitude = { v -> viewModel.updateWaypointDraft { it.copy(longitude = v) } },
                onAltitude = { v -> viewModel.updateWaypointDraft { it.copy(altitude = v) } },
            )
            FormField(stringResource(Res.string.navpage_note), draft.note, { v -> viewModel.updateWaypointDraft { it.copy(note = v) } }, Modifier.fillMaxWidth())
            CheckRow(stringResource(Res.string.navpage_show_smartnavs_map), stringResource(Res.string.wp_on_map_detail), draft.isOnMap, { v -> viewModel.updateWaypointDraft { it.copy(isOnMap = v) } })
            if (!draft.isNew) {
                InRoutes(draft.id, state, viewModel)
                OnDevices(draft.id, state, viewModel, devices)
            }
        }
        PanelFooter {
            problem?.takeIf { draft.name.isNotEmpty() || draft.latitude.isNotEmpty() }?.let {
                Text(it, fontSize = 12.sp, color = HHTheme.colors.danger.content)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!draft.isNew) FormButton(stringResource(Res.string.wp_delete), { viewModel.askDeleteWaypoint(draft.id) }, enabled = !state.isBusy, height = 44.dp)
                FormButton(
                    if (draft.isNew) stringResource(Res.string.navpage_save) else stringResource(Res.string.wp_save_changes),
                    viewModel::saveWaypoint,
                    Modifier.weight(1f),
                    enabled = problem == null && !state.isBusy,
                    style = FormButtonStyle.Primary,
                    height = 44.dp,
                )
            }
        }
    }
}

/** A device's waypoint, read-only, with a way to copy it to this computer. */
@Composable
internal fun DeviceWaypointPanel(waypoint: Waypoint, device: UsbDevice, state: NavigationUiState, viewModel: NavigationDataViewModel, modifier: Modifier = Modifier) {
    PanelFrame(modifier) {
        PanelHeader(stringResource(Res.string.wp_waypoint), waypoint.name, stringResource(Res.string.wp_close)) { viewModel.selectDeviceWaypoint(null) }
        PanelBody {
            FormField(stringResource(Res.string.navpage_name), waypoint.name, {}, Modifier.fillMaxWidth(), enabled = false)
            SymbolPicker(waypoint.category, waypoint.subCategory, onCategory = null, onSymbol = null)
            Position(waypoint.latitude.coordinate(), waypoint.longitude.coordinate(), waypoint.altitude.toString())
            FormField(stringResource(Res.string.navpage_note), waypoint.note.orEmpty(), {}, Modifier.fillMaxWidth(), enabled = false)
        }
        PanelFooter {
            HelpText(stringResource(Res.string.wp_read_only_note))
            FormButton(
                stringResource(Res.string.wp_copy_this),
                { viewModel.copyFromDevice(device, setOf(waypoint.id)) },
                Modifier.fillMaxWidth(),
                icon = Icons.Outlined.Download,
                enabled = state.hasDatabase && !state.isBusy,
                busy = state.isBusy,
                style = FormButtonStyle.Dark,
                height = 44.dp,
            )
        }
    }
}

// ---- Frame

@Composable
internal fun PanelFrame(modifier: Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.background(MaterialTheme.colorScheme.surfaceContainerLowest), content = content)
}

/** "WAYPOINT" over the name in the heading font, and Close. */
@Composable
internal fun PanelHeader(eyebrow: String, title: String, closeLabel: String, onClose: () -> Unit) {
    val line = MaterialTheme.colorScheme.outlineVariant
    Row(
        Modifier.fillMaxWidth()
            .drawBehind { drawLine(line, Offset(0f, size.height - 0.5f), Offset(size.width, size.height - 0.5f), 1.dp.toPx()) }
            .padding(start = 20.dp, end = 12.dp, top = 18.dp, bottom = 18.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            ListCaption(eyebrow)
            Text(title, fontFamily = brandHeadingFont(), fontSize = 20.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        TooltipIconButton(Icons.Outlined.Close, closeLabel, onClose)
    }
}

@Composable
internal fun ColumnScope.PanelBody(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        content = content,
    )
}

@Composable
internal fun PanelFooter(content: @Composable ColumnScope.() -> Unit) {
    val colors = MaterialTheme.colorScheme
    val line = colors.outlineVariant
    Column(
        Modifier.fillMaxWidth()
            .background(colors.surfaceContainerLow)
            .drawBehind { drawLine(line, Offset(0f, 0.5f), Offset(size.width, 0.5f), 1.dp.toPx()) }
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        content = content,
    )
}

/** A part of the panel set off by a hairline above it, as Routes and On devices are. */
@Composable
internal fun RuledSection(content: @Composable ColumnScope.() -> Unit) {
    val line = MaterialTheme.colorScheme.outlineVariant
    Column(
        Modifier.fillMaxWidth()
            .drawBehind { drawLine(line, Offset(0f, 0.5f), Offset(size.width, 0.5f), 1.dp.toPx()) }
            .padding(top = 14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        content = content,
    )
}

// ---- Fields

/**
 * "Symbol · Fuel", the category to pick from and its symbols as 44 dp tiles. Read-only (null
 * callbacks) shows only the symbol chosen.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SymbolPicker(category: WaypointCategory, subCategory: String?, onCategory: ((WaypointCategory) -> Unit)?, onSymbol: ((String) -> Unit)?) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) { FieldLabel(stringResource(Res.string.wp_symbol_of, stringResource(category.labelRes))) }
            if (onCategory != null) {
                FilterChipMenu(stringResource(category.labelRes), WaypointCategory.entries.map { it to stringResource(it.labelRes) }, category, onCategory)
            }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            val names = if (onSymbol == null) listOf(subCategory ?: category.subCategories.first()) else category.subCategories
            names.forEach { name ->
                SymbolButton(name, category, selected = name == subCategory || (onSymbol == null), enabled = onSymbol != null) { onSymbol?.invoke(name) }
            }
        }
    }
}

/** Latitude and longitude side by side in monospace, the hint, then altitude. Read-only without callbacks. */
@Composable
private fun Position(
    latitude: String,
    longitude: String,
    altitude: String,
    onLatitude: ((String) -> Unit)? = null,
    onLongitude: ((String) -> Unit)? = null,
    onAltitude: ((String) -> Unit)? = null,
) {
    val editable = onLatitude != null
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            FormField(stringResource(Res.string.navpage_latitude), latitude, onLatitude ?: {}, Modifier.weight(1f), mono = true, numeric = true, enabled = editable)
            FormField(stringResource(Res.string.navpage_longitude), longitude, onLongitude ?: {}, Modifier.weight(1f), mono = true, numeric = true, enabled = editable)
        }
        if (editable) HelpText(stringResource(Res.string.wp_drag_or_type))
    }
    FormField(stringResource(Res.string.navpage_altitude_m), altitude, onAltitude ?: {}, Modifier.fillMaxWidth(), mono = true, numeric = true, enabled = editable)
}

// ---- Routes and devices

/** The routes that go through the waypoint, each opening on the Routes tab. */
@Composable
private fun InRoutes(waypointId: Long, state: NavigationUiState, viewModel: NavigationDataViewModel) {
    val routes = state.data?.routesUsing(waypointId).orEmpty()
    if (routes.isEmpty()) return
    RuledSection {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) { FieldLabel(stringResource(Res.string.wp_in_routes, countOf(Res.plurals.count_route, routes.size))) }
            LinkText(stringResource(Res.string.wp_open_in_routes)) { viewModel.selectTab(NavigationTab.Routes) }
        }
        routes.forEach { route ->
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(6.dp)).clickable(role = Role.Button) { viewModel.openRoute(route.id) }.padding(vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Outlined.Route, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(14.dp))
                Text(
                    stringResource(Res.string.wp_route_point, route.name, route.waypointIds.indexOf(waypointId) + 1, route.waypointIds.size),
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        HelpText(stringResource(Res.string.navpage_moving_re_measures_them, countOf(Res.plurals.count_route, routes.size), routes.joinToString { it.name }))
    }
}

/** How the waypoint stands on each connected device, or that the device hasn't been read yet. */
@Composable
private fun OnDevices(waypointId: Long, state: NavigationUiState, viewModel: NavigationDataViewModel, devices: List<UsbDevice>) {
    if (devices.isEmpty()) return
    val colors = MaterialTheme.colorScheme
    RuledSection {
        FieldLabel(stringResource(Res.string.wp_on_devices))
        devices.forEach { device ->
            val comparison = state.comparisons[device.id]?.get(waypointId)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                comparison?.let { SyncDot(it.match, matchLabel(it.match)) }
                Text(device.label, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                when {
                    comparison == null && state.deviceCopies[device.id] == DeviceCopy.Reading ->
                        Text(stringResource(Res.string.wp_reading), fontSize = 13.sp, color = colors.onSurfaceVariant)
                    comparison == null -> {
                        Text(stringResource(Res.string.wp_state_not_read), fontSize = 13.sp, color = colors.onSurfaceVariant)
                        LinkText(stringResource(Res.string.wp_read)) { viewModel.readDevice(device.id) }
                    }
                    comparison.match == WaypointMatch.Same -> Text(stringResource(Res.string.wp_state_same), fontSize = 13.sp, color = colors.onSurfaceVariant)
                    comparison.match == WaypointMatch.Missing -> Text(stringResource(Res.string.wp_state_missing), fontSize = 13.sp, color = colors.onSurfaceVariant)
                    else -> Text(stringResource(Res.string.wp_state_differs, differencesText(comparison.differences)), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}
