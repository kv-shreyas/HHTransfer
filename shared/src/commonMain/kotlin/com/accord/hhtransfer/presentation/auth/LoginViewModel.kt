package com.accord.hhtransfer.presentation.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.accord.hhtransfer.domain.usecase.SignInUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import com.accord.hhtransfer.presentation.common.UiText
import com.accord.hhtransfer.presentation.common.uiText
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.auth_wrong_password

data class LoginUiState(
    val password: String = "",
    val passwordVisible: Boolean = false,
    val isSigningIn: Boolean = false,
    val error: UiText? = null,
    /** Seconds left before another attempt is allowed, after too many wrong ones; 0 when not locked. */
    val lockedSeconds: Int = 0,
) {
    val isLocked: Boolean get() = lockedSeconds > 0
    val canSubmit: Boolean get() = password.isNotEmpty() && !isSigningIn && !isLocked
}

/**
 * The sign-in form's state: one password, which alone decides the role. Signing in is [SignInUseCase]'s
 * job and the pause after repeated failures is [AttemptLimiter]'s; this only shows them.
 */
class LoginViewModel(
    private val signInUseCase: SignInUseCase,
    lockout: LockoutPolicy = LockoutPolicy.Default,
) : ViewModel() {

    private val _state = MutableStateFlow(LoginUiState())
    val state: StateFlow<LoginUiState> = _state.asStateFlow()

    private val limiter = AttemptLimiter(lockout)

    fun setPassword(value: String) = _state.update { it.copy(password = value, error = null) }

    fun togglePasswordVisible() = _state.update { it.copy(passwordVisible = !it.passwordVisible) }

    fun signIn() {
        val form = _state.value
        if (!form.canSubmit) return
        _state.update { it.copy(isSigningIn = true, error = null) }
        viewModelScope.launch {
            if (signInUseCase(form.password) != null) {
                limiter.reset()
                // Never keep the password.
                _state.value = LoginUiState()
                return@launch
            }
            _state.update { it.copy(isSigningIn = false, password = "", error = uiText(Res.string.auth_wrong_password)) }
            if (limiter.recordFailure()) {
                limiter.waitOut { left ->
                    _state.update { it.copy(lockedSeconds = left, error = if (left > 0) lockedMessage(left) else null) }
                }
            }
        }
    }

    companion object {
    }
}
