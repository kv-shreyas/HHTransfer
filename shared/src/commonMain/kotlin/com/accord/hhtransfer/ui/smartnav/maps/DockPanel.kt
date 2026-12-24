package com.accord.hhtransfer.ui.smartnav.maps

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.maps_collapse_panel
import com.accord.hhtransfer.resources.maps_dock_left
import com.accord.hhtransfer.resources.maps_dock_right
import com.accord.hhtransfer.resources.maps_drag_to_move
import com.accord.hhtransfer.resources.maps_drag_to_resize
import com.accord.hhtransfer.resources.maps_drop_to_dock_left
import com.accord.hhtransfer.resources.maps_drop_to_dock_right
import com.accord.hhtransfer.resources.maps_expand_panel
import com.accord.hhtransfer.resources.maps_undock
import com.accord.hhtransfer.ui.components.TooltipIconButton
import org.jetbrains.compose.resources.stringResource

/** Where a Maps page's side panel is: docked to an edge, or floating over the map. */
internal enum class DockSide { Left, Right, Floating }

/**
 * How a Maps page's side panel is laid out: its side, whether it is collapsed, its width, and where it
 * floats. Kept by the screen for each page, so each page comes back the way it was left.
 */
@Stable
internal class DockState(side: DockSide, collapsed: Boolean, width: Float, floatX: Float, floatY: Float) {
    var side by mutableStateOf(side)
    /** The edge it last docked to, where collapsing a floating panel puts it. */
    var lastDocked by mutableStateOf(if (side == DockSide.Floating) DockSide.Left else side)
    var collapsed by mutableStateOf(collapsed)
    /** The docked width, in dp. */
    var width by mutableFloatStateOf(width)
    /** Where the floating panel's top left corner is, in dp from the map area's. */
    var floatX by mutableFloatStateOf(floatX)
    var floatY by mutableFloatStateOf(floatY)

    fun dock(to: DockSide) {
        side = to
        if (to != DockSide.Floating) lastDocked = to
        collapsed = false
    }

    fun collapse() {
        if (side == DockSide.Floating) side = lastDocked
        collapsed = true
    }
}

/** Keeps a panel's layout when the page is left and come back to. */
private val DockStateSaver = listSaver<DockState, Any>(
    save = { listOf(it.side.name, it.lastDocked.name, it.collapsed, it.width, it.floatX, it.floatY) },
    restore = {
        DockState(DockSide.valueOf(it[0] as String), it[2] as Boolean, it[3] as Float, it[4] as Float, it[5] as Float)
            .apply { lastDocked = DockSide.valueOf(it[1] as String) }
    },
)

/** A panel's layout, docked left at the design's width to start with. */
@Composable
internal fun rememberDockState(): DockState =
    rememberSaveable(saver = DockStateSaver) { DockState(DockSide.Left, collapsed = false, width = DEFAULT_WIDTH, floatX = 140f, floatY = 40f) }

/** The design's panel width, and how narrow or wide a drag may make it. */
private const val DEFAULT_WIDTH = 440f
private const val MIN_WIDTH = 340f
private const val MAX_WIDTH = 680f

/** How close to an edge a floating panel has to be dropped to dock there. */
private val DOCK_REACH = 64.dp

/**
 * A Maps page: [content] (the map) filling the area, and the side panel docked beside it, floating over
 * it, or collapsed to a strip. The panel's bar has a grip to drag it while floating, the dock buttons
 * and collapse; its inner edge drags to resize.
 */
@Composable
internal fun DockedLayout(
    state: DockState,
    title: String,
    /** The panel's count, shown on its collapsed strip: "Map sets · 12". */
    count: Int?,
    /** A number on the collapsed strip's badge, such as how many sets are ticked. */
    badge: Int?,
    modifier: Modifier = Modifier,
    panel: @Composable (Modifier) -> Unit,
    content: @Composable () -> Unit,
) {
    val collapsedLabel = if (count != null) "$title · $count" else title
    Row(modifier.fillMaxSize()) {
        if (state.side == DockSide.Left) DockedSlot(state, title, collapsedLabel, badge, onLeft = true, panel)
        BoxWithConstraints(Modifier.weight(1f).fillMaxHeight()) {
            content()
            if (state.side == DockSide.Floating) FloatingPanel(state, title, maxWidth.value, maxHeight.value, panel)
        }
        if (state.side == DockSide.Right) DockedSlot(state, title, collapsedLabel, badge, onLeft = false, panel)
    }
}

