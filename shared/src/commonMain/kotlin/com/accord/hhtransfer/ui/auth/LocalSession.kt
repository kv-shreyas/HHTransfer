package com.accord.hhtransfer.ui.auth

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import com.accord.hhtransfer.domain.auth.AccessPolicy
import com.accord.hhtransfer.domain.model.Feature

val LocalSignedIn = staticCompositionLocalOf<SignedIn?> { null }

/**
 * Whether the signed-in account may use [feature]. Gate a screen or control with
 * `if (canUse(Feature.X)) ...`; which roles get which features is set in the AccessPolicy alone.
 */
@Composable
fun canUse(feature: Feature): Boolean = LocalSignedIn.current?.canUse(feature) == true
