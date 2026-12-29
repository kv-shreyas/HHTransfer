package com.accord.hhtransfer.ui.tracks

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.accord.hhtransfer.domain.model.Track
import com.accord.hhtransfer.domain.model.TrackFile
import com.accord.hhtransfer.domain.model.TrackLayout
import com.accord.hhtransfer.presentation.common.asString
import com.accord.hhtransfer.presentation.port.DisplayFormatter
import com.accord.hhtransfer.presentation.tracks.TracksUiState
import com.accord.hhtransfer.presentation.tracks.TracksViewModel
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.tk_close_details
import com.accord.hhtransfer.resources.tk_delete
import com.accord.hhtransfer.resources.tk_distance
import com.accord.hhtransfer.resources.tk_duration
import com.accord.hhtransfer.resources.tk_ended
import com.accord.hhtransfer.resources.tk_folder
import com.accord.hhtransfer.resources.tk_from
import com.accord.hhtransfer.resources.tk_north_south
import com.accord.hhtransfer.resources.tk_points
import com.accord.hhtransfer.resources.tk_reading
import com.accord.hhtransfer.resources.tk_remove
import com.accord.hhtransfer.resources.tk_replay_track
import com.accord.hhtransfer.resources.tk_restart_replay
import com.accord.hhtransfer.resources.tk_show_on_map
import com.accord.hhtransfer.resources.tk_shown
import com.accord.hhtransfer.resources.tk_started
import com.accord.hhtransfer.resources.tk_this_computer
import com.accord.hhtransfer.resources.tk_track
import com.accord.hhtransfer.resources.tk_west_east
import com.accord.hhtransfer.ui.components.TooltipIconButton
import com.accord.hhtransfer.ui.smartnav.common.FormButton
import com.accord.hhtransfer.ui.smartnav.common.FormButtonStyle
import com.accord.hhtransfer.ui.smartnav.common.ListCaption
import com.accord.hhtransfer.ui.theme.CodeTextStyle
import com.accord.hhtransfer.ui.theme.HHTheme
import com.accord.hhtransfer.ui.theme.brandHeadingFont
import org.jetbrains.compose.resources.stringResource

/**
 * The selected track beside the map: its name and file, four figures (duration, distance, points,
 * how many tracks are on the map), when and where it was logged, the switch to show it, and Delete
 * (or Remove from list, for a track opened from elsewhere) with Replay.
 */
