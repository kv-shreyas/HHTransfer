package com.accord.hhtransfer.ui.smartnav

import com.accord.hhtransfer.ui.theme.cardBorder
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.material3.Checkbox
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
import androidx.compose.ui.draw.clip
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
import com.accord.hhtransfer.ui.theme.Tone

/**
 * The SmartNav hub, top to bottom: the setup (the staging folder things come from and the phones they
 * go to), the jobs that prepare the phones as one table, then tools and recent activity. Detail lives
 * on each job's own page, so the hub stays short.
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
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Eyebrow("SmartNav handheld")
        Text("Get your handhelds ready", style = MaterialTheme.typography.headlineMedium)
        Muted("Stage everything in your staging folder, tick the phones, then run the jobs below. Each job goes to every ticked phone.")
    }

    Section("Setup", "Where the files come from, and which phones get them.") {
        SideBySide(
            first = { modifier -> StagingCard(state, onOpenSettings, modifier) },
            second = { modifier -> PhonesCard(state, viewModel, modifier) },
        )
    }

    Section("Prepare the phones", "Run them in any order. Open one to see its details and send it.") {
        JobsTable(state, navigation, tracks, open)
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

// ---- Setup: the staging folder and the phones

/** Two cards of equal height side by side; stacked when the page is narrow. */
@Composable
private fun SideBySide(first: @Composable (Modifier) -> Unit, second: @Composable (Modifier) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        if (maxWidth >= SIDE_BY_SIDE_MIN_WIDTH) {
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                first(Modifier.weight(1f).fillMaxHeight())
                second(Modifier.weight(1f).fillMaxHeight())
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                first(Modifier.fillMaxWidth())
                second(Modifier.fillMaxWidth())
            }
        }
    }
}

/** A setup card's title row: tile, name and description, and a status on the right. */
@Composable
private fun SetupHeader(icon: ImageVector, tone: Tone, title: String, description: String, status: @Composable () -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
        Tile(icon, tone, size = 40.dp)
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Muted(description)
        }
        status()
    }
}

// The workspace is chosen in Settings; this only shows which one is in use.
@Composable
private fun StagingCard(state: SmartNavUiState, onOpenSettings: () -> Unit, modifier: Modifier) {
    Card(modifier) {
        SetupHeader(Icons.Outlined.Folder, HHTheme.colors.credentialsTile, "Staging folder", "Everything sent to the phones comes from here.") {
            if (state.baseStructureReady) Pill("Ready", HHTheme.colors.success, dot = true) else Pill("No base structure", HHTheme.colors.warning, dot = true)
        }
        val path = state.workspacePath.trimEnd('/')
        Row(
            Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainerLow, RoundedCornerShape(10.dp)).padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(path.substringAfterLast('/').ifEmpty { path }, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                PathText(path.substringBeforeLast('/', "").ifEmpty { path })
            }
        }
        val folders = state.cloneableFolders
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Muted("${plural(folders.size, "folder")} · ${plural(folders.sumOf { it.contentFiles.size }, "file")} staged", Modifier.weight(1f))
            SecondaryButton("Change in Settings", onOpenSettings, icon = Icons.AutoMirrored.Outlined.ArrowForward)
        }
    }
}

