package com.accord.hhtransfer.ui.smartnav.generation

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.HourglassEmpty
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.TravelExplore
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.accord.hhtransfer.domain.model.OfflineMapFile
import com.accord.hhtransfer.domain.model.OfflineMapKind
import com.accord.hhtransfer.domain.model.StepState
import com.accord.hhtransfer.presentation.common.asString
import com.accord.hhtransfer.presentation.common.toUiText
import com.accord.hhtransfer.presentation.maps.GenerationJob
import com.accord.hhtransfer.presentation.maps.MapGenerationViewModel
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.common_open_folder
import com.accord.hhtransfer.resources.count_file
import com.accord.hhtransfer.resources.gen_full_log
import com.accord.hhtransfer.resources.gen_left
import com.accord.hhtransfer.resources.gen_made
import com.accord.hhtransfer.resources.gen_making
import com.accord.hhtransfer.resources.gen_open_log_folder
import com.accord.hhtransfer.resources.gen_preview
import com.accord.hhtransfer.resources.gen_put_away
import com.accord.hhtransfer.resources.gen_replace
import com.accord.hhtransfer.resources.gen_replace_staged_map
import com.accord.hhtransfer.resources.gen_running
import com.accord.hhtransfer.resources.gen_side_side
import com.accord.hhtransfer.resources.gen_stage_handhelds
import com.accord.hhtransfer.resources.gen_staged
import com.accord.hhtransfer.resources.gen_staged_raster
import com.accord.hhtransfer.resources.gen_staged_vector
import com.accord.hhtransfer.resources.gen_staging_folder_already_has_map
import com.accord.hhtransfer.resources.gen_stop
import com.accord.hhtransfer.resources.gen_wasnt_made
import com.accord.hhtransfer.resources.gen_you_can_leave_page_keeps
import com.accord.hhtransfer.ui.components.TooltipIconButton
import com.accord.hhtransfer.ui.components.dialog.ConfirmationDialog
import com.accord.hhtransfer.ui.smartnav.common.Card
import com.accord.hhtransfer.ui.smartnav.common.CardHeader
import com.accord.hhtransfer.ui.smartnav.common.Muted
import com.accord.hhtransfer.ui.smartnav.common.PrimaryButton
import com.accord.hhtransfer.ui.smartnav.common.SecondaryButton
import com.accord.hhtransfer.ui.smartnav.common.TextAction
import com.accord.hhtransfer.ui.smartnav.common.countOf
import com.accord.hhtransfer.ui.theme.CodeTextStyle
import com.accord.hhtransfer.ui.theme.HHTheme
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource

