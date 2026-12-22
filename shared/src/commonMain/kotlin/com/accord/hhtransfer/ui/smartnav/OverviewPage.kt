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
import androidx.compose.foundation.shape.CornerSize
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
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.History
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Brush
import com.accord.hhtransfer.domain.model.SmartNavCredential
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.automirrored.outlined.DriveFileMove
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.common_done
import com.accord.hhtransfer.resources.common_failed
import com.accord.hhtransfer.resources.common_failed_count
import com.accord.hhtransfer.resources.common_item
import com.accord.hhtransfer.resources.common_status
import com.accord.hhtransfer.resources.common_time
import com.accord.hhtransfer.resources.common_x_of_y
import com.accord.hhtransfer.resources.connection_fetching
import com.accord.hhtransfer.resources.overview_changed_count
import com.accord.hhtransfer.resources.overview_cloned
import com.accord.hhtransfer.resources.overview_connected
import com.accord.hhtransfer.resources.overview_defaults
import com.accord.hhtransfer.resources.overview_device_diagnostics
import com.accord.hhtransfer.resources.overview_downloaded
import com.accord.hhtransfer.resources.overview_files_and_database
import com.accord.hhtransfer.resources.overview_hero_title
import com.accord.hhtransfer.resources.overview_navigation_data
import com.accord.hhtransfer.resources.overview_no_database
import com.accord.hhtransfer.resources.overview_no_tracks
import com.accord.hhtransfer.resources.overview_not_started
import com.accord.hhtransfer.resources.overview_not_written
import com.accord.hhtransfer.resources.overview_nothing_yet
import com.accord.hhtransfer.resources.overview_pushed
import com.accord.hhtransfer.resources.overview_pushing
import com.accord.hhtransfer.resources.overview_ready_count
import com.accord.hhtransfer.resources.overview_recent_activity
import com.accord.hhtransfer.resources.overview_replaying
import com.accord.hhtransfer.resources.overview_set_up_phones
import com.accord.hhtransfer.resources.overview_staged_count
import com.accord.hhtransfer.resources.overview_storage_total
import com.accord.hhtransfer.resources.overview_storage_used
import com.accord.hhtransfer.resources.overview_targeted
import com.accord.hhtransfer.resources.overview_tracks
import com.accord.hhtransfer.resources.overview_updates
import com.accord.hhtransfer.resources.overview_uploaded
import com.accord.hhtransfer.resources.overview_view_all_transfers
import com.accord.hhtransfer.resources.overview_written
import com.accord.hhtransfer.resources.settings_no_base
import com.accord.hhtransfer.resources.smartnav_page_clone
import com.accord.hhtransfer.resources.smartnav_page_credentials
import com.accord.hhtransfer.resources.smartnav_page_device_management
import com.accord.hhtransfer.resources.smartnav_page_logs
import com.accord.hhtransfer.resources.smartnav_page_maps
import com.accord.hhtransfer.resources.smartnav_page_navigation
import com.accord.hhtransfer.resources.transfer_status_cancelled
import com.accord.hhtransfer.resources.transfer_status_in_progress
import com.accord.hhtransfer.resources.transfer_status_queued
import org.jetbrains.compose.resources.stringResource
import com.accord.hhtransfer.resources.count_file
import com.accord.hhtransfer.resources.count_folder
import com.accord.hhtransfer.resources.count_map_set
import com.accord.hhtransfer.resources.count_route
import com.accord.hhtransfer.resources.count_track
import com.accord.hhtransfer.resources.count_waypoint

/**
 * The SmartNav landing page and the one hub every page opens from: a hero with the headline, the
 * staging folder and three numbers at a glance; then the pages grouped by what you are doing (Set up
 * phones, Navigation data, Device & diagnostics); then progress banners and recent activity. Cards
 * carry a name, a status and one line of what is staged; detail lives on each page.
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
    Hero(state, onOpenSettings)

    CardGroup(stringResource(Res.string.overview_set_up_phones), cards = setupCards(state, formatter, open))

    PairedGroups(
        left = { CardGroup(stringResource(Res.string.overview_navigation_data), cards = navigationCards(navigation, tracks, open)) },
        right = { CardGroup(stringResource(Res.string.overview_device_diagnostics), cards = deviceCards(state, formatter, open)) },
    )

    // While any job's uploads run, a banner for it just above Recent activity; each opens Transfers.
    SmartNavTask.entries.forEach { TaskBanner(state, it, onOpenTransfers) }

    if (state.recentActivity.isNotEmpty()) RecentActivity(state.recentActivity, formatter, onOpenTransfers) else NoActivity()
}

// ---- Hero

/**
 * The top of the landing page: a soft accent wash, the headline and the staging folder on the left,
 * and the phones connected, targeted and the staged folders on the right (under it when narrow).
 */
