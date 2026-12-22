package com.accord.hhtransfer.presentation.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.accord.hhtransfer.domain.auth.PasswordProblem
import com.accord.hhtransfer.domain.auth.PasswordRules
import com.accord.hhtransfer.domain.auth.SessionManager
import com.accord.hhtransfer.domain.model.UserRole
import com.accord.hhtransfer.domain.usecase.ChangePasswordResult
import com.accord.hhtransfer.domain.usecase.ChangePasswordUseCase
import com.accord.hhtransfer.domain.usecase.PasswordChange
import com.accord.hhtransfer.domain.usecase.PasswordTargetsUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import com.accord.hhtransfer.presentation.common.UiText
import com.accord.hhtransfer.presentation.common.uiText
import com.accord.hhtransfer.presentation.common.toUiText
import com.accord.hhtransfer.presentation.common.labelRes
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.password_changed_yours
import com.accord.hhtransfer.resources.password_changed_role
import com.accord.hhtransfer.resources.password_not_signed_in
import com.accord.hhtransfer.resources.password_not_allowed
import com.accord.hhtransfer.resources.password_wrong_current
import com.accord.hhtransfer.resources.password_in_use
import com.accord.hhtransfer.resources.password_too_short
import com.accord.hhtransfer.resources.password_mismatch
import com.accord.hhtransfer.resources.password_same_as_current
import com.accord.hhtransfer.resources.password_save_failed

data class ChangePasswordUiState(
    /** Who is signed in; null when nobody is. */
    val signedInAs: UserRole? = null,
    /** Whose password the signed-in account may set, its own first. */
    val targets: List<UserRole> = emptyList(),
    /** Whose password is being changed. */
    val target: UserRole? = null,
    /** The signed-in account's own password, asked again before any change. */
    val current: String = "",
    val new: String = "",
    val confirm: String = "",
    val minLength: Int = 0,
    val isSaving: Boolean = false,
    val error: UiText? = null,
    val message: UiText? = null,
    /** Seconds left before another attempt is allowed, after too many failed ones; 0 when not locked. */
    val lockedSeconds: Int = 0,
) {
    val isLocked: Boolean get() = lockedSeconds > 0
    val canSubmit: Boolean
        get() = target != null && current.isNotEmpty() && new.isNotEmpty() && confirm.isNotEmpty() && !isSaving && !isLocked
}

/**
 * The change-password form's state. Who may change whose password, and what a password must be, are the
 * domain's ([PasswordTargetsUseCase], [ChangePasswordUseCase]); this keeps what is typed and shows the outcome.
 */
class ChangePasswordViewModel(
    private val changePassword: ChangePasswordUseCase,
    private val passwordTargets: PasswordTargetsUseCase,
    sessions: SessionManager,
    private val rules: PasswordRules,
    lockout: LockoutPolicy = LockoutPolicy.Default,
) : ViewModel() {

    private val _state = MutableStateFlow(ChangePasswordUiState(minLength = rules.minLength))
    val state: StateFlow<ChangePasswordUiState> = _state.asStateFlow()

    private val limiter = AttemptLimiter(lockout)

    init {
        // A new sign-in, or signing out, starts the form afresh so nothing typed carries over.
        viewModelScope.launch {
            sessions.session.map { it?.role }.distinctUntilChanged().collect { role ->
                limiter.reset()
                val targets = role?.let { passwordTargets(it) }.orEmpty()
                _state.value = ChangePasswordUiState(
                    signedInAs = role,
                    targets = targets,
                    target = targets.firstOrNull(),
                    minLength = rules.minLength,
                )
            }
        }
    }

    fun selectTarget(role: UserRole) {
        if (role in _state.value.targets) _state.update { it.copy(target = role, error = null, message = null) }
    }

    fun setCurrent(value: String) = _state.update { it.copy(current = value, error = null, message = null) }

    fun setNew(value: String) = _state.update { it.copy(new = value, error = null, message = null) }

    fun setConfirm(value: String) = _state.update { it.copy(confirm = value, error = null, message = null) }

    fun dismissMessage() = _state.update { it.copy(message = null) }

    fun save() {
        val form = _state.value
        val target = form.target ?: return
        if (!form.canSubmit) return
        _state.update { it.copy(isSaving = true, error = null, message = null) }
        viewModelScope.launch {
            val result = changePassword(PasswordChange(target, form.current, form.new, form.confirm))
            when (result) {
                ChangePasswordResult.Changed -> {
                    limiter.reset()
                    _state.update {
                        it.copy(current = "", new = "", confirm = "", isSaving = false, message = successMessage(target, it.signedInAs))
                    }
                }
                // Both count against the limit: the second would otherwise let anyone test guesses at another role's password.
                ChangePasswordResult.WrongCurrentPassword, ChangePasswordResult.InUse -> {
                    _state.update { it.copy(isSaving = false, current = "", error = result.message()) }
                    if (limiter.recordFailure()) {
                        limiter.waitOut { left ->
                            _state.update { it.copy(lockedSeconds = left, error = if (left > 0) lockedMessage(left) else null) }
                        }
                    }
                }
                else -> _state.update { it.copy(isSaving = false, error = result.message()) }
            }
        }
    }

    private fun successMessage(target: UserRole, me: UserRole?): UiText =
        if (target == me) uiText(Res.string.password_changed_yours) else uiText(Res.string.password_changed_role, uiText(target.labelRes))
}

private fun ChangePasswordResult.message(): UiText? = when (this) {
    ChangePasswordResult.Changed -> null
    ChangePasswordResult.NotSignedIn -> uiText(Res.string.password_not_signed_in)
    ChangePasswordResult.NotAllowed -> uiText(Res.string.password_not_allowed)
    ChangePasswordResult.WrongCurrentPassword -> uiText(Res.string.password_wrong_current)
    ChangePasswordResult.InUse -> uiText(Res.string.password_in_use)
    is ChangePasswordResult.Invalid -> when (val problem = problem) {
        is PasswordProblem.TooShort -> uiText(Res.string.password_too_short, problem.minLength)
        PasswordProblem.Mismatch -> uiText(Res.string.password_mismatch)
        PasswordProblem.SameAsCurrent -> uiText(Res.string.password_same_as_current)
    }
    is ChangePasswordResult.Failed -> cause.toUiText(Res.string.password_save_failed)
}
