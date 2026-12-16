package com.accord.hhtransfer.ui

import com.accord.hhtransfer.presentation.updates.SecureQtUpdateViewModel
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.InstallDesktop
import androidx.compose.material.icons.outlined.KeyboardDoubleArrowLeft
import androidx.compose.material.icons.outlined.KeyboardDoubleArrowRight
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SwitchLeft
import androidx.compose.material.icons.outlined.SwitchRight
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.foundation.focusable
import androidx.compose.ui.layout.layout
import com.accord.hhtransfer.ui.navigation.BackDispatcher
import com.accord.hhtransfer.ui.navigation.BackHandler
import com.accord.hhtransfer.ui.navigation.LocalBackDispatcher
import com.accord.hhtransfer.ui.navigation.LocalPageActive
import com.accord.hhtransfer.ui.navigation.handleBackInput
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.accord.hhtransfer.presentation.command.CommandViewModel
import com.accord.hhtransfer.domain.model.ConnectionState
import com.accord.hhtransfer.presentation.connection.ConnectionUiState
import com.accord.hhtransfer.presentation.connection.ConnectionViewModel
import com.accord.hhtransfer.presentation.files.FileBrowserViewModel
import com.accord.hhtransfer.presentation.maps.MapViewerViewModel
import com.accord.hhtransfer.presentation.maps.MapGenerationViewModel
import com.accord.hhtransfer.presentation.maps.MapInfoViewModel
import com.accord.hhtransfer.presentation.maps.CombineViewModel
import com.accord.hhtransfer.presentation.maps.ThemeEditorViewModel
import com.accord.hhtransfer.presentation.tracks.TracksViewModel
import com.accord.hhtransfer.presentation.navigation.NavigationDataViewModel
import com.accord.hhtransfer.presentation.updates.AppUpdateViewModel
import com.accord.hhtransfer.presentation.devicemanagement.DeviceDatabaseViewModel
import com.accord.hhtransfer.presentation.devicemanagement.DeviceFilesViewModel
import com.accord.hhtransfer.presentation.port.DisplayFormatter
import com.accord.hhtransfer.domain.model.ThemeMode
import com.accord.hhtransfer.presentation.settings.SettingsViewModel
import com.accord.hhtransfer.presentation.smartnav.SmartNavViewModel
import com.accord.hhtransfer.presentation.tools.FlashStationUiState
import com.accord.hhtransfer.presentation.tools.FlashStationViewModel
import com.accord.hhtransfer.presentation.transfer.DeviceTransferActivity
import com.accord.hhtransfer.presentation.transfer.TransferViewModel
import com.accord.hhtransfer.presentation.transfer.byDevice
import com.accord.hhtransfer.presentation.auth.ChangePasswordViewModel
import com.accord.hhtransfer.presentation.auth.LoginViewModel
import com.accord.hhtransfer.domain.auth.AccessPolicy
import com.accord.hhtransfer.domain.auth.SessionManager
import com.accord.hhtransfer.ui.auth.LocalSignedIn
import com.accord.hhtransfer.ui.auth.canUse
import com.accord.hhtransfer.domain.model.Feature
import com.accord.hhtransfer.ui.auth.LoginScreen
import com.accord.hhtransfer.ui.auth.SignedIn
import com.accord.hhtransfer.ui.command.CommandScreen
import androidx.compose.foundation.border
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.runtime.CompositionLocalProvider
import com.accord.hhtransfer.ui.connection.ConnectionPanel
import com.accord.hhtransfer.ui.connection.SidebarTargets
import com.accord.hhtransfer.ui.dock.DockSide
import com.accord.hhtransfer.ui.dock.SidebarLayout
import com.accord.hhtransfer.ui.dock.SidebarLayoutStore
import com.accord.hhtransfer.ui.dock.horizontalResizeCursor
import com.accord.hhtransfer.ui.files.FileBrowserScreen
import com.accord.hhtransfer.ui.settings.SettingsScreen
import com.accord.hhtransfer.ui.smartnav.SmartNavScreen
import com.accord.hhtransfer.ui.theme.HHTransferTheme
import com.accord.hhtransfer.ui.theme.SidebarColors
import com.accord.hhtransfer.ui.components.BrandLogo
import com.accord.hhtransfer.ui.transfer.TransferScreen
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.graphics.SolidColor

