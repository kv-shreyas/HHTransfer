package com.accord.hhtransfer.client.domain.usecase

import com.accord.hhtransfer.client.domain.repo.AppScreen
import com.accord.hhtransfer.client.domain.model.controls.DeviceControl
import com.accord.hhtransfer.client.domain.model.controls.DeviceControlChange
import com.accord.hhtransfer.client.domain.model.controls.DeviceControls
import com.accord.hhtransfer.client.domain.repo.DeviceSwitch
import com.accord.hhtransfer.client.domain.repo.KioskSwitch
import com.accord.hhtransfer.client.domain.repo.UsbDebuggingSwitch
import javax.inject.Inject

/** Opens or closes the transfer app's screen, as the desktop asked; false when it couldn't. The USB link stays. */
class SetAppScreenUseCase @Inject constructor(private val screen: AppScreen) {
    operator fun invoke(open: Boolean): Boolean = if (open) screen.bringToFront() else screen.close()
}

/** Whether kiosk mode and USB debugging are on. */
class GetDeviceControlsUseCase @Inject constructor(
    private val kiosk: KioskSwitch,
    private val usbDebugging: UsbDebuggingSwitch,
) {
    operator fun invoke() = DeviceControls(kiosk.isEnabled(), usbDebugging.isEnabled())
}

/** Turns one control on or off, as the desktop asked; false when the device refused. */
class SetDeviceControlUseCase @Inject constructor(
    private val kiosk: KioskSwitch,
    private val usbDebugging: UsbDebuggingSwitch,
) {
    operator fun invoke(change: DeviceControlChange): Boolean = switchFor(change.control).setEnabled(change.enabled)

    private fun switchFor(control: DeviceControl): DeviceSwitch = when (control) {
        DeviceControl.Kiosk -> kiosk
        DeviceControl.UsbDebugging -> usbDebugging
    }
}
