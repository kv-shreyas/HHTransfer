package com.accord.hhtransfer.client.domain.model.controls

/** The desktop asking to turn [control] on or off. */
data class DeviceControlChange(val control: DeviceControl, val enabled: Boolean)
