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

/** The battery as the ROM battery service reports it. [capacityMah] is the full charge it measures. */
data class BatteryInfo(
    val levelPercent: Int?,
    val status: BatteryStatus,
    val health: BatteryHealth,
    val capacityMah: Int?,
)

enum class BatteryStatus { Unknown, Charging, Discharging, NotCharging, Full }

enum class BatteryHealth { Unknown, Good, Overheat, Dead, OverVoltage, Failure, Cold }
