package com.accord.hhtransfer.client.data.firmware.engine

import javax.inject.Inject

/**
 * SmartNav_V3's FirmwareUpgradeManager disables the power button for the upgrade. In SmartNav both
 * use cases are commented out and do nothing (CommandUseCases.kt), so they do nothing here too.
 */
class DisablePowerButtonUseCase @Inject constructor() {
    suspend operator fun invoke() = Unit
}

class EnablePowerButtonUseCase @Inject constructor() {
    suspend operator fun invoke(delay: Long = 0L) = Unit
}