/**
 * The pages of the app. A page with a [feature] is only shown to roles that may use it (see
 * [availableDestinations]); the others are always shown.
 */
private enum class Destination(val title: String, val icon: ImageVector, val feature: Feature? = null) {
    Files("Files", Icons.Outlined.FolderOpen, Feature.FileExplorer),
    SmartNav("SmartNav", Icons.Outlined.Explore),

    Transfers("Transfers", Icons.Outlined.SwapVert),
    //Commands("Commands", Icons.Outlined.Terminal),
    Settings("Settings", Icons.Outlined.Settings),
}

/** The pages the signed-in role may use, in order. */
@Composable
private fun availableDestinations(): List<Destination> =
    Destination.entries.filter { it.feature == null || canUse(it.feature) }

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
    transferViewModel: TransferViewModel,
    commandViewModel: CommandViewModel,
    smartNavViewModel: SmartNavViewModel,
    mapViewerViewModel: MapViewerViewModel,
    themeEditorViewModel: ThemeEditorViewModel,
    combineViewModel: CombineViewModel,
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
    secureQtUpdateViewModel: SecureQtUpdateViewModel,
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
    // The one source of SmartNav's target phones: the sidebar ticks them, SmartNavViewModel keeps them.
    val smartNav by smartNavViewModel.state.collectAsState()
    val targetIds by remember { derivedStateOf { smartNav.targetDeviceIds } }
    val darkTheme = when (settings.settings.themeMode) {
        ThemeMode.System -> isSystemInDarkTheme()
        ThemeMode.Light -> false
        ThemeMode.Dark -> true
    }
    // The phone Files and Commands work on. Others may be connected too, for transfers and SmartNav.
    val activeDevice = connection.activeDevice
    val activeTransfers = transfers.count { !it.status.isFinished }
    // Each phone's share of the queue, by device ID, for its progress in the sidebar.
    val transfersByDevice = remember(transfers) { transfers.byDevice().associateBy { it.deviceId } }
    var destination by remember { mutableStateOf(Destination.Files) }
    var layout by remember { mutableStateOf(SidebarLayoutStore.load()) }
    fun changeLayout(next: SidebarLayout, persist: Boolean = true) {
        layout = next
        if (persist) SidebarLayoutStore.save(next)
    }

    LaunchedEffect(activeDevice?.id) {
        fileBrowserViewModel.showDevice(activeDevice?.id)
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
                            onResize = { changeLayout(it, persist = false) },
                            onResizeDone = { SidebarLayoutStore.save(layout) },
                            selected = shown,
                            activeTransfers = activeTransfers,
                            connection = connection,
                            transfersByDevice = transfersByDevice,
                            flashStation = flashStation,
                            onOpenFlashStation = flashStationViewModel::open,
                            onNavigate = navigate,
                            onSelectDevice = connectionViewModel::selectDevice,
                        ) {
                            ConnectionPanel(
                                state = connection,
                                onSelectDevice = connectionViewModel::selectDevice,
                                onConnect = connectionViewModel::connect,
                                onConnectAll = connectionViewModel::connectAll,
                                onDisconnect = connectionViewModel::disconnect,
                                modifier = Modifier.weight(1f),
                                transfers = transfersByDevice,
                                targets = if (shown == Destination.SmartNav) {
                                    SidebarTargets(
                                        ticked = targetIds,
                                        onToggle = smartNavViewModel::toggleTarget,
                                        onTickAll = smartNavViewModel::selectAllTargets,
                                        onUntickAll = smartNavViewModel::clearTargets,
                                    )
                                } else {
                                    null
                                },
                            )
                        }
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
                                            Destination.Files -> FileBrowserScreen(
                                                viewModel = fileBrowserViewModel,
                                                transferViewModel = transferViewModel,
                                                formatter = formatter,
                                                device = activeDevice,
                                            )
                                            Destination.Transfers -> TransferScreen(transferViewModel, formatter, connection.devices)
                                            //Destination.Commands -> CommandScreen(commandViewModel, device = activeDevice)
                                            Destination.SmartNav -> SmartNavScreen(
                                                smartNavViewModel,
                                                mapViewerViewModel,
                                                themeEditorViewModel,
                                                combineViewModel,
                                                mapInfoViewModel,
                                                mapGenerationViewModel,
                                                mergeCombineViewModel,
                                                mergeMapViewerViewModel,
                                                tracksViewModel,
                                                navigationViewModel,
                                                appUpdateViewModel,
                                                deviceDatabaseViewModel,
                                                deviceFilesViewModel,
                                                formatter,
                                                activeTransfers = activeTransfers,
                                                onOpenTransfers = { navigate(Destination.Transfers) },
                                                onOpenSettings = { navigate(Destination.Settings) },
                                                workDirectory = settings.workDirectory,
                                            )
                                            Destination.Settings -> SettingsScreen(settingsViewModel, smartNavViewModel, darkTheme, onExit, secureQtUpdateViewModel, formatter, changePasswordViewModel)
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

