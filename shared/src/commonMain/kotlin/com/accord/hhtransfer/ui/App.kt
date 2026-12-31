package com.accord.hhtransfer.ui

import com.accord.hhtransfer.presentation.tools.ScreenMirrorViewModel
import com.accord.hhtransfer.presentation.tools.BistToolViewModel
import com.accord.hhtransfer.presentation.tools.OthersToolViewModel
import com.accord.hhtransfer.presentation.tools.AntennaInfoViewModel
import com.accord.hhtransfer.presentation.tools.BatteryReportViewModel
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.layout
import com.accord.hhtransfer.domain.auth.AccessPolicy
import com.accord.hhtransfer.domain.auth.SessionManager
import com.accord.hhtransfer.domain.model.ThemeMode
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
import com.accord.hhtransfer.presentation.settings.SettingsViewModel
import com.accord.hhtransfer.presentation.smartnav.SmartNavViewModel
import com.accord.hhtransfer.presentation.tools.FlashStationViewModel
import com.accord.hhtransfer.presentation.tools.ScreenshotToolViewModel
import com.accord.hhtransfer.presentation.tools.ToolsViewModel
import com.accord.hhtransfer.presentation.tools.VerificationToolViewModel
import com.accord.hhtransfer.presentation.tracks.TracksViewModel
import com.accord.hhtransfer.presentation.transfer.TransferViewModel
import com.accord.hhtransfer.presentation.transfer.byDevice
import com.accord.hhtransfer.presentation.updates.AppUpdateViewModel
import com.accord.hhtransfer.presentation.updates.HHTransferUpdateViewModel
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.files_files
import com.accord.hhtransfer.resources.settings_title
import com.accord.hhtransfer.resources.transfer_transfers
import com.accord.hhtransfer.ui.auth.LocalSignedIn
import com.accord.hhtransfer.ui.auth.LoginScreen
import com.accord.hhtransfer.ui.auth.SignedIn
import com.accord.hhtransfer.ui.command.CommandScreen
import com.accord.hhtransfer.ui.dock.DockSide
import com.accord.hhtransfer.ui.dock.DockedSidebar
import com.accord.hhtransfer.ui.dock.SidebarLayout
import com.accord.hhtransfer.ui.dock.SidebarLayoutStore
import com.accord.hhtransfer.ui.files.FileBrowserScreen
import com.accord.hhtransfer.ui.files.FilesSummary
import com.accord.hhtransfer.ui.navigation.BackDispatcher
import com.accord.hhtransfer.ui.navigation.BackHandler
import com.accord.hhtransfer.ui.navigation.LocalBackDispatcher
import com.accord.hhtransfer.ui.navigation.LocalPageActive
import com.accord.hhtransfer.ui.navigation.handleBackInput
import com.accord.hhtransfer.ui.settings.SettingsScreen
import com.accord.hhtransfer.ui.settings.SettingsSummary
import com.accord.hhtransfer.ui.smartnav.SmartNavScreen
import com.accord.hhtransfer.ui.smartnav.common.SmartNavBand
import com.accord.hhtransfer.ui.theme.HHTransferTheme
import com.accord.hhtransfer.ui.transfer.TransferScreen
import com.accord.hhtransfer.ui.transfer.TransfersSummary
import org.jetbrains.compose.resources.stringResource

/** How many earlier pages Back can return through. */
private const val MAX_PAGE_HISTORY = 50

/**
 * A page kept in the composition but not shown: it takes no room, is never measured, drawn or reached
 * by the pointer or keyboard, and keeps all its state. Shown again, it comes back as it was.
 */
private fun Modifier.hiddenUnless(visible: Boolean): Modifier =
    if (visible) this else layout { _, _ -> layout(0, 0) {} }

