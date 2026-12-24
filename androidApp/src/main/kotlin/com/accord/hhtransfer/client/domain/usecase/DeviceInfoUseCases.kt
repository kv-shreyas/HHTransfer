package com.accord.hhtransfer.client.domain.usecase

import com.accord.hhtransfer.client.domain.model.deviceinfo.PhoneDeviceInfo
import com.accord.hhtransfer.client.domain.repo.DeviceInfoSource
import javax.inject.Inject

/** This handheld's details for the host's Device info: SmartNav's version, OS, firmware, serial and battery. */
class GetDeviceInfoUseCase @Inject constructor(private val source: DeviceInfoSource) {
    suspend operator fun invoke(): PhoneDeviceInfo = source.read()
}
