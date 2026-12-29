package com.accord.hhtransfer.domain.model

/** How often a live tool (Battery report, Antenna info) asks each watched device again. */
enum class RefreshRate(val intervalMs: Long) {
    OneSecond(1_000),
    TwoSeconds(2_000),
    FiveSeconds(5_000),
    TenSeconds(10_000),
    ThirtySeconds(30_000),
    ;

    val seconds: Int get() = (intervalMs / 1_000).toInt()

    companion object {
        val DEFAULT = OneSecond
    }
}
