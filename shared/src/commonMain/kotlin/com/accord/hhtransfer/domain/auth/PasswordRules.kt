package com.accord.hhtransfer.domain.auth

/** Why a new password was refused. */
sealed interface PasswordProblem {
    data class TooShort(val minLength: Int) : PasswordProblem
    data object Mismatch : PasswordProblem
    data object SameAsCurrent : PasswordProblem
}

/** What a new password must be. Swap the implementation to change the rules; nothing else needs to. */
interface PasswordRules {
    val minLength: Int

    /** The first rule [password] breaks (with [confirmation] as typed the second time), or null. */
    fun check(password: String, confirmation: String): PasswordProblem?
}

class DefaultPasswordRules(override val minLength: Int = 8) : PasswordRules {
    override fun check(password: String, confirmation: String): PasswordProblem? = when {
        password.length < minLength -> PasswordProblem.TooShort(minLength)
        password != confirmation -> PasswordProblem.Mismatch
        else -> null
    }
}
