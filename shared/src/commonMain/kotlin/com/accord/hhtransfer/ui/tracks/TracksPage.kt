package com.accord.hhtransfer.ui.tracks

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Route
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.accord.hhtransfer.domain.model.GeoPoint
import com.accord.hhtransfer.domain.model.OfflineMapFile
import com.accord.hhtransfer.domain.model.Track
import com.accord.hhtransfer.domain.model.TrackFile
import com.accord.hhtransfer.domain.model.UsbDevice
import com.accord.hhtransfer.domain.usecase.TrackReplayTiming
import com.accord.hhtransfer.presentation.common.asString
import com.accord.hhtransfer.presentation.maps.MapViewerUiState
import com.accord.hhtransfer.presentation.maps.MapViewerViewModel
import com.accord.hhtransfer.presentation.port.DisplayFormatter
import com.accord.hhtransfer.presentation.tracks.ReplaySession
import com.accord.hhtransfer.presentation.tracks.TrackFetchState
import com.accord.hhtransfer.presentation.tracks.TracksUiState
import com.accord.hhtransfer.presentation.tracks.TracksViewModel
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.count_phone
import com.accord.hhtransfer.resources.count_point
import com.accord.hhtransfer.resources.count_track
import com.accord.hhtransfer.resources.tracks_couldnt_fetch_tracks_from_see
import com.accord.hhtransfer.resources.tracks_delete
import com.accord.hhtransfer.resources.tracks_delete_2
import com.accord.hhtransfer.resources.tracks_delete_all
import com.accord.hhtransfer.resources.tracks_delete_from_computer
import com.accord.hhtransfer.resources.tracks_fetch_from_phone
import com.accord.hhtransfer.resources.tracks_fetch_from_phones
import com.accord.hhtransfer.resources.tracks_fetching_tracks_done
import com.accord.hhtransfer.resources.tracks_no_smartnav_track_logs_atf
import com.accord.hhtransfer.resources.tracks_open_track
import com.accord.hhtransfer.resources.tracks_pause
import com.accord.hhtransfer.resources.tracks_pause_replay
import com.accord.hhtransfer.resources.tracks_paused
import com.accord.hhtransfer.resources.tracks_play
import com.accord.hhtransfer.resources.tracks_reading
import com.accord.hhtransfer.resources.tracks_remove_from_list_file_stays
import com.accord.hhtransfer.resources.tracks_replay_again
import com.accord.hhtransfer.resources.tracks_replay_finished
import com.accord.hhtransfer.resources.tracks_replay_one_pick_base_map
import com.accord.hhtransfer.resources.tracks_replay_track
import com.accord.hhtransfer.resources.tracks_replaying
import com.accord.hhtransfer.resources.tracks_resume_replay
import com.accord.hhtransfer.resources.tracks_show_on_map
import com.accord.hhtransfer.resources.tracks_smartnav_track_logs_viewed_replayed
import com.accord.hhtransfer.resources.tracks_stop_replay
import com.accord.hhtransfer.resources.tracks_switch_see_replay
import com.accord.hhtransfer.resources.tracks_switch_track_see
import com.accord.hhtransfer.resources.tracks_they_deleted_from_work_directory
import com.accord.hhtransfer.resources.tracks_tick_connected_phone_overview_fetch
import com.accord.hhtransfer.resources.tracks_tracks
import com.accord.hhtransfer.resources.tracks_tracks_fetched_into_work_directorys
import com.accord.hhtransfer.ui.components.TooltipIconButton
import com.accord.hhtransfer.ui.components.describedAs
import com.accord.hhtransfer.ui.navigation.BackHandler
import com.accord.hhtransfer.ui.smartnav.common.ConfirmDialog
import com.accord.hhtransfer.ui.smartnav.common.InfoCallout
import com.accord.hhtransfer.ui.smartnav.common.Muted
import com.accord.hhtransfer.ui.smartnav.common.Pill
import com.accord.hhtransfer.ui.smartnav.common.SecondaryButton
import com.accord.hhtransfer.ui.smartnav.common.TextAction
import com.accord.hhtransfer.ui.smartnav.common.Tile
import com.accord.hhtransfer.ui.smartnav.common.countOf
import com.accord.hhtransfer.ui.smartnav.map.BaseMapChooser
import com.accord.hhtransfer.ui.smartnav.map.BlankMap
import com.accord.hhtransfer.ui.smartnav.map.MapFocus
import com.accord.hhtransfer.ui.smartnav.map.MapViewport
import com.accord.hhtransfer.ui.theme.CodeTextStyle
import com.accord.hhtransfer.ui.theme.HHTheme
import com.accord.hhtransfer.ui.theme.cardBorder
import org.jetbrains.compose.resources.stringResource

/** About 50 m: frames even a short track closely, unlike the ~1 km a waypoint gets. */
private const val TRACK_MIN_PAD = 0.0005

