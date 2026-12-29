package com.accord.hhtransfer.client.domain.model.deviceinfo

/**
 * What SmartNav_V3's About screen shows about this handheld, for the host's Device info. A value
 * that couldn't be read is null.
 */
data class DeviceInfo(
    val smartNavVersion: String?,
    val osVersion: String?,
    val firmwareVersion: String?,
    val serialNumber: String?,
    val battery: BatteryInfo,
    val storage: StorageSpace? = null,
)

/** The battery as Android reports it. [capacityMah] is the battery's rated size. */
data class BatteryInfo(
    val levelPercent: Int?,
    val status: BatteryStatus,
    val powerSource: PowerSource,
    val health: BatteryHealth,
    val capacityMah: Int?,
)

enum class BatteryStatus { Unknown, Charging, Discharging, NotCharging, Full }

enum class PowerSource { None, Ac, Usb, Wireless, Dock }

enum class BatteryHealth { Unknown, Good, Overheat, Dead, OverVoltage, Failure, Cold }
