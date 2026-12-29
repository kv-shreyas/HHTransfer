package com.accord.hhtransfer.ui.tracks

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.accord.hhtransfer.domain.model.DeviceTrack
import com.accord.hhtransfer.domain.model.OfflineMapFile
import com.accord.hhtransfer.domain.model.TrackFile
import com.accord.hhtransfer.domain.model.UsbDevice
import com.accord.hhtransfer.presentation.common.asString
import com.accord.hhtransfer.presentation.maps.MapViewerUiState
import com.accord.hhtransfer.presentation.maps.MapViewerViewModel
import com.accord.hhtransfer.presentation.port.DisplayFormatter
import com.accord.hhtransfer.presentation.tracks.DeviceTracksState
import com.accord.hhtransfer.presentation.tracks.TrackFetchState
import com.accord.hhtransfer.presentation.tracks.TracksUiState
import com.accord.hhtransfer.presentation.tracks.TracksViewModel
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.count_track
import com.accord.hhtransfer.resources.tk_all_on_computer
import com.accord.hhtransfer.resources.tk_delete
import com.accord.hhtransfer.resources.tk_delete_all
import com.accord.hhtransfer.resources.tk_device_meta
import com.accord.hhtransfer.resources.tk_fetch
import com.accord.hhtransfer.resources.tk_fetch_failed
import com.accord.hhtransfer.resources.tk_fetch_from_devices
import com.accord.hhtransfer.resources.tk_fetch_new_from
import com.accord.hhtransfer.resources.tk_fetch_one
import com.accord.hhtransfer.resources.tk_fetched
import com.accord.hhtransfer.resources.tk_fetching
import com.accord.hhtransfer.resources.tk_hide
import com.accord.hhtransfer.resources.tk_list_again
import com.accord.hhtransfer.resources.tk_list_failed
import com.accord.hhtransfer.resources.tk_listing
import com.accord.hhtransfer.resources.tk_new
import com.accord.hhtransfer.resources.tk_no_device_tracks
import com.accord.hhtransfer.resources.tk_no_match
import com.accord.hhtransfer.resources.tk_no_tracks
import com.accord.hhtransfer.resources.tk_nothing_new
import com.accord.hhtransfer.resources.tk_on_computer
import com.accord.hhtransfer.resources.tk_on_map
import com.accord.hhtransfer.resources.tk_open_track
import com.accord.hhtransfer.resources.tk_opened
import com.accord.hhtransfer.resources.tk_pause
import com.accord.hhtransfer.resources.tk_paused
import com.accord.hhtransfer.resources.tk_replay
import com.accord.hhtransfer.resources.tk_replaying
import com.accord.hhtransfer.resources.tk_resume
import com.accord.hhtransfer.resources.tk_search
import com.accord.hhtransfer.resources.tk_show
import com.accord.hhtransfer.resources.tk_some_on_computer
import com.accord.hhtransfer.resources.tk_summary
import com.accord.hhtransfer.resources.tk_tab_count
import com.accord.hhtransfer.resources.tk_tab_failed
import com.accord.hhtransfer.resources.tk_tab_listing
import com.accord.hhtransfer.resources.tk_tab_new
import com.accord.hhtransfer.resources.tk_this_computer
import com.accord.hhtransfer.resources.tk_viewing
import com.accord.hhtransfer.resources.tracks_delete
import com.accord.hhtransfer.resources.tracks_delete_2
import com.accord.hhtransfer.resources.tracks_reading
import com.accord.hhtransfer.resources.tracks_they_deleted_from_work_directory
import com.accord.hhtransfer.ui.navigation.BackHandler
import com.accord.hhtransfer.ui.smartnav.common.BandSummary
import com.accord.hhtransfer.ui.smartnav.common.ConfirmDialog
import com.accord.hhtransfer.ui.smartnav.common.FormButton
import com.accord.hhtransfer.ui.smartnav.common.FormButtonStyle
import com.accord.hhtransfer.ui.smartnav.common.HeroColors
import com.accord.hhtransfer.ui.smartnav.common.InfoCallout
import com.accord.hhtransfer.ui.smartnav.common.Pill
import com.accord.hhtransfer.ui.smartnav.common.countOf
import com.accord.hhtransfer.ui.smartnav.navigation.LinkText
import com.accord.hhtransfer.ui.smartnav.navigation.SearchBox
import com.accord.hhtransfer.ui.theme.HHTheme
import com.accord.hhtransfer.ui.theme.Tone
import org.jetbrains.compose.resources.stringResource