/** The connected phones as checkbox rows: a ticked phone gets every job run from here. */
@Composable
private fun PhonesCard(state: SmartNavUiState, viewModel: SmartNavViewModel, modifier: Modifier) {
    val devices = state.devices
    val count = state.targets.size
    Card(modifier) {
        SetupHeader(Icons.Outlined.PhoneAndroid, HHTheme.colors.transferTile, "Target phones", "Jobs below go to every ticked phone.") {
            when {
                devices.isEmpty() -> Pill("None connected", HHTheme.colors.neutral)
                count == 0 -> Pill("None ticked", HHTheme.colors.warning, dot = true)
                else -> Pill("$count of ${devices.size} ticked", HHTheme.colors.info, dot = true)
            }
        }
        if (devices.isEmpty()) {
            InfoCallout("No phones connected. Connect them from the sidebar; you can prepare the staging folder meanwhile.", tone = HHTheme.colors.neutral)
        } else {
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).border(cardBorder(), RoundedCornerShape(10.dp)),
            ) {
                devices.forEachIndexed { index, device ->
                    if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.surfaceContainer)
                    PhoneRow(device, ticked = device.id in state.targetDeviceIds) { viewModel.toggleTarget(device.id) }
                }
            }
            if (devices.size > 1) {
                val all = count == devices.size
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Muted(
                        when (count) {
                            0 -> "Tick a phone to send things to it."
                            devices.size -> "Everything you send goes to ${if (count == 2) "both phones" else "all $count phones"}."
                            else -> "Everything you send goes to $count of ${devices.size} phones."
                        },
                        Modifier.weight(1f),
                    )
                    TextAction(if (all) "Untick all" else "Tick all", if (all) viewModel::clearTargets else viewModel::selectAllTargets)
                }
            } else if (count == 0) {
                Text("Tick the phone to send things to it.", style = MaterialTheme.typography.bodyMedium, color = HHTheme.colors.warning.content)
            }
        }
    }
}

