package com.accord.hhtransfer.ui.smartnav

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.draw.clip
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.outlined.DoneAll
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.border
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.material3.FilterChip
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.accord.hhtransfer.presentation.smartnav.SmartNavConfirmation
import com.accord.hhtransfer.presentation.smartnav.SmartNavUiState
import com.accord.hhtransfer.presentation.smartnav.SmartNavViewModel
import com.accord.hhtransfer.ui.components.ErrorBanner
import com.accord.hhtransfer.ui.components.TooltipIconButton
import com.accord.hhtransfer.ui.theme.HHTheme
import androidx.compose.animation.animateColorAsState
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import com.accord.hhtransfer.ui.theme.Tone
import com.accord.hhtransfer.ui.components.dialog.AppDialog
import com.accord.hhtransfer.ui.components.dialog.AppDialogHost
import com.accord.hhtransfer.ui.components.dialog.DialogAction
import com.accord.hhtransfer.presentation.smartnav.TaskState
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.common_clear
import com.accord.hhtransfer.resources.common_dismiss
import com.accord.hhtransfer.resources.common_select_all
import com.accord.hhtransfer.resources.common_x_of_y
import com.accord.hhtransfer.resources.settings_base_exists_title
import com.accord.hhtransfer.resources.settings_keep_existing
import com.accord.hhtransfer.resources.settings_keep_existing_hint
import com.accord.hhtransfer.resources.smartnav_files_already_on_device
import com.accord.hhtransfer.resources.smartnav_no_devices
import com.accord.hhtransfer.resources.smartnav_no_phones_connected
import com.accord.hhtransfer.resources.smartnav_none_selected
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
import com.accord.hhtransfer.resources.smartnav_same_name_intro
import com.accord.hhtransfer.resources.smartnav_send_to
import com.accord.hhtransfer.resources.smartnav_skip_existing
import com.accord.hhtransfer.resources.smartnav_skip_existing_hint
import com.accord.hhtransfer.resources.smartnav_targeted_count
import com.accord.hhtransfer.resources.smartnav_transfers
import com.accord.hhtransfer.resources.smartnav_transfers_finished
import com.accord.hhtransfer.resources.smartnav_transfers_not_finished
import com.accord.hhtransfer.resources.smartnav_view_in_transfers
import com.accord.hhtransfer.resources.smartnav_workspace
import com.accord.hhtransfer.resources.smartnav_workspace_has_files
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getPluralString
import com.accord.hhtransfer.resources.count_transfer
import com.accord.hhtransfer.resources.count_file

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
                // The Overview may use more of the window; task pages keep a readable width.
                Modifier.widthIn(max = if (page == SmartNavPage.Overview) 1600.dp else 1120.dp).fillMaxWidth().padding(start = 32.dp, end = 32.dp, top = 28.dp, bottom = 48.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                state.error?.let { ErrorBanner(it, onDismiss = viewModel::dismissMessage) }
                state.message?.let { Message(it, viewModel::dismissMessage) }
                if (state.isWorking) LinearProgressIndicator(Modifier.fillMaxWidth())
                val backLabel = stringResource(page.parent?.takeIf { it != SmartNavPage.Overview }?.title ?: SmartNavPage.Overview.title)
                CompositionLocalProvider(LocalBackLabel provides backLabel) {
                when (page) {
                    SmartNavPage.Overview -> OverviewPage(state, formatter, open, onOpenTransfers, navigationState, tracksState, onOpenSettings)
                    SmartNavPage.MapPreview, SmartNavPage.MapGeneration, SmartNavPage.Navigation, SmartNavPage.Tracks, SmartNavPage.DeviceManagement -> Unit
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

/**
 * The bar over every SmartNav page. One row: the breadcrumb on the left, the target count (on pages
 * without the "Send to" row) and Transfers on the right. Pages that send to phones add a slim
 * "Send to" row of phone chips under it.
 */
@Composable
private fun TopBar(
    page: SmartNavPage,
    state: SmartNavUiState,
    activeTransfers: Int,
    onOpen: (SmartNavPage) -> Unit,
    onOpenTransfers: () -> Unit,
    onToggleTarget: (String) -> Unit,
    onTickAll: () -> Unit,
    onUntickAll: () -> Unit,
) {
    // The Overview has the phone list in its banner; Device management picks a phone of its own.
    val showTargets = page != SmartNavPage.Overview && page != SmartNavPage.DeviceManagement
    // A light, slightly see-through bar that lets the canvas's tint through, with a soft shadow under
    // it instead of a hard rule, so the page reads as scrolling beneath it.
    Surface(color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.9f), shadowElevation = 3.dp) {
        Column {
            Row(
                Modifier.fillMaxWidth().heightIn(min = 60.dp).padding(start = 24.dp, end = 32.dp, top = 10.dp, bottom = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Breadcrumb(page, onOpen, Modifier.weight(1f))
                if (!showTargets) {
                    val total = state.devices.size
                    StatusChip(
                        Icons.Outlined.PhoneAndroid,
                        if (total == 0) stringResource(Res.string.smartnav_no_devices) else stringResource(Res.string.smartnav_targeted_count, state.targets.size, total),
                        tone = if (total > 0 && state.targets.isEmpty()) HHTheme.colors.warning else HHTheme.colors.neutral,
                    )
                }
                TransfersButton(activeTransfers, onOpenTransfers)
            }
            if (showTargets) {
                HorizontalDivider(color = MaterialTheme.colorScheme.surfaceContainer)
                TargetStrip(state, onToggleTarget, onTickAll, onUntickAll)
            }
        }
    }
}

/**
 * SmartNav › Maps › Map preview. Every level above the current page is a link back to it; the current
 * page is bold and not a link.
 */
@Composable
private fun Breadcrumb(page: SmartNavPage, onOpen: (SmartNavPage) -> Unit, modifier: Modifier = Modifier) {
    val trail = generateSequence(page.parent) { it.parent }.toList().asReversed()
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.padding(start = 8.dp, end = 6.dp).size(32.dp).background(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.shapes.small),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Outlined.Explore, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
        }
        if (page == SmartNavPage.Overview) {
            CurrentPage(SMARTNAV_BRAND)
            return@Row
        }
        trail.forEach { level ->
            TextButton({ onOpen(level) }, shape = MaterialTheme.shapes.extraSmall, contentPadding = PaddingValues(horizontal = 6.dp)) {
                Text(if (level == SmartNavPage.Overview) SMARTNAV_BRAND else stringResource(level.title), style = MaterialTheme.typography.titleSmall, color = muted, maxLines = 1)
            }
            Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.outline, modifier = Modifier.size(18.dp))
        }
        CurrentPage(stringResource(page.title))
    }
}

