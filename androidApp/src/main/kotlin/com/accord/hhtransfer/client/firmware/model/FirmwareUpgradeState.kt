// Ported verbatim from SmartNav_V3 domain/model/firmwareUpgrade/FirmwareUpgradeState.kt (package names only changed).
package com.accord.hhtransfer.client.firmware.model

import androidx.compose.runtime.Stable

@Stable
data class FirmwareUpgradeState(
    val isInProgress: Boolean = false,
    val progress: Int = 0,
    val firmwareProgress: Int? = null,
    val currentStep: FirmwareUpgradeStep = FirmwareUpgradeStep.IDLE,
    val error: String? = null
)
