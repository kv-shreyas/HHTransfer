package com.accord.hhtransfer.client.presentation.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Cancel
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material.icons.outlined.UsbOff
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.accord.hhtransfer.client.domain.model.TransferProgress
import com.accord.hhtransfer.client.presentation.theme.CodeTextStyle
import com.accord.hhtransfer.client.presentation.theme.ConsoleColors
import com.accord.hhtransfer.client.presentation.theme.HHTheme
import com.accord.hhtransfer.client.presentation.ui.components.Card
import com.accord.hhtransfer.client.presentation.ui.components.InfoCallout
import com.accord.hhtransfer.client.presentation.ui.components.Muted
import com.accord.hhtransfer.client.presentation.ui.components.Pill
import com.accord.hhtransfer.client.presentation.ui.components.PrimaryButton
import com.accord.hhtransfer.client.presentation.ui.components.SecondaryButton
import com.accord.hhtransfer.client.presentation.ui.components.Tile
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.accord.hhtransfer.client.R
import com.accord.hhtransfer.client.domain.model.TransferStatus
import com.accord.hhtransfer.client.domain.model.TransferDirection

// ---- Transfer ------------------------------------------------------------------------------------

/**
 * A transfer the host is running, shown in place on the home screen rather than in a dialog, so
 * nothing on the device is blocked while it runs. Once it finishes, Done clears it.
 */
@Composable
internal fun TransferCard(progress: TransferProgress, onDismiss: () -> Unit) {
    val status = progress.status
    val cancelled = status is TransferStatus.Cancelled
    val direction = when (status) {
        is TransferStatus.InProgress -> status.direction
        is TransferStatus.Completed -> status.direction
        else -> null
    }
    val receiving = direction == TransferDirection.Receiving
    val sending = direction == TransferDirection.Sending
    val c = HHTheme.colors

    val tone = when {
        cancelled -> c.danger
        progress.isComplete -> c.success
        else -> c.transferTile
    }
    val icon = when {
        cancelled -> Icons.Outlined.Cancel
        progress.isComplete -> Icons.Outlined.CheckCircle
        sending -> Icons.Outlined.Upload
        else -> Icons.Outlined.Download
    }
    val title = when {
        cancelled -> stringResource(R.string.transfer_cancelled)
        progress.isComplete -> stringResource(if (receiving) R.string.transfer_received else if (sending) R.string.transfer_sent else R.string.transfer_complete)
        else -> stringResource(if (receiving) R.string.transfer_receiving else if (sending) R.string.transfer_sending else R.string.transfer_in_progress)
    }
    val multi = progress.totalFiles > 1

    Card(Modifier.fillMaxWidth().animateContentSize()) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Tile(icon, tone, size = 44.dp)
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(
                    progress.filename.ifEmpty { stringResource(R.string.transfer_preparing) },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(stringResource(R.string.percent, progress.percentage), style = MaterialTheme.typography.titleLarge, color = tone.content)
        }

        LinearProgressIndicator(
            progress = { progress.percentage.coerceIn(0, 100) / 100f },
            modifier = Modifier.fillMaxWidth().height(8.dp),
            color = tone.content,
            trackColor = MaterialTheme.colorScheme.surfaceContainer,
            drawStopIndicator = {},
            gapSize = 0.dp,
        )

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.transfer_amount, progress.transferred, progress.total), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (multi) {
                Pill(
                    if (progress.isComplete) pluralStringResource(R.plurals.transfer_file_count, progress.totalFiles, progress.totalFiles)
                    else stringResource(R.string.transfer_file_index, progress.currentFileIndex, progress.totalFiles),
                    c.neutral,
                )
            }
        }

        Row(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainerLow, RoundedCornerShape(10.dp)).padding(vertical = 10.dp)) {
            Stat(stringResource(R.string.transfer_speed), progress.speed, Modifier.weight(1f))
            Stat(stringResource(R.string.transfer_elapsed), if (multi) progress.batchElapsed.ifEmpty { progress.elapsed } else progress.elapsed, Modifier.weight(1f))
            Stat(stringResource(R.string.transfer_remaining), if (progress.isComplete) stringResource(R.string.value_none) else progress.eta, Modifier.weight(1f))
        }

        // The title and file name already say what is happening; only a failure needs its own line.
        if (status is TransferStatus.Failed) {
            Muted(stringResource(R.string.transfer_failed_detail, status.detail))
        }

        if (multi && progress.queue.isNotEmpty()) TransferQueue(progress)

        if (progress.isComplete) {
            PrimaryButton(stringResource(R.string.action_done), onDismiss, Modifier.fillMaxWidth(), icon = Icons.Outlined.Check)
        } else {
            InfoCallout(stringResource(R.string.transfer_keep_connected), tone = c.warning, icon = Icons.Outlined.UsbOff)
        }
    }
}

