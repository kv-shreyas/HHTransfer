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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.accord.hhtransfer.presentation.devicemanagement.DeviceDatabaseViewModel
import com.accord.hhtransfer.presentation.devicemanagement.DeviceFilesViewModel
import com.accord.hhtransfer.presentation.maps.MapViewerViewModel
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

/** Hub and spoke: the overview is the hub, and every task screen has a breadcrumb and a way back to it. */
internal enum class SmartNavPage(val title: String) {
    Overview("Overview"),
    Transfer("File transfer"),
    Clone("Clone to device"),
    Maps("Maps"),
    Credentials("Credentials"),
    Updates("App & firmware updates"),
    Logs("Logs & storage"),
    MapPreview("Map preview"),
    Navigation("Waypoints & routes"),
    Tracks("Track replay"),
    DeviceManagement("Device management");

    /** The page one level up: Clone, Maps and Credentials open from File transfer; map preview from Maps. */
    val parent: SmartNavPage? get() = when (this) {
        Overview -> null
        Clone, Maps, Credentials -> Transfer
        MapPreview -> Maps
        else -> Overview
    }
}

/** The workspace tools work with no device connected; anything that touches a device needs a target. */
@Composable
fun SmartNavScreen(
    viewModel: SmartNavViewModel,
    mapViewer: MapViewerViewModel,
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
    val open: (SmartNavPage) -> Unit = { page = it }
    // Back goes one level up, so Maps and Credentials return to File transfer.
    val back = { page = page.parent ?: SmartNavPage.Overview }
    val mapViewerState by mapViewer.state.collectAsState()
    val navigationState by navigation.state.collectAsState()
    val tracksState by tracks.state.collectAsState()

    // Files may have been added to the workspace on disk while another screen was open.
    LaunchedEffect(page) { viewModel.reloadWorkspace() }
    // The overview's Track replay card shows how many tracks the work directory has.
    LaunchedEffect(page, workDirectory) { if (page == SmartNavPage.Overview) tracks.refresh(workDirectory) }
    LaunchedEffect(page, workDirectory) {
        if (page == SmartNavPage.Navigation || page == SmartNavPage.Overview) navigation.load(workDirectory)
    }

    state.confirmation?.let { Confirmation(it, viewModel) }

    Column(Modifier.fillMaxSize()) {
        TopBar(
            page, state, activeTransfers, onOpen = open, onOpenTransfers = onOpenTransfers,
            onToggleTarget = viewModel::toggleTarget, onTickAll = viewModel::selectAllTargets, onUntickAll = viewModel::clearTargets,
        )
        // The map needs the whole area, so it doesn't sit in the scrolling page column.
        if (page == SmartNavPage.MapPreview) {
            MapPreviewPage(state.offlineMaps, mapViewerState, mapViewer, formatter, Modifier.weight(1f))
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
                // The Overview and File transfer (whose sections sit side by side) may use more of the window; other task pages keep a readable width.
                Modifier.widthIn(max = if (page == SmartNavPage.Overview || page == SmartNavPage.Transfer) 1600.dp else 1120.dp).fillMaxWidth().padding(start = 32.dp, end = 32.dp, top = 28.dp, bottom = 48.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                state.error?.let { ErrorBanner(it, onDismiss = viewModel::dismissMessage) }
                state.message?.let { Message(it, viewModel::dismissMessage) }
                if (state.isWorking) LinearProgressIndicator(Modifier.fillMaxWidth())
                val backLabel = page.parent?.takeIf { it != SmartNavPage.Overview }?.title ?: "Overview"
                CompositionLocalProvider(LocalBackLabel provides backLabel) {
                when (page) {
                    SmartNavPage.Overview -> OverviewPage(state, formatter, open, onOpenTransfers, navigationState, tracksState, onOpenSettings)
                    SmartNavPage.MapPreview, SmartNavPage.Navigation, SmartNavPage.Tracks, SmartNavPage.DeviceManagement -> Unit
                    SmartNavPage.Transfer -> TransferPage(
                        state, viewModel, back,
                        onOpenClone = { open(SmartNavPage.Clone) },
                        onOpenMaps = { open(SmartNavPage.Maps) },
                        onOpenCredentials = { open(SmartNavPage.Credentials) },
                        onOpenSettings = onOpenSettings,
                    )
                    SmartNavPage.Clone -> ClonePage(state, viewModel, back)
                    SmartNavPage.Maps -> MapsPage(state, viewModel, formatter, back) { open(SmartNavPage.MapPreview) }
                    SmartNavPage.Credentials -> CredentialsPage(state, viewModel, back)
                    SmartNavPage.Updates -> UpdatesPage(state, viewModel, appUpdates, formatter, back)
                    SmartNavPage.Logs -> LogsPage(state, viewModel, formatter, back)
                }
                }
            }
        }
    }
}

