package com.accord.hhtransfer.ui.tracks

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Download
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.accord.hhtransfer.domain.model.UsbDevice
import com.accord.hhtransfer.presentation.tracks.DeviceTracksState
import com.accord.hhtransfer.presentation.tracks.TrackFetchState
import com.accord.hhtransfer.presentation.tracks.TracksUiState
import com.accord.hhtransfer.presentation.tracks.TracksViewModel
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.common_cancel
import com.accord.hhtransfer.resources.common_clear
import com.accord.hhtransfer.resources.count_device
import com.accord.hhtransfer.resources.count_track
import com.accord.hhtransfer.resources.smartnav_no_devices
import com.accord.hhtransfer.resources.td_caption
import com.accord.hhtransfer.resources.td_search
import com.accord.hhtransfer.resources.td_select_all
import com.accord.hhtransfer.resources.tk_fetch_from
import com.accord.hhtransfer.resources.tk_fetch_subtitle
import com.accord.hhtransfer.resources.tk_fetch_title
import com.accord.hhtransfer.resources.tk_note_all
import com.accord.hhtransfer.resources.tk_note_new
import com.accord.hhtransfer.resources.tk_note_nothing
import com.accord.hhtransfer.resources.tk_tab_failed
import com.accord.hhtransfer.resources.tk_tab_listing
import com.accord.hhtransfer.resources.tk_tick_device
import com.accord.hhtransfer.resources.wp_close
import com.accord.hhtransfer.ui.components.TooltipIconButton
import com.accord.hhtransfer.ui.smartnav.common.FormButton
import com.accord.hhtransfer.ui.smartnav.common.FormButtonStyle
import com.accord.hhtransfer.ui.smartnav.common.ListCaption
import com.accord.hhtransfer.ui.smartnav.common.countOf
import com.accord.hhtransfer.ui.smartnav.navigation.LinkText
import com.accord.hhtransfer.ui.smartnav.navigation.SearchBox
import com.accord.hhtransfer.ui.smartnav.navigation.TargetRow
import com.accord.hhtransfer.ui.theme.brandHeadingFont
import org.jetbrains.compose.resources.stringResource

/** From this many devices, the dialog gets a search box. */
private const val SEARCH_FROM = 6

/**
 * "Fetch tracks": the connected devices, each saying how many of its tracks are new here, ticked to
 * fetch those. Devices with something new start ticked. A device not listed yet has all its tracks fetched.
 */
@Composable
internal fun FetchTracksDialog(state: TracksUiState, viewModel: TracksViewModel, devices: List<UsbDevice>, onDismiss: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    var ticked by remember { mutableStateOf(devices.filter { state.newOn(it.id).isNotEmpty() }.map { it.id }.toSet()) }
    var query by remember { mutableStateOf("") }
    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(20.dp), color = colors.surfaceContainerLowest, shadowElevation = 24.dp, modifier = Modifier.widthIn(max = 520.dp).fillMaxWidth()) {
            Column {
                Row(Modifier.fillMaxWidth().padding(start = 24.dp, end = 16.dp, top = 22.dp, bottom = 16.dp), verticalAlignment = Alignment.Top) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(stringResource(Res.string.tk_fetch_title), fontFamily = brandHeadingFont(), fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
                        Text(stringResource(Res.string.tk_fetch_subtitle), fontSize = 13.sp, color = colors.onSurfaceVariant)
                    }
                    TooltipIconButton(Icons.Outlined.Close, stringResource(Res.string.wp_close), onDismiss)
                }
                Column(Modifier.padding(start = 24.dp, end = 24.dp, bottom = 18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.weight(1f)) { ListCaption(stringResource(Res.string.td_caption)) }
                        if (devices.size > 1) {
                            val all = ticked.size == devices.size
                            LinkText(if (all) stringResource(Res.string.common_clear) else stringResource(Res.string.td_select_all, devices.size)) {
                                ticked = if (all) emptySet() else devices.map { it.id }.toSet()
                            }
                        }
                    }
                    if (devices.isEmpty()) Text(stringResource(Res.string.smartnav_no_devices), fontSize = 13.sp, color = colors.onSurfaceVariant)
                    if (devices.size >= SEARCH_FROM) SearchBox(query, stringResource(Res.string.td_search, devices.size)) { query = it }
                    Column(Modifier.heightIn(max = 300.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        devices.filter { it.label.contains(query.trim(), ignoreCase = true) }.forEach { device ->
                            val on = device.id in ticked
                            TargetRow(device.label, deviceNote(state, device.id), on) { ticked = if (on) ticked - device.id else ticked + device.id }
                        }
                    }
                }
                val line = colors.outlineVariant
                Row(
                    Modifier.fillMaxWidth().background(colors.surfaceContainerLow)
                        .drawBehind { drawLine(line, Offset(0f, 0.5f), Offset(size.width, 0.5f), 1.dp.toPx()) }
                        .padding(horizontal = 24.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                ) {
                    FormButton(stringResource(Res.string.common_cancel), onDismiss, height = 44.dp)
                    val chosen = devices.filter { it.id in ticked }
                    FormButton(
                        if (chosen.isEmpty()) stringResource(Res.string.tk_tick_device) else stringResource(Res.string.tk_fetch_from, countOf(Res.plurals.count_device, chosen.size)),
                        {
                            viewModel.fetchNewFrom(chosen)
                            onDismiss()
                        },
                        icon = Icons.Outlined.Download,
                        enabled = chosen.isNotEmpty() && state.fetch !is TrackFetchState.Running,
                        style = FormButtonStyle.Dark,
                        height = 44.dp,
                    )
                }
            }
        }
    }
}

/** "2 new tracks", "Nothing new", or what is known while it is being listed. */
@Composable
private fun deviceNote(state: TracksUiState, deviceId: String): String = when (state.deviceTracks[deviceId]) {
    is DeviceTracksState.Listed -> state.newOn(deviceId).size.let { n ->
        if (n == 0) stringResource(Res.string.tk_note_nothing) else stringResource(Res.string.tk_note_new, countOf(Res.plurals.count_track, n))
    }
    DeviceTracksState.Listing -> stringResource(Res.string.tk_tab_listing)
    is DeviceTracksState.Failed -> stringResource(Res.string.tk_tab_failed)
    null -> stringResource(Res.string.tk_note_all)
}
