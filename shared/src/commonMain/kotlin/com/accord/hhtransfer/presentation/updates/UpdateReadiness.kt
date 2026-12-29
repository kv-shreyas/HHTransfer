package com.accord.hhtransfer.presentation.updates

import com.accord.hhtransfer.domain.model.UpdateRules

/** Where one device stands for an "on the Go" update, before or during it. */
enum class DeviceReadiness {
    /** Its SmartNav version is being read. */
    Checking,
    Running,
    Failed,
    Updated,
    /** Firmware and OS only: the phone would refuse under [UpdateRules.MIN_BATTERY_PERCENT]. */
    LowBattery,
    /** OS only: the phone did not answer the OS check. */
    Unreachable,
    /** OS only: an update is applied and waits for the phone to restart. */
    RestartPending,
    /** App only: SmartNav is not installed yet, so this installs it. */
    NotInstalled,
    Ready;

    /** Whether an update started now would run on the device. One that finished or failed can run again. */
    val canStart: Boolean get() = this == Ready || this == NotInstalled || this == Updated || this == Failed
}

/** [batteryPercent] is the device's battery as last read, or null if it has not been. */
fun AppUpdateUiState.readinessOf(kind: UpdateKind, deviceId: String, batteryPercent: Int?): DeviceReadiness {
    val progress = when (kind) {
        UpdateKind.App -> progressOf(deviceId)
        UpdateKind.Firmware -> firmwareProgressOf(deviceId)
        UpdateKind.Os -> osProgressOf(deviceId)
    }
    val os = osChecks[deviceId]
    return when {
        progress is PhoneUpdate.ReadingVersion -> DeviceReadiness.Checking
        progress.isBusy -> DeviceReadiness.Running
        progress is PhoneUpdate.Failed && progress.at != null -> DeviceReadiness.Failed
        progress is PhoneUpdate.Updated -> DeviceReadiness.Updated
        kind != UpdateKind.App && !UpdateRules.hasBatteryFor(batteryPercent) -> DeviceReadiness.LowBattery
        kind == UpdateKind.Os && os != null && !os.reachable -> DeviceReadiness.Unreachable
        kind == UpdateKind.Os && os?.pendingRestart == true -> DeviceReadiness.RestartPending
        kind == UpdateKind.App && installed[deviceId]?.installed == false -> DeviceReadiness.NotInstalled
        else -> DeviceReadiness.Ready
    }
}
