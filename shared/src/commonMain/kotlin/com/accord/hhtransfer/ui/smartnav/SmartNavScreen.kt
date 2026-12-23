package com.accord.hhtransfer.ui.smartnav

import androidx.compose.ui.text.style.TextOverflow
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
import com.accord.hhtransfer.ui.navigation.BackHandler
import com.accord.hhtransfer.ui.navigation.LocalPageActive
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.accord.hhtransfer.presentation.devicemanagement.DeviceDatabaseViewModel
import com.accord.hhtransfer.presentation.devicemanagement.DeviceFilesViewModel
import com.accord.hhtransfer.presentation.maps.MapViewerViewModel
import com.accord.hhtransfer.presentation.maps.MapGenerationViewModel
import com.accord.hhtransfer.presentation.maps.MapInfoViewModel
import com.accord.hhtransfer.ui.smartnav.generation.MapGenerationPage
import com.accord.hhtransfer.presentation.maps.CombineViewModel
import com.accord.hhtransfer.presentation.maps.ThemeEditorViewModel
import com.accord.hhtransfer.presentation.tracks.TracksViewModel
import com.accord.hhtransfer.ui.tracks.TracksPage
import com.accord.hhtransfer.presentation.navigation.NavigationDataViewModel
import com.accord.hhtransfer.presentation.updates.AppUpdateViewModel
import com.accord.hhtransfer.presentation.port.DisplayFormatter
import com.accord.hhtransfer.presentation.smartnav.SmartNavViewModel
import com.accord.hhtransfer.ui.components.ErrorBanner
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.smartnav_page_clone
import com.accord.hhtransfer.resources.smartnav_page_credentials
import com.accord.hhtransfer.resources.smartnav_page_device_management
import com.accord.hhtransfer.resources.smartnav_page_logs
import com.accord.hhtransfer.resources.smartnav_page_map_generation
import com.accord.hhtransfer.resources.smartnav_page_map_preview
import com.accord.hhtransfer.resources.smartnav_page_map_transfer
import com.accord.hhtransfer.resources.smartnav_page_maps
import com.accord.hhtransfer.resources.smartnav_page_navigation
import com.accord.hhtransfer.resources.smartnav_page_overview
import com.accord.hhtransfer.resources.smartnav_page_tracks
import com.accord.hhtransfer.resources.smartnav_page_updates
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.StringResource
import com.accord.hhtransfer.presentation.common.asString

/** Hub and spoke: the overview is the hub, and every task screen has a breadcrumb and a way back to it. */
internal enum class SmartNavPage(val title: StringResource) {
    Overview(Res.string.smartnav_page_overview),
    Clone(Res.string.smartnav_page_clone),
    Maps(Res.string.smartnav_page_maps),
    MapTransfer(Res.string.smartnav_page_map_transfer),
    Credentials(Res.string.smartnav_page_credentials),
    Updates(Res.string.smartnav_page_updates),
    Logs(Res.string.smartnav_page_logs),
    MapPreview(Res.string.smartnav_page_map_preview),
    MapGeneration(Res.string.smartnav_page_map_generation),
    Navigation(Res.string.smartnav_page_navigation),
    Tracks(Res.string.smartnav_page_tracks),
    DeviceManagement(Res.string.smartnav_page_device_management);

    /**
     * The page one level up. Every page opens from the Overview, except Map file transfer, Map preview
     * and Map generation, which open from Maps; so no breadcrumb is deeper than SmartNav › Maps › Map preview.
     */
    val parent: SmartNavPage? get() = when (this) {
        Overview -> null
        MapTransfer, MapPreview, MapGeneration -> Maps
        else -> Overview
    }
}

