package com.accord.hhtransfer.ui.smartnav.generation

import com.accord.hhtransfer.presentation.common.toUiText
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
import com.accord.hhtransfer.presentation.maps.GenerationJob
import com.accord.hhtransfer.presentation.maps.MapGenerationViewModel
import com.accord.hhtransfer.ui.components.TooltipIconButton
import com.accord.hhtransfer.ui.components.dialog.ConfirmationDialog
import com.accord.hhtransfer.ui.smartnav.Card
import com.accord.hhtransfer.ui.smartnav.CardHeader
import com.accord.hhtransfer.ui.smartnav.Muted
import com.accord.hhtransfer.ui.smartnav.PrimaryButton
import com.accord.hhtransfer.ui.smartnav.SecondaryButton
import com.accord.hhtransfer.ui.smartnav.TextAction
import com.accord.hhtransfer.ui.smartnav.plural
import com.accord.hhtransfer.ui.theme.CodeTextStyle
import com.accord.hhtransfer.ui.theme.HHTheme
import kotlinx.coroutines.delay
import com.accord.hhtransfer.presentation.common.asString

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
                job.running -> "Making ${job.name}"
                result != null -> "${job.name} is made"
                else -> "${job.name} wasn't made"
            },
            when {
                job.running -> "Running for ${clock(elapsed)}" + (left?.let { " · ${duration(it)} left" } ?: "") + ". You can leave this page; it keeps going."
                result != null -> result.folder
                else -> job.error?.asString()
            },
        ) {
            if (job.running) SecondaryButton("Stop", viewModel::stop, icon = Icons.Outlined.Stop)
            else TooltipIconButton(Icons.Outlined.Close, "Put this away", viewModel::dismissJob)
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
                if (index in job.together) Text("side by side", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                    "Full log: $log",
                    style = CodeTextStyle.copy(fontSize = 11.sp, lineHeight = 15.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                TextAction("Open log folder", viewModel::openLogFolder)
            }
        }
        if (result != null) {
            Text(plural(result.files.size, "file"), style = MaterialTheme.typography.labelLarge)
            result.files.forEach { Text(it.substringAfterLast('/').substringAfterLast('\\'), style = CodeTextStyle.copy(fontSize = 12.sp)) }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                val mapName = result.mapFile.substringAfterLast('/').substringAfterLast('\\')
                val replaces = maps.any { it.name.equals(mapName, ignoreCase = true) }
                PrimaryButton(
                    if (job.staged) "Staged" else "Stage for handhelds",
                    { if (replaces) confirmReplace = true else viewModel.stage(workspacePath, onMapsChanged) },
                    enabled = !job.staged, icon = Icons.Outlined.PhoneAndroid, busy = job.isStaging,
                )
                SecondaryButton("Preview", { onPreview(OfflineMapFile(mapName, result.mapFile, result.kind)) }, icon = Icons.Outlined.TravelExplore)
                SecondaryButton("Open folder", viewModel::openFolder, icon = Icons.Outlined.FolderOpen)
            }
            if (job.staged) Muted("In the staging folder's maps/${if (result.kind == OfflineMapKind.Vector) "vector" else "raster"}. Clone the maps to send it to the handhelds.")
        }
    }

    if (confirmReplace && result != null) {
        ConfirmationDialog(
            title = "Replace the staged map?",
            message = "The staging folder already has a map called ${job.name}. Its files are replaced by the new ones, and the next Clone sends them.",
            confirmLabel = "Replace",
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