/** The panel docked to an edge: its bar and content, or the collapsed strip. */
@Composable
private fun DockedSlot(state: DockState, title: String, collapsedLabel: String, badge: Int?, onLeft: Boolean, panel: @Composable (Modifier) -> Unit) {
    if (!onLeft) VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    if (state.collapsed) {
        CollapsedStrip(collapsedLabel, badge, onLeft) { state.collapsed = false }
    } else {
        Box(Modifier.width(state.width.dp).fillMaxHeight().background(MaterialTheme.colorScheme.surfaceContainerLowest)) {
            Column(Modifier.fillMaxSize()) {
                DockBar(state, title, onGripDrag = null)
                panel(Modifier.weight(1f).fillMaxWidth())
            }
            ResizeHandle(state, onLeft, Modifier.align(if (onLeft) Alignment.CenterEnd else Alignment.CenterStart))
        }
    }
    if (onLeft) VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
}

/**
 * The design's bar on top of the panel: the grip, the title in capitals, Dock left, Dock right and
 * Undock (the current one lit), a rule, then Collapse.
 */
@Composable
private fun DockBar(state: DockState, title: String, onGripDrag: Modifier?) {
    val colors = MaterialTheme.colorScheme
    Column {
        Row(
            Modifier.fillMaxWidth().height(40.dp).background(colors.surfaceContainerLow).then(onGripDrag ?: Modifier).padding(start = 6.dp, end = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val grip = stringResource(Res.string.maps_drag_to_move)
            Icon(
                MapsIcons.Grip,
                contentDescription = null,
                tint = colors.outline,
                modifier = Modifier.padding(horizontal = 2.dp).size(16.dp).semantics { contentDescription = grip }
                    .then(if (onGripDrag != null) Modifier.pointerHoverIcon(PointerIcon.Hand) else Modifier),
            )
            Text(
                title.uppercase(),
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.04.em,
                color = colors.secondary,
                maxLines = 1,
                modifier = Modifier.weight(1f),
            )
            DockButton(MapsIcons.DockLeft, stringResource(Res.string.maps_dock_left), state.side == DockSide.Left) { state.dock(DockSide.Left) }
            DockButton(MapsIcons.DockRight, stringResource(Res.string.maps_dock_right), state.side == DockSide.Right) { state.dock(DockSide.Right) }
            DockButton(MapsIcons.Undock, stringResource(Res.string.maps_undock), state.side == DockSide.Floating) { state.dock(DockSide.Floating) }
            Box(Modifier.padding(horizontal = 2.dp).width(1.dp).height(18.dp).background(colors.surfaceContainerHighest))
            val towardEdge = if ((if (state.side == DockSide.Floating) state.lastDocked else state.side) == DockSide.Right) MapsIcons.ChevronRight else MapsIcons.ChevronLeft
            DockButton(towardEdge, stringResource(Res.string.maps_collapse_panel), selected = false) { state.collapse() }
        }
        HorizontalDivider(color = colors.outlineVariant)
    }
}

/** One of the bar's 28 dp buttons: lit in the accent while it is the current choice. */
@Composable
private fun DockButton(icon: ImageVector, label: String, selected: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(7.dp),
        color = if (selected) colors.primaryContainer else Color.Transparent,
        modifier = Modifier.size(28.dp),
    ) {
        TooltipIconButton(icon, label, onClick, tint = if (selected) colors.primary else colors.onSurfaceVariant)
    }
}

/** The inner edge of a docked panel: a short grey bar to drag sideways and resize it. */
@Composable
private fun ResizeHandle(state: DockState, onLeft: Boolean, modifier: Modifier) {
    val density = LocalDensity.current
    val label = stringResource(Res.string.maps_drag_to_resize)
    Box(
        modifier.width(8.dp).fillMaxHeight()
            .pointerHoverIcon(PointerIcon.Crosshair)
            .pointerInput(onLeft) {
                detectHorizontalDragGestures { change, dx ->
                    change.consume()
                    val delta = with(density) { dx.toDp().value } * if (onLeft) 1 else -1
                    state.width = (state.width + delta).coerceIn(MIN_WIDTH, MAX_WIDTH)
                }
            }
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.width(4.dp).height(44.dp).background(MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(2.dp)))
    }
}

/**
 * The panel floating over the map, as a card with a deep shadow. Dragging its bar moves it; while it
 * moves the two edges show where it can dock, the near one lit, and letting go there docks it.
 */
