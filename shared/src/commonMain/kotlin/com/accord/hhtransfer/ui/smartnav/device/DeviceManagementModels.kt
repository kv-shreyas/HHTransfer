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

/** The tabs of the chosen source. Info (with the device's storage) is only for a device, not for the work directory. */
internal enum class DeviceManagementTab(val title: StringResource, val deviceOnly: Boolean = false) {
    Info(Res.string.devices_tab_info, deviceOnly = true),
    Database(Res.string.devices_tab_database),
    Files(Res.string.devices_tab_files),
}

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
