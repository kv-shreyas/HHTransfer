package com.accord.hhtransfer.ui.smartnav

import com.accord.hhtransfer.presentation.tools.ScreenMirrorViewModel
import com.accord.hhtransfer.presentation.tools.BistToolViewModel
import com.accord.hhtransfer.presentation.tools.OthersToolViewModel
import com.accord.hhtransfer.presentation.tools.AntennaInfoViewModel
import com.accord.hhtransfer.presentation.tools.BatteryReportViewModel
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.accord.hhtransfer.presentation.common.asString
import com.accord.hhtransfer.presentation.credentials.DeviceCredentialsViewModel
import com.accord.hhtransfer.presentation.devicemanagement.DeviceDatabaseViewModel
import com.accord.hhtransfer.presentation.devicemanagement.DeviceFilesViewModel
import com.accord.hhtransfer.presentation.devicemanagement.DeviceInfoViewModel
import com.accord.hhtransfer.presentation.devicemanagement.DeviceStorageViewModel
import com.accord.hhtransfer.presentation.maps.CombineViewModel
import com.accord.hhtransfer.presentation.maps.MapGenerationViewModel
import com.accord.hhtransfer.presentation.maps.MapInfoViewModel
import com.accord.hhtransfer.presentation.maps.MapViewerViewModel
import com.accord.hhtransfer.presentation.maps.ThemeEditorViewModel
import com.accord.hhtransfer.presentation.navigation.NavigationDataViewModel
import com.accord.hhtransfer.presentation.port.DisplayFormatter
import com.accord.hhtransfer.presentation.smartnav.SmartNavTask
import com.accord.hhtransfer.presentation.smartnav.SmartNavViewModel
import com.accord.hhtransfer.presentation.tools.ScreenshotToolViewModel
import com.accord.hhtransfer.presentation.tools.ToolsViewModel
import com.accord.hhtransfer.presentation.tools.VerificationToolViewModel
import com.accord.hhtransfer.presentation.tracks.TracksViewModel
import com.accord.hhtransfer.presentation.updates.AppUpdateViewModel
import com.accord.hhtransfer.ui.components.ErrorBanner
import com.accord.hhtransfer.ui.navigation.BackHandler
import com.accord.hhtransfer.ui.navigation.LocalPageActive
import com.accord.hhtransfer.ui.smartnav.clone.ClonePage
import com.accord.hhtransfer.ui.smartnav.clone.CloneSummary
import com.accord.hhtransfer.ui.smartnav.common.LocalBackLabel
import com.accord.hhtransfer.ui.smartnav.common.SmartNavBand
import com.accord.hhtransfer.ui.smartnav.common.TaskBanner
import com.accord.hhtransfer.ui.smartnav.credentials.CredentialsPage
import com.accord.hhtransfer.ui.smartnav.credentials.CredentialsSummary
import com.accord.hhtransfer.ui.smartnav.device.DeviceManagementPage
import com.accord.hhtransfer.ui.smartnav.device.DeviceManagementSummary
import com.accord.hhtransfer.ui.smartnav.generation.GenerationSummary
import com.accord.hhtransfer.ui.smartnav.generation.MapGenerationPage
import com.accord.hhtransfer.ui.smartnav.maps.CombineMapsPage
import com.accord.hhtransfer.ui.smartnav.maps.CombineNoticeDialog
import com.accord.hhtransfer.ui.smartnav.maps.CombineSummary
import com.accord.hhtransfer.ui.smartnav.maps.MapsBand
import com.accord.hhtransfer.ui.smartnav.maps.MapsPage
import com.accord.hhtransfer.ui.smartnav.maps.StagedSummary
import com.accord.hhtransfer.ui.smartnav.maps.rememberDockState
import com.accord.hhtransfer.ui.smartnav.navigation.NavigationPage
import com.accord.hhtransfer.ui.smartnav.navigation.NavigationSummary
import com.accord.hhtransfer.ui.smartnav.navigation.color
import com.accord.hhtransfer.ui.smartnav.overview.OverviewPage
import com.accord.hhtransfer.ui.smartnav.tools.ToolsPage
import com.accord.hhtransfer.ui.smartnav.tools.ToolsSummary
import com.accord.hhtransfer.ui.smartnav.updates.UpdatesPage
import com.accord.hhtransfer.ui.smartnav.updates.UpdatesSummary
import com.accord.hhtransfer.ui.tracks.TracksPage
import com.accord.hhtransfer.ui.tracks.TracksSummary
import org.jetbrains.compose.resources.stringResource