/** "3 tracks on this computer" in the dark band. */
@Composable
internal fun TracksSummary(viewModel: TracksViewModel) {
    val state by viewModel.state.collectAsState()
    val count = state.workspaceTracks.size
    BandSummary(stringResource(Res.string.tk_summary, countOf(Res.plurals.count_track, count)), count.toString())
}

/**
 * SmartNav track logs, viewed and replayed over an offline map as SmartNav does. On the left the
 * tracks on this computer or on a connected device (each device's tab says how many are new here);
 * the map in the middle; and beside it the selected track's details.
 */
@Composable
internal fun TracksPage(
    viewModel: TracksViewModel,
    workDirectory: String,
    devices: List<UsbDevice>,
    maps: List<OfflineMapFile>,
    viewer: MapViewerUiState,
    mapViewer: MapViewerViewModel,
    formatter: DisplayFormatter,
    modifier: Modifier = Modifier,
) {
    LaunchedEffect(workDirectory) { viewModel.refresh(workDirectory) }
    LaunchedEffect(devices.map { it.id }) { viewModel.listDevices(devices) }
    val state by viewModel.state.collectAsState()
    var fetching by remember { mutableStateOf(false) }
    // Back stops a replay that is on screen before it leaves the page.
    BackHandler(state.replay != null) { viewModel.stopReplay() }
    state.pendingDelete.takeIf { it.isNotEmpty() }?.let { files -> DeleteDialog(files, formatter, viewModel::confirmDelete) }
    if (fetching) FetchTracksDialog(state, viewModel, devices, onDismiss = { fetching = false })

    Row(modifier.fillMaxSize()) {
        TrackList(state, viewModel, devices, formatter, onFetchFromDevices = { fetching = true }, Modifier.width(460.dp).fillMaxHeight())
        VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        TrackMap(state, viewModel, maps, viewer, mapViewer, Modifier.weight(1f).fillMaxHeight())
        // The selected track's details; closing them gives the map the room until a track is picked again.
        state.selected?.let { selected ->
            VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            TrackDetails(selected, state, viewModel, formatter, onClose = viewModel::clearSelection, Modifier.width(360.dp).fillMaxHeight())
        }
    }
}

// ---- The list

