package com.accord.hhtransfer.ui.smartnav

import com.accord.hhtransfer.ui.theme.cardBorder
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Article
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AddLocationAlt
import androidx.compose.material.icons.outlined.Check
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.accord.hhtransfer.domain.model.SmartNavLog
import com.accord.hhtransfer.domain.model.SmartNavPackage
import com.accord.hhtransfer.presentation.navigation.NavigationUiState
import com.accord.hhtransfer.presentation.tracks.TrackFetchState
import com.accord.hhtransfer.presentation.tracks.TracksUiState
import com.accord.hhtransfer.presentation.port.DisplayFormatter
import com.accord.hhtransfer.presentation.smartnav.SmartNavTask
import com.accord.hhtransfer.presentation.smartnav.SmartNavUiState
import com.accord.hhtransfer.presentation.smartnav.TaskState
import com.accord.hhtransfer.presentation.transfer.TransferItem
import com.accord.hhtransfer.presentation.transfer.TransferStatus
import com.accord.hhtransfer.ui.theme.HHTheme
import com.accord.hhtransfer.ui.theme.Tone
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics

/**
 * The SmartNav hub, top to bottom: the heading with a one-line note of the staging folder in use, the
 * jobs that prepare the phones and the workspace tools as card grids, then recent activity. Detail
 * lives on each job's own page, so the hub stays short.
 */
@Composable
internal fun OverviewPage(
    state: SmartNavUiState,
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
        StagingInfo(state, onOpenSettings)
    }

    CardGroup("Prepare the phones", note = null, cards = phoneCards(state, formatter, open))

    CardGroup("Workspace tools", note = "No phone needed", cards = workspaceCards(state, navigation, tracks, open))

    if (state.recentActivity.isNotEmpty()) RecentActivity(state.recentActivity, formatter, onOpenTransfers) else NoActivity()
}

// ---- Dashboard cards: a group heading and a responsive grid of cards

/** What one dashboard card shows: its tile, a status on the right, a name, a line about it, and what is staged. */
private class DashCardData(
    val icon: ImageVector,
    val tone: Tone,
    val title: String,
    val description: String,
    val summary: String,
    val status: @Composable () -> Unit = {},
    val onClick: () -> Unit,
)

/** The jobs that need a phone. Each goes to every ticked phone. */
@Composable
private fun phoneCards(state: SmartNavUiState, formatter: DisplayFormatter, open: (SmartNavPage) -> Unit): List<DashCardData> {
    val folders = state.cloneableFolders
    val ready = SmartNavPackage.entries.filter { state.stagedFiles(it) > 0 }
    val used = state.storage.values.firstNotNullOfOrNull { it.report }?.totalBytes
    return listOf(
        DashCardData(
            Icons.Outlined.SwapHoriz, HHTheme.colors.transferTile, "Transfer",
            "Clone the base folders, then add maps and passwords.",
            "${plural(folders.size, "folder")} · ${plural(folders.sumOf { it.contentFiles.size }, "file")}",
            { TaskPill(state.task(SmartNavTask.Clone), "Cloned", idle = "Not started" to HHTheme.colors.neutral) },
        ) { open(SmartNavPage.Transfer) },
        DashCardData(
            Icons.Outlined.Inventory2, HHTheme.colors.updatesTile, "Updates",
            "Push or install the SmartNav app, Android OS and receiver firmware.",
            "${ready.size} of ${SmartNavPackage.entries.size} staged",
            {
                TaskPill(
                    state.task(SmartNavTask.Updates), "Pushed",
                    idle = if (ready.isEmpty()) "Not started" to HHTheme.colors.neutral else "${ready.size} ready" to HHTheme.colors.info,
                )
            },
        ) { open(SmartNavPage.Updates) },
        DashCardData(
            Icons.AutoMirrored.Outlined.Article, HHTheme.colors.logsTile, "Logs & storage",
            "Pull logs and see how much space is used.",
            used?.let { "${formatter.size(it)} used on the phone" } ?: plural(SmartNavLog.entries.size, "log set"),
            { TaskPill(state.task(SmartNavTask.Logs), "Downloaded", idle = "Not started" to HHTheme.colors.neutral) },
        ) { open(SmartNavPage.Logs) },
    )
}