/** Where you are, as the breadcrumb's last step: bold, in an accent-tinted pill, and not a link. */
@Composable
private fun CurrentPage(title: String) {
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

/** A read-only status in a tinted pill, e.g. how many phones are targeted. */
@Composable
private fun StatusChip(icon: ImageVector, text: String, tone: Tone) {
    Row(
        Modifier.heightIn(min = 32.dp).background(tone.container, CircleShape).padding(horizontal = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = tone.content, modifier = Modifier.size(15.dp))
        Text(text, style = MaterialTheme.typography.labelLarge, color = tone.content, maxLines = 1)
    }
}

/** Transfers: outlined when idle; tinted with a count while anything is queued or running. */
@Composable
private fun TransfersButton(active: Int, onClick: () -> Unit) {
    val busy = active > 0
    OutlinedButton(
        onClick = onClick,
        shape = MaterialTheme.shapes.small,
        border = BorderStroke(1.dp, if (busy) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outline),
        contentPadding = PaddingValues(start = 12.dp, end = if (busy) 8.dp else 14.dp),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = if (busy) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f) else Color.Transparent,
            contentColor = if (busy) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
        ),
        modifier = Modifier.heightIn(min = 36.dp),
    ) {
        Icon(Icons.Outlined.SwapVert, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(Modifier.size(8.dp))
        Text(stringResource(Res.string.smartnav_transfers), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
        if (busy) {
            Spacer(Modifier.size(8.dp))
            Text(
                "$active",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.background(MaterialTheme.colorScheme.primary, CircleShape).padding(horizontal = 7.dp, vertical = 1.dp),
            )
        }
    }
}

/**
 * The phones every send, push and fetch on this page goes to, to tick and untick without going back
 * to the Overview: "Send to", a count, a chip per phone, and Select all. Phones are named by where they
 * are plugged in (bus and port), which tells identical handhelds apart. Changing targets affects what
 * is started next; transfers already queued carry on to the phones they were started for.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TargetStrip(state: SmartNavUiState, onToggle: (String) -> Unit, onTickAll: () -> Unit, onUntickAll: () -> Unit) {
    val devices = state.devices
    val count = state.targets.size
    val none = devices.isNotEmpty() && count == 0
    val background by animateColorAsState(
        if (none) HHTheme.colors.warning.container.copy(alpha = 0.6f) else MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.5f),
        label = "targetStrip",
    )
    FlowRow(
        Modifier.fillMaxWidth().background(background).padding(horizontal = 32.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        Text(stringResource(Res.string.smartnav_send_to), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
        StatusChip(
            if (none) Icons.Outlined.WarningAmber else Icons.Outlined.PhoneAndroid,
            when {
                devices.isEmpty() -> stringResource(Res.string.smartnav_no_phones_connected)
                none -> stringResource(Res.string.smartnav_none_selected)
                else -> stringResource(Res.string.common_x_of_y, count, devices.size)
            },
            tone = when {
                none -> HHTheme.colors.warning
                devices.isEmpty() -> HHTheme.colors.neutral
                else -> HHTheme.colors.info
            },
        )
        if (devices.isNotEmpty()) {
            Box(Modifier.padding(horizontal = 4.dp).size(width = 1.dp, height = 20.dp).background(MaterialTheme.colorScheme.outlineVariant))
        }
        devices.forEach { device ->
            TargetChip(device.label, ticked = device.id in state.targetDeviceIds) { onToggle(device.id) }
        }
        if (devices.size > 1) {
            val all = count == devices.size
            TextButton(if (all) onUntickAll else onTickAll, shape = MaterialTheme.shapes.small, contentPadding = PaddingValues(horizontal = 10.dp)) {
                Icon(if (all) Icons.Outlined.Close else Icons.Outlined.DoneAll, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.size(6.dp))
                Text(if (all) stringResource(Res.string.common_clear) else stringResource(Res.string.common_select_all), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

/** One phone, by bus and port: tinted in the accent with a tick when it is a target, outlined when not. */
@Composable
private fun TargetChip(name: String, ticked: Boolean, onToggle: () -> Unit) {
    val shape = MaterialTheme.shapes.small
    val primary = MaterialTheme.colorScheme.primary
    val background by animateColorAsState(if (ticked) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLowest, label = "chipBg")
    val border by animateColorAsState(if (ticked) primary else MaterialTheme.colorScheme.outline, label = "chipBorder")
    Row(
        Modifier.heightIn(min = 36.dp).clip(shape)
            .background(background, shape)
            .border(if (ticked) 1.5.dp else 1.dp, border, shape)
            .toggleable(ticked, role = Role.Checkbox, onValueChange = { onToggle() })
            .padding(start = 10.dp, end = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            if (ticked) Icons.Filled.CheckCircle else Icons.Outlined.PhoneAndroid,
            contentDescription = null,
            tint = if (ticked) primary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
        )
        Text(
            name,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = if (ticked) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
        )
    }
}

/**
 * When a job started this session finishes, says so in a dialog: Completed when every transfer
 * worked, Failure when some didn't, with a way to Transfers either way. Only a change from running
 * opens one, so finished jobs don't pop up again when the screen is opened later.
 */
@Composable
private fun TaskResultDialogs(state: SmartNavUiState, onOpenTransfers: () -> Unit) {
    var dialog by remember { mutableStateOf<AppDialog?>(null) }
    var previous by remember { mutableStateOf(state.tasks) }
    LaunchedEffect(state.tasks) {
        val viewTransfers = DialogAction(getString(Res.string.smartnav_view_in_transfers)) {
            dialog = null
            onOpenTransfers()
        }
        state.tasks.forEach { (task, now) ->
            val before = previous[task] as? TaskState.Running ?: return@forEach
            when (now) {
                is TaskState.Done -> dialog = AppDialog.Completed(getString(task.doneTitle), getString(Res.string.smartnav_transfers_finished, getPluralString(Res.plurals.count_transfer, before.total, before.total)), action = viewTransfers)
                is TaskState.Failed -> dialog = AppDialog.Failure(
                    getString(task.failedTitle),
                    getString(Res.string.smartnav_transfers_not_finished, now.failed, getPluralString(Res.plurals.count_transfer, now.total, now.total)),
                    action = viewTransfers,
                )
                else -> Unit
            }
        }
        previous = state.tasks
    }
    AppDialogHost(dialog) { dialog = null }
}

@Composable
private fun Message(text: String, onDismiss: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().background(HHTheme.colors.success.container, MaterialTheme.shapes.small).padding(start = 14.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text, style = MaterialTheme.typography.bodyMedium, color = HHTheme.colors.success.content, modifier = Modifier.weight(1f).padding(vertical = 10.dp))
        TooltipIconButton(Icons.Outlined.Close, stringResource(Res.string.common_dismiss), onDismiss, tint = HHTheme.colors.success.content)
    }
}