@Composable
private fun TrackList(
    state: TracksUiState,
    viewModel: TracksViewModel,
    devices: List<UsbDevice>,
    formatter: DisplayFormatter,
    onFetchFromDevices: () -> Unit,
    modifier: Modifier,
) {
    val colors = MaterialTheme.colorScheme
    var query by remember { mutableStateOf("") }
    val device = devices.firstOrNull { it.id == state.source }
    Column(modifier.background(colors.surfaceContainerLowest)) {
        SourceTabs(state, devices, viewModel::showSource)
        if (device != null) {
            Text(
                stringResource(Res.string.tk_viewing, device.label),
                fontSize = 13.sp,
                color = colors.onSurface,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp).fillMaxWidth()
                    .background(colors.primaryContainer.copy(alpha = 0.5f), RoundedCornerShape(12.dp)).padding(horizontal = 12.dp, vertical = 10.dp),
            )
        }
        val line = colors.outlineVariant
        Column(
            Modifier.fillMaxWidth().drawBehind { drawLine(line, Offset(0f, size.height - 0.5f), Offset(size.width, size.height - 0.5f), 1.dp.toPx()) }
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) { SearchBox(query, stringResource(Res.string.tk_search)) { query = it } }
                if (device == null) FormButton(stringResource(Res.string.tk_open_track), viewModel::openFromDisk, icon = Icons.Outlined.FolderOpen, height = 40.dp)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                val meta = if (device == null) {
                    stringResource(Res.string.tk_on_map, state.visible.size, state.allTracks.size)
                } else {
                    val listed = state.deviceTracks[device.id] as? DeviceTracksState.Listed
                    listed?.let { stringResource(Res.string.tk_device_meta, countOf(Res.plurals.count_track, it.tracks.size), state.newOn(device.id).size) }.orEmpty()
                }
                Text(meta, fontSize = 12.sp, color = colors.onSurfaceVariant, modifier = Modifier.weight(1f))
                if (device == null && state.workspaceTracks.isNotEmpty()) LinkText(stringResource(Res.string.tk_delete_all), fontSize = 12) { viewModel.askDelete(state.workspaceTracks) }
            }
            FetchStatus(state.fetch)
            state.pickError?.let { InfoCallout(it.asString(), tone = HHTheme.colors.danger, icon = Icons.Outlined.ErrorOutline) }
            state.deleteError?.let { InfoCallout(it.asString(), tone = HHTheme.colors.danger, icon = Icons.Outlined.ErrorOutline) }
        }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            if (device == null) ComputerTracks(state, viewModel, query, formatter) else DeviceTracks(state, viewModel, device, query, formatter)
        }
        Column(
            Modifier.fillMaxWidth().background(colors.surfaceContainerLow)
                .drawBehind { drawLine(line, Offset(0f, 0.5f), Offset(size.width, 0.5f), 1.dp.toPx()) }
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            val busy = state.fetch is TrackFetchState.Running
            if (device == null) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val selected = state.selected?.takeIf { state.isInWorkspace(it) }
                    FormButton(stringResource(Res.string.tk_delete), { selected?.let { viewModel.askDelete(listOf(it)) } }, enabled = selected != null, height = 44.dp)
                    FormButton(
                        stringResource(Res.string.tk_fetch_from_devices),
                        onFetchFromDevices,
                        Modifier.weight(1f),
                        icon = Icons.Outlined.Download,
                        enabled = devices.isNotEmpty() && !busy,
                        style = FormButtonStyle.Dark,
                        height = 44.dp,
                    )
                }
            } else {
                val listed = state.deviceTracks[device.id] as? DeviceTracksState.Listed
                val new = state.newOn(device.id)
                if (listed != null) {
                    val already = listed.tracks.size - new.size
                    Text(
                        if (new.isEmpty()) stringResource(Res.string.tk_all_on_computer) else stringResource(Res.string.tk_some_on_computer, already),
                        fontSize = 12.sp,
                        color = colors.onSurfaceVariant,
                    )
                }
                FormButton(
                    if (new.isEmpty()) stringResource(Res.string.tk_nothing_new) else stringResource(Res.string.tk_fetch_new_from, new.size, device.label),
                    { viewModel.fetchTracks(device, new) },
                    Modifier.fillMaxWidth(),
                    icon = Icons.Outlined.Download,
                    enabled = new.isNotEmpty() && !busy,
                    busy = busy,
                    style = FormButtonStyle.Dark,
                    height = 44.dp,
                )
            }
        }
    }
}

/** This computer, then a tab per connected device with how many tracks it has and how many are new. */
@Composable
private fun SourceTabs(state: TracksUiState, devices: List<UsbDevice>, onSource: (String?) -> Unit) {
    val line = MaterialTheme.colorScheme.outlineVariant
    Row(
        Modifier.fillMaxWidth().drawBehind { drawLine(line, Offset(0f, size.height - 0.5f), Offset(size.width, size.height - 0.5f), 1.dp.toPx()) }
            .horizontalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, top = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        SourceTab(stringResource(Res.string.tk_this_computer), stringResource(Res.string.tk_tab_count, state.allTracks.size), selected = state.source == null, dot = null) { onSource(null) }
        devices.forEach { device ->
            val listed = state.deviceTracks[device.id]
            val detail = when (listed) {
                is DeviceTracksState.Listed -> state.newOn(device.id).size.let { n ->
                    if (n == 0) stringResource(Res.string.tk_tab_count, listed.tracks.size) else stringResource(Res.string.tk_tab_new, listed.tracks.size, n)
                }
                is DeviceTracksState.Failed -> stringResource(Res.string.tk_tab_failed)
                else -> stringResource(Res.string.tk_tab_listing)
            }
            val dot = when (listed) {
                is DeviceTracksState.Failed -> HHTheme.colors.danger.content
                is DeviceTracksState.Listed -> MaterialTheme.colorScheme.primary
                else -> MaterialTheme.colorScheme.outline
            }
            SourceTab(device.label, detail, selected = state.source == device.id, dot = dot) { onSource(device.id) }
        }
    }
}

@Composable
private fun SourceTab(title: String, detail: String, selected: Boolean, dot: Color?, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val accent = colors.primary
    Column(
        Modifier.clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
            .clickable(role = Role.Tab, onClick = onClick)
            .drawBehind { if (selected) drawLine(accent, Offset(0f, size.height - 1.dp.toPx()), Offset(size.width, size.height - 1.dp.toPx()), 2.dp.toPx()) }
            .padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 10.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        val alpha = if (selected) 1f else 0.75f
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            if (dot != null) Box(Modifier.size(7.dp).background(dot, CircleShape))
            Text(title, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = colors.onSurface.copy(alpha = alpha), maxLines = 1)
        }
        Text(detail, fontSize = 11.sp, color = colors.onSurfaceVariant.copy(alpha = alpha), maxLines = 1)
    }
}

