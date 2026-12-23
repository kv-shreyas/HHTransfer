package com.accord.hhtransfer.presentation.auth

import com.accord.hhtransfer.domain.model.UserRole
import com.accord.hhtransfer.presentation.common.UiText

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
