package com.accord.hhtransfer.ui.smartnav.common

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.accord.hhtransfer.presentation.smartnav.SmartNavTask
import com.accord.hhtransfer.presentation.smartnav.SmartNavUiState
import com.accord.hhtransfer.presentation.smartnav.TaskState
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.count_file
import com.accord.hhtransfer.resources.count_folder
import com.accord.hhtransfer.resources.count_transfer
import com.accord.hhtransfer.resources.settings_no_base
import com.accord.hhtransfer.resources.settings_staging_folder
import com.accord.hhtransfer.resources.smartnav_banner_description
import com.accord.hhtransfer.resources.smartnav_change
import com.accord.hhtransfer.resources.smartnav_choose_in_settings
import com.accord.hhtransfer.resources.smartnav_not_chosen
import com.accord.hhtransfer.resources.smartnav_ready
import com.accord.hhtransfer.resources.smartnav_rescan
import com.accord.hhtransfer.resources.smartnav_task_done_clone
import com.accord.hhtransfer.resources.smartnav_task_done_credentials
import com.accord.hhtransfer.resources.smartnav_task_done_logs
import com.accord.hhtransfer.resources.smartnav_task_done_maps
import com.accord.hhtransfer.resources.smartnav_task_done_updates
import com.accord.hhtransfer.resources.smartnav_task_failed_clone
import com.accord.hhtransfer.resources.smartnav_task_failed_credentials
import com.accord.hhtransfer.resources.smartnav_task_failed_logs
import com.accord.hhtransfer.resources.smartnav_task_failed_maps
import com.accord.hhtransfer.resources.smartnav_task_failed_updates
import com.accord.hhtransfer.resources.smartnav_task_running_clone
import com.accord.hhtransfer.resources.smartnav_task_running_credentials
import com.accord.hhtransfer.resources.smartnav_task_running_logs
import com.accord.hhtransfer.resources.smartnav_task_running_maps
import com.accord.hhtransfer.resources.smartnav_task_running_updates
import com.accord.hhtransfer.resources.smartnav_transfers_done
import com.accord.hhtransfer.resources.smartnav_view_in_transfers
import com.accord.hhtransfer.ui.smartnav.navigation.color
import com.accord.hhtransfer.ui.theme.HHTheme
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/**
 * Which staging folder is in use, what is in it and whether the base structure is there. It is chosen
 * in Settings, so this only names it and links there; the full path shows on hover. Pages that list
 * its contents pass [onRescan] to pick up files added on disk.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun StagingInfo(state: SmartNavUiState, onOpenSettings: () -> Unit, onRescan: (() -> Unit)? = null) {
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val path = state.workspacePath.trimEnd('/')
    val folders = state.cloneableFolders
    val status = if (state.baseStructureReady) stringResource(Res.string.smartnav_ready) to HHTheme.colors.success else stringResource(Res.string.settings_no_base) to HHTheme.colors.warning
    Row(
        Modifier.padding(top = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Outlined.Folder, contentDescription = null, tint = muted, modifier = Modifier.size(16.dp))
        Text(stringResource(Res.string.settings_staging_folder), style = MaterialTheme.typography.bodySmall, color = muted)
        TooltipBox(
            positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Above),
            tooltip = { PlainTooltip { Text(path.ifEmpty { stringResource(Res.string.smartnav_choose_in_settings) }) } },
            state = rememberTooltipState(),
        ) {
            Text(
                path.substringAfterLast('/').ifEmpty { path.ifEmpty { stringResource(Res.string.smartnav_not_chosen) } },
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 260.dp),
            )
        }
        Text("·", style = MaterialTheme.typography.bodySmall, color = muted)
        Text(
            "${countOf(Res.plurals.count_folder, folders.size)}, ${countOf(Res.plurals.count_file, folders.sumOf { it.contentFiles.size })}",
            style = MaterialTheme.typography.bodySmall,
            color = muted,
        )
        Text("·", style = MaterialTheme.typography.bodySmall, color = muted)
        // A pill, not bare tinted text: amber on the canvas falls short of 4.5:1, on its container it passes.
        Pill(status.first, status.second, dot = true)
        onRescan?.let { TextAction(stringResource(Res.string.smartnav_rescan), it) }
        TextAction(stringResource(Res.string.smartnav_change), onOpenSettings)
    }
}

// ---- Task progress banner

/** What a page's banner says while that task's uploads run. */
internal val SmartNavTask.runningLabel: StringResource
    get() = when (this) {
        SmartNavTask.Clone -> Res.string.smartnav_task_running_clone
        SmartNavTask.Maps -> Res.string.smartnav_task_running_maps
        SmartNavTask.Credentials -> Res.string.smartnav_task_running_credentials
        SmartNavTask.Updates -> Res.string.smartnav_task_running_updates
        SmartNavTask.Logs -> Res.string.smartnav_task_running_logs
    }