@Composable
private fun Hero(state: SmartNavUiState, onOpenSettings: () -> Unit) {
    val wash = MaterialTheme.colorScheme.primaryContainer
    val devices = state.devices.size
    val targets = state.targets.size
    Card(Modifier.fillMaxWidth(), padding = PaddingValues(0.dp)) {
        BoxWithConstraints(
            Modifier.fillMaxWidth()
                .background(Brush.linearGradient(listOf(wash, wash.copy(alpha = 0.25f), MaterialTheme.colorScheme.surfaceContainerLowest)))
                .padding(horizontal = 28.dp, vertical = 26.dp),
        ) {
            val wide = maxWidth >= HERO_SIDE_BY_SIDE_WIDTH
            val headline = @Composable {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Eyebrow(SMARTNAV_BRAND)
                    Text(
                        stringResource(Res.string.overview_hero_title),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.semantics { heading() },
                    )
                    StagingInfo(state, onOpenSettings)
                }
            }
            val stats = @Composable {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    HeroStat(Icons.Outlined.PhoneAndroid, "$devices", stringResource(Res.string.overview_connected), HHTheme.colors.info)
                    HeroStat(
                        Icons.Outlined.Check, "$targets", stringResource(Res.string.overview_targeted),
                        if (devices > 0 && targets == 0) HHTheme.colors.warning else HHTheme.colors.success,
                    )
//                    HeroStat(Icons.Outlined.Folder, "${state.cloneableFolders.size}", "Staged folders", HHTheme.colors.transferTile)
                }
            }
            if (wide) {
                Row(horizontalArrangement = Arrangement.spacedBy(24.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f)) { headline() }
                    stats()
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
                    headline()
                    stats()
                }
            }
        }
    }
}

/** One number in the hero: a tinted icon, the value large, and a one-word label. */
@Composable
private fun HeroStat(icon: ImageVector, value: String, label: String, tone: Tone) {
    Column(
        Modifier.width(HERO_STAT_WIDTH)
            .background(MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.85f), MaterialTheme.shapes.medium)
            .border(cardBorder(), MaterialTheme.shapes.medium)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(Modifier.size(28.dp).background(tone.container, CircleShape), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = tone.content, modifier = Modifier.size(16.dp))
        }
        Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

// ---- Dashboard cards: a group heading and a responsive grid of cards

/** What one dashboard card shows: its tile, a status on the right, a name, and what is staged. */
internal class DashCardData(
    val icon: ImageVector,
    val tone: Tone,
    val title: String,
    val summary: String,
    val status: @Composable () -> Unit = {},
    val onClick: () -> Unit,
)

/** Set up phones: everything that sends files to the ticked phones. Each card opens its own page. */
@Composable
private fun setupCards(state: SmartNavUiState, formatter: DisplayFormatter, open: (SmartNavPage) -> Unit): List<DashCardData> {
    val c = HHTheme.colors
    val folders = state.cloneableFolders
    val sets = state.mapSets
    val credentials = SmartNavCredential.entries
    val defaults = credentials.count { state.credentials[it] == it.defaultValue }
    val ready = SmartNavPackage.entries.filter { state.stagedFiles(it) > 0 }
    val clone = state.task(SmartNavTask.Clone)
    return listOf(
        DashCardData(
            Icons.AutoMirrored.Outlined.DriveFileMove, c.transferTile, stringResource(Res.string.smartnav_page_clone),
            "${countOf(Res.plurals.count_folder, folders.size)} · ${countOf(Res.plurals.count_file, folders.sumOf { it.contentFiles.size })}",
            {
                if (!state.baseStructureReady && clone == TaskState.NotRun) {
                    Pill(stringResource(Res.string.settings_no_base), c.warning, icon = Icons.Outlined.WarningAmber)
                } else {
                    TaskPill(clone, stringResource(Res.string.overview_cloned), idle = stringResource(Res.string.overview_not_started) to c.neutral)
                }
            },
        ) { open(SmartNavPage.Clone) },
        DashCardData(
            Icons.Outlined.Map, c.mapsTile, stringResource(Res.string.smartnav_page_maps),
            "${countOf(Res.plurals.count_map_set, sets.size)} · ${formatter.size(sets.sumOf { it.sizeBytes })}",
            { TaskPill(state.task(SmartNavTask.Maps), stringResource(Res.string.overview_uploaded), idle = stringResource(Res.string.overview_not_started) to c.neutral) },
        ) { open(SmartNavPage.Maps) },
        DashCardData(
            Icons.Outlined.Key, c.credentialsTile, stringResource(Res.string.smartnav_page_credentials),
            stringResource(Res.string.overview_changed_count, credentials.size - defaults, credentials.size),
            {
                if (state.credentialsAreDefaults) Pill(stringResource(Res.string.overview_defaults), c.warning, dot = true)
                else TaskPill(state.task(SmartNavTask.Credentials), stringResource(Res.string.overview_written), idle = stringResource(Res.string.overview_not_written) to c.neutral)
            },
        ) { open(SmartNavPage.Credentials) },
        DashCardData(
            Icons.Outlined.Inventory2, c.updatesTile, stringResource(Res.string.overview_updates),
            stringResource(Res.string.overview_staged_count, ready.size, SmartNavPackage.entries.size),
            {
                TaskPill(
                    state.task(SmartNavTask.Updates), stringResource(Res.string.overview_pushed),
                    idle = if (ready.isEmpty()) stringResource(Res.string.overview_not_started) to c.neutral else stringResource(Res.string.overview_ready_count, ready.size) to c.info,
                )
            },
        ) { open(SmartNavPage.Updates) },
    )
}

