package com.accord.hhtransfer.ui.components.dialog

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.outlined.Cancel
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.accord.hhtransfer.ui.navigation.LocalPageActive
import com.accord.hhtransfer.ui.theme.HHTheme
import com.accord.hhtransfer.ui.theme.Tone
import com.accord.hhtransfer.ui.theme.cardBorder
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.common_cancel
import com.accord.hhtransfer.resources.common_close
import com.accord.hhtransfer.resources.common_done
import com.accord.hhtransfer.resources.common_ok
import com.accord.hhtransfer.resources.common_try_again
import org.jetbrains.compose.resources.stringResource

// ---- The base -----------------------------------------------------------------------------------

/**
 * What a dialog is about. It decides the icon, the colour of the badge and the accent strip, and how
 * the primary button looks, so every dialog of one kind looks the same wherever it opens.
 */
enum class DialogKind { Info, Success, Completed, Warning, Confirmation, Destructive, Error, Failure }

/** The kind's default icon. */
val DialogKind.defaultIcon: ImageVector
    get() = when (this) {
        DialogKind.Info -> Icons.Outlined.Info
        DialogKind.Success -> Icons.Outlined.CheckCircle
        DialogKind.Completed -> Icons.Outlined.TaskAlt
        DialogKind.Warning -> Icons.Outlined.WarningAmber
        DialogKind.Confirmation -> Icons.AutoMirrored.Outlined.HelpOutline
        DialogKind.Destructive -> Icons.Outlined.DeleteOutline
        DialogKind.Error -> Icons.Outlined.ErrorOutline
        DialogKind.Failure -> Icons.Outlined.Cancel
    }

/** The kind's colour pair: the badge sits on [Tone.container], the icon and strip use [Tone.content]. */
val DialogKind.tone: Tone
    @Composable get() = when (this) {
        DialogKind.Info, DialogKind.Confirmation -> HHTheme.colors.info
        DialogKind.Success, DialogKind.Completed -> HHTheme.colors.success
        DialogKind.Warning -> HHTheme.colors.warning
        DialogKind.Destructive, DialogKind.Error, DialogKind.Failure -> HHTheme.colors.danger
    }

/** One button in a dialog's footer. */
class DialogAction(
    val label: String,
    val enabled: Boolean = true,
    val icon: ImageVector? = null,
    val onClick: () -> Unit,
)

/**
 * The base every dialog in the app is built on: a rounded card with a strip in the [kind]'s colour
 * along the top, a badge with its icon, the [title] and an optional [message], an optional scrolling
 * box of [details] (file names, devices), an optional [content] slot for anything else (a field, a
 * list), and a tinted footer with up to three buttons: [dismiss] (a quiet text button, usually
 * Cancel), [secondary] (outlined) and [primary] (filled; red for a destructive kind).
 *
 * [onDismissRequest] runs on Escape, and on a click outside unless [dismissOnClickOutside] is false
 * (keep it false while a choice must be made). With [buttonsOnly], neither closes it: only its buttons
 * do, for a result that shouldn't be missed by a stray click.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HHDialog(
    kind: DialogKind,
    title: String,
    onDismissRequest: () -> Unit,
    message: String? = null,
    icon: ImageVector = kind.defaultIcon,
    details: List<String> = emptyList(),
    primary: DialogAction? = null,
    secondary: DialogAction? = null,
    dismiss: DialogAction? = null,
    dismissOnClickOutside: Boolean = true,
    buttonsOnly: Boolean = false,
    maxWidth: Dp = DIALOG_WIDTH,
    content: (@Composable ColumnScope.() -> Unit)? = null,
) {
    // A page that is kept but not shown (see LocalPageActive) doesn't open dialogs over the page that is.
    // Its dialog is still asked for, so it opens when that page is shown again.
    if (!LocalPageActive.current) return
    val tone = kind.tone
    BasicAlertDialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(dismissOnClickOutside = dismissOnClickOutside && !buttonsOnly, dismissOnBackPress = !buttonsOnly),
        modifier = Modifier.widthIn(max = maxWidth),
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            shadowElevation = 12.dp,
            modifier = Modifier.semantics { paneTitle = title },
        ) {
            Column {
                Box(Modifier.fillMaxWidth().height(4.dp).background(tone.content))
                Row(
                    Modifier.padding(start = 24.dp, end = 24.dp, top = 22.dp, bottom = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Box(Modifier.size(44.dp).background(tone.container, CircleShape), contentAlignment = Alignment.Center) {
                        Icon(icon, contentDescription = null, tint = tone.content, modifier = Modifier.size(22.dp))
                    }
                    Column(Modifier.weight(1f).padding(top = 2.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            title,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.semantics { heading() },
                        )
                        message?.let {
                            Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                if (details.isNotEmpty()) DetailsBox(details, Modifier.padding(horizontal = 24.dp))
                content?.let {
                    Column(
                        Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = if (details.isEmpty()) 0.dp else 12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        content = it,
                    )
                }
                if (primary != null || secondary != null || dismiss != null) {
                    Row(
                        Modifier.padding(top = 20.dp).fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surfaceContainerLow)
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        dismiss?.let { DismissButton(it) }
                        secondary?.let { SecondaryDialogButton(it) }
                        primary?.let { PrimaryDialogButton(it, kind) }
                    }
                } else {
                    Spacer(Modifier.height(8.dp))
                }
            }
        }
    }
}

/** The list under the message: one line each, selectable, scrolling past a few lines. */
@Composable
private fun DetailsBox(details: List<String>, modifier: Modifier = Modifier) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(10.dp),
        border = cardBorder(),
        modifier = modifier.fillMaxWidth(),
    ) {
        SelectionContainer {
            Column(
                Modifier.heightIn(max = 200.dp).verticalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                details.forEach { Text(it, style = MaterialTheme.typography.bodyMedium) }
            }
        }
    }
}

