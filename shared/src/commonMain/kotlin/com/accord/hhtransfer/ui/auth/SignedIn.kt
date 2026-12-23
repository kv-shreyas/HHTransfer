package com.accord.hhtransfer.ui.auth

import com.accord.hhtransfer.domain.auth.AccessPolicy
import com.accord.hhtransfer.domain.model.Feature
import com.accord.hhtransfer.domain.model.Session

/** The signed-in account, what it may use, and how to sign out, for every screen inside the app. */
class SignedIn(val session: Session, private val policy: AccessPolicy, val signOut: () -> Unit) {
    fun canUse(feature: Feature): Boolean = policy.allows(session.role, feature)
}
