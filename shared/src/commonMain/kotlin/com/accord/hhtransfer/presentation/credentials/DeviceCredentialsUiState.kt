package com.accord.hhtransfer.presentation.credentials

import com.accord.hhtransfer.domain.model.DeviceCredentials
import com.accord.hhtransfer.presentation.common.UiText

/** Where reading one device's passwords stands. Not in the map at all: not checked yet. */
sealed interface DeviceCredentialsState {
    data object Checking : DeviceCredentialsState

    data class Read(val credentials: DeviceCredentials) : DeviceCredentialsState

    data class Failed(val reason: UiText) : DeviceCredentialsState
}

/** What each connected device's passwords were found to be, by device id. */
data class DeviceCredentialsUiState(val devices: Map<String, DeviceCredentialsState> = emptyMap())
