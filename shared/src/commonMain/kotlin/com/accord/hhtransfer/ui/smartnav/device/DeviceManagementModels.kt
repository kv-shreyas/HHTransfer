package com.accord.hhtransfer.ui.smartnav.device

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.devices_tab_database
import com.accord.hhtransfer.resources.devices_tab_files
import org.jetbrains.compose.resources.StringResource

/** The two halves of each Device management screen. */
internal enum class DeviceManagementTab(val title: StringResource) {
    Database(Res.string.devices_tab_database),
    Files(Res.string.devices_tab_files),
}

/** Where Device management is: the two cards, or one of the screens they open. */
internal enum class DeviceScreen { Home, ThisComputer, ConnectedDevices }
