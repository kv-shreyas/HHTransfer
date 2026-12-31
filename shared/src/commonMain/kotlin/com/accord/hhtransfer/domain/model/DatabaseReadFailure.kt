package com.accord.hhtransfer.domain.model

/** Why the staged database couldn't be compared with a device's: the [step] that failed, and its [error]. */
data class DatabaseReadFailure(val step: DatabaseReadStep, val error: Throwable)
