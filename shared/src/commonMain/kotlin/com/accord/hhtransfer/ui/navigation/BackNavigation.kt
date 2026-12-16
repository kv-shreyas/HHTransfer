package com.accord.hhtransfer.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerButton
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput

/**
 * Whether the page being composed is the one on screen. The app keeps every page it has opened
 * (so each comes back as it was left) and only the chosen one is shown; the others are told here,
 * so they can stay quiet: no dialogs over another page, no Back handling, and nothing refreshed
 * until they are shown again.
 */
val LocalPageActive = compositionLocalOf { true }

/** Where [BackHandler]s register. Provided once, by the app, for every screen inside it. */
val LocalBackDispatcher = staticCompositionLocalOf<BackDispatcher?> { null }

/**
 * Takes Back (Alt+Left, or the mouse's Back button) to the innermost thing that can go back.
 *
 * Each [BackHandler] gets a number as it first enters the composition. A screen is composed before
 * what it contains, so what is nested deeper has the higher number, and the highest enabled one
 * answers first. A closed editor or an open sub-page goes back before the page does, and the page
 * before the app's list of visited pages.
 */
class BackDispatcher {
    internal class Handler(val order: Int) {
        var enabled = false
        var onBack: () -> Unit = {}
    }

    private val handlers = mutableListOf<Handler>()
    private var created = 0

    internal fun newHandler() = Handler(created++)

    internal fun add(handler: Handler) {
        handlers += handler
    }

    internal fun remove(handler: Handler) {
        handlers -= handler
    }

    /** Runs the innermost enabled handler. False when none is enabled, so Back had nowhere to go. */
    fun dispatch(): Boolean {
        val handler = handlers.filter { it.enabled }.maxByOrNull { it.order } ?: return false
        handler.onBack()
        return true
    }
}

/**
 * Handles Back while [enabled] (and while the page it is on is the one shown): runs [onBack] instead of
 * passing Back on to whatever is further out. Put it next to the state it undoes, e.g.
 * `BackHandler(editor != null) { closeEditor() }`.
 */
@Composable
fun BackHandler(enabled: Boolean = true, onBack: () -> Unit) {
    val dispatcher = LocalBackDispatcher.current ?: return
    val pageActive = LocalPageActive.current
    val handler = remember(dispatcher) { dispatcher.newHandler() }
    SideEffect {
        handler.enabled = enabled && pageActive
        handler.onBack = onBack
    }
    DisposableEffect(dispatcher, handler) {
        dispatcher.add(handler)
        onDispose { dispatcher.remove(handler) }
    }
}

/**
 * Sends Alt+Left and the mouse's Back button to [dispatcher]. They are only used up when something
 * went back, so at the very start they do nothing, as in a browser.
 */
@OptIn(ExperimentalComposeUiApi::class)
fun Modifier.handleBackInput(dispatcher: BackDispatcher): Modifier = this
    .onPreviewKeyEvent { event ->
        event.type == KeyEventType.KeyDown && event.isAltPressed && event.key == Key.DirectionLeft && dispatcher.dispatch()
    }
    .pointerInput(dispatcher) {
        awaitPointerEventScope {
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                if (event.type == PointerEventType.Press && event.button == PointerButton.Back && dispatcher.dispatch()) {
                    event.changes.forEach { it.consume() }
                }
            }
        }
    }