@Composable
private fun FetchStatus(fetch: TrackFetchState) {
    val (text, color) = when (fetch) {
        TrackFetchState.Idle -> return
        is TrackFetchState.Running -> stringResource(Res.string.tk_fetching, fetch.done, fetch.total) to HHTheme.colors.info.content
        TrackFetchState.Done -> stringResource(Res.string.tk_fetched) to HHTheme.colors.success.content
        is TrackFetchState.Failed -> stringResource(Res.string.tk_fetch_failed, fetch.failed, fetch.total) to HHTheme.colors.danger.content
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        if (fetch is TrackFetchState.Running) CircularProgressIndicator(Modifier.size(14.dp), strokeWidth = 2.dp)
        Text(text, fontSize = 12.sp, color = color)
    }
}

@Composable
private fun ListNote(text: String) {
    Text(text, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp))
}

private fun matches(title: String, query: String) = query.isBlank() || title.contains(query.trim(), ignoreCase = true)

// ---- This computer

@Composable
private fun ComputerTracks(state: TracksUiState, viewModel: TracksViewModel, query: String, formatter: DisplayFormatter) {
    val tracks = state.allTracks.filter { matches(it.title, query) }
    when {
        state.allTracks.isEmpty() -> ListNote(stringResource(Res.string.tk_no_tracks))
        tracks.isEmpty() -> ListNote(stringResource(Res.string.tk_no_match, query.trim()))
    }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        items(tracks, key = { it.path }) { file -> ComputerTrackRow(file, state, viewModel, formatter) }
    }
}

/**
 * A track here: its name (with Replaying, or Opened for one from elsewhere), where and when it is
 * from, and the eye that shows it on the map and the replay button. The selected one is tinted.
 */
@Composable
private fun ComputerTrackRow(file: TrackFile, state: TracksUiState, viewModel: TracksViewModel, formatter: DisplayFormatter) {
    val colors = MaterialTheme.colorScheme
    val track = state.loaded[file.path]
    val replay = state.replay?.takeIf { it.file.path == file.path }
    val loading = file.path in state.loading
    val selected = state.selectedPath == file.path
    val visible = state.isVisible(file)
    val shape = RoundedCornerShape(12.dp)
    Column(
        Modifier.fillMaxWidth().clip(shape)
            .background(if (selected) colors.surfaceContainer else Color.Transparent)
            .border(1.dp, if (selected) colors.outlineVariant else Color.Transparent, shape)
            .clickable { viewModel.select(file) }
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(file.title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                    when {
                        replay != null -> Pill(stringResource(if (replay.playing) Res.string.tk_replaying else Res.string.tk_paused), Tone(HeroColors.Ink, Color.White), dot = true)
                        !state.isInWorkspace(file) -> Pill(stringResource(Res.string.tk_opened), HHTheme.colors.neutral)
                    }
                }
                val detail = when {
                    loading -> stringResource(Res.string.tracks_reading)
                    track != null -> listOfNotNull(deviceOf(file), formatter.date(track.startedAtMs), replayClock(track.durationMs), trackDistance(track.distanceMeters)).joinToString(" · ")
                    else -> listOfNotNull(deviceOf(file) ?: file.location.takeIf { it.isNotEmpty() }, file.sizeBytes.takeIf { it > 0 }?.let(formatter::size)).joinToString(" · ")
                }
                Text(detail, fontSize = 12.sp, color = colors.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            SmallIconButton(
                if (visible) Icons.Outlined.Visibility else Icons.Outlined.VisibilityOff,
                stringResource(if (visible) Res.string.tk_hide else Res.string.tk_show, file.title),
                bordered = false,
                tint = if (visible) colors.onSurface else colors.outline,
                enabled = !loading,
            ) { viewModel.setVisible(file, !visible) }
            val playing = replay?.playing == true
            SmallIconButton(
                if (playing) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                stringResource(
                    when {
                        playing -> Res.string.tk_pause
                        replay != null -> Res.string.tk_resume
                        else -> Res.string.tk_replay
                    },
                    file.title,
                ),
                bordered = true,
                tint = colors.onSurface,
                enabled = !loading,
            ) { viewModel.toggleReplay(file) }
        }
        state.errors[file.path]?.let { Text(it.asString(), fontSize = 12.sp, color = HHTheme.colors.danger.content, modifier = Modifier.padding(top = 4.dp)) }
    }
}

