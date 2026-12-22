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
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.accord.hhtransfer.ui.navigation.LocalPageActive
import com.accord.hhtransfer.ui.theme.HHTheme
import com.accord.hhtransfer.ui.theme.Tone
import com.accord.hhtransfer.ui.theme.cardBorder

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