@Composable
private fun Stat(label: String, value: String, modifier: Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value.ifEmpty { stringResource(R.string.value_none) }, style = MaterialTheme.typography.titleSmall, maxLines = 1)
    }
}

/** Each file in the batch with whether it is done, in progress or still to come. */
@Composable
private fun TransferQueue(progress: TransferProgress) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val c = HHTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            Modifier.fillMaxWidth().clickable { expanded = !expanded }.padding(vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(stringResource(R.string.transfer_batch_files), style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
            Icon(if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore, contentDescription = stringResource(if (expanded) R.string.transfer_hide_files else R.string.transfer_show_files))
        }
        AnimatedVisibility(expanded) {
            LazyColumn(Modifier.fillMaxWidth().heightIn(max = 180.dp)) {
                itemsIndexed(progress.queue) { i, item ->
                    val index = i + 1
                    val done = progress.isComplete || index < progress.currentFileIndex
                    val current = !progress.isComplete && index == progress.currentFileIndex
                    Row(Modifier.padding(vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            when {
                                done -> Icons.Outlined.CheckCircle
                                current -> Icons.Outlined.Download
                                else -> Icons.Outlined.RadioButtonUnchecked
                            },
                            contentDescription = stringResource(
                                when {
                                    done -> R.string.transfer_item_done
                                    current -> R.string.transfer_item_in_progress
                                    else -> R.string.transfer_item_waiting
                                },
                            ),
                            tint = when {
                                done -> c.success.content
                                current -> MaterialTheme.colorScheme.primary
                                else -> MaterialTheme.colorScheme.outline
                            },
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            item,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (current) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

// ---- Diagnostics ---------------------------------------------------------------------------------

/** The connection log, folded away until it's needed, in the desktop's terminal colours. */
@Composable
internal fun DiagnosticsCard(logLines: List<String>, logFilePath: String, onClear: () -> Unit) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val errors = logLines.count { it.isErrorLine() }
    val toggleDescription = stringResource(if (expanded) R.string.log_hide else R.string.log_show)

    Card(Modifier.fillMaxWidth().animateContentSize(), padding = PaddingValues(0.dp)) {
        Row(
            Modifier.fillMaxWidth().clickable { expanded = !expanded }.padding(horizontal = 18.dp, vertical = 14.dp)
                .semantics { contentDescription = toggleDescription },
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Tile(Icons.Outlined.Terminal, HHTheme.colors.logsTile, size = 40.dp)
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.log_title), style = MaterialTheme.typography.titleMedium)
                Muted(
                    if (logLines.isEmpty()) stringResource(R.string.log_empty_summary)
                    else pluralStringResource(R.plurals.log_line_count, logLines.size, logLines.size),
                )
            }
            if (errors > 0) Pill(pluralStringResource(R.plurals.log_error_count, errors, errors), HHTheme.colors.danger, dot = true)
            Icon(if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        if (expanded) {
            Column(Modifier.padding(start = 18.dp, end = 18.dp, bottom = 18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                val listState = rememberLazyListState()
                LaunchedEffect(logLines.size) {
                    if (logLines.isNotEmpty()) listState.animateScrollToItem(logLines.lastIndex)
                }
                Box(Modifier.fillMaxWidth().height(240.dp).background(ConsoleColors.background, RoundedCornerShape(10.dp)).padding(10.dp)) {
                    if (logLines.isEmpty()) {
                        Text(stringResource(R.string.log_empty), style = CodeTextStyle, color = ConsoleColors.muted)
                    } else {
                        SelectionContainer {
                            LazyColumn(state = listState, modifier = Modifier.fillMaxSize()) {
                                itemsIndexed(logLines) { _, line ->
                                    Text(
                                        line,
                                        style = CodeTextStyle.copy(fontSize = 10.5.sp, lineHeight = 15.sp),
                                        color = when {
                                            line.isErrorLine() -> ConsoleColors.error
                                            line.contains("[WARN]") -> ConsoleColors.warning
                                            line.contains("SUCCESS", ignoreCase = true) -> ConsoleColors.success
                                            else -> ConsoleColors.text
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(stringResource(R.string.log_saved_to), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    InsetBox { Text(logFilePath, style = CodeTextStyle, maxLines = 2, overflow = TextOverflow.Ellipsis) }
                }
                SecondaryButton(
                    stringResource(R.string.log_clear),
                    onClear,
                    enabled = logLines.isNotEmpty(),
                    icon = Icons.Outlined.DeleteOutline,
                    contentColor = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}

private fun String.isErrorLine() = contains("[ERROR]") || contains("failed", ignoreCase = true)
