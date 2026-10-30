package com.accord.hhtransfer.di

import com.accord.hhtransfer.data.repository.SdkConnectionRepository
import com.accord.hhtransfer.data.repository.SdkDeviceCommandRepository
import com.accord.hhtransfer.data.repository.SdkFileTransferRepository
import com.accord.hhtransfer.data.repository.SdkRemoteFileRepository
import com.accord.hhtransfer.domain.repository.ConnectionRepository
import com.accord.hhtransfer.domain.repository.DeviceCommandRepository
import com.accord.hhtransfer.domain.repository.FileTransferRepository
import com.accord.hhtransfer.domain.repository.RemoteFileRepository
import com.accord.hhtransfer.domain.usecase.CreateRemoteFolderUseCase
import com.accord.hhtransfer.domain.usecase.ListRemoteFilesUseCase
import com.accord.hhtransfer.domain.usecase.RenameRemoteFileUseCase
import com.accord.hhtransfer.domain.usecase.SendDeviceIdUseCase
import com.accord.hhtransfer.platform.SdkDisplayFormatter
import com.accord.hhtransfer.platform.SwingLocalPathPicker
import com.accord.hhtransfer.presentation.command.CommandViewModel
import com.accord.hhtransfer.presentation.connection.ConnectionViewModel
import com.accord.hhtransfer.presentation.files.FileBrowserViewModel
import com.accord.hhtransfer.presentation.port.DisplayFormatter
import com.accord.hhtransfer.presentation.port.LocalPathPicker
import com.accord.hhtransfer.presentation.transfer.TransferViewModel
import com.example.secureqt.sdk.SecureQtSdk
import com.example.secureqt.sdk.createDesktopSessionManager
import com.example.secureqt.sdk.host.DesktopSessionState
import com.example.secureqt.sdk.host.DesktopUsbDeviceManager
import com.example.secureqt.sdk.host.DesktopUsbSession
import com.example.secureqt.sdk.host.DesktopUsbSessionManager
import org.koin.core.module.dsl.bind as bindAs
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.bind
import org.koin.dsl.module

typealias HostSessions = DesktopUsbSessionManager<DesktopUsbSession, DesktopSessionState>

private const val DEFAULT_REMOTE_PATH = "/sdcard"

private val usbModule = module {
    single { DesktopUsbDeviceManager() }
    single<HostSessions> { SecureQtSdk.createDesktopSessionManager(get()) }
}

private val repositoryModule = module {
    single { SdkConnectionRepository(get()) } bind ConnectionRepository::class
    single<RemoteFileRepository> { SdkRemoteFileRepository { get<SdkConnectionRepository>().activeClient } }
    single<FileTransferRepository> { SdkFileTransferRepository { get<SdkConnectionRepository>().activeClient } }
    single<DeviceCommandRepository> { SdkDeviceCommandRepository { get<SdkConnectionRepository>().activeClient } }
}

private val platformModule = module {
    singleOf(::SdkDisplayFormatter) { bindAs<DisplayFormatter>() }
    singleOf(::SwingLocalPathPicker) { bindAs<LocalPathPicker>() }
}

private val useCaseModule = module {
    factoryOf(::ListRemoteFilesUseCase)
    factoryOf(::CreateRemoteFolderUseCase)
    factoryOf(::RenameRemoteFileUseCase)
    factoryOf(::SendDeviceIdUseCase)
}

// Singles, because each screen's state must survive switching between sidebar destinations.
private val viewModelModule = module {
    singleOf(::ConnectionViewModel)
    single { FileBrowserViewModel(DEFAULT_REMOTE_PATH, get(), get(), get(), get()) }
    singleOf(::TransferViewModel)
    singleOf(::CommandViewModel)
}

val appModules = listOf(usbModule, repositoryModule, platformModule, useCaseModule, viewModelModule)
