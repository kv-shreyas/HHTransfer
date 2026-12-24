package com.accord.hhtransfer.ui.smartnav.device

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import com.accord.hhtransfer.presentation.smartnav.DeviceStorage
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.devices_tab_database
import com.accord.hhtransfer.resources.devices_tab_files
import com.accord.hhtransfer.resources.devices_tab_storage
import org.jetbrains.compose.resources.StringResource

/** The tabs of a Device management screen. Storage is only for a connected phone, not for This Computer. */
internal enum class DeviceManagementTab(val title: StringResource, val phoneOnly: Boolean = false) {
    Database(Res.string.devices_tab_database),
    Files(Res.string.devices_tab_files),
    Storage(Res.string.devices_tab_storage, phoneOnly = true),
}

/** Where Device management is: the two cards, or one of the screens they open. */
internal enum class DeviceScreen { Home, ThisComputer, ConnectedDevices }

/** What the Storage tab shows for the chosen phone. [onCalculate] is null once the phone is unplugged. */
internal class PhoneStorage(
    val label: String,
    val storage: DeviceStorage?,
    val calculating: Boolean,
    val onCalculate: (() -> Unit)?,
)