@Composable
private fun FloatingPanel(state: DockState, title: String, areaWidth: Float, areaHeight: Float, panel: @Composable (Modifier) -> Unit) {
    val density = LocalDensity.current
    var dragging by remember { mutableStateOf(false) }
    val width = state.width.coerceAtMost(areaWidth - 24f)
    val height = (areaHeight - state.floatY - 24f).coerceIn(240f, 760f)
    val reach = DOCK_REACH.value
    val nearLeft = dragging && state.floatX < reach
    val nearRight = dragging && state.floatX + width > areaWidth - reach

    if (dragging) {
        DropTarget(stringResource(Res.string.maps_drop_to_dock_left), lit = nearLeft, Modifier.padding(12.dp).width(if (nearLeft) width.dp else 84.dp).fillMaxHeight())
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.CenterEnd) {
            DropTarget(stringResource(Res.string.maps_drop_to_dock_right), lit = nearRight, Modifier.padding(12.dp).width(if (nearRight) width.dp else 84.dp).fillMaxHeight())
        }
    }
    val drag = Modifier.pointerInput(areaWidth, areaHeight) {
        detectDragGestures(
            onDragStart = { dragging = true },
            onDragEnd = {
                dragging = false
                when {
                    state.floatX < reach -> state.dock(DockSide.Left)
                    state.floatX + width > areaWidth - reach -> state.dock(DockSide.Right)
                }
            },
            onDragCancel = { dragging = false },
        ) { change, amount ->
            change.consume()
            with(density) {
                state.floatX = (state.floatX + amount.x.toDp().value).coerceIn(0f, (areaWidth - width).coerceAtLeast(0f))
                state.floatY = (state.floatY + amount.y.toDp().value).coerceIn(0f, (areaHeight - 120f).coerceAtLeast(0f))
            }
        }
    }
    Surface(
        modifier = Modifier.offset { with(density) { IntOffset(state.floatX.dp.roundToPx(), state.floatY.dp.roundToPx()) } }.width(width.dp).height(height.dp),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.surfaceContainerHighest),
        shadowElevation = 16.dp,
    ) {
        Column {
            DockBar(state, title, onGripDrag = drag)
            panel(Modifier.weight(1f).fillMaxWidth())
        }
    }
}

/** Where a dragged panel can be dropped: dashed, lit in the accent while the panel is near it. */
@Composable
private fun DropTarget(label: String, lit: Boolean, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier.background(if (lit) colors.primary.copy(alpha = 0.10f) else colors.surfaceContainerLowest.copy(alpha = 0.5f), shape)
            .border(2.dp, if (lit) colors.primary else colors.outline, shape),
        contentAlignment = Alignment.Center,
    ) {
        if (lit) {
            Text(
                label,
                color = colors.onPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.background(colors.primary, RoundedCornerShape(10.dp)).padding(horizontal = 14.dp, vertical = 8.dp),
            )
        }
    }
}

/**
 * The collapsed panel: a 52 dp strip with Expand, the panel's name and count running up it, and a badge
 * at its foot (how many are ticked).
 */
@Composable
private fun CollapsedStrip(label: String, badge: Int?, onLeft: Boolean, onExpand: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Column(
        Modifier.width(52.dp).fillMaxHeight().background(colors.surfaceContainerLowest).padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Surface(
            shape = RoundedCornerShape(9.dp),
            color = colors.surfaceContainerLowest,
            border = BorderStroke(1.dp, colors.surfaceContainerHighest),
            modifier = Modifier.size(34.dp),
        ) {
            TooltipIconButton(if (onLeft) MapsIcons.ChevronRight else MapsIcons.ChevronLeft, stringResource(Res.string.maps_expand_panel), onExpand)
        }
        Text(
            label.uppercase(),
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.06.em,
            color = colors.secondary,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(top = 8.dp).readingUp(),
        )
        Spacer(Modifier.weight(1f))
        if (badge != null && badge > 0) {
            Box(Modifier.size(26.dp).background(colors.primary, CircleShape), contentAlignment = Alignment.Center) {
                Text("$badge", color = colors.onPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

/** Turns text a quarter turn to read bottom to top, taking up its turned size. */
private fun Modifier.readingUp(): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints.copy(minWidth = 0, maxWidth = constraints.maxHeight, minHeight = 0, maxHeight = constraints.maxWidth))
    layout(placeable.height, placeable.width) {
        placeable.placeWithLayer(
            x = -(placeable.width - placeable.height) / 2,
            y = (placeable.width - placeable.height) / 2,
        ) { rotationZ = -90f }
    }
}
