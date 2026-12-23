package com.accord.hhtransfer.presentation.connection

import com.accord.hhtransfer.domain.model.UsbDevice

/**
 * [selectedDeviceId] is the device that Files and Commands work on. Any number of other devices
 * can be connected at the same time, for transfers and SmartNav.
 */
data class ConnectionUiState(
    val devices: List<UsbDevice> = emptyList(),
    val selectedDeviceId: String? = null,
) {
    val connectedDevices: List<UsbDevice> get() = devices.filter { it.isConnected }

    /** The selected device, when it is connected. */
    val activeDevice: UsbDevice? get() = devices.firstOrNull { it.id == selectedDeviceId && it.isConnected }
}
