package com.accord.hhtransfer.domain.model

/**
 * A handheld's details, as SmartNav_V3's About screen shows them, read through the HHTransfer app on
 * it. A value the device couldn't read is null: the firmware version, for instance, while the
 * receiver is in standby.
 */
data class DeviceInfo(
    val smartNavVersion: String?,
    val osVersion: String?,
    val firmwareVersion: String?,
    val serialNumber: String?,
    val battery: BatteryInfo,
    /** Null when the device couldn't read it, or its HHTransfer app is too old to send it. */
    val storage: StorageSpace? = null,
)

/** The device's battery. [capacityMah] is its rated size, [levelPercent] how full it is now. */
data class BatteryInfo(
    val levelPercent: Int?,
    val status: BatteryStatus,
    val powerSource: PowerSource,
    val health: BatteryHealth,
    val capacityMah: Int?,
)

/** In the device's order (its DeviceInfoCommandCodec sends ordinals): only ever add at the end. */
enum class BatteryStatus { Unknown, Charging, Discharging, NotCharging, Full }

/** In the device's order: only ever add at the end. */
enum class PowerSource { None, Ac, Usb, Wireless, Dock }

/** In the device's order: only ever add at the end. */
enum class BatteryHealth { Unknown, Good, Overheat, Dead, OverVoltage, Failure, Cold }