/** Navigation data: planned and reviewed on this computer, then sent to or fetched from the phones. */
@Composable
private fun navigationCards(navigation: NavigationUiState, tracks: TracksUiState, open: (SmartNavPage) -> Unit): List<DashCardData> {
    val trackCount = tracks.workspaceTracks.size
    return listOf(
        DashCardData(
            Icons.Outlined.AddLocationAlt, HHTheme.colors.credentialsTile, stringResource(Res.string.smartnav_page_navigation),
            if (navigation.hasDatabase) "${countOf(Res.plurals.count_waypoint, navigation.waypoints.size)} · ${countOf(Res.plurals.count_route, navigation.routes.size)}" else stringResource(Res.string.overview_no_database),
            { if (navigation.isPushing) Pill(stringResource(Res.string.overview_pushing), HHTheme.colors.info, dot = true) },
        ) { open(SmartNavPage.Navigation) },
        DashCardData(
            Icons.Outlined.Route, HHTheme.colors.mapsTile, stringResource(Res.string.overview_tracks),
            if (trackCount == 0) stringResource(Res.string.overview_no_tracks) else countOf(Res.plurals.count_track, trackCount),
            {
                when {
                    tracks.fetch is TrackFetchState.Running -> Pill(stringResource(Res.string.connection_fetching), HHTheme.colors.info, dot = true)
                    tracks.replay?.playing == true -> Pill(stringResource(Res.string.overview_replaying), HHTheme.colors.info, dot = true)
                }
            },
        ) { open(SmartNavPage.Tracks) },
    )
}

/** Device & diagnostics: look inside a phone or this computer's copy, pull logs, check space. */
@Composable
private fun deviceCards(state: SmartNavUiState, formatter: DisplayFormatter, open: (SmartNavPage) -> Unit): List<DashCardData> {
    val used = state.storage.values.firstNotNullOfOrNull { it.report }?.totalBytes
    return listOf(
        DashCardData(
            Icons.Outlined.PhonelinkSetup, HHTheme.colors.info, stringResource(Res.string.smartnav_page_device_management),
            stringResource(Res.string.overview_files_and_database),
        ) { open(SmartNavPage.DeviceManagement) },
        DashCardData(
            Icons.AutoMirrored.Outlined.Article, HHTheme.colors.logsTile, stringResource(Res.string.smartnav_page_logs),
            used?.let { stringResource(Res.string.overview_storage_used, formatter.size(it)) } ?: stringResource(Res.string.overview_storage_total),
            { TaskPill(state.task(SmartNavTask.Logs), stringResource(Res.string.overview_downloaded), idle = stringResource(Res.string.overview_not_started) to HHTheme.colors.neutral) },
        ) { open(SmartNavPage.Logs) },
    )
}

/** Two small groups side by side on a wide window, so the page stays short; stacked when narrow. */
@Composable
private fun PairedGroups(left: @Composable () -> Unit, right: @Composable () -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        if (maxWidth >= PAIRED_GROUPS_MIN_WIDTH) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(24.dp), verticalAlignment = Alignment.Top) {
                Box(Modifier.weight(1f)) { left() }
                Box(Modifier.weight(1f)) { right() }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
                left()
                right()
            }
        }
    }
}

/** A group's heading over its grid of cards. */
@Composable
private fun CardGroup(title: String, cards: List<DashCardData>) {
    Column(Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, modifier = Modifier.semantics { heading() })
        CardGrid(cards)
    }
}

/**
 * The cards in a FlowRow. The column count follows the width (one to four), cards in a row share its
 * height, and a last row that isn't full keeps the card width instead of stretching.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CardGrid(cards: List<DashCardData>) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val columns = (maxWidth / DASH_CARD_MIN_WIDTH).toInt().coerceIn(1, minOf(DASH_MAX_COLUMNS, cards.size))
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

/**
 * One card: a strip in its colour along the top, its tile and
 * status, the name, and what is staged with an arrow. The whole card opens the page; it lifts on
 * hover or keyboard focus.
 */
