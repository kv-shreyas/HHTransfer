package com.accord.hhtransfer.ui.smartnav.overview

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.HorizontalScrollbar
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.defaultScrollbarStyle
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.rememberScrollbarAdapter
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.DriveFileMove
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Handyman
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Timeline
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.accord.hhtransfer.domain.model.SmartNavCredential
import com.accord.hhtransfer.domain.model.SmartNavPackage
import com.accord.hhtransfer.domain.model.UsbDevice
import com.accord.hhtransfer.presentation.devicemanagement.DeviceStorageUiState
import com.accord.hhtransfer.presentation.navigation.NavigationUiState
import com.accord.hhtransfer.presentation.port.DisplayFormatter
import com.accord.hhtransfer.presentation.smartnav.SmartNavTask
import com.accord.hhtransfer.presentation.smartnav.SmartNavUiState
import com.accord.hhtransfer.presentation.smartnav.TaskState
import com.accord.hhtransfer.presentation.tracks.TrackFetchState
import com.accord.hhtransfer.presentation.tracks.TracksUiState
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.common_clear
import com.accord.hhtransfer.resources.common_failed_count
import com.accord.hhtransfer.resources.common_x_of_y
import com.accord.hhtransfer.resources.connection_fetching
import com.accord.hhtransfer.resources.count_file
import com.accord.hhtransfer.resources.count_route
import com.accord.hhtransfer.resources.count_track
import com.accord.hhtransfer.resources.count_waypoint
import com.accord.hhtransfer.resources.overview_action_clone
import com.accord.hhtransfer.resources.overview_action_credentials
import com.accord.hhtransfer.resources.overview_action_maps
import com.accord.hhtransfer.resources.overview_action_updates
import com.accord.hhtransfer.resources.overview_app_firmware
import com.accord.hhtransfer.resources.overview_caption_changed
import com.accord.hhtransfer.resources.overview_caption_staged
import com.accord.hhtransfer.resources.overview_cloned
import com.accord.hhtransfer.resources.overview_connected_ticked
import com.accord.hhtransfer.resources.overview_defaults
import com.accord.hhtransfer.resources.overview_device
import com.accord.hhtransfer.resources.overview_device_not_ticked
import com.accord.hhtransfer.resources.overview_device_ticked
import com.accord.hhtransfer.resources.overview_devices_connected
import com.accord.hhtransfer.resources.overview_devices_hint
import com.accord.hhtransfer.resources.overview_devices_hint_none
import com.accord.hhtransfer.resources.overview_devices_none
import com.accord.hhtransfer.resources.overview_files_and_database
import com.accord.hhtransfer.resources.overview_history
import com.accord.hhtransfer.resources.overview_latest
import com.accord.hhtransfer.resources.overview_logs
import com.accord.hhtransfer.resources.overview_no_database
import com.accord.hhtransfer.resources.overview_no_tracks
import com.accord.hhtransfer.resources.overview_not_started
import com.accord.hhtransfer.resources.overview_not_written
import com.accord.hhtransfer.resources.overview_nothing_yet
import com.accord.hhtransfer.resources.overview_open
import com.accord.hhtransfer.resources.overview_pushed
import com.accord.hhtransfer.resources.overview_pushing
import com.accord.hhtransfer.resources.overview_queue_empty
import com.accord.hhtransfer.resources.overview_ready_count
import com.accord.hhtransfer.resources.overview_recent_activity
import com.accord.hhtransfer.resources.overview_replaying
import com.accord.hhtransfer.resources.overview_routes
import com.accord.hhtransfer.resources.overview_section_navigation
import com.accord.hhtransfer.resources.overview_section_tools
import com.accord.hhtransfer.resources.overview_slot_bus
import com.accord.hhtransfer.resources.overview_slot_port
import com.accord.hhtransfer.resources.overview_staging_a11y
import com.accord.hhtransfer.resources.overview_storage_used
import com.accord.hhtransfer.resources.overview_tick_all
import com.accord.hhtransfer.resources.overview_tools
import com.accord.hhtransfer.resources.overview_tools_logs_downloaded
import com.accord.hhtransfer.resources.overview_tools_logs_running
import com.accord.hhtransfer.resources.overview_tracks
import com.accord.hhtransfer.resources.overview_transfers_running
import com.accord.hhtransfer.resources.overview_unit_folders
import com.accord.hhtransfer.resources.overview_unit_map_sets
import com.accord.hhtransfer.resources.overview_uploaded
import com.accord.hhtransfer.resources.overview_waypoints
import com.accord.hhtransfer.resources.overview_written
import com.accord.hhtransfer.resources.settings_no_base
import com.accord.hhtransfer.resources.smartnav_page_clone
import com.accord.hhtransfer.resources.smartnav_page_credentials
import com.accord.hhtransfer.resources.smartnav_page_maps
import com.accord.hhtransfer.resources.smartnav_ready
import com.accord.hhtransfer.resources.smartnav_transfers
import com.accord.hhtransfer.ui.smartnav.SmartNavPage
import com.accord.hhtransfer.ui.smartnav.common.SMARTNAV_BRAND
import com.accord.hhtransfer.ui.smartnav.common.countOf
import com.accord.hhtransfer.ui.smartnav.navigation.color
import com.accord.hhtransfer.ui.smartnav.navigation.icon
import com.accord.hhtransfer.ui.theme.HHTheme
import com.accord.hhtransfer.ui.theme.brandHeadingFont
import kotlin.math.max
import kotlin.math.min
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