@Composable
private fun PrimaryDialogButton(action: DialogAction, kind: DialogKind) {
    Button(
        action.onClick,
        enabled = action.enabled,
        shape = MaterialTheme.shapes.small,
        modifier = Modifier.height(40.dp),
        contentPadding = PaddingValues(horizontal = 18.dp),
        colors = if (kind == DialogKind.Destructive) {
            ButtonDefaults.buttonColors(containerColor = HHTheme.colors.danger.content, contentColor = Color.White)
        } else {
            ButtonDefaults.buttonColors()
        },
    ) {
        ActionLabel(action)
    }
}

@Composable
private fun SecondaryDialogButton(action: DialogAction) {
    OutlinedButton(
        action.onClick,
        enabled = action.enabled,
        shape = MaterialTheme.shapes.small,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.secondary),
        modifier = Modifier.height(40.dp),
        contentPadding = PaddingValues(horizontal = 16.dp),
    ) {
        ActionLabel(action)
    }
}

@Composable
private fun DismissButton(action: DialogAction) {
    TextButton(action.onClick, enabled = action.enabled, shape = MaterialTheme.shapes.small) {
        Text(action.label, color = MaterialTheme.colorScheme.secondary)
    }
}

@Composable
private fun ActionLabel(action: DialogAction) {
    action.icon?.let {
        Icon(it, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(8.dp))
    }
    Text(action.label, fontWeight = FontWeight.SemiBold)
}

private val DIALOG_WIDTH = 480.dp

// ---- Ready-made dialogs -------------------------------------------------------------------------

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
    validate: (String) -> String? = { null },
    icon: ImageVector = DialogKind.Info.defaultIcon,
) {
    var value by remember { mutableStateOf(initialValue) }
    InputDialog(
        title = title, label = label, value = value, onValueChange = { value = it }, confirmLabel = confirmLabel,
        onConfirm = { onConfirm(value) }, onDismiss = onDismiss, error = validate(value).takeIf { value.isNotEmpty() }, icon = icon,
    )
}

// ---- State-driven dialogs -----------------------------------------------------------------------

/**
 * A result dialog as data, for a ViewModel or a screen to hold in its state and [AppDialogHost] to
 * show. Each subclass is one ready-made dialog; [action] is an optional extra button.
 */
sealed class AppDialog {
    abstract val title: String
    abstract val message: String?
    abstract val details: List<String>

    class Success(override val title: String, override val message: String? = null, override val details: List<String> = emptyList(), val action: DialogAction? = null) : AppDialog()
    class Completed(override val title: String, override val message: String? = null, override val details: List<String> = emptyList(), val action: DialogAction? = null) : AppDialog()
    class Failure(override val title: String, override val message: String? = null, override val details: List<String> = emptyList(), val action: DialogAction? = null, val onRetry: (() -> Unit)? = null) : AppDialog()
    class Error(override val title: String, override val message: String? = null, override val details: List<String> = emptyList(), val onRetry: (() -> Unit)? = null) : AppDialog()
    class Warning(override val title: String, override val message: String? = null, override val details: List<String> = emptyList(), val action: DialogAction? = null) : AppDialog()
    class Info(override val title: String, override val message: String? = null, override val details: List<String> = emptyList()) : AppDialog()
}

/** Shows [dialog] when it isn't null; [onDismiss] runs when it is closed in any way. */
@Composable
fun AppDialogHost(dialog: AppDialog?, onDismiss: () -> Unit) {
    when (dialog) {
        null -> Unit
        is AppDialog.Success -> SuccessDialog(dialog.title, dialog.message, onDismiss, dialog.details, action = dialog.action)
        is AppDialog.Completed -> CompletedDialog(dialog.title, dialog.message, onDismiss, dialog.details, action = dialog.action)
        is AppDialog.Failure -> FailureDialog(dialog.title, dialog.message, onDismiss, dialog.details, dialog.action, dialog.onRetry)
        is AppDialog.Error -> ErrorDialog(dialog.title, dialog.message, onDismiss, dialog.details, dialog.onRetry)
        is AppDialog.Warning -> WarningDialog(dialog.title, dialog.message, onDismiss, dialog.details, dialog.action)
        is AppDialog.Info -> InfoDialog(dialog.title, dialog.message, onDismiss, dialog.details)
    }
}
