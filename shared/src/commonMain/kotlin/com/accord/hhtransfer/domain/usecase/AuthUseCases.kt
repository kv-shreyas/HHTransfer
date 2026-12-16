package com.accord.hhtransfer.domain.usecase

import com.accord.hhtransfer.domain.auth.AccessPolicy
import com.accord.hhtransfer.domain.auth.PasswordProblem
import com.accord.hhtransfer.domain.auth.PasswordRules
import com.accord.hhtransfer.domain.auth.SessionManager
import com.accord.hhtransfer.domain.model.Feature
import com.accord.hhtransfer.domain.model.Session
import com.accord.hhtransfer.domain.model.UserRole
import com.accord.hhtransfer.domain.repository.Authenticator
import com.accord.hhtransfer.domain.repository.PasswordVerifier
import com.accord.hhtransfer.domain.repository.PasswordWriter
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Signs in with a password and, when it matches a role, starts that session. */
class SignInUseCase(
    private val authenticator: Authenticator,
    private val sessions: SessionManager,
    private val worker: CoroutineDispatcher = Dispatchers.Default,
) {
    suspend operator fun invoke(password: String): Session? =
        withContext(worker) { authenticator.authenticate(password) }?.also(sessions::start)
}

/** Whose password [UserRole] may set: always its own first, then others' if it has [Feature.ManagePasswords]. */
class PasswordTargetsUseCase(private val policy: AccessPolicy) {
    operator fun invoke(role: UserRole): List<UserRole> =
        if (policy.allows(role, Feature.ManagePasswords)) listOf(role) + UserRole.entries.filter { it != role } else listOf(role)
}

/** A request to set [target]'s password, confirmed with the signed-in account's own [currentPassword]. */
data class PasswordChange(
    val target: UserRole,
    val currentPassword: String,
    val newPassword: String,
    val confirmation: String,
)

sealed interface ChangePasswordResult {
    data object Changed : ChangePasswordResult
    data object NotSignedIn : ChangePasswordResult
    data object NotAllowed : ChangePasswordResult
    data class Invalid(val problem: PasswordProblem) : ChangePasswordResult
    data object WrongCurrentPassword : ChangePasswordResult

    /** Another role has this password; sign-in would no longer tell the two apart. */
    data object InUse : ChangePasswordResult
    data class Failed(val cause: Throwable) : ChangePasswordResult
}

/**
 * Changes a password for the signed-in account: its own, or another role's when [PasswordTargetsUseCase]
 * allows. The account's own current password is always asked, and no two roles may share a password.
 */
class ChangePasswordUseCase(
    private val sessions: SessionManager,
    private val targets: PasswordTargetsUseCase,
    private val rules: PasswordRules,
    private val verifier: PasswordVerifier,
    private val writer: PasswordWriter,
    private val worker: CoroutineDispatcher = Dispatchers.Default,
) {
    suspend operator fun invoke(change: PasswordChange): ChangePasswordResult {
        val me = sessions.session.value?.role ?: return ChangePasswordResult.NotSignedIn
        if (change.target !in targets(me)) return ChangePasswordResult.NotAllowed
        rules.check(change.newPassword, change.confirmation)?.let { return ChangePasswordResult.Invalid(it) }
        if (change.target == me && change.newPassword == change.currentPassword) {
            return ChangePasswordResult.Invalid(PasswordProblem.SameAsCurrent)
        }
        return withContext(worker) {
            when {
                !verifier.matches(me, change.currentPassword) -> ChangePasswordResult.WrongCurrentPassword
                UserRole.entries.any { it != change.target && verifier.matches(it, change.newPassword) } -> ChangePasswordResult.InUse
                else -> runCatching { writer.write(change.target, change.newPassword) }
                    .fold(onSuccess = { ChangePasswordResult.Changed }, onFailure = { ChangePasswordResult.Failed(it) })
            }
        }
    }
}
