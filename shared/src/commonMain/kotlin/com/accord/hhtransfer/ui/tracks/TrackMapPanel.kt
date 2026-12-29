package com.accord.hhtransfer.ui.tracks

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Route
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.accord.hhtransfer.domain.model.GeoPoint
import com.accord.hhtransfer.domain.model.OfflineMapFile
import com.accord.hhtransfer.domain.model.Track
import com.accord.hhtransfer.domain.usecase.TrackReplayTiming
import com.accord.hhtransfer.presentation.maps.MapViewerUiState
import com.accord.hhtransfer.presentation.maps.MapViewerViewModel
import com.accord.hhtransfer.presentation.tracks.ReplaySession
import com.accord.hhtransfer.presentation.tracks.TracksUiState
import com.accord.hhtransfer.presentation.tracks.TracksViewModel
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.tk_pause_replay
import com.accord.hhtransfer.resources.tk_paused_title
import com.accord.hhtransfer.resources.tk_play_replay
import com.accord.hhtransfer.resources.tk_replaying_title
import com.accord.hhtransfer.resources.tk_speed
import com.accord.hhtransfer.resources.tk_stop_replay
import com.accord.hhtransfer.resources.tracks_replay_again
import com.accord.hhtransfer.resources.tracks_replay_finished
import com.accord.hhtransfer.resources.tracks_replay_one_pick_base_map
import com.accord.hhtransfer.resources.tracks_switch_track_see
import com.accord.hhtransfer.ui.smartnav.common.HeroColors
import com.accord.hhtransfer.ui.smartnav.map.BaseMapChooser
import com.accord.hhtransfer.ui.smartnav.map.BlankMap
import com.accord.hhtransfer.ui.smartnav.map.MapFocus
import com.accord.hhtransfer.ui.smartnav.map.MapViewport
import com.accord.hhtransfer.ui.theme.CodeTextStyle
import org.jetbrains.compose.resources.stringResource

/** About 50 m: frames even a short track closely, unlike the ~1 km a waypoint gets. */
private const val TRACK_MIN_PAD = 0.0005

/**
 * The map: the tracks switched on, and the one being replayed with its position, over the chosen
 * offline map (or a blank one), with the base map chip at the top and the replay bar at the bottom.
 */
@Composable
internal fun TrackMap(
    state: TracksUiState,
    viewModel: TracksViewModel,
    maps: List<OfflineMapFile>,
    viewer: MapViewerUiState,
    mapViewer: MapViewerViewModel,
    modifier: Modifier,
) {
    val visible = state.visibleTracks
    val replayTrack = state.replayTrack
    val colors = MaterialTheme.colorScheme
    Box(modifier.background(colors.surfaceContainer), contentAlignment = Alignment.Center) {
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
            Column(Modifier.widthIn(max = 420.dp).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(Modifier.size(48.dp).background(colors.surfaceContainerLowest, RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) {
                    Icon(Icons.Outlined.Route, contentDescription = null, tint = colors.onSurface, modifier = Modifier.size(22.dp))
                }
                Text(stringResource(Res.string.tracks_switch_track_see), fontSize = 15.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
                Text(stringResource(Res.string.tracks_replay_one_pick_base_map), fontSize = 13.sp, color = colors.onSurfaceVariant, textAlign = TextAlign.Center)
            }
        }
        Box(Modifier.align(Alignment.TopStart).padding(16.dp)) { BaseMapChooser(maps, viewer, mapViewer) }
        val replay = state.replay
        if (replay != null && replayTrack != null) {
            ReplayBar(replay, replayTrack, viewModel, Modifier.align(Alignment.BottomCenter).padding(20.dp))
        }
        ReplayFinishedSnackbar(state, viewModel, Modifier.align(Alignment.BottomCenter).padding(bottom = 24.dp))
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
internal fun boundsAround(tracks: List<Track>, minPad: Double) = BlankMap.areaAround(
    tracks.flatMap { listOf(GeoPoint(it.bounds.south, it.bounds.west), GeoPoint(it.bounds.north, it.bounds.east)) },
    margin = 0.1,
    minPad = minPad,
)

/**
 * Play or pause, stop, "Replaying …" with the clock, the progress (drag to seek) and the speeds.
 * The only part of the screen that follows the replay's position, so it is the only part that updates
 * as the replay moves.
 */
@Composable
private fun ReplayBar(replay: ReplaySession, track: Track, viewModel: TracksViewModel, modifier: Modifier) {
    val index by viewModel.replayIndex.collectAsState()
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = modifier.widthIn(max = 900.dp).fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = colors.surfaceContainerLowest,
        shadowElevation = 10.dp,
    ) {
        Row(Modifier.padding(horizontal = 18.dp, vertical = 14.dp), horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
            RoundButton(
                if (replay.playing) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                stringResource(if (replay.playing) Res.string.tk_pause_replay else Res.string.tk_play_replay),
                48.dp,
                dark = true,
            ) { if (replay.playing) viewModel.pause() else viewModel.play() }
            RoundButton(Icons.Outlined.Stop, stringResource(Res.string.tk_stop_replay), 40.dp, dark = false, onClick = viewModel::stopReplay)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        stringResource(if (replay.playing) Res.string.tk_replaying_title else Res.string.tk_paused_title, track.file.title),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Row {
                        Text(replayClock(track.elapsedAt(index)), style = CodeTextStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold), color = colors.onSurface)
                        Text(" / ${replayClock(track.replayLengthMs)}", style = CodeTextStyle.copy(fontSize = 12.sp), color = colors.onSurfaceVariant)
                    }
                }
                Slider(
                    value = index.toFloat(),
                    onValueChange = { viewModel.seekTo(it.toInt()) },
                    valueRange = 0f..track.lastIndex.coerceAtLeast(1).toFloat(),
                    colors = SliderDefaults.colors(thumbColor = colors.surfaceContainerLowest, activeTrackColor = colors.primary, inactiveTrackColor = colors.surfaceContainer),
                    modifier = Modifier.height(24.dp),
                )
            }
            SpeedChooser(replay.speed, viewModel::setSpeed)
        }
    }
}

/** 1× 5× 10×, the chosen one dark. */
@Composable
private fun SpeedChooser(speed: Int, onSpeed: (Int) -> Unit) {
    val colors = MaterialTheme.colorScheme
    Row(Modifier.background(colors.surfaceContainer, RoundedCornerShape(10.dp)).padding(3.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        TrackReplayTiming.SPEEDS.forEach { option ->
            val on = option == speed
            Box(
                Modifier.height(32.dp).widthIn(min = 40.dp).clip(RoundedCornerShape(8.dp))
                    .background(if (on) HeroColors.Ink else Color.Transparent)
                    .clickable(role = Role.RadioButton) { onSpeed(option) }
                    .padding(horizontal = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(stringResource(Res.string.tk_speed, option), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (on) Color.White else colors.onSurface)
            }
        }
    }
}

/** A round icon button: dark and filled, or white and outlined. */
@Composable
internal fun RoundButton(icon: ImageVector, label: String, size: Dp, dark: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Box(
        Modifier.size(size).clip(CircleShape)
            .background(if (dark) HeroColors.Ink else colors.surfaceContainerLowest)
            .then(if (dark) Modifier else Modifier.border(1.dp, colors.outlineVariant, CircleShape))
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = if (dark) Color.White else colors.onSurface, modifier = Modifier.size(if (dark) 20.dp else 16.dp))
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
