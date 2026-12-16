package com.accord.hhtransfer.domain.auth

import com.accord.hhtransfer.domain.model.Session
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Who is signed in, for the whole app. Sign-in starts a session; signing out ends it. */
interface SessionManager {
    /** The signed-in account, or null while nobody is signed in. */
    val session: StateFlow<Session?>

    fun start(session: Session)

    fun end()
}

/** Keeps the session in memory only: every run of the app starts signed out. */
class InMemorySessionManager : SessionManager {
    private val _session = MutableStateFlow<Session?>(null)
    override val session: StateFlow<Session?> = _session.asStateFlow()

    override fun start(session: Session) {
        _session.value = session
    }

    override fun end() {
        _session.value = null
    }
}
