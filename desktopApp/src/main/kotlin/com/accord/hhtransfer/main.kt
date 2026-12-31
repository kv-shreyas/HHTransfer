package com.accord.hhtransfer

import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPlacement
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.accord.hhtransfer.di.DEFAULT_SMARTNAV_WORKSPACE
import com.accord.hhtransfer.di.DEFAULT_WORK_DIRECTORY
import com.accord.hhtransfer.di.HostSessions
import com.accord.hhtransfer.di.MAP_COMBINE
import com.accord.hhtransfer.di.MAP_GENERATION
import com.accord.hhtransfer.di.appModules
import com.accord.hhtransfer.platform.FileAppLogger
import com.accord.hhtransfer.platform.WorkDirectorySetup
import com.accord.hhtransfer.ui.App
import com.accord.hhtransfer.ui.components.brandIconPainter
import com.example.secureqt.sdk.host.DesktopUsbDeviceManager
import java.awt.Dimension
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin

fun main() {
    val koin = startKoin { modules(appModules) }.koin
    koin.get<FileAppLogger>().let { it.i("HHTransfer", "Started; logging to ${it.currentFile.absolutePath}") }
    WorkDirectorySetup.prepare(koin.get(), DEFAULT_SMARTNAV_WORKSPACE, DEFAULT_WORK_DIRECTORY, koin.get<FileAppLogger>())
    koin.get<HostSessions>().startPolling()

    application {
        fun exit() {
            koin.get<HostSessions>().close()
            koin.get<DesktopUsbDeviceManager>().cleanup()
            stopKoin()
            exitApplication()
        }
        Window(
            onCloseRequest = ::exit,
            title = "HHTransfer",
            // The Accord logo on white, in the title bar and the taskbar.
            icon = brandIconPainter(),
            // Opens maximized to fit the screen; un-maximizing restores this size.
            state = rememberWindowState(placement = WindowPlacement.Maximized, size = DpSize(1180.dp, 760.dp)),
        ) {
            window.minimumSize = Dimension(860, 560)
            App(
                connectionViewModel = koin.get(),
                fileBrowserViewModel = koin.get(),
                filePreviewsViewModel = koin.get(),
                transferViewModel = koin.get(),
                commandViewModel = koin.get(),
                smartNavViewModel = koin.get(),
                mapViewerViewModel = koin.get(),
                themeEditorViewModel = koin.get(),
                combineViewModel = koin.get(),
                combineMapViewerViewModel = koin.get(MAP_COMBINE),
                mapInfoViewModel = koin.get(),
                mapGenerationViewModel = koin.get(),
                mergeCombineViewModel = koin.get(MAP_GENERATION),
                mergeMapViewerViewModel = koin.get(MAP_GENERATION),
                tracksViewModel = koin.get(),
                navigationViewModel = koin.get(),
                appUpdateViewModel = koin.get(),
                settingsViewModel = koin.get(),
                deviceDatabaseViewModel = koin.get(),
                deviceFilesViewModel = koin.get(),
                deviceInfoViewModel = koin.get(),
                deviceStorageViewModel = koin.get(),
                deviceCredentialsViewModel = koin.get(),
                toolsViewModel = koin.get(),
                screenshotToolViewModel = koin.get(),
                screenMirrorViewModel = koin.get(),
                batteryReportViewModel = koin.get(),
                antennaInfoViewModel = koin.get(),
                othersToolViewModel = koin.get(),
                bistToolViewModel = koin.get(),
                verificationToolViewModel = koin.get(),
                hhTransferUpdateViewModel = koin.get(),
                flashStationViewModel = koin.get(),
                formatter = koin.get(),
                loginViewModel = koin.get(),
                changePasswordViewModel = koin.get(),
                sessionManager = koin.get(),
                accessPolicy = koin.get(),
                onExit = ::exit,
            )
        }
    }
}
