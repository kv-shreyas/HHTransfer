package com.accord.hhtransfer.ui.smartnav

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Article
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AddLocationAlt
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Route
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.PhonelinkSetup
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.TravelExplore
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.accord.hhtransfer.domain.model.SmartNavPackage
import com.accord.hhtransfer.domain.model.UsbDevice
import com.accord.hhtransfer.presentation.navigation.NavigationUiState
import com.accord.hhtransfer.presentation.tracks.TrackFetchState
import com.accord.hhtransfer.presentation.tracks.TracksUiState
import com.accord.hhtransfer.presentation.port.DisplayFormatter
import com.accord.hhtransfer.presentation.smartnav.SmartNavTask
import com.accord.hhtransfer.presentation.smartnav.SmartNavUiState
import com.accord.hhtransfer.presentation.smartnav.SmartNavViewModel
import com.accord.hhtransfer.presentation.smartnav.TaskState
import com.accord.hhtransfer.presentation.transfer.TransferItem
import com.accord.hhtransfer.presentation.transfer.TransferStatus
import com.accord.hhtransfer.ui.theme.HHTheme
import com.accord.hhtransfer.ui.theme.SidebarColors
import com.accord.hhtransfer.ui.theme.Tone

/**
 * The SmartNav hub: who gets the changes (workspace and phones, in the banner), then what can be
 * done, as one card per job. Detail lives on each job's own page, so the hub stays short.
 */
@Composable
internal fun OverviewPage(
    state: SmartNavUiState,
    viewModel: SmartNavViewModel,
    formatter: DisplayFormatter,
    open: (SmartNavPage) -> Unit,
    onOpenTransfers: () -> Unit,
    navigation: NavigationUiState,
    tracks: TracksUiState,
    onOpenSettings: () -> Unit,
) {
    Banner(state, viewModel, onOpenSettings)

    Section("Prepare the phones", "Run them in any order. Each one goes to every ticked phone.") {
        Columns(minWidth = 230, balanced = true) {
            listOf<@Composable () -> Unit>(
                {
                    val folders = state.cloneableFolders
                    ActionCard(
                        Icons.Outlined.SwapHoriz, HHTheme.colors.transferTile, "File transfer",
                        "Clone the base folders, then add maps and passwords.",
                        summary = "${plural(folders.size, "folder")} · ${plural(folders.sumOf { it.contentFiles.size }, "file")}",
                        status = { TaskPill(state.task(SmartNavTask.Clone), "Cloned") },
                    ) { open(SmartNavPage.Transfer) }
                },
                {
                    val ready = SmartNavPackage.entries.filter { state.stagedFiles(it) > 0 }
                    ActionCard(
                        Icons.Outlined.Inventory2, HHTheme.colors.updatesTile, "App & firmware",
                        "Push the SmartNav app, Android OS and receiver firmware.",
                        summary = if (ready.isEmpty()) "Nothing staged yet" else "${plural(ready.size, "package")} staged",
                        status = {
                            TaskPill(
                                state.task(SmartNavTask.Updates), "Pushed",
                                idle = if (ready.isEmpty()) null else "${ready.size} ready" to HHTheme.colors.info,
                            )
                        },
                    ) { open(SmartNavPage.Updates) }
                },
                {
                    ActionCard(
                        Icons.Outlined.AddLocationAlt, HHTheme.colors.credentialsTile, "Waypoints & routes",
                        "Plan them on a map, then send them to the phones.",
                        summary = if (navigation.hasDatabase) {
                            "${plural(navigation.waypoints.size, "waypoint")} · ${plural(navigation.routes.size, "route")}"
                        } else {
                            "No database yet"
                        },
                        status = { if (navigation.isPushing) Pill("Pushing", HHTheme.colors.info, dot = true) },
                    ) { open(SmartNavPage.Navigation) }
                },
                {
                    ActionCard(
                        Icons.Outlined.Route, HHTheme.colors.transferTile, "Track replay",
                        "Fetch the phones' track logs, then view and replay them on a map.",
                        summary = tracks.workspaceTracks.size.let { if (it == 0) "No tracks fetched yet" else "${plural(it, "track")} in the workspace" },
                        status = {
                            when {
                                tracks.fetch is TrackFetchState.Running -> Pill("Fetching", HHTheme.colors.info, dot = true)
                                tracks.replay?.playing == true -> Pill("Replaying", HHTheme.colors.info, dot = true)
                            }
                        },
                    ) { open(SmartNavPage.Tracks) }
                },
            )
        }
    }

    Section("Tools", null) {
        Columns(minWidth = 280, balanced = true) {
            listOf<@Composable () -> Unit>(
                {
                    val used = state.storage.values.firstNotNullOfOrNull { it.report }?.totalBytes
                    ToolCard(
                        Icons.AutoMirrored.Outlined.Article, HHTheme.colors.logsTile, "Logs & storage",
                        used?.let { "${formatter.size(it)} used on the phone" } ?: "Pull logs, check space",
                    ) { open(SmartNavPage.Logs) }
                },
                {
                    ToolCard(
                        Icons.Outlined.PhonelinkSetup, HHTheme.colors.info, "Device management",
                        "Database and SmartNav folders, on the desktop or a phone",
                    ) { open(SmartNavPage.DeviceManagement) }
                },
                {
                    val maps = state.offlineMaps.size
                    ToolCard(
                        Icons.Outlined.TravelExplore, HHTheme.colors.mapsTile, "Map preview",
                        if (maps == 0) "No map files staged" else "${plural(maps, "map file")} to look at",
                    ) { open(SmartNavPage.MapPreview) }
                },
            )
        }
    }

    if (state.recentActivity.isNotEmpty()) RecentActivity(state.recentActivity, formatter, onOpenTransfers)
}

