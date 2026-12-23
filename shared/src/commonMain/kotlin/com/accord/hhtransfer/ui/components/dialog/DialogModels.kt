package com.accord.hhtransfer.ui.components.dialog

import androidx.compose.material.icons.outlined.Info
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * What a dialog is about. It decides the icon, the colour of the badge and the accent strip, and how
 * the primary button looks, so every dialog of one kind looks the same wherever it opens.
 */
enum class DialogKind { Info, Success, Completed, Warning, Confirmation, Destructive, Error, Failure }

/** One button in a dialog's footer. */
class DialogAction(
    val label: String,
    val enabled: Boolean = true,
    val icon: ImageVector? = null,
    val onClick: () -> Unit,
)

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