// The hero band is always dark ink, whatever the theme, as in the design.
private val HeroInk = Color(0xFF0F2A26)

private val HeroLine = Color(0xFF2C4A45)

private val HeroMint = Color(0xFF5FD3B5)

private val HeroAmber = Color(0xFFF2B33D)

private val HeroMuted = Color(0xFFA9C4BF)

private val HeroSlot = Color(0xFF4A746D)

private val HeroSlotLabel = Color(0xFF7FA59D)

private val HeroSlash = Color(0xFF5E8A82)

/** How far the "Prepare the devices" tiles reach up into the hero band. */
private val TILE_OVERLAP = 72.dp

/**
 * The page is laid out for this much room. In another size of window everything (icons, pictures and
 * type with the tiles) is drawn in proportion to it, smaller or larger, so the page always fills the
 * window without scrolling.
 */
private val FIT_WIDTH = 1200.dp

private val FIT_HEIGHT = 860.dp

/** The smallest the page is drawn, against [FIT_WIDTH] × [FIT_HEIGHT]. */
private const val MIN_FIT_SCALE = 0.55f

/** The largest: the design's own 1920-wide artboard, so a big monitor gets its sizes, not more. */
private const val MAX_FIT_SCALE = 1.6f

private val EDGE = 40.dp

private val GAP = 20.dp

/** The hero shows this many device outlines at once; with more connected, the strip scrolls sideways. */
private const val VISIBLE_DEVICE_SLOTS = 6

private val SLOT_WIDTH = 66.dp

private val SLOT_GAP = 10.dp

/**
 * The SmartNav landing page and the hub every page opens from, as in the design's Overview: a dark band
 * with the connected devices (tick them here) and the staging folder; big tiles for what prepares the
 * devices (maps, passwords, updates, clone), reaching up into the band; then Navigation and Tools; then
 * Transfers and Recent activity. It always fits the window, without scrolling: the tiles share the height
 * that is left, and a small window draws the whole page smaller (see [FIT_HEIGHT]). It runs edge to edge,
 * so the band is full width. Errors and notices float at the bottom, over the page.
 */
