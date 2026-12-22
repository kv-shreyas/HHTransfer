package com.accord.hhtransfer.ui.components.dialog

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Cancel
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.common_cancel
import com.accord.hhtransfer.resources.common_close
import com.accord.hhtransfer.resources.common_done
import com.accord.hhtransfer.resources.common_ok
import com.accord.hhtransfer.resources.common_try_again
import org.jetbrains.compose.resources.stringResource
import com.accord.hhtransfer.presentation.common.UiText
import com.accord.hhtransfer.presentation.common.asString

/**
 * Asks before doing something. [onResult] gets true for the confirm button, false for Cancel, Escape
 * or a click outside. A [destructive] action gets a red button and a delete icon.
 */
@Composable
fun ConfirmationDialog(
    title: String,
    message: String?,
    confirmLabel: String,
    onResult: (Boolean) -> Unit,
    details: List<String> = emptyList(),
    destructive: Boolean = false,
    icon: ImageVector? = null,
    cancelLabel: String = stringResource(Res.string.common_cancel),
) {
    val kind = if (destructive) DialogKind.Destructive else DialogKind.Confirmation
    HHDialog(
        kind = kind,
        title = title,
        message = message,
        icon = icon ?: kind.defaultIcon,
        details = details,
        onDismissRequest = { onResult(false) },
        primary = DialogAction(confirmLabel) { onResult(true) },
        dismiss = DialogAction(cancelLabel) { onResult(false) },
    )
}

/** Something worked. One Done button, and an optional [action] such as "View in Transfers". */
@Composable
fun SuccessDialog(
    title: String,
    message: String?,
    onDismiss: () -> Unit,
    details: List<String> = emptyList(),
    doneLabel: String = stringResource(Res.string.common_done),
    action: DialogAction? = null,
    /** Closed only by its buttons: not by a click outside it, nor Escape. */
    buttonsOnly: Boolean = false,
) {
    HHDialog(
        kind = DialogKind.Success, title = title, message = message, details = details, onDismissRequest = onDismiss,
        primary = DialogAction(doneLabel, onClick = onDismiss), secondary = action, buttonsOnly = buttonsOnly,
    )
}

/** A longer job finished: like [SuccessDialog], with the "task done" icon. */
@Composable
fun CompletedDialog(
    title: String,
    message: String?,
    onDismiss: () -> Unit,
    details: List<String> = emptyList(),
    doneLabel: String = stringResource(Res.string.common_done),
    action: DialogAction? = null,
) {
    HHDialog(
        kind = DialogKind.Completed, title = title, message = message, details = details, onDismissRequest = onDismiss,
        primary = DialogAction(doneLabel, onClick = onDismiss), secondary = action,
    )
}

/**
 * A job ran but some of it didn't work: what failed in [details], Close, and an optional [action]
 * (for example "View in Transfers") and [onRetry].
 */
@Composable
fun FailureDialog(
    title: String,
    message: String?,
    onDismiss: () -> Unit,
    details: List<String> = emptyList(),
    action: DialogAction? = null,
    onRetry: (() -> Unit)? = null,
) {
    HHDialog(
        kind = DialogKind.Failure, title = title, message = message, details = details, onDismissRequest = onDismiss,
        primary = onRetry?.let { DialogAction(stringResource(Res.string.common_try_again), icon = Icons.Outlined.Refresh, onClick = it) } ?: action ?: DialogAction(stringResource(Res.string.common_close), onClick = onDismiss),
        secondary = if (onRetry != null) action else null,
        dismiss = if (onRetry != null || action != null) DialogAction(stringResource(Res.string.common_close), onClick = onDismiss) else null,
    )
}

