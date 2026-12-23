package com.accord.hhtransfer.di

import com.accord.hhtransfer.domain.repository.ConnectionRepository
import com.accord.hhtransfer.presentation.command.CommandViewModel
import com.accord.hhtransfer.presentation.connection.ConnectionViewModel
import com.accord.hhtransfer.presentation.files.FileBrowserViewModel
import com.accord.hhtransfer.presentation.port.DisplayFormatter
import com.accord.hhtransfer.presentation.settings.SettingsViewModel
import com.accord.hhtransfer.presentation.smartnav.SmartNavViewModel
import com.accord.hhtransfer.presentation.transfer.TransferViewModel
import com.example.secureqt.sdk.host.DesktopUsbDeviceManager
import kotlin.test.Test
import kotlin.test.assertEquals
import org.koin.dsl.koinApplication

class AppModuleTest {

    // Polling only starts in main(), so resolving the graph here never touches a USB device.
    @Test
    fun everythingTheAppNeedsResolves() {
        val koin = koinApplication { modules(appModules) }.koin
        try {
            koin.get<ConnectionViewModel>()
            koin.get<TransferViewModel>()
            koin.get<CommandViewModel>()
            koin.get<SmartNavViewModel>()
            koin.get<SettingsViewModel>()
            koin.get<com.accord.hhtransfer.presentation.updates.HHTransferUpdateViewModel>()
            koin.get<DisplayFormatter>()
            koin.get<com.accord.hhtransfer.presentation.tools.FlashStationViewModel>()
            assertEquals("/sdcard", koin.get<FileBrowserViewModel>().state.value.currentPath)
            koin.get<ConnectionRepository>()
        } finally {
            koin.get<HostSessions>().close()
            koin.get<DesktopUsbDeviceManager>().cleanup()
        }
    }
}