/** The workspace tools work with no device connected; anything that touches a device needs a target. */
@Composable
fun SmartNavScreen(
    viewModel: SmartNavViewModel,
    mapViewer: MapViewerViewModel,
    themes: ThemeEditorViewModel,
    combine: CombineViewModel,
    /** Combine maps' own map viewer, apart from Map preview's. */
    combineViewer: MapViewerViewModel,
    mapInfo: MapInfoViewModel,
    generation: MapGenerationViewModel,
    /** Map generation's Merge tab: its own combine state and map viewer, apart from Map preview's. */
    mergeCombine: CombineViewModel,
    mergeViewer: MapViewerViewModel,
    tracks: TracksViewModel,
    navigation: NavigationDataViewModel,
    appUpdates: AppUpdateViewModel,
    deviceDatabase: DeviceDatabaseViewModel,
    deviceFiles: DeviceFilesViewModel,
    deviceInfo: DeviceInfoViewModel,
    deviceStorage: DeviceStorageViewModel,
    /** What each device's passwords are, for Credentials. */
    deviceCredentials: DeviceCredentialsViewModel,
    /** The Tools page's search, pins and open tool. */
    tools: ToolsViewModel,
    screenshots: ScreenshotToolViewModel,
    mirror: ScreenMirrorViewModel,
    battery: BatteryReportViewModel,
    antenna: AntennaInfoViewModel,
    others: OthersToolViewModel,
    bist: BistToolViewModel,
    verification: VerificationToolViewModel,
    formatter: DisplayFormatter,
    activeTransfers: Int,
    onOpenTransfers: () -> Unit,
    /** Opens the Settings screen, where both folders are chosen. */
    onOpenSettings: () -> Unit,
    /** This computer's own data: the database, fetched tracks, and Device management's This Computer. */
    workDirectory: String,
) {
    val state by viewModel.state.collectAsState()
    val storageState by deviceStorage.state.collectAsState()
    val deviceCredentialsState by deviceCredentials.state.collectAsState()
    var page by remember { mutableStateOf(SmartNavPage.Overview) }
    // The pages passed through to get here, newest last, so Back returns to where you came from.
    val trail = remember { mutableStateListOf<SmartNavPage>() }
    val open: (SmartNavPage) -> Unit = { next ->
        if (next != page) {
            trail.add(page)
            page = next
        }
    }
    // Up to a page above this one, as the breadcrumb and the Back buttons do. The pages passed through
    // since it are forgotten.
    val goUp: (SmartNavPage) -> Unit = { target ->
        val at = trail.lastIndexOf(target)
        if (at >= 0) while (trail.size > at) trail.removeAt(trail.lastIndex) else trail.clear()
        page = target
    }
    // Alt+Left and the mouse's Back button go back through where you have been. Anything open inside a
    // page (an editor, a replay) answers first; on the Overview it is left to the app.
    BackHandler(page != SmartNavPage.Overview) {
        if (trail.isNotEmpty()) page = trail.removeAt(trail.lastIndex) else page = page.parent ?: SmartNavPage.Overview
    }
    val mapViewerState by mapViewer.state.collectAsState()
    val combineViewerState by combineViewer.state.collectAsState()
    // The Maps pages' side panels: each page keeps where its panel is docked and how wide it is.
    val mapSetsDock = rememberDockState()
    val combineDock = rememberDockState()
    val navigationState by navigation.state.collectAsState()
    val tracksState by tracks.state.collectAsState()

    // The app keeps this screen when another is chosen, so these run again when it is shown, not only
    // when the page changes.
    val shown = LocalPageActive.current
    // Files may have been added to the workspace on disk while another screen was open.
    LaunchedEffect(page, shown) { if (shown) viewModel.reloadWorkspace() }
    // The overview's Track replay card shows how many tracks the work directory has.
    LaunchedEffect(page, workDirectory, shown) { if (shown && page == SmartNavPage.Overview) tracks.refresh(workDirectory) }
    LaunchedEffect(page, workDirectory, shown) {
        if (shown && (page.navigationTab != null || page == SmartNavPage.Overview)) navigation.load(workDirectory)
    }

    state.confirmation?.let { Confirmation(it, viewModel) }
    TaskResultDialogs(state, onOpenTransfers)

    Column(Modifier.fillMaxSize()) {
        // The Overview's own dark band carries the title, the devices and the staging folder, and it runs
        // edge to edge, so it has no bar above it and scrolls by itself.
        if (page == SmartNavPage.Overview) {
            OverviewPage(
                state, formatter, open, onOpenTransfers, navigationState, tracksState, storageState, onOpenSettings,
                onToggleTarget = viewModel::toggleTarget,
                onTickAll = viewModel::selectAllTargets,
                onUntickAll = viewModel::clearTargets,
                activeTransfers = activeTransfers,
                banners = {
                    state.error?.let { ErrorBanner(it.asString(), onDismiss = viewModel::dismissMessage) }
                    state.message?.let { Message(it.asString(), viewModel::dismissMessage) }
                    if (state.isWorking) LinearProgressIndicator(Modifier.fillMaxWidth())
                },
                modifier = Modifier.weight(1f),
            )
            return@Column
        }
        // Maps' three pages (Map preview, Combine maps, Map generation) share their own dark band, with the
        // pages' tabs and the target devices in it, and lay out the whole area. Switching tabs doesn't add
        // to the way back: Back from any of them returns to where Maps was opened from.
        if (page == SmartNavPage.Maps || page == SmartNavPage.MapCombine || page == SmartNavPage.MapGeneration) {
            MapsBand(
                page, state, viewModel,
                onTab = { page = it },
                onOpenOverview = { goUp(SmartNavPage.Overview) },
                onOpenSettings = onOpenSettings,
            ) {
                when (page) {
                    SmartNavPage.MapCombine -> CombineSummary(combine)
                    SmartNavPage.MapGeneration -> GenerationSummary(generation)
                    else -> StagedSummary(state, formatter)
                }
            }
            state.error?.let { Box(Modifier.padding(horizontal = 40.dp).padding(top = 12.dp)) { ErrorBanner(it.asString(), onDismiss = viewModel::dismissMessage) } }
            state.message?.let { Box(Modifier.padding(horizontal = 40.dp).padding(top = 12.dp)) { Message(it.asString(), viewModel::dismissMessage) } }
            Box(Modifier.padding(horizontal = 40.dp)) { TaskBanner(state, SmartNavTask.Maps, onOpenTransfers) }
            if (state.isWorking) LinearProgressIndicator(Modifier.fillMaxWidth())
            when (page) {
                SmartNavPage.MapCombine -> CombineMapsPage(
                    state.offlineMaps, combine, combineViewerState, combineDock, formatter,
                    onMapsChanged = viewModel::reloadWorkspace,
                    // Back to Map preview, showing the map just saved.
                    onFinished = { saved ->
                        saved?.let(mapViewer::open)
                        page = SmartNavPage.Maps
                    },
                    modifier = Modifier.weight(1f),
                )
                SmartNavPage.MapGeneration -> MapGenerationPage(
                    generation, mergeCombine, mergeViewer, state.offlineMaps, state.workspacePath, workDirectory, formatter,
                    onMapsChanged = viewModel::reloadWorkspace,
                    // A made map is previewed like any other, on Map preview.
                    onPreview = { file -> mapViewer.open(file); page = SmartNavPage.Maps },
                    modifier = Modifier.weight(1f),
                )
                else -> MapsPage(state, viewModel, mapViewerState, mapViewer, themes, mapInfo, mapSetsDock, workDirectory, formatter, Modifier.weight(1f))
            }
            CombineNoticeDialog(combine)
            return@Column
        }
        // Waypoints and Routes: each opens from its own Overview card, under the dark band.
        val navigationTab = page.navigationTab
        if (navigationTab != null) {
            LaunchedEffect(navigationTab) { navigation.selectTab(navigationTab) }
            SmartNavBand(
                stringResource(page.title), state, viewModel,
                onOpenOverview = { goUp(SmartNavPage.Overview) },
                onOpenSettings = onOpenSettings,
            ) { NavigationSummary(navigationState, navigationTab) }
            // Drawn once the page's tab is open, so the other screen never shows for a frame.
            if (navigationState.tab == navigationTab) {
                NavigationPage(navigationState, navigation, state.devices, state.targets, state.offlineMaps, mapViewerState, mapViewer, Modifier.weight(1f))
            } else {
                Box(Modifier.weight(1f))
            }
            return@Column
        }
        // Tracks: the tracks here or on a device, the map with the replay, and the selected track, under the dark band.
        if (page == SmartNavPage.Tracks) {
            SmartNavBand(
                stringResource(page.title), state, viewModel,
                onOpenOverview = { goUp(SmartNavPage.Overview) },
                onOpenSettings = onOpenSettings,
            ) { TracksSummary(tracks) }
            TracksPage(tracks, workDirectory, state.devices, state.offlineMaps, mapViewerState, mapViewer, formatter, Modifier.weight(1f))
            return@Column
        }
        // App & firmware: Update on the Go and Push packages, with the devices beside them, under the dark band.
        if (page == SmartNavPage.Updates) {
            SmartNavBand(
                stringResource(page.title), state, viewModel,
                onOpenOverview = { goUp(SmartNavPage.Overview) },
                onOpenSettings = onOpenSettings,
            ) { UpdatesSummary(state) }
            UpdatesPage(state, viewModel, appUpdates, deviceInfo, formatter, onOpenTransfers, Modifier.weight(1f))
            return@Column
        }
        // Device management: the work directory and the devices on the left, the chosen one's Info, Database and Files, under the dark band.
        if (page == SmartNavPage.DeviceManagement) {
            SmartNavBand(
                stringResource(page.title), state, viewModel,
                onOpenOverview = { goUp(SmartNavPage.Overview) },
                onOpenSettings = onOpenSettings,
            ) { DeviceManagementSummary(deviceDatabase) }
            DeviceManagementPage(deviceDatabase, deviceFiles, deviceInfo, deviceStorage, workDirectory, formatter, Modifier.weight(1f))
            return@Column
        }
        // Credentials: the passwords and the devices to write them to, side by side under the dark band.
        if (page == SmartNavPage.Credentials) {
            SmartNavBand(
                stringResource(page.title), state, viewModel,
                onOpenOverview = { goUp(SmartNavPage.Overview) },
                onOpenSettings = onOpenSettings,
            ) { CredentialsSummary(state) }
            CredentialsPage(state, viewModel, deviceCredentialsState, deviceCredentials, formatter, onOpenTransfers, Modifier.weight(1f))
            return@Column
        }
        // Tools: every tool as a tile, grouped, with search and pins; a tile opens its tool in place. Under the dark band.
        if (page == SmartNavPage.Tools) {
            SmartNavBand(
                stringResource(page.title), state, viewModel,
                onOpenOverview = { goUp(SmartNavPage.Overview) },
                onOpenSettings = onOpenSettings,
            ) { ToolsSummary() }
            ToolsPage(tools, screenshots, mirror, battery, antenna, others, bist, verification, state, storageState, viewModel, formatter, workDirectory, onOpenTransfers, Modifier.weight(1f))
            return@Column
        }
        // Clone to device: the staging folders to copy and the devices they go to, under the dark band.
        if (page == SmartNavPage.Clone) {
            SmartNavBand(
                stringResource(page.title), state, viewModel,
                onOpenOverview = { goUp(SmartNavPage.Overview) },
                onOpenSettings = onOpenSettings,
            ) { CloneSummary(state) }
            ClonePage(state, viewModel, deviceInfo, formatter, onOpenTransfers, onOpenSettings, onOpenCredentials = { open(SmartNavPage.Credentials) }, Modifier.weight(1f))
            return@Column
        }
        TopBar(
            page, state, activeTransfers, onOpen = goUp, onOpenTransfers = onOpenTransfers,
            onToggleTarget = viewModel::toggleTarget, onTickAll = viewModel::selectAllTargets, onUntickAll = viewModel::clearTargets,
        )
        Box(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()), contentAlignment = Alignment.TopCenter) {
            Column(
                // Task pages keep a readable width.
                Modifier.widthIn(max = 1120.dp).fillMaxWidth().padding(start = 32.dp, end = 32.dp, top = 28.dp, bottom = 48.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                state.error?.let { ErrorBanner(it.asString(), onDismiss = viewModel::dismissMessage) }
                state.message?.let { Message(it.asString(), viewModel::dismissMessage) }
                if (state.isWorking) LinearProgressIndicator(Modifier.fillMaxWidth())
                val backLabel = stringResource(page.parent?.takeIf { it != SmartNavPage.Overview }?.title ?: SmartNavPage.Overview.title)
                CompositionLocalProvider(LocalBackLabel provides backLabel) {
                when (page) {
                    SmartNavPage.Overview, SmartNavPage.Maps, SmartNavPage.MapCombine, SmartNavPage.MapGeneration, SmartNavPage.Waypoints, SmartNavPage.Routes, SmartNavPage.Tracks, SmartNavPage.DeviceManagement, SmartNavPage.Credentials, SmartNavPage.Updates, SmartNavPage.Clone, SmartNavPage.Tools -> Unit
                }
                }
            }
        }
    }
}

/** Where you are, as the breadcrumb's last step: bold, in an accent-tinted pill, and not a link. */
@Composable
internal fun CurrentPage(title: String) {
    Text(
        title,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onPrimaryContainer,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.padding(start = 4.dp)
            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f), MaterialTheme.shapes.small)
            .padding(horizontal = 10.dp, vertical = 5.dp),
    )
}
