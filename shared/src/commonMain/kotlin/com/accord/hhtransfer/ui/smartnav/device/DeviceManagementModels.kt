package com.accord.hhtransfer.ui.smartnav.device

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import com.accord.hhtransfer.presentation.devicemanagement.PhoneInfoState
import com.accord.hhtransfer.presentation.devicemanagement.PhoneStorageState
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.devices_tab_database
import com.accord.hhtransfer.resources.devices_tab_files
import com.accord.hhtransfer.resources.devices_tab_info
import org.jetbrains.compose.resources.StringResource

/** The tabs of a Device management screen. Info (with the phone's storage) is only for a connected phone, not for This Computer. */
internal enum class DeviceManagementTab(val title: StringResource, val phoneOnly: Boolean = false) {
    Info(Res.string.devices_tab_info, phoneOnly = true),
    Database(Res.string.devices_tab_database),
    Files(Res.string.devices_tab_files),
}

/** Where Device management is: the two cards, or one of the screens they open. */
internal enum class DeviceScreen { Home, ThisComputer, ConnectedDevices }

/** What the Info tab's storage section shows for the chosen phone. [onCalculate] is null once the phone is unplugged. */
internal class PhoneStorage(
    val label: String,
    val state: PhoneStorageState?,
    val onCalculate: (() -> Unit)?,
)

/** What the Info tab shows for the chosen phone. [onRefresh] is null once the phone is unplugged. */
internal class PhoneInfo(
    val label: String,
    val state: PhoneInfoState?,
    val onRefresh: (() -> Unit)?,
)