/** A finished job's dialog title. */
internal val SmartNavTask.doneTitle: StringResource
    get() = when (this) {
        SmartNavTask.Clone -> Res.string.smartnav_task_done_clone
        SmartNavTask.Maps -> Res.string.smartnav_task_done_maps
        SmartNavTask.Credentials -> Res.string.smartnav_task_done_credentials
        SmartNavTask.Updates -> Res.string.smartnav_task_done_updates
        SmartNavTask.Logs -> Res.string.smartnav_task_done_logs
    }

/** A job's dialog title when some of its transfers failed. */
internal val SmartNavTask.failedTitle: StringResource
    get() = when (this) {
        SmartNavTask.Clone -> Res.string.smartnav_task_failed_clone
        SmartNavTask.Maps -> Res.string.smartnav_task_failed_maps
        SmartNavTask.Credentials -> Res.string.smartnav_task_failed_credentials
        SmartNavTask.Updates -> Res.string.smartnav_task_failed_updates
        SmartNavTask.Logs -> Res.string.smartnav_task_failed_logs
    }

/**
 * Shown on a page while the uploads it started are still running: what is running, how many of its
 * transfers are done, and a bar. It counts only this [task]'s transfers; clicking it opens Transfers,
 * where every file of every task is listed. It slides in when the run starts and out when it ends.
 */
@Composable
internal fun TaskBanner(state: SmartNavUiState, task: SmartNavTask, onOpenTransfers: () -> Unit) {
    val running = state.task(task) as? TaskState.Running
    // Keep the last numbers while the banner animates out.
    var last by remember { mutableStateOf(running) }
    if (running != null) last = running
    val visible = remember { MutableTransitionState(false) }
    visible.targetState = running != null
    // Emit nothing at all once hidden, so an idle banner adds no gap to the page's spacing.
    if (visible.currentState || visible.targetState) {
        AnimatedVisibility(visible, enter = fadeIn() + expandVertically(), exit = fadeOut() + shrinkVertically()) {
            last?.let { TaskBannerContent(stringResource(task.runningLabel), it, onOpenTransfers) }
        }
    }
}

@Composable
private fun TaskBannerContent(label: String, progress: TaskState.Running, onOpenTransfers: () -> Unit) {
    val tone = HHTheme.colors.info
    val fraction = if (progress.total == 0) 0f else progress.finished.toFloat() / progress.total
    val animated by animateFloatAsState(fraction, label = "taskProgress")
    val bannerDescription = stringResource(Res.string.smartnav_banner_description, label, progress.finished, progress.total)
    Surface(
        onClick = onOpenTransfers,
        shape = MaterialTheme.shapes.medium,
        color = tone.container,
        border = BorderStroke(1.dp, tone.content.copy(alpha = 0.3f)),
        modifier = Modifier.fillMaxWidth().semantics(mergeDescendants = true) {
            contentDescription = bannerDescription
            liveRegion = LiveRegionMode.Polite
        },
    ) {
        Row(
            Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Spins the whole time, so the banner looks alive even while one big file holds the count still.
            CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.5.dp, color = tone.content, trackColor = tone.content.copy(alpha = 0.15f))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = tone.content)
                    Text(
                        stringResource(Res.string.smartnav_transfers_done, progress.finished, countOf(Res.plurals.count_transfer, progress.total)),
                        style = MaterialTheme.typography.bodySmall,
                        color = tone.content.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                LinearProgressIndicator(
                    progress = { animated },
                    modifier = Modifier.fillMaxWidth().height(5.dp),
                    color = tone.content,
                    trackColor = tone.content.copy(alpha = 0.15f),
                    drawStopIndicator = {},
                    gapSize = 0.dp,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(Res.string.smartnav_view_in_transfers), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = tone.content)
                Icon(Icons.AutoMirrored.Outlined.ArrowForward, contentDescription = null, tint = tone.content, modifier = Modifier.size(18.dp))
            }
        }
    }
}
