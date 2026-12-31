package com.accord.hhtransfer.presentation.tools

import com.accord.hhtransfer.domain.model.Tool

/** The tools that can be opened today; the rest show on the page as coming. */
val Tool.isAvailable: Boolean
    get() = this == Tool.Logs || this == Tool.Screenshot || this == Tool.ScreenMirror || this == Tool.BatteryReport || this == Tool.AntennaInfo || this == Tool.Others || this == Tool.Bist || this == Tool.Verification