/**
 * SmartNav track logs, viewed and replayed over an offline map as SmartNav does. Tracks are fetched
 * from the ticked [phones] into the work directory's `tracks` folder, or opened from anywhere on disk.
 */
@Composable
internal fun TracksPage(
    viewModel: TracksViewModel,
    workDirectory: String,
    phones: List<UsbDevice>,
    maps: List<OfflineMapFile>,
    viewer: MapViewerUiState,
    mapViewer: MapViewerViewModel,
    formatter: DisplayFormatter,
    modifier: Modifier = Modifier,
) {
    LaunchedEffect(workDirectory) { viewModel.refresh(workDirectory) }
    val state by viewModel.state.collectAsState()
    // Back stops a replay that is on screen before it leaves the page.
    BackHandler(state.replay != null) { viewModel.stopReplay() }
    state.pendingDelete.takeIf { it.isNotEmpty() }?.let { files -> DeleteDialog(files, formatter, viewModel::confirmDelete) }
    Row(modifier.fillMaxSize()) {
        TrackPanel(state, viewModel, phones, formatter, Modifier.width(360.dp).fillMaxHeight())
        VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        TrackMap(state, viewModel, maps, viewer, mapViewer, Modifier.weight(1f).fillMaxHeight())
    }
}

// ---- The list

@Composable
private fun TrackPanel(state: TracksUiState, viewModel: TracksViewModel, phones: List<UsbDevice>, formatter: DisplayFormatter, modifier: Modifier) {
    Column(modifier.background(MaterialTheme.colorScheme.surfaceContainerLowest)) {
        Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Tile(Icons.Outlined.Route, HHTheme.colors.transferTile, size = 40.dp)
                Column(Modifier.weight(1f)) {
                    Text(stringResource(Res.string.tracks_tracks), style = MaterialTheme.typography.titleMedium)
                    Muted(stringResource(Res.string.tracks_smartnav_track_logs_viewed_replayed))
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SecondaryButton(
                    if (phones.size > 1) stringResource(Res.string.tracks_fetch_from_phones, phones.size) else stringResource(Res.string.tracks_fetch_from_phone),
                    { viewModel.fetchFromPhones(phones) },
                    enabled = phones.isNotEmpty() && state.fetch !is TrackFetchState.Running,
                    icon = Icons.Outlined.Download,
                )
                SecondaryButton(stringResource(Res.string.tracks_open_track), viewModel::openFromDisk, icon = Icons.Outlined.FolderOpen)
            }
            FetchStatus(state.fetch, phones.size)
            state.pickError?.let { InfoCallout(it.asString(), tone = HHTheme.colors.danger, icon = Icons.Outlined.ErrorOutline) }
            state.deleteError?.let { InfoCallout(it.asString(), tone = HHTheme.colors.danger, icon = Icons.Outlined.ErrorOutline) }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        val tracks = state.allTracks
        if (tracks.isEmpty()) {
            Muted(
                stringResource(Res.string.tracks_no_smartnav_track_logs_atf),
                Modifier.padding(20.dp),
            )
        } else {
            LazyColumn(Modifier.weight(1f).fillMaxWidth(), contentPadding = PaddingValues(12.dp)) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.weight(1f)) { ListLabel(stringResource(Res.string.tracks_switch_see_replay, countOf(Res.plurals.count_track, tracks.size))) }
                        if (state.workspaceTracks.isNotEmpty()) TextAction(stringResource(Res.string.tracks_delete_all), { viewModel.askDelete(state.workspaceTracks) })
                    }
                }
                items(tracks, key = { it.path }) { file -> TrackRow(file, state, viewModel, formatter) }
            }
        }
    }
}

@Composable
private fun FetchStatus(fetch: TrackFetchState, phones: Int) {
    val (text, color) = when (fetch) {
        TrackFetchState.Idle -> (if (phones == 0) stringResource(Res.string.tracks_tick_connected_phone_overview_fetch) else null) to MaterialTheme.colorScheme.onSurfaceVariant
        is TrackFetchState.Running -> stringResource(Res.string.tracks_fetching_tracks_done, fetch.done, countOf(Res.plurals.count_phone, fetch.total)) to HHTheme.colors.info.content
        TrackFetchState.Done -> stringResource(Res.string.tracks_tracks_fetched_into_work_directorys) to HHTheme.colors.success.content
        is TrackFetchState.Failed -> stringResource(Res.string.tracks_couldnt_fetch_tracks_from_see, countOf(Res.plurals.count_phone, fetch.failed)) to HHTheme.colors.danger.content
    }
    if (text == null) return
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        if (fetch is TrackFetchState.Running) CircularProgressIndicator(Modifier.size(14.dp), strokeWidth = 2.dp)
        Text(text, style = MaterialTheme.typography.bodySmall, color = color)
    }
}