// ---- Banner: the workspace and the phones

/** Dark, in the sidebar's ink, so "where from" and "where to" read as the frame for everything below. */
@Composable
private fun Banner(state: SmartNavUiState, viewModel: SmartNavViewModel, onOpenSettings: () -> Unit) {
    InkPanel(
        main = { modifier -> Intro(state, onOpenSettings, modifier) },
        side = { modifier -> Phones(state, viewModel, modifier) },
    )
}

/**
 * A page's dark banner, in the sidebar's ink: [main] on the left and [side] in a 340 dp column on the
 * right, split by a hairline; stacked in a narrow window.
 */
@Composable
internal fun InkPanel(main: @Composable (Modifier) -> Unit, side: @Composable (Modifier) -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    BoxWithConstraints(
        Modifier.fillMaxWidth().background(SidebarColors.background, shape).border(1.dp, SidebarColors.cardBorder, shape),
    ) {
        if (maxWidth > 820.dp) {
            Row(Modifier.padding(28.dp).height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(28.dp)) {
                main(Modifier.weight(1f))
                Box(Modifier.width(1.dp).fillMaxHeight().background(SidebarColors.divider))
                side(Modifier.width(340.dp))
            }
        } else {
            Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(22.dp)) {
                main(Modifier.fillMaxWidth())
                HorizontalDivider(color = SidebarColors.divider)
                side(Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
// The workspace is chosen in Settings; this only shows which one is in use.
private fun Intro(state: SmartNavUiState, onOpenSettings: () -> Unit, modifier: Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("SMARTNAV HANDHELD", style = MaterialTheme.typography.labelSmall, color = SidebarColors.activeIcon)
        Text("Get your handhelds ready", style = MaterialTheme.typography.headlineMedium, color = SidebarColors.textStrong)
        Text(
            "Stage everything in your workspace, then send it to every ticked phone at once.",
            style = MaterialTheme.typography.bodyLarge,
            color = SidebarColors.textSubtle,
        )
        Spacer(Modifier.height(10.dp))
        val path = state.workspacePath.trimEnd('/')
        Row(
            Modifier.background(SidebarColors.card, RoundedCornerShape(10.dp)).border(1.dp, SidebarColors.cardBorder, RoundedCornerShape(10.dp))
                .padding(start = 12.dp, end = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Outlined.Folder, contentDescription = null, tint = SidebarColors.activeIcon, modifier = Modifier.size(18.dp))
            Column(Modifier.weight(1f, fill = false).padding(vertical = 8.dp)) {
                Text(path.substringAfterLast('/').ifEmpty { path }, style = MaterialTheme.typography.titleSmall, color = SidebarColors.textStrong, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(path.substringBeforeLast('/', ""), style = MaterialTheme.typography.bodySmall, color = SidebarColors.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            TextButton(onOpenSettings, contentPadding = PaddingValues(horizontal = 10.dp)) {
                Text("Change", color = SidebarColors.link, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

/** The connected phones as on/off chips: a ticked phone gets every task run from here. */
@Composable
private fun Phones(state: SmartNavUiState, viewModel: SmartNavViewModel, modifier: Modifier) {
    val devices = state.devices
    Column(modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("PHONES", style = MaterialTheme.typography.labelSmall, color = SidebarColors.textMuted, modifier = Modifier.weight(1f))
            if (devices.size > 1) {
                val all = state.targets.size == devices.size
                TextButton(if (all) viewModel::clearTargets else viewModel::selectAllTargets, contentPadding = PaddingValues(horizontal = 8.dp)) {
                    Text(if (all) "Untick all" else "Tick all", color = SidebarColors.link, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
        if (devices.isEmpty()) {
            Column(
                Modifier.fillMaxWidth().border(1.dp, SidebarColors.cardBorder, RoundedCornerShape(12.dp)).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text("No phones connected", style = MaterialTheme.typography.titleSmall, color = SidebarColors.textStrong)
                Text("Connect them from the sidebar. You can prepare the workspace meanwhile.", style = MaterialTheme.typography.bodySmall, color = SidebarColors.textMuted)
            }
        }
        devices.forEach { device -> PhoneChip(device, ticked = device.id in state.targetDeviceIds) { viewModel.toggleTarget(device.id) } }
        if (devices.isNotEmpty()) {
            val count = state.targets.size
            Text(
                when (count) {
                    0 -> "Tick a phone to send things to it."
                    devices.size -> "Everything you send goes to ${
                        when (count) {
                            1 -> "this phone"
                            2 -> "both phones"
                            else -> "all $count phones"
                        }
                    }."
                    else -> "Everything you send goes to $count of ${devices.size} phones."
                },
                style = MaterialTheme.typography.bodySmall,
                color = if (count == 0) SidebarColors.error else SidebarColors.textMuted,
            )
        }
    }
}

@Composable
private fun PhoneChip(device: UsbDevice, ticked: Boolean, onToggle: () -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    Row(
        Modifier.fillMaxWidth()
            .background(if (ticked) SidebarColors.activeItem else Color.Transparent, shape)
            .border(1.dp, if (ticked) SidebarColors.logo else SidebarColors.cardBorder, shape)
            .toggleable(ticked, role = Role.Checkbox, onValueChange = { onToggle() })
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(34.dp).background(SidebarColors.card, RoundedCornerShape(9.dp)), contentAlignment = Alignment.Center) {
            Icon(Icons.Outlined.PhoneAndroid, contentDescription = null, tint = if (ticked) SidebarColors.activeIcon else SidebarColors.textMuted, modifier = Modifier.size(18.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(device.name, style = MaterialTheme.typography.titleSmall, color = SidebarColors.textStrong, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(6.dp).background(SidebarColors.online, CircleShape))
                Text(
                    listOfNotNull("Connected", device.usbPosition.takeIf { it.isNotEmpty() }).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = SidebarColors.textSubtle,
                )
            }
        }
        // A round tick, filled when the phone is a target.
        Box(
            Modifier.size(22.dp)
                .background(if (ticked) SidebarColors.logo else Color.Transparent, CircleShape)
                .border(1.5.dp, if (ticked) SidebarColors.logo else SidebarColors.textMuted, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            if (ticked) Icon(Icons.Outlined.Check, contentDescription = "Ticked", tint = Color.White, modifier = Modifier.size(14.dp))
        }
    }
}

// ---- Cards

@Composable
internal fun Section(title: String, subtitle: String?, actions: @Composable RowScope.() -> Unit = {}, content: @Composable () -> Unit) {
    Column(Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
                subtitle?.let { Muted(it) }
            }
            actions()
        }
        content()
    }
}

/** One job: what it is, how far it got, and what is staged for it. The whole card opens it. */
@Composable
internal fun ActionCard(
    icon: ImageVector,
    tone: Tone,
    title: String,
    description: String,
    summary: String,
    status: @Composable () -> Unit,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = 1.dp,
        modifier = Modifier.fillMaxWidth().fillMaxHeight(),
    ) {
        Column(Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Tile(icon, tone, size = 46.dp)
                Spacer(Modifier.weight(1f))
                status()
            }
            Text(title, style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp, lineHeight = 24.sp), modifier = Modifier.padding(top = 18.dp))
            Text(
                description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                minLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 4.dp),
            )
            Spacer(Modifier.weight(1f))
            HorizontalDivider(color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.padding(top = 18.dp, bottom = 12.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(summary, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                Icon(Icons.AutoMirrored.Outlined.ArrowForward, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
            }
        }
    }
}

/** A smaller card: icon, name, and one line of status underneath, so nothing has to squeeze. */
@Composable
internal fun ToolCard(icon: ImageVector, tone: Tone, title: String, status: String, statusColor: Color? = null, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = 1.dp,
        modifier = Modifier.fillMaxWidth().fillMaxHeight(),
    ) {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 14.dp), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Tile(icon, tone, size = 40.dp)
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(status, style = MaterialTheme.typography.bodySmall, color = statusColor ?: MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
internal fun TaskPill(status: TaskState, doneLabel: String, idle: Pair<String, Tone>? = null) {
    when (status) {
        is TaskState.Done -> Pill(doneLabel, HHTheme.colors.success, icon = Icons.Outlined.Check)
        is TaskState.Running -> Pill("${status.finished} of ${status.total}", HHTheme.colors.info, dot = true)
        is TaskState.Failed -> Pill("${status.failed} failed", HHTheme.colors.danger)
        TaskState.NotRun -> idle?.let { Pill(it.first, it.second) }
    }
}

// ---- Recent activity

/** Shown once something has been sent or fetched this session. */
@Composable
private fun RecentActivity(items: List<TransferItem>, formatter: DisplayFormatter, onOpenTransfers: () -> Unit) {
    Section("Recent activity", null) {
        Card(Modifier.fillMaxWidth(), padding = PaddingValues(vertical = 6.dp)) {
            Column {
                items.forEachIndexed { index, item ->
                    if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.padding(horizontal = 20.dp))
                    Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        StatusDot(item.status)
                        Column(Modifier.weight(1f)) {
                            Text(item.request.displayName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(item.deviceName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Text(statusText(item.status), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(item.finishedAtEpochMs?.let(formatter::date)?.substringAfter(' ') ?: "", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.surfaceContainer)
                TextButton(onOpenTransfers, modifier = Modifier.padding(horizontal = 10.dp)) { Text("View all in Transfers", fontWeight = FontWeight.SemiBold) }
            }
        }
    }
}

@Composable
private fun StatusDot(status: TransferStatus) {
    val color = when (status) {
        is TransferStatus.Completed -> HHTheme.colors.success.content
        is TransferStatus.Failed -> HHTheme.colors.danger.content
        is TransferStatus.Running -> HHTheme.colors.info.content
        TransferStatus.Queued, TransferStatus.Cancelled -> MaterialTheme.colorScheme.outline
    }
    Box(Modifier.size(10.dp).background(color, CircleShape))
}

private fun statusText(status: TransferStatus): String = when (status) {
    TransferStatus.Queued -> "Queued"
    is TransferStatus.Running -> "In progress"
    is TransferStatus.Completed -> "Done"
    is TransferStatus.Failed -> "Failed"
    TransferStatus.Cancelled -> "Cancelled"
}

/**
 * Lays out [cells] in as many equal columns of at least [minWidth] dp as fit, rows matching height.
 * [balanced] uses fewer columns when that fills every row (2 × 2 rather than 3 + 1).
 */
@Composable
internal fun Columns(minWidth: Int, balanced: Boolean = false, cells: () -> List<@Composable () -> Unit>) {
    val all = cells()
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val fit = (maxWidth.value / minWidth).toInt().coerceIn(1, all.size.coerceAtLeast(1))
        val columns = if (balanced) (fit downTo 1).first { all.size % it == 0 } else fit
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            all.chunked(columns).forEach { row ->
                Row(Modifier.height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    row.forEach { Box(Modifier.weight(1f).fillMaxHeight()) { it() } }
                    repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}
