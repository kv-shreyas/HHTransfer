package com.accord.hhtransfer.di

import com.accord.hhtransfer.data.auth.LocalPasswordStore
import com.accord.hhtransfer.data.auth.PasswordHasher
import com.accord.hhtransfer.data.auth.Pbkdf2PasswordHasher
import com.accord.hhtransfer.data.auth.PreferencesAccountStore
import com.accord.hhtransfer.data.auth.WritableAccountStore
import com.accord.hhtransfer.data.map.FileMapMetadataReader
import com.accord.hhtransfer.data.map.FileMapThemeRepository
import com.accord.hhtransfer.data.map.FileOfflineMapRepository
import com.accord.hhtransfer.data.map.MbTilesCombiner
import com.accord.hhtransfer.data.navigation.SqliteNavigationDataRepository
import com.accord.hhtransfer.data.repository.CachedRemotePreviewRepository
import com.accord.hhtransfer.data.repository.DeviceLinks
import com.accord.hhtransfer.data.repository.FileLocalFileRepository
import com.accord.hhtransfer.data.repository.FileLocalWorkspaceRepository
import com.accord.hhtransfer.data.repository.FileTextFileRepository
import com.accord.hhtransfer.data.repository.PreferencesRefreshRateRepository
import com.accord.hhtransfer.data.repository.PreferencesSettingsRepository
import com.accord.hhtransfer.data.repository.PreferencesToolPreferencesRepository
import com.accord.hhtransfer.data.repository.SdkAntennaInfoRepository
import com.accord.hhtransfer.data.repository.SdkAppInstallRepository
import com.accord.hhtransfer.data.repository.SdkBatteryReportRepository
import com.accord.hhtransfer.data.repository.SdkBistRepository
import com.accord.hhtransfer.data.repository.SdkConnectionRepository
import com.accord.hhtransfer.data.repository.SdkDeviceCommandRepository
import com.accord.hhtransfer.data.repository.SdkDeviceControlsRepository
import com.accord.hhtransfer.data.repository.SdkDeviceInfoRepository
import com.accord.hhtransfer.data.repository.SdkFileTransferRepository
import com.accord.hhtransfer.data.repository.SdkFirmwareUpdateRepository
import com.accord.hhtransfer.data.repository.SdkOsUpdateRepository
import com.accord.hhtransfer.data.repository.SdkRemoteFileRepository
import com.accord.hhtransfer.data.repository.SdkScreenMirrorRepository
import com.accord.hhtransfer.data.repository.PreferencesVerificationRepository
import com.accord.hhtransfer.data.repository.XlsxVerificationWorkbookRepository
import com.accord.hhtransfer.data.track.CachingTrackRepository
import com.accord.hhtransfer.data.track.FileTrackRemover
import com.accord.hhtransfer.data.track.FileTrackRepository
import com.accord.hhtransfer.domain.auth.AccessPolicy
import com.accord.hhtransfer.domain.auth.DefaultPasswordRules
import com.accord.hhtransfer.domain.auth.InMemorySessionManager
import com.accord.hhtransfer.domain.auth.PasswordRules
import com.accord.hhtransfer.domain.auth.RoleAccessPolicy
import com.accord.hhtransfer.domain.auth.RoleByPasswordAuthenticator
import com.accord.hhtransfer.domain.auth.SessionManager
import com.accord.hhtransfer.domain.logging.AppLogger
import com.accord.hhtransfer.domain.model.SmartNavLayout
import com.accord.hhtransfer.domain.repository.AntennaInfoRepository
import com.accord.hhtransfer.domain.repository.AppInstallRepository
import com.accord.hhtransfer.domain.repository.Authenticator
import com.accord.hhtransfer.domain.repository.BatteryReportRepository
import com.accord.hhtransfer.domain.repository.BistRepository
import com.accord.hhtransfer.domain.repository.ConnectionRepository
import com.accord.hhtransfer.domain.repository.DeviceCommandRepository
import com.accord.hhtransfer.domain.repository.DeviceControlsRepository
import com.accord.hhtransfer.domain.repository.DeviceInfoRepository
import com.accord.hhtransfer.domain.repository.DeviceRestarter
import com.accord.hhtransfer.domain.repository.FileTransferRepository
import com.accord.hhtransfer.domain.repository.FirmwareUpdateRepository
import com.accord.hhtransfer.domain.repository.LocalFileRepository
import com.accord.hhtransfer.domain.repository.LocalWorkspaceRepository
import com.accord.hhtransfer.domain.repository.MapCombiner
import com.accord.hhtransfer.domain.repository.MapGenerator
import com.accord.hhtransfer.domain.repository.MapMetadataReader
import com.accord.hhtransfer.domain.repository.MapThemeRepository
import com.accord.hhtransfer.domain.repository.MapToolsRepository
import com.accord.hhtransfer.domain.repository.NavigationDataRepository
import com.accord.hhtransfer.domain.repository.OfflineMapRepository
import com.accord.hhtransfer.domain.repository.OsUpdateRepository
import com.accord.hhtransfer.domain.repository.PasswordVerifier
import com.accord.hhtransfer.domain.repository.PasswordWriter
import com.accord.hhtransfer.domain.repository.RefreshRatePreferencesRepository
import com.accord.hhtransfer.domain.repository.RemoteFileRepository
import com.accord.hhtransfer.domain.repository.RemotePreviewRepository
import com.accord.hhtransfer.domain.repository.ScreenMirrorRepository
import com.accord.hhtransfer.domain.repository.SettingsRepository
import com.accord.hhtransfer.domain.repository.SmartNavExtrasRepository
import com.accord.hhtransfer.domain.repository.TextFileRepository
import com.accord.hhtransfer.domain.repository.TextFileWriter
import com.accord.hhtransfer.domain.repository.ToolPreferencesRepository
import com.accord.hhtransfer.domain.repository.TrackFileRemover
import com.accord.hhtransfer.domain.repository.TrackRepository
import com.accord.hhtransfer.domain.repository.VerificationPreferencesRepository
import com.accord.hhtransfer.domain.repository.VerificationWorkbookRepository
import com.accord.hhtransfer.domain.usecase.CalculateDeviceStorageUseCase
import com.accord.hhtransfer.domain.usecase.CalculateRemoteStorageUseCase
import com.accord.hhtransfer.domain.usecase.ChangePasswordUseCase
import com.accord.hhtransfer.domain.usecase.CompareRoutesUseCase
import com.accord.hhtransfer.domain.usecase.CompareWaypointsUseCase
import com.accord.hhtransfer.domain.usecase.ConnectDeviceUseCase
import com.accord.hhtransfer.domain.usecase.CopyNavigationFromDeviceUseCase
import com.accord.hhtransfer.domain.usecase.CreateRemoteFolderUseCase
import com.accord.hhtransfer.domain.usecase.DeleteWorkspaceTracksUseCase
import com.accord.hhtransfer.domain.usecase.DisconnectDeviceUseCase
import com.accord.hhtransfer.domain.usecase.ExportBatteryReportUseCase
import com.accord.hhtransfer.domain.usecase.FetchDeviceDatabaseUseCase
import com.accord.hhtransfer.domain.usecase.FindRemoteConflictsUseCase
import com.accord.hhtransfer.domain.usecase.GetDeviceControlsUseCase
import com.accord.hhtransfer.domain.usecase.GetDeviceInfoUseCase
import com.accord.hhtransfer.domain.usecase.ListDeviceScreenshotsUseCase
import com.accord.hhtransfer.domain.usecase.ListDeviceTracksUseCase
import com.accord.hhtransfer.domain.usecase.ListRemoteFilesUseCase
import com.accord.hhtransfer.domain.usecase.ListWorkspaceTracksUseCase
import com.accord.hhtransfer.domain.usecase.LoadDeviceNavigationUseCase
import com.accord.hhtransfer.domain.usecase.LoadFilePreviewUseCase
import com.accord.hhtransfer.domain.usecase.LoadPinnedToolsUseCase
import com.accord.hhtransfer.domain.usecase.LoadRefreshRateUseCase
import com.accord.hhtransfer.domain.usecase.LoadTrackUseCase
import com.accord.hhtransfer.domain.usecase.ObserveConnectedDevicesUseCase
import com.accord.hhtransfer.domain.usecase.ObserveUsbDevicesUseCase
import com.accord.hhtransfer.domain.usecase.PasswordTargetsUseCase
import com.accord.hhtransfer.domain.usecase.PlanTrackFetchUseCase
import com.accord.hhtransfer.domain.usecase.PressMirrorKeyUseCase
import com.accord.hhtransfer.domain.usecase.PullNavigationDatabaseUseCase
import com.accord.hhtransfer.domain.usecase.ClearDeviceFolderUseCase
import com.accord.hhtransfer.domain.usecase.PushHHTransferPackageUseCase
import com.accord.hhtransfer.domain.usecase.PushNavigationDatabaseUseCase
import com.accord.hhtransfer.domain.usecase.PushSelectedNavigationUseCase
import com.accord.hhtransfer.domain.usecase.ReadDeviceCredentialsUseCase
import com.accord.hhtransfer.domain.usecase.RemoveStagedFileUseCase
import com.accord.hhtransfer.domain.usecase.RenameRemoteFileUseCase
import com.accord.hhtransfer.domain.usecase.RestartDeviceUseCase
import com.accord.hhtransfer.domain.usecase.RunBistUseCase
import com.accord.hhtransfer.domain.usecase.SaveDeviceDatabaseUseCase
import com.accord.hhtransfer.domain.usecase.SaveRefreshRateUseCase
import com.accord.hhtransfer.domain.usecase.SendDeviceIdUseCase
import com.accord.hhtransfer.domain.usecase.SendMirrorPinchUseCase
import com.accord.hhtransfer.domain.usecase.SendMirrorScrollUseCase
import com.accord.hhtransfer.domain.usecase.SendMirrorTouchUseCase
import com.accord.hhtransfer.domain.usecase.SetDeviceAppScreenUseCase
import com.accord.hhtransfer.domain.usecase.SetDeviceControlUseCase
import com.accord.hhtransfer.domain.usecase.SetToolPinnedUseCase
import com.accord.hhtransfer.domain.usecase.SignInUseCase
import com.accord.hhtransfer.domain.usecase.StageFilesUseCase
import com.accord.hhtransfer.domain.usecase.UpdateFirmwareOnTheGoUseCase
import com.accord.hhtransfer.domain.usecase.UpdateHHTransferOnTheGoUseCase
import com.accord.hhtransfer.domain.usecase.UpdateOnTheGoUseCase
import com.accord.hhtransfer.domain.usecase.UpdateOsOnTheGoUseCase
import com.accord.hhtransfer.domain.usecase.ValidateCredentialsUseCase
import com.accord.hhtransfer.domain.usecase.WatchAntennaInfoUseCase
import com.accord.hhtransfer.domain.usecase.WatchBatteryReportUseCase
import com.accord.hhtransfer.domain.usecase.WatchScreenMirrorUseCase
import com.accord.hhtransfer.domain.usecase.CheckStagedDatabaseOnDeviceUseCase
import com.accord.hhtransfer.domain.usecase.CheckStagedFilesOnDeviceUseCase
import com.accord.hhtransfer.domain.usecase.FindStagedFilesUseCase
import com.accord.hhtransfer.domain.usecase.VerifyDeviceUseCase
import com.accord.hhtransfer.domain.usecase.LoadVerificationPlanUseCase
import com.accord.hhtransfer.domain.usecase.SaveVerificationPlanUseCase
import com.accord.hhtransfer.domain.usecase.ExportVerificationUseCase
import com.accord.hhtransfer.domain.usecase.LoadVerificationRunningFileUseCase
import com.accord.hhtransfer.domain.usecase.SaveVerificationRunningFileUseCase
import com.accord.hhtransfer.mapgen.CommandMapGenerator
import com.accord.hhtransfer.mapgen.FileMapToolsRepository
import com.accord.hhtransfer.platform.DesktopFolderOpener
import com.accord.hhtransfer.platform.FileAppLogger
import com.accord.hhtransfer.platform.FlashStationLauncher
import com.accord.hhtransfer.platform.InstallerDriverSupport
import com.accord.hhtransfer.platform.ProcessConflictHelper
import com.accord.hhtransfer.platform.SdkDisplayFormatter
import com.accord.hhtransfer.platform.SdkLoggerAdapter
import com.accord.hhtransfer.platform.SwingLocalPathPicker
import com.accord.hhtransfer.presentation.auth.ChangePasswordViewModel
import com.accord.hhtransfer.presentation.auth.LoginViewModel
import com.accord.hhtransfer.presentation.command.CommandViewModel
import com.accord.hhtransfer.presentation.connection.ConnectionViewModel
import com.accord.hhtransfer.presentation.credentials.DeviceCredentialsViewModel
import com.accord.hhtransfer.presentation.devicemanagement.DeviceDatabaseViewModel
import com.accord.hhtransfer.presentation.devicemanagement.DeviceFilesViewModel
import com.accord.hhtransfer.presentation.devicemanagement.DeviceInfoViewModel
import com.accord.hhtransfer.presentation.devicemanagement.DeviceStorageViewModel
import com.accord.hhtransfer.presentation.files.FileBrowserViewModel
import com.accord.hhtransfer.presentation.files.FilePreviewsViewModel
import com.accord.hhtransfer.presentation.maps.CombineViewModel
import com.accord.hhtransfer.presentation.maps.MapGenerationViewModel
import com.accord.hhtransfer.presentation.maps.MapInfoViewModel
import com.accord.hhtransfer.presentation.maps.MapViewerViewModel
import com.accord.hhtransfer.presentation.maps.ThemeEditorViewModel
import com.accord.hhtransfer.presentation.navigation.NavigationDataViewModel
import com.accord.hhtransfer.presentation.port.DisplayFormatter
import com.accord.hhtransfer.presentation.port.ExternalToolLauncher
import com.accord.hhtransfer.presentation.port.LocalFolderOpener
import com.accord.hhtransfer.presentation.port.LocalPathPicker
import com.accord.hhtransfer.presentation.settings.AppInfo
import com.accord.hhtransfer.presentation.settings.SettingsViewModel
import com.accord.hhtransfer.presentation.smartnav.SmartNavViewModel
import com.accord.hhtransfer.presentation.tools.AntennaInfoViewModel
import com.accord.hhtransfer.presentation.tools.BatteryReportViewModel
import com.accord.hhtransfer.presentation.tools.BistToolViewModel
import com.accord.hhtransfer.presentation.tools.FlashStationViewModel
import com.accord.hhtransfer.presentation.tools.OthersToolViewModel
import com.accord.hhtransfer.presentation.tools.ScreenMirrorViewModel
import com.accord.hhtransfer.presentation.tools.ScreenshotToolViewModel
import com.accord.hhtransfer.presentation.tools.ToolsViewModel
import com.accord.hhtransfer.presentation.tools.VerificationToolViewModel
import com.accord.hhtransfer.presentation.tracks.TracksViewModel
import com.accord.hhtransfer.presentation.transfer.TransferViewModel
import com.accord.hhtransfer.presentation.updates.AppUpdateViewModel
import com.accord.hhtransfer.presentation.updates.HHTransferUpdateViewModel
import com.example.secureqt.sdk.host.DesktopSessionState
import com.example.secureqt.sdk.host.DesktopUsbConnection
import com.example.secureqt.sdk.host.DesktopUsbDeviceManager
import com.example.secureqt.sdk.host.DesktopUsbSession
import com.example.secureqt.sdk.host.DesktopUsbSessionManager
import com.example.secureqt.sdk.logging.ILogger
import com.example.usbdriverinstaller.api.IUsbDriverInstallManager
import com.example.usbdriverinstaller.api.UsbDriverInstallerFactory
import java.io.File
import kotlinx.coroutines.flow.map
import org.koin.core.module.dsl.bind as bindAs
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.singleOf
import org.koin.core.qualifier.named
import org.koin.dsl.bind
import org.koin.dsl.module