@Composable
private fun ListLabel(text: String) {
    Text(
        text.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 8.dp, top = 4.dp, bottom = 6.dp),
    )
}

/** A track: its name and length, replay, and a switch to show it on the map. */
@Composable
private fun TrackRow(file: TrackFile, state: TracksUiState, viewModel: TracksViewModel, formatter: DisplayFormatter) {
    val track = state.loaded[file.path]
    val replaying = state.replay?.file?.path == file.path
    val loading = file.path in state.loading
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp))
            .background(if (replaying) HHTheme.colors.info.container else Color.Transparent)
            .padding(horizontal = 8.dp, vertical = 6.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(file.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                val detail = when {
                    loading -> stringResource(Res.string.tracks_reading)
                    track != null -> "${replayClock(track.durationMs)} · ${trackDistance(track.distanceMeters)} · ${countOf(Res.plurals.count_point, track.points.size)}"
                    else -> listOfNotNull(file.location.takeIf { it.isNotEmpty() }, file.sizeBytes.takeIf { it > 0 }?.let(formatter::size)).joinToString(" · ")
                }
                Text(detail, style = CodeTextStyle.copy(fontSize = 11.sp, lineHeight = 15.sp), color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            val playing = replaying && state.replay?.playing == true
            TooltipIconButton(
                if (playing) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                when {
                    playing -> stringResource(Res.string.tracks_pause_replay)
                    replaying -> stringResource(Res.string.tracks_resume_replay)
                    else -> stringResource(Res.string.tracks_replay_track)
                },
                { viewModel.toggleReplay(file) },
                enabled = !loading,
                tint = if (replaying) HHTheme.colors.info.content else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Switch(
                checked = state.isVisible(file),
                onCheckedChange = { viewModel.setVisible(file, it) },
                enabled = !loading,
                modifier = Modifier.describedAs(stringResource(Res.string.tracks_show_on_map, file.title)),
            )
            if (state.isInWorkspace(file)) {
                TooltipIconButton(Icons.Outlined.Delete, stringResource(Res.string.tracks_delete_from_computer), { viewModel.askDelete(listOf(file)) }, tint = HHTheme.colors.danger.content)
            } else {
                TooltipIconButton(Icons.Outlined.Close, stringResource(Res.string.tracks_remove_from_list_file_stays), { viewModel.removeFromList(file) })
            }
        }
        state.errors[file.path]?.let {
            Text(it.asString(), style = MaterialTheme.typography.bodySmall, color = HHTheme.colors.danger.content, modifier = Modifier.padding(top = 2.dp))
        }
    }
}

/** "Delete these?", naming each file; tracks fetched from a phone can be fetched again. */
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

// ---- The map

@Composable
private fun TrackMap(
    state: TracksUiState,
    viewModel: TracksViewModel,
    maps: List<OfflineMapFile>,
    viewer: MapViewerUiState,
    mapViewer: MapViewerViewModel,
    modifier: Modifier,
) {
    val visible = state.visibleTracks
    val replayTrack = state.replayTrack
    Box(modifier.background(MaterialTheme.colorScheme.surfaceContainer), contentAlignment = Alignment.Center) {
        // With no map open, tracks show on a blank map. It is made once while anything is shown, not
        // per track, so switching tracks on and off or a replay closing doesn't reset the view.
        val shown = visible + listOfNotNull(replayTrack)
        val blank = remember(viewer.map == null, shown.isNotEmpty()) {
            if (viewer.map == null && shown.isNotEmpty()) BlankMap(boundsAround(shown, minPad = 0.01)) else null
        }
        val map = viewer.map ?: blank
        if (map != null) {
            val replayIndex = viewModel.replayIndex.collectAsState()
            val overlay = rememberTrackOverlay(visible, replayTrack, replayIndex)
            val focus = remember(state.focusRequest) { state.focusTrack?.let { MapFocus(area = boundsAround(listOf(it), minPad = TRACK_MIN_PAD)) } }
            MapViewport(map, Modifier.fillMaxSize(), focus = focus, overlay = overlay)
        } else {
            Column(Modifier.width(420.dp).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Tile(Icons.Outlined.Route, HHTheme.colors.transferTile, size = 48.dp)
                Text(stringResource(Res.string.tracks_switch_track_see), style = MaterialTheme.typography.titleSmall, textAlign = TextAlign.Center)
                Text(
                    stringResource(Res.string.tracks_replay_one_pick_base_map),
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center,
                )
            }
        }
        Box(Modifier.align(Alignment.TopStart).padding(12.dp)) { BaseMapChooser(maps, viewer, mapViewer) }
        val replay = state.replay
        if (replay != null && replayTrack != null) {
            ReplayBar(replay, replayTrack, viewModel, Modifier.align(Alignment.BottomCenter).padding(start = 16.dp, end = 16.dp, bottom = 40.dp))
        }
        ReplayFinishedSnackbar(state, viewModel, Modifier.align(Alignment.BottomCenter).padding(bottom = 40.dp))
    }
}

/** "Replay of … finished", with Replay again; shown once when a replay reaches its end and closes. */
@Composable
private fun ReplayFinishedSnackbar(state: TracksUiState, viewModel: TracksViewModel, modifier: Modifier) {
    val host = remember { SnackbarHostState() }
    val completed = state.completedReplay
    val finished = stringResource(Res.string.tracks_replay_finished, completed?.title.orEmpty())
    val replayAgain = stringResource(Res.string.tracks_replay_again)
    LaunchedEffect(completed) {
        if (completed == null) return@LaunchedEffect
        val track = state.loaded[completed.path]
        val result = host.showSnackbar(
            message = finished + (track?.let { " · ${replayClock(it.durationMs)} · ${trackDistance(it.distanceMeters)}" } ?: ""),
            actionLabel = replayAgain,
            withDismissAction = true,
            duration = SnackbarDuration.Long,
        )
        viewModel.dismissCompletedReplay()
        if (result == SnackbarResult.ActionPerformed) viewModel.startReplay(completed)
    }
    SnackbarHost(host, modifier.widthIn(max = 600.dp))
}

/** The area around [tracks], with a margin of at least [minPad] degrees. */
private fun boundsAround(tracks: List<Track>, minPad: Double) = BlankMap.areaAround(
    tracks.flatMap { listOf(GeoPoint(it.bounds.south, it.bounds.west), GeoPoint(it.bounds.north, it.bounds.east)) },
    margin = 0.1,
    minPad = minPad,
)

/**
 * Play or pause, seek, the clock, speed and close. The only part of the screen that follows the
 * replay's position, so it is the only part that updates as the replay moves.
 */
@Composable
private fun ReplayBar(replay: ReplaySession, track: Track, viewModel: TracksViewModel, modifier: Modifier) {
    val index by viewModel.replayIndex.collectAsState()
    Surface(
        modifier = modifier.widthIn(max = 720.dp).fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = cardBorder(),
        shadowElevation = 4.dp,
    ) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            val (icon, label) = if (replay.playing) Icons.Outlined.Pause to stringResource(Res.string.tracks_pause) else Icons.Outlined.PlayArrow to stringResource(Res.string.tracks_play)
            FilledIconButton(onClick = { if (replay.playing) viewModel.pause() else viewModel.play() }, modifier = Modifier.size(40.dp)) {
                Icon(icon, contentDescription = label)
            }
            Column(Modifier.weight(1f)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(track.file.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                    Pill(if (replay.playing) stringResource(Res.string.tracks_replaying) else stringResource(Res.string.tracks_paused), HHTheme.colors.info)
                    Spacer(Modifier.weight(1f))
                    Text(
                        "${replayClock(track.elapsedAt(index))} / ${replayClock(track.replayLengthMs)}",
                        style = CodeTextStyle.copy(fontSize = 12.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Slider(
                    value = index.toFloat(),
                    onValueChange = { viewModel.seekTo(it.toInt()) },
                    valueRange = 0f..track.lastIndex.coerceAtLeast(1).toFloat(),
                    modifier = Modifier.height(28.dp),
                )
            }
            SingleChoiceSegmentedButtonRow {
                TrackReplayTiming.SPEEDS.forEachIndexed { i, speed ->
                    SegmentedButton(
                        selected = replay.speed == speed,
                        onClick = { viewModel.setSpeed(speed) },
                        shape = SegmentedButtonDefaults.itemShape(i, TrackReplayTiming.SPEEDS.size),
                        icon = {},
                        modifier = Modifier.height(32.dp),
                    ) { Text("${speed}×", style = MaterialTheme.typography.labelMedium) }
                }
            }
            TooltipIconButton(Icons.Outlined.Close, stringResource(Res.string.tracks_stop_replay), viewModel::stopReplay)
        }
    }
}

/** SmartNav's replay clock: mm:ss, or hh:mm:ss from an hour. */
internal fun replayClock(millis: Long): String {
    val total = (millis / 1000).coerceAtLeast(0)
    val hours = total / 3600
    val minutes = (total % 3600) / 60
    val seconds = total % 60
    fun two(value: Long) = value.toString().padStart(2, '0')
    return if (hours > 0) "${two(hours)}:${two(minutes)}:${two(seconds)}" else "${two(minutes)}:${two(seconds)}"
}

/** A track's length: metres below a kilometre, then kilometres. */
internal fun trackDistance(meters: Double): String = when {
    meters < 1_000 -> "${meters.toInt()} m"
    meters < 100_000 -> "${(meters / 10).toInt() / 100.0} km"
    else -> "${(meters / 1000).toInt()} km"
}
