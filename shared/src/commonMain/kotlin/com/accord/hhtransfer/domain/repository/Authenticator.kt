package com.accord.hhtransfer.domain.repository

import com.accord.hhtransfer.domain.model.Session

/** Checks sign-in passwords. The app is offline, so the accounts live on this computer. */
fun interface Authenticator {
    /**
     * The session for the account whose password is [password], or null. There is no username: each
     * role has its own password, so the password alone decides whether this is a User or a Developer.
     * It may be slow (it hashes), so call it off the main thread.
     */
    fun authenticate(password: String): Session?
}