typealias HostSessions = DesktopUsbSessionManager<DesktopUsbSession, DesktopSessionState>

private const val DEFAULT_REMOTE_PATH = SmartNavLayout.SDCARD_ROOT
/** The SmartNav staging folder: only what Clone sends to the devices. */
internal val DEFAULT_SMARTNAV_WORKSPACE = File(System.getProperty("user.home"), "Downloads/SmartNavStaging").path

/** The work directory: this computer's database, fetched tracks, and what Device management saves here. */
internal val DEFAULT_WORK_DIRECTORY = File(System.getProperty("user.home"), "Documents/HHTransfer").path

/** Map generation's Merge tab has its own map viewer and combine state, so it never changes Map preview's. */
internal val MAP_GENERATION = named("mapGeneration")

/** Maps › Combine maps draws the maps it combines in a map viewer of its own, apart from Map preview's. */
internal val MAP_COMBINE = named("mapCombine")

// What Device management fetches from devices. Temporary storage of its own, outside the workspace, so
// nothing fetched becomes This Computer's data unless saved there on purpose; it is emptied at start.
/** Pictures of devices' photos, made for the Files page. */
private val FILE_PREVIEW_CACHE = File(System.getProperty("java.io.tmpdir"), "hhtransfer-${System.getProperty("user.name")}/file-previews").path

