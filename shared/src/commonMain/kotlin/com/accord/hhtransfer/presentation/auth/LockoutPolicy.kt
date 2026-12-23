package com.accord.hhtransfer.presentation.auth

/** How many failed password attempts in a row are allowed, and how long the pause after them lasts. */
data class LockoutPolicy(val maxAttempts: Int = 5, val lockSeconds: Int = 30) {
    companion object {
        val Default = LockoutPolicy()
    }
}