/**
 * The sidebar, dockable: on the left or right edge, expanded or collapsed to an icon rail, and
 * resizable by dragging its inner edge. The layout is kept between runs.
 */
@Composable
private fun DockedSidebar(
    layout: SidebarLayout,
    onLayoutChange: (SidebarLayout) -> Unit,
    /** Called while the edge is dragged; [onResizeDone] when let go, to keep the final width. */
    onResize: (SidebarLayout) -> Unit,
    onResizeDone: () -> Unit,
    selected: Destination,
    activeTransfers: Int,
    connection: ConnectionUiState,
    transfersByDevice: Map<String, DeviceTransferActivity>,
    flashStation: FlashStationUiState,
    onOpenFlashStation: () -> Unit,
    onNavigate: (Destination) -> Unit,
    onSelectDevice: (String) -> Unit,
    devices: @Composable ColumnScope.() -> Unit,
) {
    var dragging by remember { mutableStateOf(false) }
    val targetWidth = if (layout.collapsed) SidebarLayout.RAIL_WIDTH_DP.dp else layout.widthDp.dp
    // Follow the pointer exactly while dragging; slide when collapsing or expanding.
    val width by animateDpAsState(targetWidth, if (dragging) snap() else tween(180), label = "sidebarWidth")
    val density = LocalDensity.current
    val currentLayout by rememberUpdatedState(layout)
    val dragState = rememberDraggableState { deltaPx ->
        onResize(currentLayout.resizedBy(with(density) { deltaPx.toDp().value }))
    }
    val innerEdge = if (layout.side == DockSide.Left) Alignment.CenterEnd else Alignment.CenterStart

    Box(Modifier.width(width).fillMaxHeight().background(SidebarColors.surface)) {
        if (layout.collapsed) {
            SidebarRail(layout, onLayoutChange, selected, activeTransfers, connection, transfersByDevice, flashStation, onOpenFlashStation, onNavigate, onSelectDevice)
        } else {
            Sidebar(layout, onLayoutChange, selected, activeTransfers, flashStation, onOpenFlashStation, onNavigate, devices)
        }
        // A hairline along the inner edge, so the ink sidebar ends cleanly against the canvas.
        Box(Modifier.align(innerEdge).width(1.dp).fillMaxHeight().background(SidebarColors.divider))
        // The inner edge: drag it to resize; the cursor changes over it.
        if (!layout.collapsed) {
            Box(
                Modifier.align(innerEdge)
                    .width(6.dp).fillMaxHeight()
                    .horizontalResizeCursor()
                    .semantics { contentDescription = "Resize sidebar" }
                    .draggable(
                        dragState,
                        Orientation.Horizontal,
                        onDragStarted = { dragging = true },
                        onDragStopped = {
                            dragging = false
                            onResizeDone()
                        },
                    ),
            )
        }
    }
}

/** The dock controls: collapse towards the docked edge, and move to the other edge. */
@Composable
private fun DockButtons(layout: SidebarLayout, onLayoutChange: (SidebarLayout) -> Unit, vertical: Boolean) {
    val collapseIcon = when {
        // Collapsing points at the docked edge; expanding points away from it.
        layout.collapsed == (layout.side == DockSide.Left) -> Icons.Outlined.KeyboardDoubleArrowRight
        else -> Icons.Outlined.KeyboardDoubleArrowLeft
    }
    val moveIcon = if (layout.side == DockSide.Left) Icons.Outlined.SwitchRight else Icons.Outlined.SwitchLeft
    val buttons: @Composable () -> Unit = {
        SidebarIconButton(collapseIcon, if (layout.collapsed) "Expand sidebar" else "Collapse sidebar") { onLayoutChange(layout.toggledCollapsed()) }
        SidebarIconButton(moveIcon, if (layout.side == DockSide.Left) "Dock sidebar on the right" else "Dock sidebar on the left") {
            onLayoutChange(layout.movedToOtherSide())
        }
    }
    if (vertical) Column(horizontalAlignment = Alignment.CenterHorizontally) { buttons() } else Row { buttons() }
}