private val DEVICE_DATA_CACHE = File(System.getProperty("java.io.tmpdir"), "hhtransfer-${System.getProperty("user.name")}/device-data").path

// Where the Waypoints page reads devices' databases to show and compare them: apart from Device
// management's copies, which may hold edits not saved yet.
/** Where a device's password files are fetched to be read; each device's copies are deleted straight after. */
private val CREDENTIALS_CHECK_CACHE = File(System.getProperty("java.io.tmpdir"), "hhtransfer-${System.getProperty("user.name")}/credentials-check").path

/** Where Verification fetches each device's database to look for the staged data; each is deleted once read. */
private val VERIFICATION_DATABASE_CACHE = File(System.getProperty("java.io.tmpdir"), "hhtransfer-${System.getProperty("user.name")}/verification-database").path

private val WAYPOINT_COMPARE_CACHE = File(System.getProperty("java.io.tmpdir"), "hhtransfer-${System.getProperty("user.name")}/waypoint-compare").path

// The packaged app's launcher sets jpackage.app-version; keep the fallback in step with packageVersion in build.gradle.kts.
private val APP_INFO = AppInfo(name = "HHTransfer", version = System.getProperty("jpackage.app-version") ?: "1.0.0")

private val usbModule = module {
    single<IUsbDriverInstallManager> { UsbDriverInstallerFactory.createManager() }
    single {
        DesktopUsbDeviceManager(
            driverSupport = InstallerDriverSupport(get()),
            logger = get<ILogger>()
        )
    }
    single<HostSessions> {
        ProcessConflictHelper.killConflictingUsbProcesses()
        DesktopUsbSessionManager(get(), get<ILogger>()) { device ->
            ProcessConflictHelper.killConflictingUsbProcesses()
            DesktopUsbSession(
                device = device,
                deviceManager = get(),
                connection = DesktopUsbConnection(logger = get<ILogger>()),
                logger = get<ILogger>()
            )
        }
    }
}

