package com.accord.hhtransfer.presentation.common

import androidx.compose.runtime.Composable
import com.accord.hhtransfer.domain.model.HostError
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.error_connection_failed
import com.accord.hhtransfer.resources.error_connection_lost
import com.accord.hhtransfer.resources.error_not_connected
import com.accord.hhtransfer.resources.error_no_database
import com.accord.hhtransfer.resources.error_operation_failed
import com.accord.hhtransfer.resources.error_transfer_cancelled
import com.accord.hhtransfer.resources.error_unexpected
import org.jetbrains.compose.resources.PluralStringResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getPluralString
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * Text a ViewModel hands to the UI without wording it itself: a string resource, a plural, or text that
 * arrived already worded (a file name, the device's own error message). The UI resolves it in its language.
 *
 * Arguments may themselves be [UiText]; they are resolved first.
 */
sealed interface UiText {
    data class Resource(val res: StringResource, val args: List<Any> = emptyList()) : UiText
    data class Plural(val res: PluralStringResource, val count: Int, val args: List<Any> = listOf(count)) : UiText
    /** Text that is shown as it is. */
    data class Raw(val value: String) : UiText
    /** Pieces shown as one line, e.g. a summary followed by a note. */
    data class Joined(val parts: List<UiText>, val separator: String = " ") : UiText
}

fun uiText(res: StringResource, vararg args: Any): UiText = UiText.Resource(res, args.toList())

/** A plural whose only argument is the count itself. */
fun uiPlural(res: PluralStringResource, count: Int): UiText = UiText.Plural(res, count)

fun uiPlural(res: PluralStringResource, count: Int, vararg args: Any): UiText = UiText.Plural(res, count, args.toList())

fun String.asUiText(): UiText = UiText.Raw(this)

operator fun UiText.plus(other: UiText): UiText = UiText.Joined(listOf(this, other))

@Composable
fun UiText.asString(): String = when (this) {
    is UiText.Resource -> stringResource(res, *args.map { if (it is UiText) it.asString() else it }.toTypedArray())
    is UiText.Plural -> pluralStringResource(res, count, *args.map { if (it is UiText) it.asString() else it }.toTypedArray())
    is UiText.Raw -> value
    is UiText.Joined -> parts.map { it.asString() }.filter { it.isNotEmpty() }.joinToString(separator)
}

/** [asString] outside composition, for dialogs and effects. */
suspend fun UiText.resolve(): String = when (this) {
    is UiText.Resource -> getString(res, *args.map { if (it is UiText) it.resolve() else it }.toTypedArray())
    is UiText.Plural -> getPluralString(res, count, *args.map { if (it is UiText) it.resolve() else it }.toTypedArray())
    is UiText.Raw -> value
    is UiText.Joined -> parts.map { it.resolve() }.filter { it.isNotEmpty() }.joinToString(separator)
}

/**
 * How [this] error reads to the user. The host's own failures are worded here; any other error shows its
 * message, or [fallback] when it has none.
 */
fun Throwable.toUiText(fallback: StringResource = Res.string.error_unexpected): UiText = toUiText(uiText(fallback))

/** Like [toUiText], with a [fallback] that can name what failed (a file, a folder). */
fun Throwable.toUiText(fallback: UiText): UiText = when (this) {
    is HostError.ConnectionFailed -> uiText(Res.string.error_connection_failed)
    is HostError.NotConnected -> uiText(Res.string.error_not_connected)
    is HostError.ConnectionLost -> uiText(Res.string.error_connection_lost)
    is HostError.TransferCancelled -> uiText(Res.string.error_transfer_cancelled)
    is HostError.OperationFailed -> uiText(Res.string.error_operation_failed, operation)
    is HostError.Invalid -> problem.toUiText()
    is HostError.NoDatabase -> uiText(Res.string.error_no_database, path)
    is HostError.InvalidInput -> detail.asUiText()
    is HostError.Unexpected -> cause?.message?.asUiText() ?: fallback
    else -> message?.takeIf { it.isNotBlank() }?.asUiText() ?: fallback
}

/** Like [toUiText] for an error that may be absent. */
fun Throwable?.toUiTextOrNull(fallback: StringResource = Res.string.error_unexpected): UiText? = this?.toUiText(fallback)
