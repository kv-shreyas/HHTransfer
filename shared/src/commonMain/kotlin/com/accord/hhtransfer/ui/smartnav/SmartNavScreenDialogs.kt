package com.accord.hhtransfer.ui.smartnav

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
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
import com.accord.hhtransfer.presentation.common.asString
import com.accord.hhtransfer.presentation.smartnav.SmartNavConfirmation
import com.accord.hhtransfer.presentation.smartnav.SmartNavUiState
import com.accord.hhtransfer.presentation.smartnav.SmartNavViewModel
import com.accord.hhtransfer.presentation.smartnav.TaskState
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.common_dismiss
import com.accord.hhtransfer.resources.count_file
import com.accord.hhtransfer.resources.count_transfer
import com.accord.hhtransfer.resources.settings_base_exists_title
import com.accord.hhtransfer.resources.settings_keep_existing
import com.accord.hhtransfer.resources.settings_keep_existing_hint
import com.accord.hhtransfer.resources.smartnav_files_already_on_device
import com.accord.hhtransfer.resources.smartnav_same_name_intro
import com.accord.hhtransfer.resources.smartnav_skip_existing
import com.accord.hhtransfer.resources.smartnav_skip_existing_hint
import com.accord.hhtransfer.resources.smartnav_transfers_finished
import com.accord.hhtransfer.resources.smartnav_transfers_not_finished
import com.accord.hhtransfer.resources.smartnav_view_in_transfers
import com.accord.hhtransfer.resources.smartnav_workspace
import com.accord.hhtransfer.resources.smartnav_workspace_has_files
import com.accord.hhtransfer.ui.components.TooltipIconButton
import com.accord.hhtransfer.ui.components.dialog.AppDialog
import com.accord.hhtransfer.ui.components.dialog.AppDialogHost
import com.accord.hhtransfer.ui.components.dialog.DialogAction
import com.accord.hhtransfer.ui.smartnav.common.ConflictDialog
import com.accord.hhtransfer.ui.smartnav.common.TransferInProgressDialog
import com.accord.hhtransfer.ui.smartnav.common.countOf
import com.accord.hhtransfer.ui.smartnav.common.displayPath
import com.accord.hhtransfer.ui.smartnav.common.doneTitle
import com.accord.hhtransfer.ui.smartnav.common.failedTitle
import com.accord.hhtransfer.ui.smartnav.navigation.color
import com.accord.hhtransfer.ui.theme.HHTheme
import org.jetbrains.compose.resources.getPluralString
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource

/**
 * When a job started this session finishes, says so in a dialog: Completed when every transfer
 * worked, Failure when some didn't, with a way to Transfers either way. Only a change from running
 * opens one, so finished jobs don't pop up again when the screen is opened later.
 */
@Composable
internal fun TaskResultDialogs(state: SmartNavUiState, onOpenTransfers: () -> Unit) {
    var dialog by remember { mutableStateOf<AppDialog?>(null) }
    var previous by remember { mutableStateOf(state.tasks) }
    LaunchedEffect(state.tasks) {
        val viewTransfers = DialogAction(getString(Res.string.smartnav_view_in_transfers)) {
            dialog = null
            onOpenTransfers()
        }
        state.tasks.forEach { (task, now) ->
            val before = previous[task] as? TaskState.Running ?: return@forEach
            when (now) {
                is TaskState.Done -> dialog = AppDialog.Completed(getString(task.doneTitle), getString(Res.string.smartnav_transfers_finished, getPluralString(Res.plurals.count_transfer, before.total, before.total)), action = viewTransfers)
                is TaskState.Failed -> dialog = AppDialog.Failure(
                    getString(task.failedTitle),
                    getString(Res.string.smartnav_transfers_not_finished, now.failed, getPluralString(Res.plurals.count_transfer, now.total, now.total)),
                    action = viewTransfers,
                )
                else -> Unit
            }
        }
        previous = state.tasks
    }
    AppDialogHost(dialog) { dialog = null }
}

@Composable
internal fun Message(text: String, onDismiss: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().background(HHTheme.colors.success.container, MaterialTheme.shapes.small).padding(start = 14.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text, style = MaterialTheme.typography.bodyMedium, color = HHTheme.colors.success.content, modifier = Modifier.weight(1f).padding(vertical = 10.dp))
        TooltipIconButton(Icons.Outlined.Close, stringResource(Res.string.common_dismiss), onDismiss, tint = HHTheme.colors.success.content)
    }
}

@Composable
internal fun Confirmation(confirmation: SmartNavConfirmation, viewModel: SmartNavViewModel) {
    when (confirmation) {
        is SmartNavConfirmation.ReplaceDeviceFiles -> ConflictDialog(
            title = stringResource(Res.string.smartnav_files_already_on_device, countOf(Res.plurals.count_file, confirmation.count)),
            intro = stringResource(Res.string.smartnav_same_name_intro, confirmation.summary.asString()),
            sections = confirmation.conflicts.mapValues { (_, folders) -> folders.mapKeys { displayPath(it.key) } }
                .let { if (it.size == 1) mapOf("" to it.values.single()) else it },
            count = confirmation.count,
            skipLabel = stringResource(Res.string.smartnav_skip_existing),
            skipHint = stringResource(Res.string.smartnav_skip_existing_hint),
            onChoice = viewModel::resolveDeviceConflict,
        )
        is SmartNavConfirmation.TransferInProgress -> TransferInProgressDialog(
            busy = confirmation.busy,
            action = stringResource(confirmation.action),
            onClose = { viewModel.resolveTransferInProgress(addToQueue = false) },
            onAddToQueue = { viewModel.resolveTransferInProgress(addToQueue = true) },
        )
        is SmartNavConfirmation.ReplaceLocalFiles -> ConflictDialog(
            title = stringResource(Res.string.settings_base_exists_title),
            intro = stringResource(Res.string.smartnav_workspace_has_files),
            sections = mapOf("" to mapOf(stringResource(Res.string.smartnav_workspace) to confirmation.existing)),
            count = confirmation.existing.size,
            skipLabel = stringResource(Res.string.settings_keep_existing),
            skipHint = stringResource(Res.string.settings_keep_existing_hint),
            onChoice = viewModel::resolveLocalConflict,
        )
    }
}