@Composable
private fun PhoneRow(device: UsbDevice, ticked: Boolean, onToggle: () -> Unit) {
    Row(
        Modifier.fillMaxWidth()
            .toggleable(ticked, role = Role.Checkbox, onValueChange = { onToggle() })
            .background(if (ticked) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f) else Color.Transparent)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(ticked, onCheckedChange = null)
        Column(Modifier.weight(1f)) {
            Text(device.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(6.dp).background(HHTheme.colors.success.content, CircleShape))
                Text(
                    listOfNotNull("Connected", device.usbPosition.takeIf { it.isNotEmpty() }).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

// ---- Jobs: one table, one row per job

/** One job in the table: what it is, what is staged for it, and how far it got. */
private class Job(
    val icon: ImageVector,
    val tone: Tone,
    val title: String,
    val description: String,
    val summary: String,
    val status: @Composable () -> Unit,
    val page: SmartNavPage,
)

@Composable
private fun JobsTable(state: SmartNavUiState, navigation: NavigationUiState, tracks: TracksUiState, open: (SmartNavPage) -> Unit) {
    val folders = state.cloneableFolders
    val ready = SmartNavPackage.entries.filter { state.stagedFiles(it) > 0 }
    val jobs = listOf(
        Job(
            Icons.Outlined.SwapHoriz, HHTheme.colors.transferTile, "File transfer",
            "Clone the base folders, then add maps and passwords.",
            "${plural(folders.size, "folder")} · ${plural(folders.sumOf { it.contentFiles.size }, "file")}",
            { TaskPill(state.task(SmartNavTask.Clone), "Cloned") },
            SmartNavPage.Transfer,
        ),
        Job(
            Icons.Outlined.Inventory2, HHTheme.colors.updatesTile, "App & firmware",
            "Push or install the SmartNav app, Android OS and receiver firmware.",
            if (ready.isEmpty()) "Nothing staged yet" else "${plural(ready.size, "package")} staged",
            {
                TaskPill(
                    state.task(SmartNavTask.Updates), "Pushed",
                    idle = if (ready.isEmpty()) null else "${ready.size} ready" to HHTheme.colors.info,
                )
            },
            SmartNavPage.Updates,
        ),
        Job(
            Icons.Outlined.AddLocationAlt, HHTheme.colors.credentialsTile, "Waypoints & routes",
            "Plan them on a map, then send them to the phones.",
            if (navigation.hasDatabase) "${plural(navigation.waypoints.size, "waypoint")} · ${plural(navigation.routes.size, "route")}" else "No database yet",
            { if (navigation.isPushing) Pill("Pushing", HHTheme.colors.info, dot = true) },
            SmartNavPage.Navigation,
        ),
        Job(
            Icons.Outlined.Route, HHTheme.colors.mapsTile, "Track replay",
            "Fetch the phones' track logs, then view and replay them on a map.",
            tracks.workspaceTracks.size.let { if (it == 0) "No tracks fetched yet" else "${plural(it, "track")} on this computer" },
            {
                when {
                    tracks.fetch is TrackFetchState.Running -> Pill("Fetching", HHTheme.colors.info, dot = true)
                    tracks.replay?.playing == true -> Pill("Replaying", HHTheme.colors.info, dot = true)
                }
            },
            SmartNavPage.Tracks,
        ),
    )

    Card(Modifier.fillMaxWidth(), padding = PaddingValues(0.dp)) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val wide = maxWidth >= JOBS_TABLE_MIN_WIDTH
            Column {
                if (wide) {
                    TableHeader {
                        HeaderCell("Job", Modifier.weight(1f))
                        HeaderCell("In the staging folder", Modifier.width(JOB_SUMMARY_COLUMN))
                        HeaderCell("Status", Modifier.width(JOB_STATUS_COLUMN))
                        Box(Modifier.width(CHEVRON_COLUMN))
                    }
                }
                jobs.forEachIndexed { index, job ->
                    if (index > 0 || wide) HorizontalDivider(color = if (index == 0) MaterialTheme.colorScheme.outlineVariant else MaterialTheme.colorScheme.surfaceContainer)
                    JobRow(job, wide) { open(job.page) }
                }
            }
        }
    }
}

@Composable
private fun JobRow(job: Job, wide: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 20.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(TABLE_GAP),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Tile(job.icon, job.tone, size = 40.dp)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(job.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(job.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (!wide) {
                    Row(Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        job.status()
                        Text(job.summary, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
        if (wide) {
            Text(job.summary, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.secondary, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.width(JOB_SUMMARY_COLUMN))
            Box(Modifier.width(JOB_STATUS_COLUMN)) { job.status() }
        }
        Box(Modifier.width(CHEVRON_COLUMN), contentAlignment = Alignment.CenterEnd) {
            Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = "Open ${job.title}", tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** The tinted header row of a table card, its cells laid out like the rows under it. */
@Composable
private fun TableHeader(cells: @Composable RowScope.() -> Unit) {
    Row(
        Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainerLow).padding(horizontal = 20.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(TABLE_GAP),
        verticalAlignment = Alignment.CenterVertically,
        content = cells,
    )
}

@Composable
private fun HeaderCell(text: String, modifier: Modifier) {
    Text(text.uppercase(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, modifier = modifier)
}

private val SIDE_BY_SIDE_MIN_WIDTH = 820.dp
private val JOBS_TABLE_MIN_WIDTH = 760.dp
private val TABLE_GAP = 16.dp
private val JOB_SUMMARY_COLUMN = 200.dp
private val JOB_STATUS_COLUMN = 120.dp
private val CHEVRON_COLUMN = 24.dp
private val ACTIVITY_STATUS_COLUMN = 100.dp
private val ACTIVITY_TIME_COLUMN = 80.dp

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
        border = cardBorder(),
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
        border = cardBorder(),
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

/** Shown once something has been sent or fetched this session, as a table with aligned columns. */
@Composable
private fun RecentActivity(items: List<TransferItem>, formatter: DisplayFormatter, onOpenTransfers: () -> Unit) {
    Section("Recent activity", null, actions = { TextAction("View all in Transfers", onOpenTransfers) }) {
        Card(Modifier.fillMaxWidth(), padding = PaddingValues(0.dp)) {
            Column {
                TableHeader {
                    Box(Modifier.width(10.dp))
                    HeaderCell("Item", Modifier.weight(1f))
                    HeaderCell("Status", Modifier.width(ACTIVITY_STATUS_COLUMN))
                    HeaderCell("Time", Modifier.width(ACTIVITY_TIME_COLUMN))
                }
                items.forEachIndexed { index, item ->
                    HorizontalDivider(color = if (index == 0) MaterialTheme.colorScheme.outlineVariant else MaterialTheme.colorScheme.surfaceContainer)
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(TABLE_GAP),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        StatusDot(item.status)
                        Column(Modifier.weight(1f)) {
                            Text(item.request.displayName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(item.deviceName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Text(statusText(item.status), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(ACTIVITY_STATUS_COLUMN))
                        Text(
                            item.finishedAtEpochMs?.let(formatter::date)?.substringAfter(' ') ?: "—",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.width(ACTIVITY_TIME_COLUMN),
                        )
                    }
                }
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