/** The workspace tools work with no device connected; anything that touches a device needs a target. */
@Composable
fun SmartNavScreen(
    viewModel: SmartNavViewModel,
    mapViewer: MapViewerViewModel,
    themes: ThemeEditorViewModel,
    combine: CombineViewModel,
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
    formatter: DisplayFormatter,
    activeTransfers: Int,
    onOpenTransfers: () -> Unit,
    /** Opens the Settings screen, where both folders are chosen. */
    onOpenSettings: () -> Unit,
    /** This computer's own data: the database, fetched tracks, and Device management's This Computer. */
    workDirectory: String,
) {
    val state by viewModel.state.collectAsState()
    var page by remember { mutableStateOf(SmartNavPage.Overview) }
    // The pages passed through to get here, newest last, so Back returns to where you came from: Map
    // preview opened from Map generation goes back to it, not to Maps.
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
    // The Back buttons go one level up: to the Overview, or from Map preview to Maps.
    val back = { goUp(page.parent ?: SmartNavPage.Overview) }
    // Alt+Left and the mouse's Back button go back through where you have been. Anything open inside a
    // page (an editor, a replay) answers first; on the Overview it is left to the app.
    BackHandler(page != SmartNavPage.Overview) {
        if (trail.isNotEmpty()) page = trail.removeAt(trail.lastIndex) else page = page.parent ?: SmartNavPage.Overview
    }
    val mapViewerState by mapViewer.state.collectAsState()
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
        if (shown && (page == SmartNavPage.Navigation || page == SmartNavPage.Overview)) navigation.load(workDirectory)
    }

    state.confirmation?.let { Confirmation(it, viewModel) }
    TaskResultDialogs(state, onOpenTransfers)

    Column(Modifier.fillMaxSize()) {
        // The Overview's own dark band carries the title, the devices and the staging folder, and it runs
        // edge to edge, so it has no bar above it and scrolls by itself.
        if (page == SmartNavPage.Overview) {
            OverviewPage(
                state, formatter, open, onOpenTransfers, navigationState, tracksState, onOpenSettings,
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
        TopBar(
            page, state, activeTransfers, onOpen = goUp, onOpenTransfers = onOpenTransfers,
            onToggleTarget = viewModel::toggleTarget, onTickAll = viewModel::selectAllTargets, onUntickAll = viewModel::clearTargets,
        )
        // The map needs the whole area, so it doesn't sit in the scrolling page column.
        if (page == SmartNavPage.MapPreview) {
            MapPreviewPage(state.offlineMaps, mapViewerState, mapViewer, themes, combine, mapInfo, workDirectory, formatter, onMapsChanged = viewModel::reloadWorkspace, modifier = Modifier.weight(1f))
            return@Column
        }
        if (page == SmartNavPage.MapGeneration) {
            MapGenerationPage(
                generation, mergeCombine, mergeViewer, state.offlineMaps, state.workspacePath, workDirectory, formatter,
                onBack = back,
                onMapsChanged = viewModel::reloadWorkspace,
                // A made map is previewed like any other, on Map preview.
                onPreview = { file -> mapViewer.open(file); open(SmartNavPage.MapPreview) },
                modifier = Modifier.weight(1f),
            )
            return@Column
        }
        if (page == SmartNavPage.Tracks) {
            TracksPage(tracks, workDirectory, state.targets, state.offlineMaps, mapViewerState, mapViewer, formatter, Modifier.weight(1f))
            return@Column
        }
        if (page == SmartNavPage.DeviceManagement) {
            DeviceManagementPage(deviceDatabase, deviceFiles, workDirectory, formatter, onBack = back, modifier = Modifier.weight(1f))
            return@Column
        }
        if (page == SmartNavPage.Navigation) {
            NavigationPage(navigationState, navigation, state.targets, state.offlineMaps, mapViewerState, mapViewer, formatter, Modifier.weight(1f))
            return@Column
        }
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
                    SmartNavPage.Overview, SmartNavPage.MapPreview, SmartNavPage.MapGeneration, SmartNavPage.Navigation, SmartNavPage.Tracks, SmartNavPage.DeviceManagement -> Unit
                    SmartNavPage.Clone -> ClonePage(state, viewModel, back, onOpenTransfers, onOpenSettings)
                    SmartNavPage.Maps -> MapsPage(
                        state, formatter, back, onOpenTransfers,
                        onOpenTransfer = { open(SmartNavPage.MapTransfer) },
                        onOpenPreview = { open(SmartNavPage.MapPreview) },
                        onOpenGeneration = { open(SmartNavPage.MapGeneration) },
                    )
                    SmartNavPage.MapTransfer -> MapTransferPage(state, viewModel, formatter, back, onOpenTransfers)
                    SmartNavPage.Credentials -> CredentialsPage(state, viewModel, back, onOpenTransfers)
                    SmartNavPage.Updates -> UpdatesPage(state, viewModel, appUpdates, formatter, back)
                    SmartNavPage.Logs -> LogsPage(state, viewModel, formatter, back)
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
