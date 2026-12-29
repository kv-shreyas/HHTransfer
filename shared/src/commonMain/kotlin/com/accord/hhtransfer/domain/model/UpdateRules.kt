package com.accord.hhtransfer.domain.model

/**
 * What a handheld checks for itself before an "on the Go" update, so the page can say beforehand
 * which devices will refuse: the receiver firmware and the OS need the battery at [MIN_BATTERY_PERCENT],
 * and the OS needs [MIN_FREE_BYTES_FOR_OS] free for its spare slot.
 */
object UpdateRules {
    const val MIN_BATTERY_PERCENT = 10
    const val MIN_FREE_BYTES_FOR_OS = 5L * 1024 * 1024 * 1024

    /** Null [percent] means not read yet: the device checks it anyway. */
    fun hasBatteryFor(percent: Int?): Boolean = percent == null || percent >= MIN_BATTERY_PERCENT
}
