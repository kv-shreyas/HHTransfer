package com.accord.hhtransfer.presentation.auth

import com.accord.hhtransfer.presentation.common.UiText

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