@Composable
internal fun OverviewPage(
    state: SmartNavUiState,
    formatter: DisplayFormatter,
    open: (SmartNavPage) -> Unit,
    onOpenTransfers: () -> Unit,
    navigation: NavigationUiState,
    tracks: TracksUiState,
    /** Device management's storage reads, for the Device tile. */
    storage: DeviceStorageUiState,
    onOpenSettings: () -> Unit,
    onToggleTarget: (String) -> Unit,
    onTickAll: () -> Unit,
    onUntickAll: () -> Unit,
    activeTransfers: Int,
    /** Errors, messages and the working bar; they float at the bottom of the page. */
    banners: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    val heading = brandHeadingFont()
    BoxWithConstraints(modifier.fillMaxWidth()) {
        // Draw everything, dp and sp alike, in proportion to the window: smaller in a small one, larger in a big one.
        val scale = minOf(maxWidth / FIT_WIDTH, maxHeight / FIT_HEIGHT).coerceIn(MIN_FIT_SCALE, MAX_FIT_SCALE)
        val density = LocalDensity.current
        CompositionLocalProvider(LocalDensity provides Density(density.density * scale, density.fontScale)) {
            Box(Modifier.fillMaxSize()) {
                Column(Modifier.fillMaxSize()) {
                    HeroBand(state, heading, onOpenSettings, onToggleTarget, onTickAll, onUntickAll)
                    Column(
                        Modifier.weight(1f).fillMaxWidth().pullUp(TILE_OVERLAP).padding(start = EDGE, end = EDGE, bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(GAP),
                    ) {
                        Row(Modifier.weight(1.35f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(GAP)) {
                            prepareTiles(state, formatter, open).forEach { PrepareTile(it, heading, Modifier.weight(1f).fillMaxHeight()) }
                        }
                        NavigationAndTools(state, formatter, navigation, tracks, storage, open, Modifier.weight(1f).fillMaxWidth())
                        TransfersAndActivity(state, activeTransfers, onOpenTransfers)
                    }
                }
                Column(
                    Modifier.align(Alignment.BottomCenter).widthIn(max = 760.dp).fillMaxWidth().padding(horizontal = EDGE, vertical = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) { banners() }
            }
        }
    }
}

/**
 * Moves this up by [by] and makes it that much taller, so it reaches into what is above it while its
 * bottom stays where the layout put it.
 */
private fun Modifier.pullUp(by: Dp): Modifier = layout { measurable, constraints ->
    val shift = by.roundToPx()
    val placeable = measurable.measure(
        if (constraints.hasBoundedHeight) constraints.copy(minHeight = constraints.minHeight + shift, maxHeight = constraints.maxHeight + shift)
        else constraints,
    )
    layout(placeable.width, (placeable.height - shift).coerceAtLeast(0)) { placeable.place(0, -shift) }
}

// ---------------------------------------------------------------------------------------------
// The hero band
// ---------------------------------------------------------------------------------------------

@Composable
private fun HeroBand(
    state: SmartNavUiState,
    display: FontFamily,
    onOpenSettings: () -> Unit,
    onToggleTarget: (String) -> Unit,
    onTickAll: () -> Unit,
    onUntickAll: () -> Unit,
) {
    Column(
        Modifier.fillMaxWidth()
            .background(HeroInk)
            .drawBehind { drawHeroBackdrop() }
            .padding(start = EDGE, end = EDGE, top = 22.dp, bottom = TILE_OVERLAP + 24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Text(
                SMARTNAV_BRAND,
                color = Color.White,
                fontFamily = display,
                fontSize = 26.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.semantics { heading() },
            )
            StagingPill(state, onOpenSettings)
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(32.dp), verticalAlignment = Alignment.Bottom) {
            Box(Modifier.weight(1f)) { DevicesHeadline(state, display) }
            DeviceSlots(state, onToggleTarget)
            DeviceCount(state, display, onTickAll, onUntickAll)
        }
    }
}

/** A faint 40 dp grid, and contour rings around a mint point to the upper right, as in the design. */
private fun DrawScope.drawHeroBackdrop() {
    val gridLine = Color.White.copy(alpha = 0.035f)
    val step = 40.dp.toPx()
    var x = 0f
    while (x < size.width) { drawLine(gridLine, Offset(x, 0f), Offset(x, size.height), 1f); x += step }
    var y = 0f
    while (y < size.height) { drawLine(gridLine, Offset(0f, y), Offset(size.width, y), 1f); y += step }

    // The design's 1800×420 drawing, scaled to cover the band and kept to its right edge.
    val s = max(size.width / 1800f, size.height / 420f)
    withTransform({
        translate(size.width - 1800f * s, (size.height - 420f * s) / 2f)
        scale(s, s, pivot = Offset.Zero)
    }) {
        val centre = Offset(980f, 70f)
        rotate(-12f, pivot = centre) {
            for (i in 0 until 8) {
                val rx = 80f + 70f * i
                val ry = 50f + 44f * i
                drawOval(Color.White.copy(alpha = 0.07f), Offset(centre.x - rx, centre.y - ry), Size(rx * 2, ry * 2), style = Stroke(1.5f))
            }
        }
        drawCircle(HeroMint, 6f, centre)
        drawCircle(HeroMint.copy(alpha = 0.35f), 16f, centre, style = Stroke(2f))
    }
}

/** The staging folder as a pill: its name and a dot (mint when ready). Opens Settings, where it is chosen. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StagingPill(state: SmartNavUiState, onOpenSettings: () -> Unit) {
    val path = state.workspacePath.trimEnd('/')
    val name = path.substringAfterLast('/').ifEmpty { path }
    val ready = state.baseStructureReady
    val status = if (ready) stringResource(Res.string.smartnav_ready) else stringResource(Res.string.settings_no_base)
    val a11y = stringResource(Res.string.overview_staging_a11y, name, status)
    TooltipBox(
        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Below),
        tooltip = { PlainTooltip { Text(if (path.isEmpty()) status else "$path · $status") } },
        state = rememberTooltipState(),
    ) {
        Row(
            Modifier.heightIn(min = 34.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.06f))
                .border(1.dp, HeroLine, CircleShape)
                .clickable(onClick = onOpenSettings)
                .semantics { contentDescription = a11y }
                .padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(OverviewIcons.Folder, contentDescription = null, tint = Color(0xFFCFE3DE), modifier = Modifier.size(15.dp))
            if (name.isNotEmpty()) {
                Text(name, color = Color(0xFFCFE3DE), fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 220.dp))
            }
            Box(Modifier.size(7.dp).background(if (ready) HeroMint else HeroAmber, CircleShape))
        }
    }
}

@Composable
private fun DevicesHeadline(state: SmartNavUiState, heading: FontFamily) {
    val count = state.devices.size
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            if (count == 0) stringResource(Res.string.overview_devices_none) else pluralStringResource(Res.plurals.overview_devices_connected, count, count),
            color = Color.White,
            fontFamily = heading,
            fontSize = 44.sp,
            lineHeight = 47.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = (-0.025).em,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            if (count == 0) stringResource(Res.string.overview_devices_hint_none) else stringResource(Res.string.overview_devices_hint),
            color = HeroMuted,
            fontSize = 15.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * The devices as handheld outlines: dashed, numbered placeholders while none is connected; otherwise one
 * per device with where it is plugged in written down its screen (Bus 1 over Port 3), mint when ticked.
 * Clicking one ticks or unticks it. Past [VISIBLE_DEVICE_SLOTS] the strip scrolls sideways, by the
 * mouse wheel too, with a thin scrollbar under it.
 */
@Composable
private fun DeviceSlots(state: SmartNavUiState, onToggleTarget: (String) -> Unit) {
    val devices = state.devices
    val count = if (devices.isEmpty()) 4 else devices.size
    val shown = count.coerceAtMost(VISIBLE_DEVICE_SLOTS)
    val scroll = rememberScrollState()
    Column(Modifier.width(SLOT_WIDTH * shown + SLOT_GAP * (shown - 1)), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            Modifier.fillMaxWidth()
                .horizontalScroll(scroll)
                .pointerInput(scroll) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent()
                            if (event.type != PointerEventType.Scroll) continue
                            val delta = event.changes.firstOrNull()?.scrollDelta ?: continue
                            val amount = if (delta.x != 0f) delta.x else delta.y
                            if (amount != 0f) scroll.dispatchRawDelta(amount * 24f)
                        }
                    }
                },
            horizontalArrangement = Arrangement.spacedBy(SLOT_GAP),
            verticalAlignment = Alignment.Bottom,
        ) {
            if (devices.isEmpty()) {
                repeat(4) { DeviceSlot(number = it + 1, device = null, ticked = false, onClick = null) }
            } else {
                devices.forEachIndexed { index, device ->
                    val ticked = device.id in state.targetDeviceIds
                    DeviceSlot(index + 1, device, ticked) { onToggleTarget(device.id) }
                }
            }
        }
        // Room for the scrollbar is kept either way, so the band doesn't change height when it appears.
        Box(Modifier.fillMaxWidth().height(4.dp)) {
            if (count > VISIBLE_DEVICE_SLOTS) {
                HorizontalScrollbar(
                    adapter = rememberScrollbarAdapter(scroll),
                    modifier = Modifier.fillMaxSize(),
                    style = defaultScrollbarStyle().copy(
                        unhoverColor = HeroLine,
                        hoverColor = HeroMint,
                        thickness = 4.dp,
                        shape = CircleShape,
                    ),
                )
            }
        }
    }
}

