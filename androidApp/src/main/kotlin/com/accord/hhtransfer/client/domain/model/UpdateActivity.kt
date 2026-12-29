package com.accord.hhtransfer.client.domain.model

/** What an "on the Go" update from the host is doing on this device right now, or just did. */
data class UpdateActivity(
    val title: String,
    val detail: String,
    /** 0..100, or null while the step can't be measured (Android installing an app). */
    val percent: Int? = null,
    val state: State = State.Running,
) {
    enum class State { Running, Done, Failed }

    val isFinished: Boolean get() = state != State.Running

    companion object {
        /** How long a finished update stays in the notification shade and on the screen. */
        const val FINISHED_VISIBLE_MS = 8_000L
    }
}
