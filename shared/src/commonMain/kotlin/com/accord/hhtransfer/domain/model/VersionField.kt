package com.accord.hhtransfer.domain.model

/** A version Verification checks on each device, in the order it shows them. */
enum class VersionField {
    Os,
    SmartNav,
    Firmware,
    ;

    /** This version as [info] reports it; null when the device couldn't read it (the firmware, in standby). */
    fun of(info: DeviceInfo): String? = when (this) {
        Os -> info.osVersion
        SmartNav -> info.smartNavVersion
        Firmware -> info.firmwareVersion
    }
}