/** The map being made: its steps, the tools' output, and once made, where it is and staging it. */
@Composable
internal fun JobCard(
    job: GenerationJob,
    maps: List<OfflineMapFile>,
    workspacePath: String,
    viewModel: MapGenerationViewModel,
    onMapsChanged: () -> Unit,
    onPreview: (OfflineMapFile) -> Unit,
) {
    var confirmReplace by remember { mutableStateOf(false) }
    val result = job.result
    // Elapsed and remaining time move on every second while the job runs.
    var tick by remember { mutableStateOf(0) }
    LaunchedEffect(job.running) {
        while (job.running) {
            delay(1_000)
            tick++
        }
    }
    val elapsed = remember(tick, job) { job.startedAt.elapsedNow().inWholeSeconds }
    val left = remember(tick, job) { job.remainingSeconds() }
    Card(Modifier.fillMaxWidth()) {
        CardHeader(
            when {
                job.running -> stringResource(Res.string.gen_making, job.name)
                result != null -> stringResource(Res.string.gen_made, job.name)
                else -> stringResource(Res.string.gen_wasnt_made, job.name)
            },
            when {
                job.running -> stringResource(Res.string.gen_running, clock(elapsed)) + (left?.let { " · " + stringResource(Res.string.gen_left, duration(it)) } ?: "") + stringResource(Res.string.gen_you_can_leave_page_keeps)
                result != null -> result.folder
                else -> job.error?.asString()
            },
        ) {
            if (job.running) SecondaryButton(stringResource(Res.string.gen_stop), viewModel::stop, icon = Icons.Outlined.Stop)
            else TooltipIconButton(Icons.Outlined.Close, stringResource(Res.string.gen_put_away), viewModel::dismissJob)
        }
        job.steps.forEachIndexed { index, step ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                when (step.state) {
                    StepState.Running -> CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                    else -> Icon(
                        when (step.state) {
                            StepState.Done -> Icons.Outlined.CheckCircle
                            StepState.Failed -> Icons.Outlined.ErrorOutline
                            else -> Icons.Outlined.HourglassEmpty
                        },
                        contentDescription = step.state.name,
                        modifier = Modifier.size(16.dp),
                        tint = when (step.state) {
                            StepState.Done -> HHTheme.colors.success.content
                            StepState.Failed -> HHTheme.colors.danger.content
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }
                Text(step.name.toUiText().asString(), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                if (index in job.together) Text(stringResource(Res.string.gen_side_side), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                step.percent?.let { Text("$it%", style = CodeTextStyle.copy(fontSize = 12.sp)) }
                // What each step that hasn't run yet should take.
                job.estimates.getOrNull(index)?.takeIf { step.state == StepState.Waiting }?.let {
                    Text(duration(it), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            step.percent?.takeIf { step.state == StepState.Running }?.let { LinearProgressIndicator(progress = { it / 100f }, modifier = Modifier.fillMaxWidth()) }
        }
        if (job.log.isNotEmpty()) LogBox(job.log)
        job.logFile?.let { log ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(Res.string.gen_full_log, log),
                    style = CodeTextStyle.copy(fontSize = 11.sp, lineHeight = 15.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                TextAction(stringResource(Res.string.gen_open_log_folder), viewModel::openLogFolder)
            }
        }
        if (result != null) {
            Text(countOf(Res.plurals.count_file, result.files.size), style = MaterialTheme.typography.labelLarge)
            result.files.forEach { Text(it.substringAfterLast('/').substringAfterLast('\\'), style = CodeTextStyle.copy(fontSize = 12.sp)) }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                val mapName = result.mapFile.substringAfterLast('/').substringAfterLast('\\')
                val replaces = maps.any { it.name.equals(mapName, ignoreCase = true) }
                PrimaryButton(
                    if (job.staged) stringResource(Res.string.gen_staged) else stringResource(Res.string.gen_stage_handhelds),
                    { if (replaces) confirmReplace = true else viewModel.stage(workspacePath, onMapsChanged) },
                    enabled = !job.staged, icon = Icons.Outlined.PhoneAndroid, busy = job.isStaging,
                )
                SecondaryButton(stringResource(Res.string.gen_preview), { onPreview(OfflineMapFile(mapName, result.mapFile, result.kind)) }, icon = Icons.Outlined.TravelExplore)
                SecondaryButton(stringResource(Res.string.common_open_folder), viewModel::openFolder, icon = Icons.Outlined.FolderOpen)
            }
            if (job.staged) Muted(stringResource(if (result.kind == OfflineMapKind.Vector) Res.string.gen_staged_vector else Res.string.gen_staged_raster))
        }
    }

    if (confirmReplace && result != null) {
        ConfirmationDialog(
            title = stringResource(Res.string.gen_replace_staged_map),
            message = stringResource(Res.string.gen_staging_folder_already_has_map, job.name),
            confirmLabel = stringResource(Res.string.gen_replace),
            onResult = { replace ->
                confirmReplace = false
                if (replace) viewModel.stage(workspacePath, onMapsChanged)
            },
        )
    }
}

/** The tools' latest output, newest at the bottom, to select and copy when something goes wrong. */
@Composable
private fun LogBox(lines: List<String>) {
    val scroll = rememberScrollState()
    LaunchedEffect(lines.size) { scroll.scrollTo(scroll.maxValue) }
    SelectionContainer {
        Column(
            Modifier.fillMaxWidth().heightIn(max = 220.dp)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest, RoundedCornerShape(8.dp))
                .verticalScroll(scroll).horizontalScroll(rememberScrollState()).padding(10.dp),
        ) {
            lines.forEach { Text(it, style = CodeTextStyle.copy(fontSize = 11.sp, lineHeight = 15.sp), maxLines = 1) }
        }
    }
}

/** Seconds as a clock: 4:05, or 1:02:03. */
private fun clock(seconds: Long): String {
    val h = seconds / 3600
    val m = seconds % 3600 / 60
    val s = seconds % 60
    return if (h > 0) "$h:${m.toString().padStart(2, '0')}:${s.toString().padStart(2, '0')}" else "$m:${s.toString().padStart(2, '0')}"
}
