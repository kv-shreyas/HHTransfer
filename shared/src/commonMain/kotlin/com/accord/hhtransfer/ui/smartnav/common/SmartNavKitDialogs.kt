package com.accord.hhtransfer.ui.smartnav.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddToQueue
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.accord.hhtransfer.presentation.smartnav.ConflictChoice
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.busy_add_to_queue
import com.accord.hhtransfer.resources.busy_many_queue
import com.accord.hhtransfer.resources.busy_many_wait
import com.accord.hhtransfer.resources.busy_one_queue
import com.accord.hhtransfer.resources.busy_one_wait
import com.accord.hhtransfer.resources.busy_title
import com.accord.hhtransfer.resources.common_cancel
import com.accord.hhtransfer.resources.common_close
import com.accord.hhtransfer.resources.count_file
import com.accord.hhtransfer.resources.smartnav_replace_files
import com.accord.hhtransfer.ui.components.dialog.ConfirmationDialog
import com.accord.hhtransfer.ui.components.dialog.DialogAction
import com.accord.hhtransfer.ui.components.dialog.DialogKind
import com.accord.hhtransfer.ui.components.dialog.HHDialog
import com.accord.hhtransfer.ui.smartnav.navigation.color
import com.accord.hhtransfer.ui.smartnav.navigation.icon
import com.accord.hhtransfer.ui.theme.CodeTextStyle
import com.accord.hhtransfer.ui.theme.cardBorder
import org.jetbrains.compose.resources.stringResource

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
 * "Data Transfer in Progress": the [busy] devices (by label) are already transferring data. With
 * [onAddToQueue], the [action] (such as "push", "upload", "clone") can be queued to start once that
 * transfer finishes, or the dialog closed. Without it the dialog only explains, with Close: for
 * updates that mustn't share the device's link with a transfer.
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
