package com.accord.hhtransfer.presentation.tools

import com.accord.hhtransfer.domain.model.DeviceControl

/** A control being switched on one device, until it answers. */
data class PendingControl(val deviceId: String, val control: DeviceControl)
