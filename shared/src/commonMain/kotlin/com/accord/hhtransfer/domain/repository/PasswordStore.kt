package com.accord.hhtransfer.domain.repository

import com.accord.hhtransfer.domain.model.UserRole

/** Checks a role's password. May be slow (it hashes): call it off the main thread. */
fun interface PasswordVerifier {
    /** Whether [password] is [role]'s password now. Takes as long whether or not it matches. */
    fun matches(role: UserRole, password: String): Boolean
}

/**
 * Stores a role's password, replacing any earlier or built-in one. It keeps no rules of its own: what a
 * password must be is checked before it gets here. Throws if the password can't be stored.
 */
fun interface PasswordWriter {
    fun write(role: UserRole, password: String)
}
