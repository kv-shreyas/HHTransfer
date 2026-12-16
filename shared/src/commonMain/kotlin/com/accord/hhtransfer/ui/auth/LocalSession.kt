package com.accord.hhtransfer.ui.auth

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import com.accord.hhtransfer.domain.auth.AccessPolicy
import com.accord.hhtransfer.domain.model.Feature
import com.accord.hhtransfer.domain.model.Session

/** The signed-in account, what it may use, and how to sign out, for every screen inside the app. */
class SignedIn(val session: Session, private val policy: AccessPolicy, val signOut: () -> Unit) {
    fun canUse(feature: Feature): Boolean = policy.allows(session.role, feature)
}

val LocalSignedIn = staticCompositionLocalOf<SignedIn?> { null }

/**
 * Whether the signed-in account may use [feature]. Gate a screen or control with
 * `if (canUse(Feature.X)) ...`; which roles get which features is set in the AccessPolicy alone.
 */
@Composable
fun canUse(feature: Feature): Boolean = LocalSignedIn.current?.canUse(feature) == true