/** Breadcrumb on the left; how many devices are targeted and the transfer queue on the right. */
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
    Surface(color = MaterialTheme.colorScheme.surfaceContainerLowest) {
        Column {
            Row(
                Modifier.fillMaxWidth().heightIn(min = 60.dp).padding(horizontal = 32.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    // SmartNav / Maps / Map preview: every level above the current page is a link back to it.
                    val trail = generateSequence(page.parent) { it.parent }.toList().asReversed()
                    if (page == SmartNavPage.Overview) {
                        Text("SmartNav", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        trail.forEach { level ->
                            val label = if (level == SmartNavPage.Overview) "SmartNav" else level.title
                            TextButton({ onOpen(level) }, contentPadding = PaddingValues(horizontal = 4.dp)) { Text(label, style = MaterialTheme.typography.labelLarge) }
                            Text("/", color = MaterialTheme.colorScheme.outline)
                        }
                    }
                    if (page != SmartNavPage.Overview) Text(page.title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                }
                if (!showTargets) {
                    val total = state.devices.size
                    HeaderChip(
                        icon = Icons.Outlined.PhoneAndroid,
                        text = if (total == 0) "No devices connected" else "${state.targets.size} of ${plural(total, "device")} targeted",
                        onClick = null,
                    )
                }
                HeaderChip(Icons.Outlined.SwapVert, "Transfers", onOpenTransfers, badge = activeTransfers.takeIf { it > 0 })
            }
            if (showTargets) {
                HorizontalDivider(color = MaterialTheme.colorScheme.surfaceContainer)
                TargetStrip(state, onToggleTarget, onTickAll, onUntickAll)
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }
    }
}

/**
 * The phones every send, push and fetch on this page goes to, to tick and untick without going back
 * to the Overview. Phones are named by where they are plugged in (bus and port), which is what tells
 * identical handhelds apart. Changing targets affects what is started next; transfers already queued
 * carry on to the phones they were started for.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TargetStrip(state: SmartNavUiState, onToggle: (String) -> Unit, onTickAll: () -> Unit, onUntickAll: () -> Unit) {
    val devices = state.devices
    val count = state.targets.size
    val none = devices.isNotEmpty() && count == 0
    Surface(
        color = if (none) HHTheme.colors.warning.container else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        FlowRow(
            Modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            // What this bar is, and how many phones it covers.
            Row(Modifier.padding(end = 6.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(38.dp).background(if (none) HHTheme.colors.warning.content else MaterialTheme.colorScheme.primary, RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        if (none) Icons.Outlined.WarningAmber else Icons.Outlined.PhoneAndroid,
                        contentDescription = null,
                        tint = if (none) Color.White else MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Column {
                    Text("Send to", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text(
                        when {
                            devices.isEmpty() -> "No phones connected"
                            none -> "No phone selected"
                            else -> "$count of ${plural(devices.size, "phone")}"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (none) HHTheme.colors.warning.content else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (devices.isEmpty()) {
                Text(
                    "Connect phones from the sidebar to choose where things go.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            devices.forEach { device ->
                TargetTile(device.targetName, ticked = device.id in state.targetDeviceIds) { onToggle(device.id) }
            }
            if (devices.size > 1) {
                val all = count == devices.size
                TextButton(if (all) onUntickAll else onTickAll, shape = MaterialTheme.shapes.small, contentPadding = PaddingValues(horizontal = 12.dp)) {
                    Icon(if (all) Icons.Outlined.Close else Icons.Outlined.DoneAll, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(6.dp))
                    Text(if (all) "Clear" else "Select all", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

/** One phone, by bus and port: filled with the accent and checked when it is a target. */
@Composable
private fun TargetTile(name: String, ticked: Boolean, onToggle: () -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    val primary = MaterialTheme.colorScheme.primary
    Row(
        Modifier.heightIn(min = 44.dp).clip(shape)
            .background(if (ticked) primary else MaterialTheme.colorScheme.surfaceContainerLowest, shape)
            .border(if (ticked) 2.dp else 1.dp, if (ticked) primary else MaterialTheme.colorScheme.outline, shape)
            .toggleable(ticked, role = Role.Checkbox, onValueChange = { onToggle() })
            .semantics { contentDescription = "$name, ${if (ticked) "selected" else "not selected"}" }
            .padding(start = 10.dp, end = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            if (ticked) Icons.Filled.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
            contentDescription = null,
            tint = if (ticked) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.outline,
            modifier = Modifier.size(20.dp),
        )
        Icon(
            Icons.Outlined.PhoneAndroid,
            contentDescription = null,
            tint = if (ticked) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
        )
        Text(
            name,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = if (ticked) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
        )
    }
}

/** A phone by where it is plugged in; its name only when bus and port aren't known. */
private val com.accord.hhtransfer.domain.model.UsbDevice.targetName: String get() = usbPosition.ifEmpty { name }

@Composable
private fun HeaderChip(icon: ImageVector, text: String, onClick: (() -> Unit)?, badge: Int? = null) {
    val content: @Composable () -> Unit = {
        Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(Modifier.size(8.dp))
        Text(text, style = MaterialTheme.typography.labelLarge)
        badge?.let {
            Spacer(Modifier.size(8.dp))
            Text(
                "$it",
                style = MaterialTheme.typography.labelSmall,
                color = HHTheme.colors.info.content,
                modifier = Modifier.background(HHTheme.colors.info.container, CircleShape).padding(horizontal = 6.dp),
            )
        }
    }
    OutlinedButton(
        onClick = onClick ?: {},
        enabled = onClick != null,
        shape = MaterialTheme.shapes.small,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        contentPadding = PaddingValues(horizontal = 12.dp),
        colors = ButtonDefaults.outlinedButtonColors(
            contentColor = MaterialTheme.colorScheme.secondary,
            disabledContentColor = MaterialTheme.colorScheme.secondary,
        ),
        modifier = Modifier.heightIn(min = 36.dp),
    ) { content() }
}

@Composable
private fun Message(text: String, onDismiss: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().background(HHTheme.colors.success.container, MaterialTheme.shapes.small).padding(start = 14.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text, style = MaterialTheme.typography.bodyMedium, color = HHTheme.colors.success.content, modifier = Modifier.weight(1f).padding(vertical = 10.dp))
        TooltipIconButton(Icons.Outlined.Close, "Dismiss", onDismiss, tint = HHTheme.colors.success.content)
    }
}

@Composable
private fun Confirmation(confirmation: SmartNavConfirmation, viewModel: SmartNavViewModel) {
    when (confirmation) {
        is SmartNavConfirmation.ReplaceDeviceFiles -> ConflictDialog(
            title = "${plural(confirmation.count, "file")} already on the device",
            intro = "${confirmation.summary} These files have the same name in the destination folder.",
            sections = confirmation.conflicts.mapValues { (_, folders) -> folders.mapKeys { displayPath(it.key) } }
                .let { if (it.size == 1) mapOf("" to it.values.single()) else it },
            count = confirmation.count,
            skipLabel = "Skip existing",
            skipHint = "Skip existing keeps what is on each device and copies only new files.",
            onChoice = viewModel::resolveDeviceConflict,
        )
        is SmartNavConfirmation.ReplaceLocalFiles -> ConflictDialog(
            title = "Base files already exist",
            intro = "The workspace already has these files.",
            sections = mapOf("" to mapOf("Workspace" to confirmation.existing)),
            count = confirmation.existing.size,
            skipLabel = "Keep existing",
            skipHint = "Keep existing only adds the files that are missing.",
            onChoice = viewModel::resolveLocalConflict,
        )
    }
}
