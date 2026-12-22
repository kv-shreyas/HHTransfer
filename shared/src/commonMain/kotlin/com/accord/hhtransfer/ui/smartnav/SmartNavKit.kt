package com.accord.hhtransfer.ui.smartnav

import com.accord.hhtransfer.ui.theme.cardBorder
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AddToQueue
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import com.accord.hhtransfer.presentation.smartnav.SmartNavUiState
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.accord.hhtransfer.domain.model.SmartNavLayout
import com.accord.hhtransfer.presentation.smartnav.ConflictChoice
import com.accord.hhtransfer.ui.theme.CodeTextStyle
import com.accord.hhtransfer.ui.theme.HHTheme
import com.accord.hhtransfer.ui.theme.Tone
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import com.accord.hhtransfer.presentation.smartnav.SmartNavTask
import com.accord.hhtransfer.presentation.smartnav.TaskState
import com.accord.hhtransfer.ui.components.dialog.HHDialog
import com.accord.hhtransfer.ui.components.dialog.DialogKind
import com.accord.hhtransfer.ui.components.dialog.DialogAction
import com.accord.hhtransfer.ui.components.dialog.ConfirmationDialog
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.common_cancel
import com.accord.hhtransfer.resources.settings_no_base
import com.accord.hhtransfer.resources.settings_staging_folder
import com.accord.hhtransfer.resources.smartnav_change
import com.accord.hhtransfer.resources.smartnav_choose_in_settings
import com.accord.hhtransfer.resources.smartnav_not_chosen
import com.accord.hhtransfer.resources.smartnav_ready
import com.accord.hhtransfer.resources.smartnav_replace_files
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
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.StringResource
import com.accord.hhtransfer.resources.busy_one_queue
import com.accord.hhtransfer.resources.busy_one_wait
import com.accord.hhtransfer.resources.busy_many_queue
import com.accord.hhtransfer.resources.busy_many_wait
import com.accord.hhtransfer.resources.busy_title
import com.accord.hhtransfer.resources.busy_add_to_queue
import com.accord.hhtransfer.resources.common_close
import com.accord.hhtransfer.resources.smartnav_banner_description
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.PluralStringResource
import com.accord.hhtransfer.resources.count_file
import com.accord.hhtransfer.resources.count_folder
import com.accord.hhtransfer.resources.count_transfer

// Building blocks shared by the SmartNav screens, following the canvas's design system.

/** White card with the design's 14 dp radius and hairline border. */
@Composable
internal fun Card(
    modifier: Modifier = Modifier,
    padding: PaddingValues = PaddingValues(20.dp),
    border: BorderStroke? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = MaterialTheme.shapes.medium,
        border = border ?: cardBorder(),
        shadowElevation = 1.dp,
    ) {
        Column(Modifier.padding(padding), verticalArrangement = Arrangement.spacedBy(14.dp), content = content)
    }
}

/** Card title with an optional description under it and actions on the right. */
@Composable
internal fun CardHeader(title: String, description: String? = null, actions: @Composable RowScope.() -> Unit = {}) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            description?.let { Muted(it) }
        }
        actions()
    }
}

@Composable
internal fun Muted(text: String, modifier: Modifier = Modifier) {
    Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = modifier)
}