/** Something went wrong and nothing was done. OK, and Try again when [onRetry] is given. */
@Composable
fun ErrorDialog(
    title: String,
    message: String?,
    onDismiss: () -> Unit,
    details: List<String> = emptyList(),
    onRetry: (() -> Unit)? = null,
    /** Closed only by its buttons: not by a click outside it, nor Escape. */
    buttonsOnly: Boolean = false,
) {
    HHDialog(
        kind = DialogKind.Error, title = title, message = message, details = details, onDismissRequest = onDismiss, buttonsOnly = buttonsOnly,
        primary = onRetry?.let { DialogAction(stringResource(Res.string.common_try_again), icon = Icons.Outlined.Refresh, onClick = it) } ?: DialogAction(stringResource(Res.string.common_ok), onClick = onDismiss),
        dismiss = if (onRetry != null) DialogAction(stringResource(Res.string.common_close), onClick = onDismiss) else null,
    )
}

/** Worth knowing before going on. OK, or an [action] with Cancel beside it. */
@Composable
fun WarningDialog(
    title: String,
    message: String?,
    onDismiss: () -> Unit,
    details: List<String> = emptyList(),
    action: DialogAction? = null,
) {
    HHDialog(
        kind = DialogKind.Warning, title = title, message = message, details = details, onDismissRequest = onDismiss,
        primary = action ?: DialogAction(stringResource(Res.string.common_ok), onClick = onDismiss),
        dismiss = if (action != null) DialogAction(stringResource(Res.string.common_cancel), onClick = onDismiss) else null,
    )
}

/** Plain information with an OK button. */
@Composable
fun InfoDialog(title: String, message: String?, onDismiss: () -> Unit, details: List<String> = emptyList()) {
    HHDialog(
        kind = DialogKind.Info, title = title, message = message, details = details, onDismissRequest = onDismiss,
        primary = DialogAction(stringResource(Res.string.common_ok), onClick = onDismiss),
    )
}

/**
 * Asks for one line of text, such as a file name. The field takes focus with its text selected;
 * Enter confirms when [error] is null. Controlled: the caller holds [value] and gets every change.
 */
@Composable
fun InputDialog(
    title: String,
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    error: String? = null,
    icon: ImageVector = DialogKind.Info.defaultIcon,
) {
    // Select the starting text once, so typing replaces it; after that the caret follows the text.
    var field by remember { mutableStateOf(TextFieldValue(value, TextRange(0, value.length))) }
    if (field.text != value) field = field.copy(text = value, selection = TextRange(value.length))
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    val canConfirm = value.isNotBlank() && error == null
    HHDialog(
        kind = DialogKind.Info,
        title = title,
        icon = icon,
        onDismissRequest = onDismiss,
        dismissOnClickOutside = false,
        primary = DialogAction(confirmLabel, enabled = canConfirm, onClick = onConfirm),
        dismiss = DialogAction(stringResource(Res.string.common_cancel), onClick = onDismiss),
    ) {
        OutlinedTextField(
            value = field,
            onValueChange = {
                field = it
                onValueChange(it.text)
            },
            label = { Text(label) },
            singleLine = true,
            isError = error != null,
            supportingText = error?.let { { Text(it) } },
            shape = MaterialTheme.shapes.small,
            modifier = Modifier.fillMaxWidth().focusRequester(focus).onPreviewKeyEvent { event ->
                val enter = event.type == KeyEventType.KeyDown && (event.key == Key.Enter || event.key == Key.NumPadEnter)
                if (enter && canConfirm) onConfirm()
                enter
            },
        )
    }
}

/** [InputDialog] that keeps its own text, for callers that only need the final value. */
@Composable
fun InputDialog(
    title: String,
    label: String,
    initialValue: String,
    confirmLabel: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
    validate: (String) -> UiText? = { null },
    icon: ImageVector = DialogKind.Info.defaultIcon,
) {
    var value by remember { mutableStateOf(initialValue) }
    InputDialog(
        title = title, label = label, value = value, onValueChange = { value = it }, confirmLabel = confirmLabel,
        onConfirm = { onConfirm(value) }, onDismiss = onDismiss, error = validate(value)?.asString().takeIf { value.isNotEmpty() }, icon = icon,
    )
}

// ---- State-driven dialogs -----------------------------------------------------------------------
