package com.accord.hhtransfer.domain.auth

import com.accord.hhtransfer.domain.model.Session
import com.accord.hhtransfer.domain.model.UserRole
import com.accord.hhtransfer.domain.repository.Authenticator
import com.accord.hhtransfer.domain.repository.PasswordVerifier

/**
 * Sign-in by password alone: the role whose password it is decides the session. Every role is checked,
 * not just until one matches, so the time taken doesn't tell which role it was. Passwords are kept
 * distinct (see [com.accord.hhtransfer.domain.usecase.ChangePasswordUseCase]); were two ever to match,
 * the one with the least privilege is chosen.
 */
class RoleByPasswordAuthenticator(private val verifier: PasswordVerifier) : Authenticator {
    override fun authenticate(password: String): Session? =
        UserRole.entries.filter { verifier.matches(it, password) }.firstOrNull()?.let(::Session)
}