/** Small uppercase label above a heading. */
@Composable
internal fun Eyebrow(text: String) {
    Text(text.uppercase(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
}

/** Status label. Pairs colour with text, so the meaning never depends on colour alone. */
@Composable
internal fun Pill(text: String, tone: Tone, dot: Boolean = false, icon: ImageVector? = null) {
    Row(
        Modifier.background(tone.container, CircleShape).padding(horizontal = 8.dp, vertical = 1.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (dot) Box(Modifier.size(6.dp).background(tone.content, CircleShape))
        icon?.let { Icon(it, contentDescription = null, tint = tone.content, modifier = Modifier.size(12.dp)) }
        Text(text, style = MaterialTheme.typography.labelMedium, color = tone.content, lineHeight = 18.sp, maxLines = 1)
    }
}

/** Rounded square icon tile in a task's category tint. */
@Composable
internal fun Tile(icon: ImageVector, tone: Tone, size: Dp = 44.dp) {
    Box(
        Modifier.size(size).background(tone.container, RoundedCornerShape(size * 0.27f)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = tone.content, modifier = Modifier.size(size * 0.5f))
    }
}

/** What a page's back button says: the page one level up. Set by SmartNavScreen. */
internal val LocalBackLabel = staticCompositionLocalOf { "Overview" }

/** A task screen's title row, with its category tile and a button back to the page above it. */
@Composable
internal fun PageHeading(icon: ImageVector, tone: Tone, title: String, subtitle: String?, onOverview: () -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
        Tile(icon, tone, size = 48.dp)
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.semantics { heading() })
            subtitle?.let { Text(it, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
        SecondaryButton(LocalBackLabel.current, onOverview, icon = Icons.AutoMirrored.Outlined.ArrowBack)
    }
}

/** The screen's one primary action: cobalt, 44 dp tall. */
@Composable
internal fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    busy: Boolean = false,
) {
    Button(
        onClick,
        enabled = enabled && !busy,
        shape = MaterialTheme.shapes.small,
        modifier = Modifier.height(44.dp),
        contentPadding = PaddingValues(horizontal = 20.dp),
    ) {
        if (busy) {
            CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
            Spacer(Modifier.width(8.dp))
        } else if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
    }
}

@Composable
internal fun SecondaryButton(
    text: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    modifier: Modifier = Modifier,
) {
    OutlinedButton(
        onClick,
        enabled = enabled,
        shape = MaterialTheme.shapes.small,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.secondary),
        contentPadding = PaddingValues(horizontal = 14.dp),
        modifier = modifier.height(40.dp),
    ) {
        icon?.let {
            Icon(it, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
        }
        Text(text, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
internal fun TextAction(text: String, onClick: () -> Unit, enabled: Boolean = true) {
    TextButton(onClick, enabled = enabled, shape = MaterialTheme.shapes.extraSmall, contentPadding = PaddingValues(horizontal = 10.dp)) {
        Text(text, style = MaterialTheme.typography.labelLarge)
    }
}

/** Bottom bar of a task card: what the action will do, then the action itself. */
@Composable
internal fun ActionFooter(summary: String, detail: String?, actions: @Composable RowScope.() -> Unit) {
    Row(
        Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainerLow).padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(summary, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            detail?.let { Muted(it) }
        }
        actions()
    }
}

/** Informational callout in the cobalt tint. */
@Composable
internal fun InfoCallout(text: String, tone: Tone = HHTheme.colors.info, icon: ImageVector = Icons.Outlined.Info) {
    Row(
        Modifier.fillMaxWidth().background(tone.container, RoundedCornerShape(10.dp)).padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(icon, contentDescription = null, tint = tone.content, modifier = Modifier.size(18.dp).padding(top = 1.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium, color = tone.content)
    }
}

/** A path, shortened so the long SmartNav app folder stays readable. */
@Composable
internal fun PathText(path: String, modifier: Modifier = Modifier) {
    Text(
        displayPath(path),
        style = CodeTextStyle.copy(fontSize = 12.sp, lineHeight = 18.sp),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier,
    )
}

internal fun displayPath(path: String): String =
    if (path.startsWith(SmartNavLayout.APP_ROOT)) "…/SmartNavV3" + path.removePrefix(SmartNavLayout.APP_ROOT) else path

internal fun plural(count: Int, one: String, many: String = one + "s") = if (count == 1) "1 $one" else "$count $many"

/** "1 file", "3 files": [count] with its noun, from a `count_*` plurals resource. */
@Composable
internal fun countOf(noun: PluralStringResource, count: Int): String = pluralStringResource(noun, count, count)

/** SmartNav's product name, shown as-is in every language. */
internal const val SMARTNAV_BRAND = "SmartNav"

/**
 * Asks before anything is overwritten, listing the files that clash. Skip is the safe default, so it
 * is the primary button; Replace is beside it and Cancel stops. Built on [HHDialog].
 * [sections]: section header (a device name, or empty for none), then folder, then files.
 */
@Composable
internal fun ConflictDialog(
    title: String,
    intro: String,
    sections: Map<String, Map<String, List<String>>>,
    count: Int,
    skipLabel: String,
    skipHint: String,
    onChoice: (ConflictChoice) -> Unit,
) {
    HHDialog(
        kind = DialogKind.Warning,
        title = title,
        message = intro,
        onDismissRequest = { onChoice(ConflictChoice.Cancel) },
        dismissOnClickOutside = false,
        primary = DialogAction(skipLabel) { onChoice(ConflictChoice.Skip) },
        secondary = DialogAction(stringResource(Res.string.smartnav_replace_files, countOf(Res.plurals.count_file, count))) { onChoice(ConflictChoice.Replace) },
        dismiss = DialogAction(stringResource(Res.string.common_cancel)) { onChoice(ConflictChoice.Cancel) },
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            shape = RoundedCornerShape(10.dp),
            border = cardBorder(),
            modifier = Modifier.fillMaxWidth(),
        ) {
            SelectionContainer {
                Column(
                    Modifier.heightIn(max = 220.dp).verticalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    sections.forEach { (header, folders) ->
                        if (header.isNotEmpty()) Text(header, style = MaterialTheme.typography.titleSmall)
                        folders.forEach { (folder, files) ->
                            Column {
                                Text(folder, style = CodeTextStyle.copy(fontSize = 12.sp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                                files.forEach { Text(it, style = CodeTextStyle.copy(fontSize = 12.sp), modifier = Modifier.padding(start = 16.dp)) }
                            }
                        }
                    }
                }
            }
        }
        Muted(skipHint)
    }
}

/**
 * Asks before something that can't be undone: the app's [ConfirmationDialog], kept under this name so
 * the SmartNav, Settings and Tracks screens call it as before. [details] are listed in a box; a
 * [destructive] action gets a red button. Cancel is always there.
 */
@Composable
internal fun ConfirmDialog(
    title: String,
    body: String,
    confirmLabel: String,
    onResult: (Boolean) -> Unit,
    details: List<String> = emptyList(),
    destructive: Boolean = false,
    icon: ImageVector? = null,
) {
    ConfirmationDialog(title, body, confirmLabel, onResult, details, destructive, icon)
}

/**
 * "Data Transfer in Progress": the [busy] phones (by label) are already transferring data. With
 * [onAddToQueue], the [action] (such as "push", "upload", "clone") can be queued to start once that
 * transfer finishes, or the dialog closed. Without it the dialog only explains, with Close: for
 * updates that mustn't share the phone's link with a transfer.
 */
@Composable
internal fun TransferInProgressDialog(
    busy: List<String>,
    action: String,
    onClose: () -> Unit,
    onAddToQueue: (() -> Unit)? = null,
) {
    // Whole sentences for each case, so translations don't have to be stitched from fragments.
    val message = when {
        busy.size == 1 && onAddToQueue != null -> stringResource(Res.string.busy_one_queue, busy.single(), action)
        busy.size == 1 -> stringResource(Res.string.busy_one_wait, busy.single(), action)
        onAddToQueue != null -> stringResource(Res.string.busy_many_queue, action)
        else -> stringResource(Res.string.busy_many_wait, action)
    }
    HHDialog(
        kind = DialogKind.Warning,
        title = stringResource(Res.string.busy_title),
        message = message,
        details = if (busy.size > 1) busy else emptyList(),
        primary = onAddToQueue?.let { DialogAction(stringResource(Res.string.busy_add_to_queue), icon = Icons.Outlined.AddToQueue, onClick = it) }
            ?: DialogAction(stringResource(Res.string.common_close), onClick = onClose),
        dismiss = if (onAddToQueue != null) DialogAction(stringResource(Res.string.common_close), onClick = onClose) else null,
        onDismissRequest = onClose,
        dismissOnClickOutside = false,
    )
}

// ---- The staging folder: one quiet line under a page heading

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