/** The tools that work on this computer's own data, with no phone connected. */
@Composable
private fun workspaceCards(
    state: SmartNavUiState,
    navigation: NavigationUiState,
    tracks: TracksUiState,
    open: (SmartNavPage) -> Unit,
): List<DashCardData> {
    val maps = state.offlineMaps.size
    val trackCount = tracks.workspaceTracks.size
    return listOf(
        DashCardData(
            Icons.Outlined.TravelExplore, HHTheme.colors.mapsTile, "Maps Preview",
            "Check that a vector or raster map renders before you upload it.",
            if (maps == 0) "No map files staged" else plural(maps, "map file"),
        ) { open(SmartNavPage.MapPreview) },

        DashCardData(
            Icons.Outlined.AddLocationAlt, HHTheme.colors.credentialsTile, "Waypoints & Routes",
            "Plan them on a map, then send them to the phones.",
            if (navigation.hasDatabase) "${plural(navigation.waypoints.size, "waypoint")} · ${plural(navigation.routes.size, "route")}" else "No database yet",
            { if (navigation.isPushing) Pill("Pushing", HHTheme.colors.info, dot = true) },
        ) { open(SmartNavPage.Navigation) },

        DashCardData(
            Icons.Outlined.Route, HHTheme.colors.mapsTile, "Tracks",
            "Fetch the phones' track logs, then view and replay them on a map.",
            if (trackCount == 0) "No tracks fetched yet" else plural(trackCount, "track"),
            {
                when {
                    tracks.fetch is TrackFetchState.Running -> Pill("Fetching", HHTheme.colors.info, dot = true)
                    tracks.replay?.playing == true -> Pill("Replaying", HHTheme.colors.info, dot = true)
                }
            },
        ) { open(SmartNavPage.Tracks) },

        DashCardData(
            Icons.Outlined.PhonelinkSetup, HHTheme.colors.info, "Device management",
            "Database and SmartNav folders, on the desktop or a phone.",
            "Files and database",
        ) { open(SmartNavPage.DeviceManagement) },

    )
}

/** A group's heading, with an optional note beside it, over its grid of cards. */
@Composable
private fun CardGroup(title: String, note: String?, cards: List<DashCardData>) {
    Column(Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(title, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
            note?.let { Pill(it, HHTheme.colors.neutral) }
        }
        CardGrid(cards)
    }
}

/**
 * The cards in a FlowRow. The column count follows the width (one to three), cards in a row share its
 * height, and a last row that isn't full keeps the card width instead of stretching.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CardGrid(cards: List<DashCardData>) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val columns = (maxWidth / DASH_CARD_MIN_WIDTH).toInt().coerceIn(1, DASH_MAX_COLUMNS)
        FlowRow(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            maxItemsInEachRow = columns,
        ) {
            cards.forEach { card -> DashCard(card, Modifier.weight(1f).fillMaxRowHeight()) }
            repeat((columns - cards.size % columns) % columns) { Spacer(Modifier.weight(1f)) }
        }
    }
}

@Composable
private fun DashCard(card: DashCardData, modifier: Modifier) {
    Surface(
        onClick = card.onClick,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = cardBorder(),
        shadowElevation = 1.dp,
        modifier = modifier.heightIn(min = DASH_CARD_MIN_HEIGHT),
    ) {
        Column(Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Tile(card.icon, card.tone, size = 60.dp)
                Spacer(Modifier.weight(1f))
                card.status()
            }
            Text(card.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 16.dp), fontSize = 26.sp)
            Text(
                card.description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                minLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 4.dp),
            )
            Spacer(Modifier.weight(1f))
            Text(
                card.summary,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
    }
}

/** Recent activity before anything has been sent or fetched. */
@Composable
private fun NoActivity() {
    Card(Modifier.fillMaxWidth()) {
        Text("Recent activity", style = MaterialTheme.typography.titleMedium)
        Muted("Nothing yet. Start a clone from File transfer.")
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
private val DASH_CARD_MIN_WIDTH = 300.dp
private val DASH_CARD_MIN_HEIGHT = 170.dp
private const val DASH_MAX_COLUMNS = 3
private val TABLE_GAP = 16.dp
private val ACTIVITY_STATUS_COLUMN = 100.dp
private val ACTIVITY_TIME_COLUMN = 80.dp

// ---- Cards

/**
 * A titled block of a page: an optional [icon] tile in its [tone], the title and a line about it,
 * actions on the right, then the content. Sections that sit side by side pass the same
 * [subtitleLines], so their headings are the same height and their content starts level.
 */
@Composable
internal fun Section(
    title: String,
    subtitle: String?,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    tone: Tone = HHTheme.colors.neutral,
    subtitleLines: Int = 1,
    actions: @Composable RowScope.() -> Unit = {},
    content: @Composable () -> Unit,
) {
    Column(modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            icon?.let { Tile(it, tone, size = 40.dp) }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.semantics { heading() })
                subtitle?.let {
                    Text(
                        it,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        minLines = subtitleLines,
                    )
                }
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
