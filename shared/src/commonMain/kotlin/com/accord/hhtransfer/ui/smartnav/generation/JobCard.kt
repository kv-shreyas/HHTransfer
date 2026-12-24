package com.accord.hhtransfer.ui.smartnav.generation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.PriorityHigh
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.TravelExplore
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.accord.hhtransfer.domain.model.GenerationStep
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
import com.accord.hhtransfer.resources.gen_job_steps
import com.accord.hhtransfer.resources.gen_left
import com.accord.hhtransfer.resources.gen_made
import com.accord.hhtransfer.resources.gen_making
import com.accord.hhtransfer.resources.gen_open_log_folder
import com.accord.hhtransfer.resources.gen_preview
import com.accord.hhtransfer.resources.gen_put_away
import com.accord.hhtransfer.resources.gen_raster_map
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
import com.accord.hhtransfer.resources.gen_vector_map
import com.accord.hhtransfer.resources.gen_wasnt_made
import com.accord.hhtransfer.resources.gen_you_can_leave_page_keeps
import com.accord.hhtransfer.ui.components.TooltipIconButton
import com.accord.hhtransfer.ui.components.dialog.ConfirmationDialog
import com.accord.hhtransfer.ui.smartnav.common.FormButton
import com.accord.hhtransfer.ui.smartnav.common.FormButtonStyle
import com.accord.hhtransfer.ui.smartnav.common.GreyPill
import com.accord.hhtransfer.ui.smartnav.common.HelpText
import com.accord.hhtransfer.ui.smartnav.common.HeroColors
import com.accord.hhtransfer.ui.smartnav.common.ListCaption
import com.accord.hhtransfer.ui.smartnav.common.countOf
import com.accord.hhtransfer.ui.theme.HHTheme
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource

/**
 * The map being made, as the design's side card: what it makes and how many steps are done, Stop; a
 * progress bar and how long it has run and has left; each step with its state; the tools' latest
 * output; the full log. Once made: its files, staging it, previewing it and its folder.
 */
@OptIn(ExperimentalLayoutApi::class)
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
    val colors = MaterialTheme.colorScheme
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
    val done = job.steps.count { it.state == StepState.Done }
    val running = job.steps.firstOrNull { it.state == StepState.Running }
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = colors.surfaceContainerLowest,
        border = BorderStroke(1.dp, colors.outlineVariant),
        shadowElevation = 4.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(horizontal = 20.dp, vertical = 18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                val tone = when {
                    result != null || job.running -> colors.primaryContainer to colors.primary
                    else -> HHTheme.colors.danger.container to HHTheme.colors.danger.content
                }
                Box(Modifier.size(40.dp).background(tone.first, RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
                    Icon(Icons.Outlined.Map, contentDescription = null, tint = tone.second, modifier = Modifier.size(20.dp))
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        when {
                            job.running -> stringResource(Res.string.gen_making, job.name)
                            result != null -> stringResource(Res.string.gen_made, job.name)
                            else -> stringResource(Res.string.gen_wasnt_made, job.name)
                        },
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        stringResource(
                            Res.string.gen_job_steps,
                            stringResource(if (job.kind == OfflineMapKind.Vector) Res.string.gen_vector_map else Res.string.gen_raster_map),
                            done,
                            job.steps.size,
                        ),
                        fontSize = 12.5.sp,
                        color = colors.onSurfaceVariant,
                    )
                }
                if (job.running) FormButton(stringResource(Res.string.gen_stop), viewModel::stop, icon = Icons.Outlined.Stop, height = 34.dp)
                else TooltipIconButton(Icons.Outlined.Close, stringResource(Res.string.gen_put_away), viewModel::dismissJob)
            }
            if (job.steps.isNotEmpty()) {
                val fraction = (done + (running?.percent ?: 0) / 100f) / job.steps.size
                Bar(fraction, 6.dp)
            }
            when {
                job.running -> Text(
                    buildAnnotatedString {
                        withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(stringResource(Res.string.gen_running, clock(elapsed))) }
                        left?.let { append(" · " + stringResource(Res.string.gen_left, duration(it))) }
                        append(stringResource(Res.string.gen_you_can_leave_page_keeps))
                    },
                    fontSize = 12.5.sp,
                    color = colors.secondary,
                )
                result != null -> Text(result.folder, fontFamily = FontFamily.Monospace, fontSize = 11.5.sp, color = colors.onSurfaceVariant)
                else -> job.error?.let { Text(it.asString(), fontSize = 12.5.sp, color = HHTheme.colors.danger.content) }
            }

            Column {
                job.steps.forEachIndexed { index, step -> StepRow(step, index in job.together, job.estimates.getOrNull(index)) }
            }
            if (job.log.isNotEmpty()) LogBox(job.log)
            job.logFile?.let { log ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        stringResource(Res.string.gen_full_log, log),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.5.sp,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    FormButton(stringResource(Res.string.gen_open_log_folder), viewModel::openLogFolder, icon = Icons.Outlined.FolderOpen, height = 30.dp)
                }
            }
            if (result != null) {
                HorizontalDivider(color = colors.surfaceContainer)
                ListCaption(countOf(Res.plurals.count_file, result.files.size))
                result.files.forEach { Text(it.substringAfterLast('/').substringAfterLast('\\'), fontFamily = FontFamily.Monospace, fontSize = 12.sp) }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val mapName = result.mapFile.substringAfterLast('/').substringAfterLast('\\')
                    val replaces = maps.any { it.name.equals(mapName, ignoreCase = true) }
                    FormButton(
                        if (job.staged) stringResource(Res.string.gen_staged) else stringResource(Res.string.gen_stage_handhelds),
                        { if (replaces) confirmReplace = true else viewModel.stage(workspacePath, onMapsChanged) },
                        icon = Icons.Outlined.PhoneAndroid, enabled = !job.staged, busy = job.isStaging, style = FormButtonStyle.Dark, height = 36.dp,
                    )
                    FormButton(stringResource(Res.string.gen_preview), { onPreview(OfflineMapFile(mapName, result.mapFile, result.kind)) }, icon = Icons.Outlined.TravelExplore, height = 36.dp)
                    FormButton(stringResource(Res.string.common_open_folder), viewModel::openFolder, icon = Icons.Outlined.FolderOpen, height = 36.dp)
                }
                if (job.staged) HelpText(stringResource(if (result.kind == OfflineMapKind.Vector) Res.string.gen_staged_vector else Res.string.gen_staged_raster))
            }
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

