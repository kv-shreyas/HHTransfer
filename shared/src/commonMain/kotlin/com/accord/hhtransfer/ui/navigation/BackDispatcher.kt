package com.accord.hhtransfer.ui.navigation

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
