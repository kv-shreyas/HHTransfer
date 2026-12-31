// Ported verbatim from SmartNav_V3 domain/model/firmwareUpgrade/FirmwareUpgradeStep.kt (package names only changed).
package com.accord.hhtransfer.client.domain.model.firmware

enum class FirmwareUpgradeStep {
    IDLE,
    VALIDATING_FILE,
    INITIALIZING,
    FACTORY_CONNECTING,
    FACTORY_LOADING,
    REQUESTING_UPGRADE,
    ENTERING_SWUG_MODE,
    REQUESTING_CRC,
    SENDING_CRC,
    TRANSFERRING_DATA,
    COMPLETING,
    SUCCESS,
    FAILED
}