@Composable
internal fun TrackDetails(file: TrackFile, state: TracksUiState, viewModel: TracksViewModel, formatter: DisplayFormatter, onClose: () -> Unit, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    val track = state.loaded[file.path]
    val line = colors.outlineVariant
    Column(modifier.background(colors.surfaceContainerLowest)) {
        Row(Modifier.fillMaxWidth().padding(start = 22.dp, end = 12.dp, top = 18.dp, bottom = 18.dp), verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                ListCaption(stringResource(Res.string.tk_track))
                Text(file.title, fontFamily = brandHeadingFont(), fontSize = 22.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(file.name, style = CodeTextStyle.copy(fontSize = 12.sp), color = colors.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            TooltipIconButton(Icons.Outlined.Close, stringResource(Res.string.tk_close_details), onClose)
        }
        HorizontalDivider(color = line)
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 22.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            when {
                track != null -> TrackFacts(file, track, state, formatter)
                file.path in state.loading -> Text(stringResource(Res.string.tk_reading), fontSize = 13.sp, color = colors.onSurfaceVariant)
            }
            state.errors[file.path]?.let { Text(it.asString(), fontSize = 13.sp, color = HHTheme.colors.danger.content) }
            Row(
                Modifier.fillMaxWidth().toggleable(state.isVisible(file), enabled = file.path !in state.loading, role = Role.Switch) { viewModel.setVisible(file, it) },
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Switch(state.isVisible(file), onCheckedChange = null, enabled = file.path !in state.loading)
                Text(stringResource(Res.string.tk_show_on_map), fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            }
        }
        Row(
            Modifier.fillMaxWidth().background(colors.surfaceContainerLow)
                .drawBehind { drawLine(line, Offset(0f, 0.5f), Offset(size.width, 0.5f), 1.dp.toPx()) }
                .padding(horizontal = 22.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (state.isInWorkspace(file)) FormButton(stringResource(Res.string.tk_delete), { viewModel.askDelete(listOf(file)) }, height = 44.dp)
            else FormButton(stringResource(Res.string.tk_remove), { viewModel.removeFromList(file) }, height = 44.dp)
            val replaying = state.replay?.file?.path == file.path
            FormButton(
                stringResource(if (replaying) Res.string.tk_restart_replay else Res.string.tk_replay_track),
                { viewModel.startReplay(file) },
                Modifier.weight(1f),
                icon = if (replaying) Icons.Outlined.Replay else Icons.Outlined.PlayArrow,
                enabled = file.path !in state.loading && state.errors[file.path] == null,
                style = FormButtonStyle.Primary,
                height = 44.dp,
            )
        }
    }
}

/** The four figures, then Started, Ended, From, Folder and the extent. */
@Composable
private fun TrackFacts(file: TrackFile, track: Track, state: TracksUiState, formatter: DisplayFormatter) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Figure(replayClock(track.durationMs), stringResource(Res.string.tk_duration), Modifier.weight(1f))
            Figure(trackDistance(track.distanceMeters), stringResource(Res.string.tk_distance), Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Figure(track.points.size.toString(), stringResource(Res.string.tk_points), Modifier.weight(1f))
            Figure(state.visible.size.toString(), stringResource(Res.string.tk_shown), Modifier.weight(1f))
        }
    }
    Column {
        Fact(stringResource(Res.string.tk_started), formatter.date(track.startedAtMs))
        Fact(stringResource(Res.string.tk_ended), formatter.date(track.endedAtMs))
        Fact(stringResource(Res.string.tk_from), deviceOf(file) ?: stringResource(Res.string.tk_this_computer))
        Fact(stringResource(Res.string.tk_folder), "${file.location}/", code = true)
        Fact(stringResource(Res.string.tk_north_south), "${coordinate(track.bounds.south)} – ${coordinate(track.bounds.north)}", code = true)
        Fact(stringResource(Res.string.tk_west_east), "${coordinate(track.bounds.west)} – ${coordinate(track.bounds.east)}", code = true)
    }
}

/** The device a workspace track was fetched from: its folder under `tracks`. Null for a track opened from elsewhere. */
internal fun deviceOf(file: TrackFile): String? =
    file.location.takeIf { it.startsWith("${TrackLayout.FOLDER}/") }?.removePrefix("${TrackLayout.FOLDER}/")?.substringBefore('/')?.replace('_', ' ')

/** Five decimals, about a metre. */
private fun coordinate(degrees: Double): String {
    val scaled = kotlin.math.round(degrees * 100_000).toLong()
    val sign = if (scaled < 0) "-" else ""
    val abs = kotlin.math.abs(scaled)
    return "$sign${abs / 100_000}.${(abs % 100_000).toString().padStart(5, '0')}"
}

@Composable
private fun Figure(value: String, label: String, modifier: Modifier) {
    Column(modifier.background(MaterialTheme.colorScheme.surfaceContainerLow, RoundedCornerShape(12.dp)).padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(value, fontFamily = brandHeadingFont(), fontSize = 20.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
        Text(label, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun Fact(label: String, value: String, code: Boolean = false) {
    val colors = MaterialTheme.colorScheme
    val line = colors.outlineVariant
    Row(
        Modifier.fillMaxWidth().drawBehind { drawLine(line, Offset(0f, 0.5f), Offset(size.width, 0.5f), 1.dp.toPx()) }.padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(label, fontSize = 13.sp, color = colors.onSurfaceVariant)
        Text(
            value,
            style = if (code) CodeTextStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.SemiBold) else MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f),
        )
    }
}