private val repositoryModule = module {
    single { SdkConnectionRepository(get()) } bind ConnectionRepository::class
    // One per app: every repository below shares it, so each device's link carries one operation at a time.
    single { DeviceLinks(get<SdkConnectionRepository>()::client, get<AppLogger>()) }
    single<RemoteFileRepository> { SdkRemoteFileRepository(get<DeviceLinks>()) }
    single<RemotePreviewRepository> { CachedRemotePreviewRepository(get<DeviceLinks>(), File(FILE_PREVIEW_CACHE)) }
    single<FileTransferRepository> { SdkFileTransferRepository(get<SdkConnectionRepository>()::client, get<DeviceLinks>()) }
    single<DeviceCommandRepository> { SdkDeviceCommandRepository(get<SdkConnectionRepository>()::client, get<DeviceLinks>()) }
    singleOf(::FileLocalWorkspaceRepository) { bindAs<LocalWorkspaceRepository>() }
    singleOf(::FileOfflineMapRepository) { bindAs<OfflineMapRepository>() }
    singleOf(::FileMapThemeRepository) { bindAs<MapThemeRepository>() }
    single { MbTilesCombiner() } bind MapCombiner::class
    singleOf(::FileMapMetadataReader) { bindAs<MapMetadataReader>() }
    // Map generation runs outside tools; :mapgen finds them and runs them.
    single { FileMapToolsRepository() } bind MapToolsRepository::class
    single<MapGenerator> { CommandMapGenerator(get<FileMapToolsRepository>(), get<AppLogger>()) }
    single<TrackRepository> { CachingTrackRepository(FileTrackRepository()) }
    single<TrackFileRemover> { FileTrackRemover() }
    // One SQLite repository serves both: waypoints and routes, and the rest of smartnav.db.
    single { SqliteNavigationDataRepository() }
    single<NavigationDataRepository> { get<SqliteNavigationDataRepository>() }
    single<SmartNavExtrasRepository> { get<SqliteNavigationDataRepository>() }
    single<LocalFileRepository> { FileLocalFileRepository() }
    single { FileTextFileRepository() }
    single<TextFileRepository> { get<FileTextFileRepository>() }
    single<TextFileWriter> { get<FileTextFileRepository>() }
    single<AppInstallRepository> { SdkAppInstallRepository(logger = get(), client = get<SdkConnectionRepository>()::client, links = get()) }
    single<DeviceInfoRepository> { SdkDeviceInfoRepository(logger = get(), client = get<SdkConnectionRepository>()::client, links = get()) }
    single<BatteryReportRepository> { SdkBatteryReportRepository(logger = get(), client = get<SdkConnectionRepository>()::client, links = get()) }
    single<AntennaInfoRepository> { SdkAntennaInfoRepository(logger = get(), client = get<SdkConnectionRepository>()::client, links = get()) }
    single<ScreenMirrorRepository> { SdkScreenMirrorRepository(logger = get(), client = get<SdkConnectionRepository>()::client, links = get()) }
    single<BistRepository> { SdkBistRepository(logger = get(), client = get<SdkConnectionRepository>()::client, links = get()) }
    single<DeviceControlsRepository> { SdkDeviceControlsRepository(logger = get(), client = get<SdkConnectionRepository>()::client, links = get()) }
    single<FirmwareUpdateRepository> { SdkFirmwareUpdateRepository(logger = get(), client = get<SdkConnectionRepository>()::client, links = get()) }
    single<OsUpdateRepository> { SdkOsUpdateRepository(logger = get(), client = get<SdkConnectionRepository>()::client, links = get()) } bind DeviceRestarter::class
    single<SettingsRepository> { PreferencesSettingsRepository() }
    single<ToolPreferencesRepository> { PreferencesToolPreferencesRepository() }
    single<VerificationPreferencesRepository> { PreferencesVerificationRepository() }
    single<VerificationWorkbookRepository> { XlsxVerificationWorkbookRepository() }
    single<RefreshRatePreferencesRepository> { PreferencesRefreshRateRepository() }
    // Sign-in: saved accounts over the built-in ones, PBKDF2 hashes, one session for the app.
    single<WritableAccountStore> { PreferencesAccountStore() }
    single<PasswordHasher> { Pbkdf2PasswordHasher() }
    single { LocalPasswordStore(get(), get()) }
    single<PasswordVerifier> { get<LocalPasswordStore>() }
    single<PasswordWriter> { get<LocalPasswordStore>() }
    single<Authenticator> { RoleByPasswordAuthenticator(get()) }
    single<PasswordRules> { DefaultPasswordRules() }
    single<SessionManager> { InMemorySessionManager() }
    single<AccessPolicy> { RoleAccessPolicy() }
}