/** A 34 dp icon button, plain or outlined. */
@Composable
private fun SmallIconButton(icon: ImageVector, label: String, bordered: Boolean, tint: Color, enabled: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(9.dp)
    Box(
        Modifier.size(34.dp).clip(shape)
            .then(if (bordered) Modifier.background(colors.surfaceContainerLowest, shape).border(1.dp, colors.outlineVariant, shape) else Modifier)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = if (enabled) tint else tint.copy(alpha = 0.38f), modifier = Modifier.size(17.dp))
    }
}

// ---- A device

@Composable
private fun DeviceTracks(state: TracksUiState, viewModel: TracksViewModel, device: UsbDevice, query: String, formatter: DisplayFormatter) {
    when (val listed = state.deviceTracks[device.id]) {
        is DeviceTracksState.Listed -> {
            val tracks = listed.tracks.filter { matches(it.title, query) }
            when {
                listed.tracks.isEmpty() -> ListNote(stringResource(Res.string.tk_no_device_tracks, device.label))
                tracks.isEmpty() -> ListNote(stringResource(Res.string.tk_no_match, query.trim()))
            }
            val busy = state.fetch is TrackFetchState.Running
            LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                items(tracks, key = { it.remotePath }) { track ->
                    DeviceTrackRow(track, state.isOnComputer(device.id, track), !busy, formatter) { viewModel.fetchTracks(device, listOf(track)) }
                }
            }
        }
        is DeviceTracksState.Failed -> Column(Modifier.padding(horizontal = 20.dp, vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(Res.string.tk_list_failed, device.label, listed.reason.asString()), fontSize = 13.sp, color = HHTheme.colors.danger.content)
            LinkText(stringResource(Res.string.tk_list_again)) { viewModel.listDevice(device) }
        }
        else -> Row(Modifier.padding(horizontal = 20.dp, vertical = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            CircularProgressIndicator(Modifier.size(14.dp), strokeWidth = 2.dp)
            Text(stringResource(Res.string.tk_listing, device.label), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** A track on the device: New with Fetch, or greyed with "On computer". */
@Composable
private fun DeviceTrackRow(track: DeviceTrack, onComputer: Boolean, canFetch: Boolean, formatter: DisplayFormatter, onFetch: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    track.title,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (onComputer) colors.onSurfaceVariant else colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (!onComputer) Pill(stringResource(Res.string.tk_new), HHTheme.colors.neutral, dot = true)
            }
            Text(listOf(formatter.date(track.modifiedAtMs), formatter.size(track.sizeBytes)).joinToString(" · "), fontSize = 12.sp, color = colors.onSurfaceVariant)
        }
        if (onComputer) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = colors.onSurfaceVariant, modifier = Modifier.size(14.dp))
                Text(stringResource(Res.string.tk_on_computer), fontSize = 12.sp, color = colors.onSurfaceVariant)
            }
        } else {
            val label = stringResource(Res.string.tk_fetch_one, track.title)
            Row(
                Modifier.height(30.dp).clip(RoundedCornerShape(9.dp)).background(if (canFetch) HeroColors.Ink else colors.surfaceContainerHighest)
                    .clickable(enabled = canFetch, role = Role.Button, onClick = onFetch)
                    .semantics { contentDescription = label }
                    .padding(horizontal = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Outlined.Download, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                Text(stringResource(Res.string.tk_fetch), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
            }
        }
    }
}

/** "Delete these?", naming each file; tracks fetched from a device can be fetched again. */
@Composable
private fun DeleteDialog(files: List<TrackFile>, formatter: DisplayFormatter, onResult: (Boolean) -> Unit) {
    ConfirmDialog(
        title = if (files.size == 1) stringResource(Res.string.tracks_delete, files.single().title) else stringResource(Res.string.tracks_delete, countOf(Res.plurals.count_track, files.size)),
        body = stringResource(Res.string.tracks_they_deleted_from_work_directory),
        confirmLabel = stringResource(Res.string.tracks_delete_2),
        onResult = onResult,
        details = files.map { file -> listOfNotNull(file.name, file.location.takeIf { it.isNotEmpty() }, file.sizeBytes.takeIf { it > 0 }?.let(formatter::size)).joinToString(" · ") },
        destructive = true,
        icon = Icons.Outlined.Delete,
    )
}