@Composable
fun App(
    connectionViewModel: ConnectionViewModel,
    fileBrowserViewModel: FileBrowserViewModel,
    filePreviewsViewModel: FilePreviewsViewModel,
    transferViewModel: TransferViewModel,
    commandViewModel: CommandViewModel,
    smartNavViewModel: SmartNavViewModel,
    mapViewerViewModel: MapViewerViewModel,
    themeEditorViewModel: ThemeEditorViewModel,
    combineViewModel: CombineViewModel,
    /** Combine maps' own map viewer, apart from Map preview's. */
    combineMapViewerViewModel: MapViewerViewModel,
    mapInfoViewModel: MapInfoViewModel,
    mapGenerationViewModel: MapGenerationViewModel,
    /** Map generation's Merge tab: its own combine state and map viewer, apart from Map preview's. */
    mergeCombineViewModel: CombineViewModel,
    mergeMapViewerViewModel: MapViewerViewModel,
    tracksViewModel: TracksViewModel,
    navigationViewModel: NavigationDataViewModel,
    appUpdateViewModel: AppUpdateViewModel,
    settingsViewModel: SettingsViewModel,
    deviceDatabaseViewModel: DeviceDatabaseViewModel,
    deviceFilesViewModel: DeviceFilesViewModel,
    deviceInfoViewModel: DeviceInfoViewModel,
    deviceStorageViewModel: DeviceStorageViewModel,
    deviceCredentialsViewModel: DeviceCredentialsViewModel,
    toolsViewModel: ToolsViewModel,
    screenshotToolViewModel: ScreenshotToolViewModel,
    screenMirrorViewModel: ScreenMirrorViewModel,
    batteryReportViewModel: BatteryReportViewModel,
    antennaInfoViewModel: AntennaInfoViewModel,
    othersToolViewModel: OthersToolViewModel,
    bistToolViewModel: BistToolViewModel,
    verificationToolViewModel: VerificationToolViewModel,
    hhTransferUpdateViewModel: HHTransferUpdateViewModel,
    flashStationViewModel: FlashStationViewModel,
    formatter: DisplayFormatter,
    /** The sign-in form, shown until someone is signed in. */
    loginViewModel: LoginViewModel,
    /** Changing passwords, from Settings. */
    changePasswordViewModel: ChangePasswordViewModel,
    /** Who is signed in; until someone is, only the sign-in page shows. */
    sessionManager: SessionManager,
    /** Which features the signed-in role may use. */
    accessPolicy: AccessPolicy,
    /** Closes the app the same way the window's close button does. */
    onExit: () -> Unit,
) {
    val session by sessionManager.session.collectAsState()
    val connection by connectionViewModel.state.collectAsState()
    val transfers by transferViewModel.items.collectAsState()
    val settings by settingsViewModel.state.collectAsState()
    val flashStation by flashStationViewModel.state.collectAsState()
    // The one source of SmartNav's target devices: the sidebar ticks them, SmartNavViewModel keeps them.
    val smartNav by smartNavViewModel.state.collectAsState()
    val darkTheme = when (settings.settings.themeMode) {
        ThemeMode.System -> isSystemInDarkTheme()
        ThemeMode.Light -> false
        ThemeMode.Dark -> true
    }
    // The device Files and Commands work on. Others may be connected too, for transfers and SmartNav.
    val activeDevice = connection.activeDevice
    val activeTransfers = transfers.count { !it.status.isFinished }
    // Each device's share of the queue, by device ID, for its progress in the sidebar.
    val transfersByDevice = remember(transfers) { transfers.byDevice().associateBy { it.deviceId } }
    // Every launch opens on SmartNav, whose first page is the Overview.
    var destination by remember { mutableStateOf(Destination.SmartNav) }
    var layout by remember { mutableStateOf(SidebarLayoutStore.load()) }
    fun changeLayout(next: SidebarLayout) {
        layout = next
        SidebarLayoutStore.save(next)
    }

    LaunchedEffect(activeDevice?.id) {
        fileBrowserViewModel.showDevice(activeDevice?.id)
        filePreviewsViewModel.showDevice(activeDevice?.id)
    }
    LaunchedEffect(Unit) {
        transferViewModel.uploadCompleted.collect { deviceId ->
            if (deviceId == fileBrowserViewModel.state.value.deviceId) fileBrowserViewModel.refresh()
        }
    }

    HHTransferTheme(darkTheme = darkTheme, accent = settings.settings.accent) {
        val signedIn = session
        if (signedIn == null) {
            LoginScreen(loginViewModel, appVersion = settings.app.version)
            return@HHTransferTheme
        }
        val account = remember(signedIn, accessPolicy) { SignedIn(signedIn, accessPolicy, sessionManager::end) }
        // Everything below belongs to this sign-in: signing out drops the visited pages and the history,
        // so the next account starts clean.
        val backDispatcher = remember(account) { BackDispatcher() }
        val pageHistory = remember(account) { mutableStateListOf<Destination>() }
        val visitedPages = remember(account) { mutableSetOf<Destination>() }
        val rootFocus = remember(account) { FocusRequester() }
        CompositionLocalProvider(LocalSignedIn provides account, LocalBackDispatcher provides backDispatcher) {
            // The page shown: the one chosen, unless this role may not use it (a User never sees Files, and
            // the page chosen by a Developer before signing out is not carried over to a User). Transfers is
            // open to every role, so there is always one to fall back to.
            val available = availableDestinations()
            val shown = if (destination in available) destination else Destination.SmartNav
            // Going to a page notes the one left, so Back returns to it.
            val navigate: (Destination) -> Unit = { to ->
                if (to != shown) {
                    if (pageHistory.lastOrNull() != shown) pageHistory.add(shown)
                    if (pageHistory.size > MAX_PAGE_HISTORY) pageHistory.removeAt(0)
                    destination = to
                }
            }
            // The last thing to answer Back: the page before this one, skipping any this role can't use.
            // Anything open inside a page (an editor, a sub-page, a folder) answers first.
            BackHandler(pageHistory.isNotEmpty()) {
                while (pageHistory.isNotEmpty()) {
                    val previous = pageHistory.removeAt(pageHistory.lastIndex)
                    if (previous in available && previous != shown) {
                        destination = previous
                        break
                    }
                }
            }
            LaunchedEffect(account) { runCatching { rootFocus.requestFocus() } }
            Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                // A soft wash over the canvas, running from the bottom up: the accent's tint along the bottom,
                // fading through the plain background to a quiet slate tint at the top. It follows the accent
                // colour and the light or dark theme, and the cards and sidebar sit on top of it unchanged.
                val canvas = Brush.verticalGradient(
                    colorStops = arrayOf(
                        0f to MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                        0.70f to MaterialTheme.colorScheme.background.copy(alpha = 0f),
                        1f to MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                    ),
                    // Start at the bottom edge and end at the top.
                    startY = Float.POSITIVE_INFINITY,
                    endY = 0f,
                )
                // Alt+Left and the mouse's Back button go to the innermost thing that can go back. The row takes
                // focus so the keys arrive even before anything has been clicked.
                Row(Modifier.fillMaxSize().background(canvas).handleBackInput(backDispatcher).focusRequester(rootFocus).focusable()) {
                    val sidebar: @Composable () -> Unit = {
                        DockedSidebar(
                            layout = layout,
                            onLayoutChange = { changeLayout(it) },
                            selected = shown,
                            activeTransfers = activeTransfers,
                            connection = connection,
                            transfersByDevice = transfersByDevice,
                            flashStation = flashStation,
                            onOpenFlashStation = flashStationViewModel::open,
                            onNavigate = navigate,
                            onSelectDevice = connectionViewModel::selectDevice,
                            onConnect = connectionViewModel::connect,
                            onConnectAll = connectionViewModel::connectAll,
                            onDisconnect = connectionViewModel::disconnect,
                        )
                    }
                    if (layout.side == DockSide.Left) sidebar()
                    Box(Modifier.weight(1f).fillMaxHeight()) {
                        // Every page that has been opened stays composed, and only the one chosen is shown. Switching
                        // in the sidebar so brings a page back exactly as it was left: its scroll position, open
                        // sub-page, tab, typed text and map view, not only what its ViewModel keeps.
                        visitedPages += shown
                        for (page in Destination.entries) {
                            if (page !in visitedPages || page !in available) continue
                            key(page) {
                                val active = page == shown
                                CompositionLocalProvider(LocalPageActive provides active) {
                                    Box(Modifier.hiddenUnless(active).fillMaxSize()) {
                                        when (page) {
                                            // Under SmartNav's dark band, with the devices beside the chosen one's storage.
                                            Destination.Files -> Column(Modifier.fillMaxSize()) {
                                                SmartNavBand(
                                                    stringResource(Res.string.files_files), smartNav, smartNavViewModel,
                                                    onOpenOverview = { navigate(Destination.SmartNav) },
                                                    onOpenSettings = { navigate(Destination.Settings) },
                                                ) { FilesSummary(connection) }
                                                FileBrowserScreen(
                                                    viewModel = fileBrowserViewModel,
                                                    transferViewModel = transferViewModel,
                                                    previewsViewModel = filePreviewsViewModel,
                                                    formatter = formatter,
                                                    connection = connection,
                                                    onSelectDevice = connectionViewModel::selectDevice,
                                                    onConnect = connectionViewModel::connect,
                                                    onConnectAll = connectionViewModel::connectAll,
                                                    onDisconnect = connectionViewModel::disconnect,
                                                    modifier = Modifier.weight(1f),
                                                )
                                            }
                                            // Under SmartNav's dark band, as its pages are: the breadcrumb leads back to SmartNav.
                                            Destination.Transfers -> Column(Modifier.fillMaxSize()) {
                                                SmartNavBand(
                                                    stringResource(Res.string.transfer_transfers), smartNav, smartNavViewModel,
                                                    onOpenOverview = { navigate(Destination.SmartNav) },
                                                    onOpenSettings = { navigate(Destination.Settings) },
                                                ) { TransfersSummary(transferViewModel) }
                                                TransferScreen(transferViewModel, formatter, connection.devices, Modifier.weight(1f))
                                            }
                                            //Destination.Commands -> CommandScreen(commandViewModel, device = activeDevice)
                                            Destination.SmartNav -> SmartNavScreen(
                                                smartNavViewModel,
                                                mapViewerViewModel,
                                                themeEditorViewModel,
                                                combineViewModel,
                                                combineMapViewerViewModel,
                                                mapInfoViewModel,
                                                mapGenerationViewModel,
                                                mergeCombineViewModel,
                                                mergeMapViewerViewModel,
                                                tracksViewModel,
                                                navigationViewModel,
                                                appUpdateViewModel,
                                                deviceDatabaseViewModel,
                                                deviceFilesViewModel,
                                                deviceInfoViewModel,
                                                deviceStorageViewModel,
                                                deviceCredentialsViewModel,
                                                toolsViewModel,
                                                screenshotToolViewModel,
                                                screenMirrorViewModel,
                                                batteryReportViewModel,
                                                antennaInfoViewModel,
                                                othersToolViewModel,
                                                bistToolViewModel,
                                                verificationToolViewModel,
                                                formatter,
                                                activeTransfers = activeTransfers,
                                                onOpenTransfers = { navigate(Destination.Transfers) },
                                                onOpenSettings = { navigate(Destination.Settings) },
                                                workDirectory = settings.workDirectory,
                                            )
                                            // Under SmartNav's dark band too, saying who is signed in.
                                            Destination.Settings -> Column(Modifier.fillMaxSize()) {
                                                SmartNavBand(
                                                    stringResource(Res.string.settings_title), smartNav, smartNavViewModel,
                                                    onOpenOverview = { navigate(Destination.SmartNav) },
                                                    onOpenSettings = {},
                                                ) { SettingsSummary() }
                                                SettingsScreen(
                                                    settingsViewModel, smartNavViewModel, darkTheme, onExit, hhTransferUpdateViewModel, formatter, changePasswordViewModel,
                                                    Modifier.weight(1f),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    if (layout.side == DockSide.Right) sidebar()
                }
            }
        }
    }
}