@Composable
private fun Confirmation(confirmation: SmartNavConfirmation, viewModel: SmartNavViewModel) {
    when (confirmation) {
        is SmartNavConfirmation.ReplaceDeviceFiles -> ConflictDialog(
            title = stringResource(Res.string.smartnav_files_already_on_device, countOf(Res.plurals.count_file, confirmation.count)),
            intro = stringResource(Res.string.smartnav_same_name_intro, confirmation.summary),
            sections = confirmation.conflicts.mapValues { (_, folders) -> folders.mapKeys { displayPath(it.key) } }
                .let { if (it.size == 1) mapOf("" to it.values.single()) else it },
            count = confirmation.count,
            skipLabel = stringResource(Res.string.smartnav_skip_existing),
            skipHint = stringResource(Res.string.smartnav_skip_existing_hint),
            onChoice = viewModel::resolveDeviceConflict,
        )
        is SmartNavConfirmation.TransferInProgress -> TransferInProgressDialog(
            busy = confirmation.busy,
            action = confirmation.action,
            onClose = { viewModel.resolveTransferInProgress(addToQueue = false) },
            onAddToQueue = { viewModel.resolveTransferInProgress(addToQueue = true) },
        )
        is SmartNavConfirmation.ReplaceLocalFiles -> ConflictDialog(
            title = stringResource(Res.string.settings_base_exists_title),
            intro = stringResource(Res.string.smartnav_workspace_has_files),
            sections = mapOf("" to mapOf(stringResource(Res.string.smartnav_workspace) to confirmation.existing)),
            count = confirmation.existing.size,
            skipLabel = stringResource(Res.string.settings_keep_existing),
            skipHint = stringResource(Res.string.settings_keep_existing_hint),
            onChoice = viewModel::resolveLocalConflict,
        )
    }
}
