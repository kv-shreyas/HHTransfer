package com.accord.hhtransfer.presentation.navigation

import com.accord.hhtransfer.domain.model.DeviceNavigation
import com.accord.hhtransfer.presentation.common.UiText

/** A device's waypoints as the Waypoints page has read them, to view and to compare with this computer's. */
sealed interface DeviceCopy {
    data object Reading : DeviceCopy
    data class Read(val navigation: DeviceNavigation, val atEpochMs: Long) : DeviceCopy
    data class Failed(val reason: UiText) : DeviceCopy
}
