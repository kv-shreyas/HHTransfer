package com.accord.hhtransfer.client.domain.repo

import com.accord.hhtransfer.client.domain.model.deviceinfo.DeviceInfo

/** Reads this handheld's details: SmartNav's version, the OS, the receiver firmware, serial and battery. */
interface DeviceInfoSource {
    suspend fun read(): DeviceInfo
}