@Composable
internal fun DashCard(card: DashCardData, modifier: Modifier) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val focused by interaction.collectIsFocusedAsState()
    val elevation by animateDpAsState(if (hovered || focused) 6.dp else 1.dp, label = "dashElevation")
    val borderColor by animateColorAsState(
        when {
            focused -> MaterialTheme.colorScheme.primary
            hovered -> MaterialTheme.colorScheme.outline
            else -> MaterialTheme.colorScheme.outlineVariant
        },
        label = "dashBorder",
    )
    Surface(
        onClick = card.onClick,
        interactionSource = interaction,
        // Square on top, where the colour strip runs edge to edge; rounded at the bottom.
        shape = MaterialTheme.shapes.medium.copy(topStart = CornerSize(0.dp), topEnd = CornerSize(0.dp)),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(if (focused) 1.5.dp else cardBorder().width, borderColor),
        shadowElevation = elevation,
        modifier = modifier.heightIn(min = DASH_CARD_MIN_HEIGHT),
    ) {
        Column {
            Box(Modifier.fillMaxWidth().height(8.dp).background(card.tone.content))
            Column(Modifier.padding(20.dp).weight(1f)) {
                Row(verticalAlignment = Alignment.Top) {
                    Tile(card.icon, card.tone, size = 48.dp)
                    Spacer(Modifier.weight(1f))
                    card.status()
                }
                Spacer(Modifier.weight(1f))
                Text(
                    card.title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 18.dp),
                )
                Row(Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        card.summary,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Icon(
                        Icons.AutoMirrored.Outlined.ArrowForward,
                        contentDescription = null,
                        tint = if (hovered || focused) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

/** Recent activity before anything has been sent or fetched: one quiet row. */
@Composable
private fun NoActivity() {
    Column(Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text(stringResource(Res.string.overview_recent_activity), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, modifier = Modifier.semantics { heading() })
        Card(Modifier.fillMaxWidth(), padding = PaddingValues(horizontal = 20.dp, vertical = 18.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(32.dp).background(HHTheme.colors.neutral.container, CircleShape), contentAlignment = Alignment.Center) {
                    Icon(Icons.Outlined.History, contentDescription = null, tint = HHTheme.colors.neutral.content, modifier = Modifier.size(18.dp))
                }
                Muted(stringResource(Res.string.overview_nothing_yet))
            }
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
private val DASH_CARD_MIN_WIDTH = 240.dp
private val DASH_CARD_MIN_HEIGHT = 168.dp
private val HERO_SIDE_BY_SIDE_WIDTH = 860.dp
private val PAIRED_GROUPS_MIN_WIDTH = 1000.dp
private val HERO_STAT_WIDTH = 132.dp
private const val DASH_MAX_COLUMNS = 4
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
        is TaskState.Running -> Pill(stringResource(Res.string.common_x_of_y, status.finished, status.total), HHTheme.colors.info, dot = true)
        is TaskState.Failed -> Pill(stringResource(Res.string.common_failed_count, status.failed), HHTheme.colors.danger)
        TaskState.NotRun -> idle?.let { Pill(it.first, it.second) }
    }
}

// ---- Recent activity

/** Shown once something has been sent or fetched this session, as a table with aligned columns. */
@Composable
private fun RecentActivity(items: List<TransferItem>, formatter: DisplayFormatter, onOpenTransfers: () -> Unit) {
    Section(stringResource(Res.string.overview_recent_activity), null, actions = { TextAction(stringResource(Res.string.overview_view_all_transfers), onOpenTransfers) }) {
        Card(Modifier.fillMaxWidth(), padding = PaddingValues(0.dp)) {
            Column {
                TableHeader {
                    Box(Modifier.width(10.dp))
                    HeaderCell(stringResource(Res.string.common_item), Modifier.weight(1f))
                    HeaderCell(stringResource(Res.string.common_status), Modifier.width(ACTIVITY_STATUS_COLUMN))
                    HeaderCell(stringResource(Res.string.common_time), Modifier.width(ACTIVITY_TIME_COLUMN))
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

@Composable
private fun statusText(status: TransferStatus): String = when (status) {
    TransferStatus.Queued -> stringResource(Res.string.transfer_status_queued)
    is TransferStatus.Running -> stringResource(Res.string.transfer_status_in_progress)
    is TransferStatus.Completed -> stringResource(Res.string.common_done)
    is TransferStatus.Failed -> stringResource(Res.string.common_failed)
    TransferStatus.Cancelled -> stringResource(Res.string.transfer_status_cancelled)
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