/** Where [device] is plugged in, one line each: "Bus 1", "Port 1.4"; or what else is known of it. */
@Composable
private fun slotLines(device: UsbDevice): List<String> {
    val bus = device.busNumber?.let { stringResource(Res.string.overview_slot_bus, it) }
    val port = device.portPath?.takeIf { it.isNotEmpty() }?.let { stringResource(Res.string.overview_slot_port, it) }
    return listOfNotNull(bus, port).ifEmpty { listOf(device.label) }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DeviceSlot(number: Int, device: UsbDevice?, ticked: Boolean, onClick: (() -> Unit)?) {
    val shape = RoundedCornerShape(12.dp)
    val outline by animateColorAsState(if (ticked) HeroMint else if (device != null) Color(0xFFCFE3DE) else HeroSlot, label = "slotOutline")
    val ink = if (ticked) HeroMint else if (device != null) Color.White else HeroSlotLabel
    val lines = device?.let { slotLines(it) }.orEmpty()
    val body = @Composable {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Column(
            Modifier.size(width = SLOT_WIDTH, height = 96.dp)
                .clip(shape)
                .then(if (ticked) Modifier.background(HeroMint.copy(alpha = 0.14f)) else Modifier)
                .then(
                    if (device == null) Modifier.dashedBorder(outline, width = 1.5.dp, radius = 12.dp, dash = 5.dp, gap = 4.dp)
                    else Modifier.border(1.5.dp, outline, shape),
                )
                .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
                .padding(horizontal = 4.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                lines.forEach {
                    Text(it, color = ink, fontSize = 15.sp, lineHeight = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            // The home button.
            Box(Modifier.size(width = 14.dp, height = 5.dp).border(1.5.dp, outline, RoundedCornerShape(2.dp)))
        }
        // The slot number, under the phone.
        Text(number.toString().padStart(2, '0'), color = if (ticked) HeroMint else HeroSlotLabel, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        }
    }
    if (device == null) {
        body()
        return
    }
    val a11y = if (ticked) stringResource(Res.string.overview_device_ticked, device.label) else stringResource(Res.string.overview_device_not_ticked, device.label)
    TooltipBox(
        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Above),
        tooltip = { PlainTooltip { Text(device.label) } },
        state = rememberTooltipState(),
    ) {
        Box(Modifier.semantics { contentDescription = a11y }) { body() }
    }
}

/** "3 / 2": connected over ticked, big, with Tick all (or Clear, once all are ticked) under it. */
@Composable
private fun DeviceCount(state: SmartNavUiState, heading: FontFamily, onTickAll: () -> Unit, onUntickAll: () -> Unit) {
    val connected = state.devices.size
    val ticked = state.targets.size
    val allTicked = connected > 0 && ticked == connected
    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("$connected", color = Color.White, fontFamily = heading, fontSize = 56.sp, lineHeight = 56.sp, fontWeight = FontWeight.SemiBold)
            Text("/ $ticked", color = HeroSlash, fontFamily = heading, fontSize = 28.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(bottom = 4.dp))
        }
        Text(stringResource(Res.string.overview_connected_ticked), color = HeroMuted, fontSize = 13.sp)
        OutlinedButton(
            onClick = if (allTicked) onUntickAll else onTickAll,
            enabled = connected > 0,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, HeroLine),
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = Color.White,
                disabledContentColor = HeroMuted,
            ),
            contentPadding = PaddingValues(horizontal = 16.dp),
            modifier = Modifier.height(34.dp),
        ) {
            Text(
                if (allTicked) stringResource(Res.string.common_clear) else stringResource(Res.string.overview_tick_all),
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Prepare the devices: the big tiles
// ---------------------------------------------------------------------------------------------

@Composable
private fun taskStatus(task: TaskState, done: String, idle: StatusMark?): StatusMark? = when (task) {
    is TaskState.Done -> StatusMark(done, StatusKind.Good)
    is TaskState.Running -> StatusMark(stringResource(Res.string.common_x_of_y, task.finished, task.total), StatusKind.Busy)
    is TaskState.Failed -> StatusMark(stringResource(Res.string.common_failed_count, task.failed), StatusKind.Bad)
    TaskState.NotRun -> idle
}

private fun taskProgress(task: TaskState): Float? = when (task) {
    is TaskState.Running -> if (task.total > 0) task.finished.toFloat() / task.total else 0f
    is TaskState.Done -> 1f
    else -> null
}

@Composable
private fun prepareTiles(state: SmartNavUiState, formatter: DisplayFormatter, open: (SmartNavPage) -> Unit): List<PrepareTileData> {
    val notStarted = StatusMark(stringResource(Res.string.overview_not_started), StatusKind.Idle)

    val sets = state.mapSets
    val maps = state.task(SmartNavTask.Maps)

    val credentials = SmartNavCredential.entries
    val changed = credentials.count { state.credentials[it] != it.defaultValue }
    val credentialTask = state.task(SmartNavTask.Credentials)

    val ready = SmartNavPackage.entries.count { state.stagedFiles(it) > 0 }
    val packages = SmartNavPackage.entries.size
    val updates = state.task(SmartNavTask.Updates)

    val folders = state.cloneableFolders
    val clone = state.task(SmartNavTask.Clone)

    return listOf(
        PrepareTileData(
            OverviewIcons.Maps, stringResource(Res.string.smartnav_page_maps),
            taskStatus(maps, stringResource(Res.string.overview_uploaded), notStarted),
            "${sets.size}",
            "${pluralStringResource(Res.plurals.overview_unit_map_sets, sets.size)} · ${formatter.size(sets.sumOf { it.sizeBytes })}",
            taskProgress(maps),
            stringResource(Res.string.overview_action_maps),
        ) { open(SmartNavPage.Maps) },
        PrepareTileData(
            OverviewIcons.Credentials, stringResource(Res.string.smartnav_page_credentials),
            if (state.credentialsAreDefaults) StatusMark(stringResource(Res.string.overview_defaults), StatusKind.Attention)
            else taskStatus(credentialTask, stringResource(Res.string.overview_written), StatusMark(stringResource(Res.string.overview_not_written), StatusKind.Idle)),
            "$changed/${credentials.size}",
            stringResource(Res.string.overview_caption_changed),
            if (credentialTask is TaskState.Running) taskProgress(credentialTask) else changed.toFloat() / credentials.size,
            stringResource(Res.string.overview_action_credentials),
        ) { open(SmartNavPage.Credentials) },
        PrepareTileData(
            OverviewIcons.AppFirmware, stringResource(Res.string.overview_app_firmware),
            taskStatus(
                updates, stringResource(Res.string.overview_pushed),
                if (ready == 0) notStarted else StatusMark(stringResource(Res.string.overview_ready_count, ready), StatusKind.Good),
            ),
            "$ready/$packages",
            stringResource(Res.string.overview_caption_staged),
            if (updates is TaskState.Running) taskProgress(updates) else ready.toFloat() / packages,
            stringResource(Res.string.overview_action_updates),
        ) { open(SmartNavPage.Updates) },
        PrepareTileData(
            Icons.AutoMirrored.Outlined.DriveFileMove, stringResource(Res.string.smartnav_page_clone),
            if (!state.baseStructureReady && clone == TaskState.NotRun) StatusMark(stringResource(Res.string.settings_no_base), StatusKind.Attention)
            else taskStatus(clone, stringResource(Res.string.overview_cloned), notStarted),
            "${folders.size}",
            "${pluralStringResource(Res.plurals.overview_unit_folders, folders.size)} · ${countOf(Res.plurals.count_file, folders.sumOf { it.contentFiles.size })}",
            taskProgress(clone),
            stringResource(Res.string.overview_action_clone),
        ) { open(SmartNavPage.Clone) },
    )
}

@Composable
private fun PrepareTile(tile: PrepareTileData, heading: FontFamily, modifier: Modifier) {
    val interaction = remember { MutableInteractionSource() }
    val look = rememberTileLook(interaction, rest = 4.dp, raised = 10.dp)
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Surface(
        onClick = tile.onClick,
        interactionSource = interaction,
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = look.border,
        shadowElevation = look.elevation,
        modifier = modifier,
    ) {
        Box {
            // The tile's icon again, huge and faint, behind the number.
            Icon(
                tile.icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f),
                modifier = Modifier.align(Alignment.TopEnd).offset(x = 28.dp, y = 60.dp).size(150.dp),
            )
            Column(Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 22.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // The status sits beside the icon and the name has a line of its own, so narrow tiles keep both.
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconTile(tile.icon, 44.dp, 14.dp, 22.dp)
                    Spacer(Modifier.weight(1f))
                    tile.status?.let { StatusLabel(it) }
                }
                Text(
                    tile.title,
                    fontFamily = heading,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = (-0.01).em,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.weight(1f))
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        tile.number,
                        fontFamily = heading,
                        fontSize = 60.sp,
                        lineHeight = 60.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = (-0.035).em,
                    )
                    Text(tile.caption, fontSize = 15.sp, color = muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    ProgressLine(tile.progress)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(tile.action, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary, modifier = Modifier.weight(1f))
                        Icon(OverviewIcons.Arrow, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

/** A dot and a word: dashed grey for not started, an outline for needs attention, filled for done or busy. */
@Composable
private fun StatusLabel(mark: StatusMark) {
    val c = HHTheme.colors
    val color = when (mark.kind) {
        StatusKind.Idle -> MaterialTheme.colorScheme.onSurfaceVariant
        StatusKind.Attention -> c.warning.content
        StatusKind.Good -> c.success.content
        StatusKind.Busy -> c.info.content
        StatusKind.Bad -> c.danger.content
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Canvas(Modifier.size(8.dp)) {
            val w = 2.dp.toPx()
            when (mark.kind) {
                StatusKind.Idle -> drawCircle(color, radius = (size.minDimension - w) / 2, style = Stroke(w, pathEffect = PathEffect.dashPathEffect(floatArrayOf(2f, 2f))))
                StatusKind.Attention -> drawCircle(color, radius = (size.minDimension - w) / 2, style = Stroke(w))
                else -> drawCircle(color)
            }
        }
        Text(mark.text, fontSize = 13.sp, fontWeight = if (mark.kind == StatusKind.Idle) FontWeight.Medium else FontWeight.SemiBold, color = color, maxLines = 1)
    }
}

/** A 4 dp bar: dashed while nothing has started, otherwise filled in the accent as far as it got. */
@Composable
private fun ProgressLine(progress: Float?) {
    val track = MaterialTheme.colorScheme.surfaceContainerHigh
    val fill = MaterialTheme.colorScheme.primary
    Canvas(Modifier.fillMaxWidth().height(4.dp)) {
        val r = CornerRadius(size.height / 2)
        if (progress == null) {
            val dash = 6.dp.toPx()
            val gap = 4.dp.toPx()
            var x = 0f
            while (x < size.width) {
                drawRoundRect(track, Offset(x, 0f), Size(minOf(dash, size.width - x), size.height), r)
                x += dash + gap
            }
        } else {
            drawRoundRect(track, cornerRadius = r)
            if (progress > 0f) drawRoundRect(fill, size = Size(size.width * progress.coerceIn(0f, 1f), size.height), cornerRadius = r)
        }
    }
}

/** The design's neutral icon square. */
@Composable
private fun IconTile(icon: ImageVector, size: Dp, radius: Dp, iconSize: Dp) {
    Box(
        Modifier.size(size).background(MaterialTheme.colorScheme.surfaceContainer, RoundedCornerShape(radius)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(iconSize))
    }
}

@Composable
private fun rememberTileLook(interaction: MutableInteractionSource, rest: Dp, raised: Dp): TileLook {
    val hovered by interaction.collectIsHoveredAsState()
    val focused by interaction.collectIsFocusedAsState()
    val elevation by animateDpAsState(if (hovered || focused) raised else rest, label = "tileElevation")
    val outline by animateColorAsState(
        when {
            focused -> MaterialTheme.colorScheme.primary
            hovered -> MaterialTheme.colorScheme.outline
            else -> MaterialTheme.colorScheme.outlineVariant
        },
        label = "tileOutline",
    )
    return TileLook(elevation, BorderStroke(if (focused) 1.5.dp else 1.dp, outline), active = hovered || focused)
}

/** A dashed rounded outline, drawn just inside the bounds. */
private fun Modifier.dashedBorder(color: Color, width: Dp, radius: Dp, dash: Dp, gap: Dp): Modifier = drawBehind {
    val w = width.toPx()
    drawRoundRect(
        color,
        topLeft = Offset(w / 2, w / 2),
        size = Size(size.width - w, size.height - w),
        cornerRadius = CornerRadius(radius.toPx()),
        style = Stroke(w, pathEffect = PathEffect.dashPathEffect(floatArrayOf(dash.toPx(), gap.toPx()))),
    )
}

// ---------------------------------------------------------------------------------------------
// Navigation and Tools
// ---------------------------------------------------------------------------------------------

@Composable
private fun NavigationAndTools(
    state: SmartNavUiState,
    formatter: DisplayFormatter,
    navigation: NavigationUiState,
    tracks: TracksUiState,
    storage: DeviceStorageUiState,
    open: (SmartNavPage) -> Unit,
    modifier: Modifier,
) {
    val noDatabase = stringResource(Res.string.overview_no_database)
    val pushing = navigation.isPushing
    val trackCount = tracks.workspaceTracks.size
    val navTiles = listOf(
        NavTileData(
            OverviewIcons.Waypoints, stringResource(Res.string.overview_waypoints),
            when {
                pushing -> stringResource(Res.string.overview_pushing)
                navigation.hasDatabase -> countOf(Res.plurals.count_waypoint, navigation.waypoints.size)
                else -> noDatabase
            },
            Illustration.Waypoints,
        ) { open(SmartNavPage.Navigation) },
        NavTileData(
            OverviewIcons.Routes, stringResource(Res.string.overview_routes),
            when {
                pushing -> stringResource(Res.string.overview_pushing)
                navigation.hasDatabase -> countOf(Res.plurals.count_route, navigation.routes.size)
                else -> noDatabase
            },
            Illustration.Routes,
        ) { open(SmartNavPage.Navigation) },
        NavTileData(
            Icons.Outlined.Timeline, stringResource(Res.string.overview_tracks),
            when {
                tracks.fetch is TrackFetchState.Running -> stringResource(Res.string.connection_fetching)
                tracks.replay?.playing == true -> stringResource(Res.string.overview_replaying)
                trackCount == 0 -> stringResource(Res.string.overview_no_tracks)
                else -> countOf(Res.plurals.count_track, trackCount)
            },
            Illustration.Tracks,
        ) { open(SmartNavPage.Tracks) },
    )
    // Storage is read per phone in Device management; with one phone read, the tile shows what it uses.
    val used = storage.singleUsedBytes
    val logs = state.task(SmartNavTask.Logs)
    val toolTiles = listOf(
        NavTileData(
            OverviewIcons.Device, stringResource(Res.string.overview_device),
            used?.let { stringResource(Res.string.overview_storage_used, formatter.size(it)) } ?: stringResource(Res.string.overview_files_and_database),
            Illustration.Device,
        ) { open(SmartNavPage.DeviceManagement) },
        // Tools, with Logs under it: the subtitle follows the logs' download.
        NavTileData(
            Icons.Outlined.Handyman, stringResource(Res.string.overview_tools),
            when (logs) {
                is TaskState.Running -> stringResource(Res.string.overview_tools_logs_running, stringResource(Res.string.common_x_of_y, logs.finished, logs.total))
                is TaskState.Done -> stringResource(Res.string.overview_tools_logs_downloaded)
                else -> stringResource(Res.string.overview_logs)
            },
            Illustration.Tools,
        ) { open(SmartNavPage.Tools) },
    )

    // Three and two tiles, so weights of 3 and 2 give every tile the same width.
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(GAP)) {
        NavGroup(stringResource(Res.string.overview_section_navigation), navTiles, Modifier.weight(3f).fillMaxHeight())
        NavGroup(stringResource(Res.string.overview_section_tools), toolTiles, Modifier.weight(2f).fillMaxHeight())
    }
}

@Composable
private fun NavGroup(title: String, tiles: List<NavTileData>, modifier: Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            title.uppercase(),
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.1.em,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.semantics { heading() },
        )
        Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(GAP)) {
            tiles.forEach { NavTile(it, Modifier.weight(1f).fillMaxHeight()) }
        }
    }
}

@Composable
private fun NavTile(tile: NavTileData, modifier: Modifier) {
    val interaction = remember { MutableInteractionSource() }
    val look = rememberTileLook(interaction, rest = 3.dp, raised = 8.dp)
    Surface(
        onClick = tile.onClick,
        interactionSource = interaction,
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = look.border,
        shadowElevation = look.elevation,
        modifier = modifier,
    ) {
        Column {
            val art = Art(
                ground = MaterialTheme.colorScheme.surfaceContainer,
                faint = MaterialTheme.colorScheme.outlineVariant,
                line = MaterialTheme.colorScheme.outline,
                // The design's ink, in light and dark mode alike.
                ink = MaterialTheme.colorScheme.secondary,
                accent = MaterialTheme.colorScheme.primary,
                onInk = MaterialTheme.colorScheme.surfaceContainerLowest,
            )
            // The picture takes whatever height the tile has beyond its name.
            val numbers = rememberTextMeasurer()
            Canvas(Modifier.fillMaxWidth().weight(1f)) { drawIllustration(tile.art, art, numbers) }
            Box(Modifier.fillMaxWidth().height(1.dp).background(MaterialTheme.colorScheme.outlineVariant))
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    IconTile(tile.icon, 42.dp, 12.dp, 18.dp)
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(tile.title, fontSize = 19.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(tile.subtitle, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                Icon(
                    OverviewIcons.Arrow,
                    contentDescription = null,
                    tint = if (look.active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

/**
 * The small picture at the top of a Navigation or Tools tile, drawn in the design's 220×72 box. The box
 * is fitted whole and centred, so as the window (and so the tile) changes shape the picture grows or
 * shrinks with it and nothing is cut off; the ground fills the rest.
 */
private fun DrawScope.drawIllustration(kind: Illustration, c: Art, numbers: TextMeasurer) {
    drawRect(c.ground)
    val s = min(size.width / 220f, size.height / 72f)
    withTransform({
        translate((size.width - 220f * s) / 2f, (size.height - 72f * s) / 2f)
        scale(s, s, pivot = Offset.Zero)
    }) {
        when (kind) {
            Illustration.Waypoints -> {
                val path = Path().apply {
                    moveTo(20f, 58f)
                    cubicTo(60f, 50f, 70f, 22f, 110f, 30f)
                    cubicTo(150f, 38f, 170f, 50f, 196f, 34f)
                }
                drawPath(path, c.line, style = Stroke(1.5f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(3f, 4f))))
                drawCircle(c.ink, 4f, Offset(20f, 58f))
                drawCircle(c.ink, 4f, Offset(110f, 30f))
                val pin = Path().apply {
                    moveTo(196f, 38f)
                    cubicTo(196f, 38f, 189f, 32f, 189f, 27f)
                    cubicTo(189f, 23.1f, 192.1f, 20f, 196f, 20f)
                    cubicTo(199.9f, 20f, 203f, 23.1f, 203f, 27f)
                    cubicTo(203f, 32f, 196f, 38f, 196f, 38f)
                    close()
                }
                drawPath(pin, c.accent)
            }
            Illustration.Routes -> {
                val faintLine = Path().apply { moveTo(10f, 20f); lineTo(60f, 14f); lineTo(110f, 22f) }
                drawPath(faintLine, c.faint, style = Stroke(1.5f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(3f, 4f))))
                val points = listOf(Offset(22f, 58f), Offset(70f, 40f), Offset(118f, 50f), Offset(166f, 24f), Offset(200f, 30f))
                val route = Path().apply {
                    moveTo(points[0].x, points[0].y)
                    points.drop(1).forEach { lineTo(it.x, it.y) }
                }
                drawPath(route, c.accent, style = Stroke(3f, join = StrokeJoin.Round))
                // Each stop numbered, as in the design: the two ends filled, with light numbers.
                val number = TextStyle(fontSize = 8f.toSp(), fontWeight = FontWeight.Bold)
                points.forEachIndexed { i, p ->
                    val ends = i == 0 || i == points.lastIndex
                    drawCircle(if (ends) c.ink else c.onInk, 7f, p)
                    drawCircle(c.ink, 7f, p, style = Stroke(2f))
                    val label = numbers.measure("${i + 1}", number)
                    drawText(
                        label,
                        color = if (ends) c.onInk else c.ink,
                        topLeft = Offset(p.x - label.size.width / 2f, p.y - label.size.height / 2f),
                    )
                }
            }
            Illustration.Tracks -> {
                val first = Path().apply {
                    moveTo(0f, 50f)
                    cubicTo(30f, 20f, 50f, 60f, 80f, 36f)
                    cubicTo(110f, 12f, 130f, 14f, 160f, 40f)
                    cubicTo(190f, 66f, 200f, 52f, 220f, 30f)
                }
                drawPath(first, c.ink, style = Stroke(2f))
                val second = Path().apply {
                    moveTo(0f, 60f)
                    cubicTo(40f, 40f, 70f, 66f, 110f, 50f)
                    cubicTo(150f, 34f, 170f, 30f, 220f, 50f)
                }
                drawPath(second, c.accent, style = Stroke(2f))
            }
            // As the design draws it: a phone, linked by dashed lines to a folder (files) and a stack of
            // discs (database), all in the design's own coordinates.
            Illustration.Device -> {
                // The phone: white, outlined, with three faint screen lines and a home button.
                drawRoundRect(c.onInk, Offset(46f, 9f), Size(26f, 54f), CornerRadius(5f))
                drawRoundRect(c.ink, Offset(46f, 9f), Size(26f, 54f), CornerRadius(5f), style = Stroke(1.6f))
                drawRoundRect(c.faint, Offset(51f, 16f), Size(16f, 3f), CornerRadius(1.5f))
                drawRoundRect(c.faint, Offset(51f, 22f), Size(12f, 3f), CornerRadius(1.5f))
                drawRoundRect(c.faint, Offset(51f, 28f), Size(14f, 3f), CornerRadius(1.5f))
                drawCircle(c.ink, 2f, Offset(59f, 56f))
                // The links: out of the phone, then up to the folder and along to the database.
                drawPath(
                    svgPath("M74 36 H92 M92 24 V48 M92 24 H104 M92 48 H136"),
                    c.accent,
                    style = Stroke(1.6f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(3f, 3f))),
                )
                // Files: a solid folder.
                drawPath(
                    svgPath("M106 16 h9 l3 3 h12 a2 2 0 0 1 2 2 v10 a2 2 0 0 1 -2 2 h-24 a2 2 0 0 1 -2 -2 v-13 a2 2 0 0 1 2 -2z"),
                    c.accent,
                )
                // Database: two disc sides and the top, each filled then outlined, then the stack's outline.
                for (d in listOf(
                    "M138 56 v-4 a14 4 0 0 0 28 0 v4 a14 4 0 0 1 -28 0z",
                    "M138 48 v-4 a14 4 0 0 0 28 0 v4 a14 4 0 0 1 -28 0z",
                )) {
                    val disc = svgPath(d)
                    drawPath(disc, c.faint)
                    drawPath(disc, c.line, style = Stroke(1f))
                }
                drawOval(c.faint, Offset(138f, 38f), Size(28f, 8f))
                drawOval(c.line, Offset(138f, 38f), Size(28f, 8f), style = Stroke(1f))
                drawPath(svgPath("M138 44 v12 a14 4 0 0 0 28 0 v-12"), c.line, style = Stroke(1f))
            }
            Illustration.Tools -> {
                val heights = listOf(20f, 34f, 26f, 44f, 30f, 52f, 38f, 60f, 28f)
                heights.forEachIndexed { i, h ->
                    drawRoundRect(if (i == 7) c.accent else c.faint, Offset(16f + 20f * i, 72f - h), Size(12f, h), CornerRadius(2f))
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Transfers and Recent activity
// ---------------------------------------------------------------------------------------------

@Composable
private fun TransfersAndActivity(state: SmartNavUiState, activeTransfers: Int, onOpenTransfers: () -> Unit) {
    val latest = state.recentActivity.firstOrNull()
    val transfers = @Composable { mod: Modifier ->
        SummaryRow(
            OverviewIcons.Transfers,
            stringResource(Res.string.smartnav_transfers),
            if (activeTransfers > 0) pluralStringResource(Res.plurals.overview_transfers_running, activeTransfers, activeTransfers)
            else stringResource(Res.string.overview_queue_empty),
            stringResource(Res.string.overview_open),
            dashed = false,
            onClick = onOpenTransfers,
            modifier = mod,
        )
    }
    val activity = @Composable { mod: Modifier ->
        SummaryRow(
            OverviewIcons.History,
            stringResource(Res.string.overview_recent_activity),
            latest?.let { stringResource(Res.string.overview_latest, it.request.displayName, statusText(it.status)) } ?: stringResource(Res.string.overview_nothing_yet),
            stringResource(Res.string.overview_history),
            dashed = latest == null,
            onClick = onOpenTransfers,
            modifier = mod,
        )
    }
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(GAP)) {
        transfers(Modifier.weight(1f).fillMaxHeight())
        activity(Modifier.weight(1f).fillMaxHeight())
    }
}

/** A slim row: icon, a title over one line of status, and a link. Dashed and see-through while empty. */
@Composable
private fun SummaryRow(
    icon: ImageVector,
    title: String,
    status: String,
    action: String,
    dashed: Boolean,
    onClick: () -> Unit,
    modifier: Modifier,
) {
    val shape = RoundedCornerShape(16.dp)
    val outline = MaterialTheme.colorScheme.outlineVariant
    Row(
        modifier
            .then(
                if (dashed) {
                    Modifier.dashedBorder(outline, width = 1.dp, radius = 16.dp, dash = 6.dp, gap = 4.dp)
                } else {
                    Modifier.background(MaterialTheme.colorScheme.surfaceContainerLowest, shape).border(1.dp, outline, shape)
                },
            )
            .padding(horizontal = 18.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(22.dp))
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            Text(status, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        TextButton(onClick = onClick) {
            Text(action, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

/** A path from the design's SVG path data, in its own coordinates. */
private fun svgPath(d: String): Path = PathParser().parsePathString(d).toPath()