private val platformModule = module {
    single { FileAppLogger() } bind AppLogger::class
    single<ILogger> { SdkLoggerAdapter(get()) }
    singleOf(::SdkDisplayFormatter) { bindAs<DisplayFormatter>() }
    singleOf(::SwingLocalPathPicker) { bindAs<LocalPathPicker>() }
    singleOf(::DesktopFolderOpener) { bindAs<LocalFolderOpener>() }
    // The Flash Station's own output goes next to HHTransfer's logs.
    single<ExternalToolLauncher> { FlashStationLauncher(get<FileAppLogger>().currentFile.parentFile, get()) }
}

private val useCaseModule = module {
    factory { SignInUseCase(authenticator = get(), sessions = get()) }
    factory { PasswordTargetsUseCase(policy = get()) }
    factory { ChangePasswordUseCase(sessions = get(), targets = get(), rules = get(), verifier = get(), writer = get()) }
    factoryOf(::ListRemoteFilesUseCase)
    factoryOf(::CreateRemoteFolderUseCase)
    factoryOf(::RenameRemoteFileUseCase)
    factoryOf(::LoadFilePreviewUseCase)
    factoryOf(::ListDeviceScreenshotsUseCase)
    factoryOf(::WatchBatteryReportUseCase)
    factoryOf(::WatchAntennaInfoUseCase)
    factoryOf(::RunBistUseCase)
    factoryOf(::FindStagedFilesUseCase)
    factoryOf(::CheckStagedFilesOnDeviceUseCase)
    factory {
        CheckStagedDatabaseOnDeviceUseCase(fetch = get(), navigation = get(), extras = get(), localFiles = get(), cacheRoot = VERIFICATION_DATABASE_CACHE)
    }
    factoryOf(::VerifyDeviceUseCase)
    factoryOf(::LoadVerificationPlanUseCase)
    factoryOf(::SaveVerificationPlanUseCase)
    factoryOf(::ExportVerificationUseCase)
    factoryOf(::LoadVerificationRunningFileUseCase)
    factoryOf(::SaveVerificationRunningFileUseCase)
    factoryOf(::WatchScreenMirrorUseCase)
    factoryOf(::SendMirrorTouchUseCase)
    factoryOf(::SendMirrorPinchUseCase)
    factoryOf(::SendMirrorScrollUseCase)
    factoryOf(::PressMirrorKeyUseCase)
    factoryOf(::GetDeviceControlsUseCase)
    factoryOf(::SetDeviceControlUseCase)
    factoryOf(::LoadRefreshRateUseCase)
    factoryOf(::SaveRefreshRateUseCase)
    factoryOf(::ExportBatteryReportUseCase)
    factoryOf(::SendDeviceIdUseCase)
    factoryOf(::FindRemoteConflictsUseCase)
    factoryOf(::CalculateRemoteStorageUseCase)
    factoryOf(::PushNavigationDatabaseUseCase)
    factoryOf(::FetchDeviceDatabaseUseCase)
    factoryOf(::GetDeviceInfoUseCase)
    factoryOf(::CalculateDeviceStorageUseCase)
    factoryOf(::ObserveConnectedDevicesUseCase)
    factoryOf(::ObserveUsbDevicesUseCase)
    factoryOf(::ConnectDeviceUseCase)
    factoryOf(::SetDeviceAppScreenUseCase)
    factoryOf(::RestartDeviceUseCase)
    factoryOf(::DisconnectDeviceUseCase)
    factoryOf(::SaveDeviceDatabaseUseCase)
    factoryOf(::PullNavigationDatabaseUseCase)
    factoryOf(::PushSelectedNavigationUseCase)
    factory { LoadDeviceNavigationUseCase(fetch = get(), database = get(), cacheRoot = WAYPOINT_COMPARE_CACHE) }
    factory { ValidateCredentialsUseCase() }
    factory { RemoveStagedFileUseCase(files = get()) }
    factory { StageFilesUseCase(workspace = get()) }
    factory {
        ReadDeviceCredentialsUseCase(remote = get(), transfers = get(), texts = get(), localFiles = get(), cacheRoot = CREDENTIALS_CHECK_CACHE)
    }
    factory { CopyNavigationFromDeviceUseCase(database = get()) }
    factory { CompareRoutesUseCase() }
    factory { CompareWaypointsUseCase() }
    factoryOf(::UpdateOnTheGoUseCase)
    factory { UpdateHHTransferOnTheGoUseCase(transfers = get(), installs = get(), connections = get(), remoteFiles = get(), logger = get()) }
    factory { PushHHTransferPackageUseCase(transfers = get(), logger = get()) }
    factory { ClearDeviceFolderUseCase(remoteFiles = get(), logger = get()) }
    factory { LoadPinnedToolsUseCase(get()) }
    factory { SetToolPinnedUseCase(get()) }
    factoryOf(::UpdateFirmwareOnTheGoUseCase)
    factory { UpdateOsOnTheGoUseCase(transfers = get(), os = get(), remoteFiles = get(), logger = get()) }
    factoryOf(::ListWorkspaceTracksUseCase)
    factoryOf(::LoadTrackUseCase)
    factoryOf(::PlanTrackFetchUseCase)
    factoryOf(::DeleteWorkspaceTracksUseCase)
    factoryOf(::ListDeviceTracksUseCase)
}