/** A small icon button on the ink, named by a tooltip as well as for screen readers. */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun SidebarIconButton(icon: ImageVector, description: String, onClick: () -> Unit) {
    TooltipBox(
        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Below),
        tooltip = { PlainTooltip { Text(description) } },
        state = rememberTooltipState(),
    ) {
        IconButton(
            onClick,
            modifier = Modifier.size(32.dp),
            colors = IconButtonDefaults.iconButtonColors(contentColor = SidebarColors.textMuted),
        ) {
            Icon(icon, contentDescription = description, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun SidebarLogo(compact: Boolean = false) {
    // The sidebar is always ink, so the logo with light text, straight on it; smaller on the rail.
    BrandLogo(maxWidth = if (compact) 48.dp else 92.dp, onDark = true)
}

/** A count on the ink, in the accent: the Transfers badge. */
@Composable
private fun CountBadge(count: Int, modifier: Modifier = Modifier) {
    Text(
        "$count",
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.SemiBold,
        color = SidebarColors.textStrong,
        modifier = modifier.background(SidebarColors.logo, CircleShape).padding(horizontal = 6.dp, vertical = 1.dp),
    )
}

/** The selected item's fill: one flat accent tint, lighter than the sidebar so the selection shows. */
@Composable
private fun selectedFill(): Brush = SolidColor(SidebarColors.selected)

/**
 * One row of the expanded sidebar: an accent bar on its outer edge and a tint while selected, a
 * softer tint on hover. Used for the pages and for the Flash Station, so they all look and act alike.
 */
@Composable
private fun SidebarNavItem(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    role: Role = Role.Tab,
    dimmed: Boolean = false,
    trailing: @Composable () -> Unit = {},
) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val background by animateColorAsState(
        when {
            selected -> Color.Transparent
            hovered -> SidebarColors.card
            else -> Color.Transparent
        },
        label = "navItem",
    )
    val content = when {
        selected -> SidebarColors.textStrong
        dimmed -> SidebarColors.textMuted
        else -> SidebarColors.text
    }
    Row(
        Modifier.fillMaxWidth().height(40.dp).clip(MaterialTheme.shapes.small).background(background)
            .then(if (selected) Modifier.background(selectedFill()) else Modifier)
            .selectable(selected, interactionSource = interaction, indication = LocalIndication.current, role = role, onClick = onClick)
            .padding(end = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.width(3.dp).height(20.dp)
                .background(if (selected) SidebarColors.activeIcon else Color.Transparent, RoundedCornerShape(topEnd = 2.dp, bottomEnd = 2.dp)),
        )
        Icon(icon, contentDescription = null, tint = if (selected) SidebarColors.activeIcon else content, modifier = Modifier.padding(start = 11.dp, end = 12.dp).size(18.dp))
        Text(
            label,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = content,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        trailing()
    }
}

/**
 * One button of the collapsed rail: a tooltip names it, and the selected page gets the same accent
 * bar the expanded sidebar uses, on the rail's edge.
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun RailButton(
    icon: ImageVector,
    description: String,
    selected: Boolean,
    onClick: () -> Unit,
    tint: Color = if (selected) SidebarColors.activeIcon else SidebarColors.text,
    overlay: @Composable BoxScope.() -> Unit = {},
) {
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Box(
            Modifier.align(Alignment.CenterStart).width(3.dp).height(22.dp)
                .background(if (selected) SidebarColors.activeIcon else Color.Transparent, RoundedCornerShape(topEnd = 2.dp, bottomEnd = 2.dp)),
        )
        TooltipBox(
            positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Right),
            tooltip = { PlainTooltip { Text(description) } },
            state = rememberTooltipState(),
        ) {
            Box {
                IconButton(
                    onClick = onClick,
                    modifier = Modifier.size(42.dp).clip(MaterialTheme.shapes.small)
                        .then(if (selected) Modifier.background(selectedFill()) else Modifier),
                    colors = IconButtonDefaults.iconButtonColors(contentColor = tint),
                ) {
                    Icon(icon, contentDescription = description, modifier = Modifier.size(20.dp))
                }
                overlay()
            }
        }
    }
}

/** A small status dot ringed in the sidebar colour, for the corner of a rail button. */
@Composable
private fun BoxScope.CornerDot(color: Color) {
    Box(
        Modifier.align(Alignment.BottomEnd).offset(x = (-6).dp, y = (-6).dp).size(10.dp)
            .background(SidebarColors.surface, CircleShape).padding(2.dp)
            .background(color, CircleShape),
    )
}

/** The collapsed sidebar: logo, page icons, the Flash Station, and a button per phone. */
@Composable
private fun SidebarRail(
    layout: SidebarLayout,
    onLayoutChange: (SidebarLayout) -> Unit,
    selected: Destination,
    activeTransfers: Int,
    connection: ConnectionUiState,
    transfersByDevice: Map<String, DeviceTransferActivity>,
    flashStation: FlashStationUiState,
    onOpenFlashStation: () -> Unit,
    onNavigate: (Destination) -> Unit,
    onSelectDevice: (String) -> Unit,
) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        SidebarLogo(compact = true)
        DockButtons(layout, onLayoutChange, vertical = true)
        RailDivider()
        availableDestinations().forEach { item ->
            RailButton(item.icon, item.title, selected = item == selected, onClick = { onNavigate(item) }) {
                if (item == Destination.Transfers && activeTransfers > 0) {
                    CountBadge(activeTransfers, Modifier.align(Alignment.TopEnd).offset(x = 4.dp, y = (-2).dp))
                }
            }
        }
        RailDivider()
        RailButton(
            Icons.Outlined.InstallDesktop,
            flashStation.message ?: flashStationTooltip(flashStation),
            selected = false,
            onClick = onOpenFlashStation,
            tint = if (flashStation.isAvailable) SidebarColors.text else SidebarColors.textMuted,
        ) {
            if (flashStation.isRunning) CornerDot(SidebarColors.online)
        }
        if (connection.devices.isNotEmpty()) RailDivider()
        // One button per phone: picks the active phone; a green dot when its secure link is up.
        connection.devices.forEach { device ->
            val isSelected = device.id == connection.selectedDeviceId
            val activity = transfersByDevice[device.id]?.takeIf { it.isActive }
            val status = when {
                activity != null -> "transferring, ${(activity.batchFraction * 100).toInt()}%"
                device.isConnected -> "connected"
                device.connection == ConnectionState.Connecting -> "connecting"
                else -> "not connected"
            }
            RailButton(
                Icons.Outlined.PhoneAndroid,
                "${device.label} · $status",
                selected = isSelected,
                onClick = { onSelectDevice(device.id) },
                tint = if (isSelected) SidebarColors.textStrong else SidebarColors.text,
            ) {
                // While the phone transfers, a ring around it fills with the batch's progress.
                if (activity != null) {
                    CircularProgressIndicator(
                        progress = { activity.batchFraction },
                        modifier = Modifier.size(42.dp).padding(2.dp),
                        color = SidebarColors.activeIcon,
                        trackColor = SidebarColors.cardBorder,
                        strokeWidth = 2.dp,
                        gapSize = 0.dp,
                    )
                }
                CornerDot(if (device.isConnected) SidebarColors.online else SidebarColors.textMuted)
            }
        }
        LocalSignedIn.current?.let { account ->
            RailDivider()
            RailButton(
                Icons.AutoMirrored.Outlined.Logout,
                "Sign out (${account.session.role.label})",
                selected = false,
                onClick = account.signOut,
            )
        }
    }
}

@Composable
private fun RailDivider() {
    HorizontalDivider(Modifier.padding(horizontal = 14.dp, vertical = 6.dp), color = SidebarColors.divider)
}

/** The ink sidebar: dark in light and dark mode alike. */
@Composable
private fun Sidebar(
    layout: SidebarLayout,
    onLayoutChange: (SidebarLayout) -> Unit,
    selected: Destination,
    activeTransfers: Int,
    flashStation: FlashStationUiState,
    onOpenFlashStation: () -> Unit,
    onNavigate: (Destination) -> Unit,
    devices: @Composable ColumnScope.() -> Unit,
) {
    Column(Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 16.dp)) {
        // Brand on the left, the dock controls on the right of the same row.
        Row(
            Modifier.fillMaxWidth().padding(start = 6.dp, bottom = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SidebarLogo()
            Text(
                "HHTransfer",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = SidebarColors.textStrong,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            DockButtons(layout, onLayoutChange, vertical = false)
        }

        SidebarLabel("Workspace")
        Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            availableDestinations().forEach { item ->
                SidebarNavItem(item.icon, item.title, selected = item == selected, onClick = { onNavigate(item) }) {
                    if (item == Destination.Transfers && activeTransfers > 0) CountBadge(activeTransfers)
                }
            }
        }

        SidebarLabel("Tools", Modifier.padding(top = 16.dp))
        FlashStationItem(flashStation, onOpenFlashStation)

        HorizontalDivider(Modifier.padding(horizontal = 4.dp, vertical = 16.dp), color = SidebarColors.divider)
        devices()
        LocalSignedIn.current?.let { AccountFooter(it) }
    }
}

/** Who is signed in, at the foot of the sidebar, with the way to sign out. */
@Composable
private fun AccountFooter(account: SignedIn) {
    val shape = RoundedCornerShape(12.dp)
    Row(
        Modifier.padding(top = 12.dp).fillMaxWidth()
            .background(SidebarColors.cardSubtle, shape)
            .border(1.dp, SidebarColors.cardBorder, shape)
            .padding(start = 10.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(32.dp).background(SidebarColors.logo, CircleShape), contentAlignment = Alignment.Center) {
            Text(
                account.session.role.label.take(1).uppercase(),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = SidebarColors.textStrong,
            )
        }
        Column(Modifier.weight(1f)) {
            Text(
                account.session.role.label,
                style = MaterialTheme.typography.titleSmall,
                color = if (account.session.isDeveloper) SidebarColors.link else SidebarColors.textStrong,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text("Signed in", style = MaterialTheme.typography.labelSmall, color = SidebarColors.textMuted)
        }
        SidebarIconButton(Icons.AutoMirrored.Outlined.Logout, "Sign out", account.signOut)
    }
}

/**
 * The OS Flash Station, a separate program: opens it, or raises its window when it is already open.
 * Says whether it is running, or why it can't run here.
 */
@Composable
private fun FlashStationItem(state: FlashStationUiState, onOpen: () -> Unit) {
    Column {
        SidebarNavItem(
            Icons.Outlined.InstallDesktop, "OS Flash Station",
            selected = false, onClick = onOpen, role = Role.Button, dimmed = !state.isAvailable,
        ) {
            when {
                state.isRunning -> Row(
                    Modifier.background(SidebarColors.encrypted.container, CircleShape).padding(horizontal = 7.dp, vertical = 1.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(6.dp).background(SidebarColors.online, CircleShape))
                    Text("Running", style = MaterialTheme.typography.labelSmall, color = SidebarColors.encrypted.content)
                }
                !state.isAvailable -> Text("Unavailable", style = MaterialTheme.typography.labelSmall, color = SidebarColors.textMuted)
                else -> Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = "Opens in its own window", tint = SidebarColors.textMuted, modifier = Modifier.size(14.dp))
            }
        }
        state.message?.let { message ->
            Text(
                message,
                style = MaterialTheme.typography.bodySmall,
                color = if (state.isError) SidebarColors.error else SidebarColors.textMuted,
                modifier = Modifier.padding(start = 14.dp, end = 12.dp, top = 2.dp, bottom = 4.dp),
            )
        }
    }
}

private fun flashStationTooltip(state: FlashStationUiState): String = when {
    state.isRunning -> "OS Flash Station · running; click to bring it to the front"
    !state.isAvailable -> "OS Flash Station · ${state.unavailableReason}"
    else -> "OS Flash Station · opens in its own window"
}

@Composable
internal fun SidebarLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.SemiBold,
        color = SidebarColors.textMuted,
        modifier = modifier.padding(start = 14.dp, end = 12.dp, top = 4.dp, bottom = 8.dp),
    )
}
