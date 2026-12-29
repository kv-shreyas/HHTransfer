package com.accord.hhtransfer.ui.smartnav.device

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import com.accord.hhtransfer.presentation.devicemanagement.DeviceInfoState
import com.accord.hhtransfer.presentation.devicemanagement.DeviceStorageState
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.devices_tab_database
import com.accord.hhtransfer.resources.devices_tab_files
import com.accord.hhtransfer.resources.devices_tab_info
import org.jetbrains.compose.resources.StringResource

/** The tabs of a Device management screen. Info (with the device's storage) is only for a connected device, not for This Computer. */
internal enum class DeviceManagementTab(val title: StringResource, val deviceOnly: Boolean = false) {
    Info(Res.string.devices_tab_info, deviceOnly = true),
    Database(Res.string.devices_tab_database),
    Files(Res.string.devices_tab_files),
}

/** Where Device management is: the two cards, or one of the screens they open. */
internal enum class DeviceScreen { Home, ThisComputer, ConnectedDevices }

/** What the Info tab's storage section shows for the chosen device. [onCalculate] is null once the device is unplugged. */
internal class DeviceStorage(
    val label: String,
    val state: DeviceStorageState?,
    val onCalculate: (() -> Unit)?,
)

/** What the Info tab shows for the chosen device. [onRefresh] is null once the device is unplugged. */
internal class ChosenDeviceInfo(
    val label: String,
    val state: DeviceInfoState?,
    val onRefresh: (() -> Unit)?,
)