// Singles, because each screen's state must survive switching between sidebar destinations.
private val viewModelModule = module {
    single { LoginViewModel(signInUseCase = get()) }
    single { ChangePasswordViewModel(changePassword = get(), passwordTargets = get(), sessions = get(), rules = get()) }
    singleOf(::ConnectionViewModel)
    singleOf(::FlashStationViewModel)
    single { FileBrowserViewModel(DEFAULT_REMOTE_PATH, get(), get(), get(), get()) }
    single { FilePreviewsViewModel(get()) }
    single {
        val connections = get<ConnectionRepository>()
        TransferViewModel(get(), get(), { System.currentTimeMillis() }) { id -> connections.devices.value.firstOrNull { it.id == id }?.label ?: id }
    }
    singleOf(::CommandViewModel)
    singleOf(::MapViewerViewModel)
    singleOf(::ThemeEditorViewModel)
    single(MAP_COMBINE) { MapViewerViewModel(get(), get()) }
    single { CombineViewModel(get(), get(MAP_COMBINE)) }
    single(MAP_GENERATION) { MapViewerViewModel(get(), get()) }
    single(MAP_GENERATION) { CombineViewModel(get(), get(MAP_GENERATION)) }
    singleOf(::MapInfoViewModel)
    singleOf(::MapGenerationViewModel)
    single { TracksViewModel(get(), get(), get(), get(), get<TransferViewModel>(), get(), get()) }
    single {
        AppUpdateViewModel(
            updateApp = get(), updateFirmware = get(), installs = get(), picker = get(), logger = get(),
            updateOs = get(), osUpdates = get(), workspace = get(), transfers = get<TransferViewModel>(), clearFolder = get(),
        )
    }
    single {
        HHTransferUpdateViewModel(
            update = get(), push = get(), clearFolder = get(), installs = get(), picker = get(), observeConnectedDevices = get(), logger = get(), transfers = get<TransferViewModel>(),
        )
    }
    single {
        NavigationDataViewModel(
            repository = get(), push = get(), pushSelected = get(), pull = get(), pathPicker = get(), transfers = get<TransferViewModel>(),
            loadDevice = get(), copyFromDevice = get(), compare = get(), compareRoutes = get(), now = System::currentTimeMillis,
        )
    }
    single {
        DeviceDatabaseViewModel(
            navigation = get(), extras = get(), fetch = get(), save = get(), localFiles = get(), observeConnectedDevices = get(),
            cacheRoot = DEVICE_DATA_CACHE, now = System::currentTimeMillis,
        )
    }
    single { DeviceFilesViewModel(get(), get(), get(), get<TransferViewModel>(), get(), get()) }
    single { DeviceInfoViewModel(getDeviceInfo = get(), observeConnectedDevices = get()) }
    single { DeviceStorageViewModel(calculateStorage = get(), observeConnectedDevices = get()) }
    single { DeviceCredentialsViewModel(read = get(), observeConnectedDevices = get()) }
    single { ToolsViewModel(loadPinned = get(), setPinned = get()) }
    single { ScreenshotToolViewModel(get(), get(), get(), get<TransferViewModel>(), System::currentTimeMillis) }
    single { BatteryReportViewModel(get(), get(), get(), get(), get(), System::currentTimeMillis) }
    single { AntennaInfoViewModel(get(), get(), get(), System::currentTimeMillis) }
    single { OthersToolViewModel(get(), get(), get(), get(), System::currentTimeMillis) }
    single { BistToolViewModel(get(), System::currentTimeMillis) }
    single {
        VerificationToolViewModel(
            verifyDevice = get(), loadPlan = get(), savePlan = get(), exportResults = get(),
            loadRunningFile = get(), saveRunningFile = get(), picker = get(), formatter = get(), clock = System::currentTimeMillis,
        )
    }
    single { ScreenMirrorViewModel(get(), get(), get(), get(), get(), System::currentTimeMillis) }
    single {
        val workspace = get<SettingsRepository>().load().workspacePath ?: DEFAULT_SMARTNAV_WORKSPACE
        SmartNavViewModel(workspace, get(), get(), get(), get(), get<TransferViewModel>(), get(), get(), get(), get(), clearFolder = get())
    }
    // Remembers the workspace SmartNav last used, so the next run opens it again.
    single {
        SettingsViewModel(
            repository = get(), folderOpener = get(), app = APP_INFO,
            workspacePath = get<SmartNavViewModel>().state.map { it.workspacePath },
            pathPicker = get(), defaultWorkDirectory = DEFAULT_WORK_DIRECTORY,
        )
    }
}

val appModules = listOf(usbModule, repositoryModule, platformModule, useCaseModule, viewModelModule)
