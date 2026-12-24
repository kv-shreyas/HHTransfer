package com.accord.hhtransfer.ui.smartnav.device

import com.accord.hhtransfer.domain.model.BatteryHealth
import com.accord.hhtransfer.domain.model.BatteryStatus
import com.accord.hhtransfer.domain.model.PowerSource
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.devices_info_health_cold
import com.accord.hhtransfer.resources.devices_info_health_dead
import com.accord.hhtransfer.resources.devices_info_health_failure
import com.accord.hhtransfer.resources.devices_info_health_good
import com.accord.hhtransfer.resources.devices_info_health_over_voltage
import com.accord.hhtransfer.resources.devices_info_health_overheat
import com.accord.hhtransfer.resources.devices_info_power_ac
import com.accord.hhtransfer.resources.devices_info_power_dock
import com.accord.hhtransfer.resources.devices_info_power_none
import com.accord.hhtransfer.resources.devices_info_power_usb
import com.accord.hhtransfer.resources.devices_info_power_wireless
import com.accord.hhtransfer.resources.devices_info_status_charging
import com.accord.hhtransfer.resources.devices_info_status_discharging
import com.accord.hhtransfer.resources.devices_info_status_full
import com.accord.hhtransfer.resources.devices_info_status_not_charging
import com.accord.hhtransfer.resources.devices_info_unavailable
import org.jetbrains.compose.resources.StringResource

/** What the Info tab calls each battery state. */
internal val BatteryStatus.label: StringResource
    get() = when (this) {
        BatteryStatus.Charging -> Res.string.devices_info_status_charging
        BatteryStatus.Discharging -> Res.string.devices_info_status_discharging
        BatteryStatus.NotCharging -> Res.string.devices_info_status_not_charging
        BatteryStatus.Full -> Res.string.devices_info_status_full
        BatteryStatus.Unknown -> Res.string.devices_info_unavailable
    }

internal val PowerSource.label: StringResource
    get() = when (this) {
        PowerSource.None -> Res.string.devices_info_power_none
        PowerSource.Ac -> Res.string.devices_info_power_ac
        PowerSource.Usb -> Res.string.devices_info_power_usb
        PowerSource.Wireless -> Res.string.devices_info_power_wireless
        PowerSource.Dock -> Res.string.devices_info_power_dock
    }

internal val BatteryHealth.label: StringResource
    get() = when (this) {
        BatteryHealth.Good -> Res.string.devices_info_health_good
        BatteryHealth.Overheat -> Res.string.devices_info_health_overheat
        BatteryHealth.Dead -> Res.string.devices_info_health_dead
        BatteryHealth.OverVoltage -> Res.string.devices_info_health_over_voltage
        BatteryHealth.Failure -> Res.string.devices_info_health_failure
        BatteryHealth.Cold -> Res.string.devices_info_health_cold
        BatteryHealth.Unknown -> Res.string.devices_info_unavailable
    }