/** A progress bar the design's way: a grey track, filled in the accent. */
@Composable
private fun Bar(fraction: Float, height: Dp) {
    Box(Modifier.fillMaxWidth().height(height).background(MaterialTheme.colorScheme.surfaceContainer, RoundedCornerShape(height / 2))) {
        Box(Modifier.fillMaxWidth(fraction.coerceIn(0f, 1f)).height(height).background(MaterialTheme.colorScheme.primary, RoundedCornerShape(height / 2)))
    }
}

/**
 * One step, under a hairline: a filled tick when done, a spinning ring while running (with its percent
 * and a bar), a dashed ring while waiting (with what it should take), red when it failed.
 */
@Composable
private fun StepRow(step: GenerationStep, sideBySide: Boolean, estimate: Long?) {
    val colors = MaterialTheme.colorScheme
    Column {
        HorizontalDivider(color = colors.surfaceContainer)
        Row(Modifier.padding(vertical = 9.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StepMark(step.state)
            Column(Modifier.weight(1f)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        step.name.toUiText().asString(),
                        fontSize = 13.sp,
                        fontWeight = if (step.state == StepState.Running) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (step.state == StepState.Waiting) colors.onSurfaceVariant else colors.onSurface,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (sideBySide) GreyPill(stringResource(Res.string.gen_side_side))
                    Spacer(Modifier.weight(1f))
                    val trailing = when (step.state) {
                        StepState.Running -> step.percent?.let { "$it%" }
                        StepState.Waiting -> estimate?.let { duration(it) }
                        else -> null
                    }
                    trailing?.let { Text(it, fontSize = 12.sp, color = colors.onSurfaceVariant, maxLines = 1) }
                }
                step.percent?.takeIf { step.state == StepState.Running }?.let { Box(Modifier.padding(top = 6.dp)) { Bar(it / 100f, 4.dp) } }
            }
        }
    }
}

@Composable
private fun StepMark(state: StepState) {
    val colors = MaterialTheme.colorScheme
    when (state) {
        StepState.Done -> Box(Modifier.size(22.dp).background(colors.primary, CircleShape), contentAlignment = Alignment.Center) {
            Icon(Icons.Outlined.Check, contentDescription = state.name, tint = colors.onPrimary, modifier = Modifier.size(12.dp))
        }
        StepState.Failed -> Box(Modifier.size(22.dp).background(HHTheme.colors.danger.content, CircleShape), contentAlignment = Alignment.Center) {
            Icon(Icons.Outlined.PriorityHigh, contentDescription = state.name, tint = Color.White, modifier = Modifier.size(12.dp))
        }
        StepState.Running -> CircularProgressIndicator(
            Modifier.size(22.dp).semantics { contentDescription = state.name },
            color = colors.primary,
            trackColor = colors.primary.copy(alpha = 0.25f),
            strokeWidth = 2.5.dp,
        )
        StepState.Waiting -> {
            val ring = colors.outline
            Canvas(Modifier.size(22.dp).semantics { contentDescription = state.name }) {
                val stroke = 1.5.dp.toPx()
                drawCircle(ring, radius = size.minDimension / 2 - stroke / 2, style = Stroke(stroke, pathEffect = PathEffect.dashPathEffect(floatArrayOf(3f, 3f))))
            }
        }
    }
}

/** The tools' latest output on the design's dark ground, newest at the bottom and brightest, to select and copy. */
@Composable
private fun LogBox(lines: List<String>) {
    val scroll = rememberScrollState()
    LaunchedEffect(lines.size) { scroll.scrollTo(scroll.maxValue) }
    SelectionContainer {
        Column(
            Modifier.fillMaxWidth().heightIn(max = 200.dp)
                .background(LOG_GROUND, RoundedCornerShape(10.dp))
                .verticalScroll(scroll).horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 10.dp),
        ) {
            lines.forEachIndexed { index, line ->
                Text(
                    line,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.5.sp,
                    lineHeight = 19.sp,
                    color = if (index == lines.lastIndex) LOG_LATEST else HeroColors.Muted,
                    maxLines = 1,
                )
            }
        }
    }
}

private val LOG_GROUND = Color(0xFF0F1F1D)
private val LOG_LATEST = Color(0xFFE7EFED)

/** Seconds as a clock: 4:05, or 1:02:03. */
private fun clock(seconds: Long): String {
    val h = seconds / 3600
    val m = seconds % 3600 / 60
    val s = seconds % 60
    return if (h > 0) "$h:${m.toString().padStart(2, '0')}:${s.toString().padStart(2, '0')}" else "$m:${s.toString().padStart(2, '0')}"
}
