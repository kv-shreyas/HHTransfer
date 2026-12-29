package com.accord.hhtransfer.ui.smartnav.tools

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CropSquare
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Fullscreen
import androidx.compose.material.icons.outlined.FullscreenExit
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.PowerSettingsNew
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.isCtrlPressed
import androidx.compose.ui.input.pointer.isPrimaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.accord.hhtransfer.domain.model.MirrorFrame
import com.accord.hhtransfer.domain.model.MirrorKey
import com.accord.hhtransfer.domain.model.MirrorPoint
import com.accord.hhtransfer.domain.model.MirrorTouchAction
import com.accord.hhtransfer.domain.model.Tool
import com.accord.hhtransfer.domain.model.UsbDevice
import com.accord.hhtransfer.presentation.common.asString
import com.accord.hhtransfer.presentation.smartnav.SmartNavUiState
import com.accord.hhtransfer.presentation.smartnav.SmartNavViewModel
import com.accord.hhtransfer.presentation.tools.MirrorView
import com.accord.hhtransfer.presentation.tools.ScreenMirrorViewModel
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.lv_start_title
import com.accord.hhtransfer.resources.lv_try_again
import com.accord.hhtransfer.resources.sm_back
import com.accord.hhtransfer.resources.sm_failed
import com.accord.hhtransfer.resources.sm_footer
import com.accord.hhtransfer.resources.sm_fps
import com.accord.hhtransfer.resources.sm_home
import com.accord.hhtransfer.resources.sm_maximize
import com.accord.hhtransfer.resources.sm_mirroring
import com.accord.hhtransfer.resources.sm_no_devices
import com.accord.hhtransfer.resources.sm_note
import com.accord.hhtransfer.resources.sm_power
import com.accord.hhtransfer.resources.sm_recents
import com.accord.hhtransfer.resources.sm_reconnect
import com.accord.hhtransfer.resources.sm_restore
import com.accord.hhtransfer.resources.sm_start_body
import com.accord.hhtransfer.resources.sm_starting
import com.accord.hhtransfer.resources.sm_starting_body
import com.accord.hhtransfer.resources.sm_subtitle
import com.accord.hhtransfer.ui.files.IconAction
import com.accord.hhtransfer.ui.files.decodeImage
import com.accord.hhtransfer.ui.smartnav.common.FormButton
import com.accord.hhtransfer.ui.smartnav.common.Pill
import com.accord.hhtransfer.ui.theme.HHTheme
import com.accord.hhtransfer.ui.theme.Tone
import kotlin.math.pow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/**
 * The Screen mirror tool, like scrcpy for every ticked device: its heading with Reconnect; a card per
 * device with its screen, live, which takes clicks as taps, drags as swipes, the mouse wheel as scrolling and
 * Ctrl with the mouse wheel as a pinch to zoom, and under it Back, Home,
 * Recent apps and power; and the target devices down the right with how each mirror is doing.
 * Ticked devices are mirrored while the tool is open. Narrow windows tick by chips.
 */
@Composable
internal fun ScreenMirrorTool(
    state: SmartNavUiState,
    smartNav: SmartNavViewModel,
    viewModel: ScreenMirrorViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ui by viewModel.state.collectAsState()
    val targets = state.targets
    WatchWhileOpen(targets, viewModel::watch, viewModel::stopWatching)
    val maximized = targets.firstOrNull { it.id == ui.maximized }
    if (maximized != null) {
        MaximizedMirror(maximized, ui.mirrors[maximized.id], viewModel, modifier)
        return
    }
    DeviceToolPage(
        state, smartNav, modifier,
        header = {
            ReadToolHeading(
                Tool.ScreenMirror, stringResource(Res.string.sm_subtitle), targets.any { ui.isStarting(it.id) }, targets, onBack,
                { viewModel.restart(targets) }, again = Res.string.sm_reconnect,
            )
            Text(stringResource(Res.string.sm_note), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        },
        aside = {
            ToolTargetsAside(state, smartNav, stringResource(Res.string.sm_no_devices), stringResource(Res.string.sm_footer), it) { device ->
                val view = ui.mirrors[device.id]
                TargetStatus(device.label, stringResource(view.statusLabel))
                MirrorPill(view)
            }
        },
    ) {
        when {
            state.devices.isEmpty() -> ToolStartNote(Tool.ScreenMirror.icon, stringResource(Res.string.sm_no_devices), null)
            targets.isEmpty() -> ToolStartNote(Tool.ScreenMirror.icon, stringResource(Res.string.lv_start_title), stringResource(Res.string.sm_start_body))
            else -> LiveCardGrid(targets) { device -> MirrorCard(device, ui.mirrors[device.id], viewModel) }
        }
    }
}

/** One device: its name, how its mirror is doing and its full screen button, then its screen and its buttons. */
@Composable
private fun MirrorCard(device: UsbDevice, view: MirrorView?, viewModel: ScreenMirrorViewModel) {
    DeviceToolCard(PaddingValues(horizontal = 22.dp, vertical = 20.dp)) {
        MirrorTitle(device, view) {
            IconAction(Icons.Outlined.Fullscreen, stringResource(Res.string.sm_maximize), enabled = true, bordered = true) { viewModel.maximize(device) }
        }
        MirrorBody(device, view, viewModel, Modifier.fillMaxWidth().heightIn(max = MAX_SCREEN_HEIGHT))
        MirrorKeys(device, view, viewModel)
    }
}

/**
 * One device's mirror across the whole page, its screen as large as fits, until its exit button or Esc
 * puts every device's mirror back side by side.
 */
@Composable
private fun MaximizedMirror(device: UsbDevice, view: MirrorView?, viewModel: ScreenMirrorViewModel, modifier: Modifier) {
    // Focused so Esc reaches it without a click first.
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    Column(
        modifier.fillMaxSize()
            .focusRequester(focus)
            .onKeyEvent { event ->
                (event.type == KeyEventType.KeyUp && event.key == Key.Escape).also { if (it) viewModel.restore() }
            }
            .focusable()
            .padding(horizontal = 24.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        MirrorTitle(device, view) {
            IconAction(Icons.Outlined.FullscreenExit, stringResource(Res.string.sm_restore), enabled = true, bordered = true, onClick = viewModel::restore)
        }
        MirrorBody(device, view, viewModel, Modifier.fillMaxWidth().weight(1f))
        MirrorKeys(device, view, viewModel)
    }
}

/** A mirror's device name, how it's doing, then [action]. */
@Composable
private fun MirrorTitle(device: UsbDevice, view: MirrorView?, action: @Composable () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            device.label, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        MirrorPill(view)
        action()
    }
}

/** The device's screen, in [screenModifier]'s room, or what's happening instead. */
@Composable
private fun MirrorBody(device: UsbDevice, view: MirrorView?, viewModel: ScreenMirrorViewModel, screenModifier: Modifier) {
    when (view) {
        null, MirrorView.Starting -> ToolCardNote(null, stringResource(Res.string.sm_starting_body, device.label)) {}
        is MirrorView.Failed -> ToolCardNote(Icons.Outlined.ErrorOutline, view.reason.asString()) {
            FormButton(stringResource(Res.string.lv_try_again), { viewModel.restart(listOf(device)) }, icon = Icons.Outlined.Refresh, height = 36.dp)
        }
        is MirrorView.Showing -> MirrorScreen(view.frame, device, viewModel, screenModifier)
    }
}

/** Back, Home, Recent apps and Power, pressed on the device. */
@Composable
private fun MirrorKeys(device: UsbDevice, view: MirrorView?, viewModel: ScreenMirrorViewModel) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
        MirrorKey.entries.forEach { key ->
            IconAction(key.icon, stringResource(key.label), enabled = view is MirrorView.Showing, bordered = true) { viewModel.press(device, key) }
        }
    }
}

/**
 * The device's latest picture, as large as fits in [modifier]'s room at its own shape, used as its
 * screen: a click is a tap and a drag a swipe; the mouse wheel scrolls what's under the pointer; and with
 * Ctrl held, the wheel is a two-finger pinch around the pointer, up to zoom in and down to zoom out. Points go as fractions of the picture: the device maps them onto its screen.
 */
@Composable
private fun MirrorScreen(frame: MirrorFrame, device: UsbDevice, viewModel: ScreenMirrorViewModel, modifier: Modifier) {
    // The last picture stays up until the next one is decoded, so the screen never blinks.
    var shown by remember { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(frame) { withContext(Dispatchers.Default) { decodeImage(frame.jpeg) }?.let { shown = it } }
    Box(modifier, contentAlignment = Alignment.Center) {
        Box(
            Modifier.aspectRatio(frame.width.toFloat() / frame.height, matchHeightConstraintsFirst = true)
                .clip(RoundedCornerShape(12.dp))
                .background(Color.Black)
                .pointerInput(device, viewModel) {
                    fun Offset.onPicture() = MirrorPoint(x / size.width, y / size.height)
                    val pinchStart = PINCH_START_SPREAD.toPx()
                    val pinchLeast = PINCH_LEAST_SPREAD.toPx()
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull() ?: continue
                            when {
                                event.type == PointerEventType.Scroll && event.keyboardModifiers.isCtrlPressed ->
                                    pinchByWheel(change, pinchStart, pinchLeast..maxOf(size.width, size.height).toFloat()) { action, centre, spread ->
                                        viewModel.pinch(device, action, Offset(centre.x - spread, centre.y).onPicture(), Offset(centre.x + spread, centre.y).onPicture())
                                    }
                                event.type == PointerEventType.Scroll -> {
                                    // The desktop's wheel counts down as positive; Android counts up.
                                    viewModel.scroll(device, change.position.onPicture(), change.scrollDelta.x, -change.scrollDelta.y)
                                    change.consume()
                                }
                                event.type == PointerEventType.Press && event.buttons.isPrimaryPressed ->
                                    follow(change) { action, at -> viewModel.touch(device, action, at.onPicture()) }
                            }
                        }
                    }
                },
        ) {
            shown?.let { Image(it, contentDescription = null, Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds) }
        }
    }
}

/**
 * A pinch made with the wheel, Ctrl held, from the turn [first]: two fingers go down [start] either side of
 * the pointer, each notch up spreads them (zoom in) and each down closes them (zoom out), within [spreads];
 * and they lift once the wheel has rested [PINCH_RELEASE_MS], or Ctrl is let go, or a button is pressed. One
 * pinch for the whole turn, as a hand would make it, so the device zooms smoothly rather than in jumps.
 */
private suspend fun AwaitPointerEventScope.pinchByWheel(
    first: PointerInputChange,
    start: Float,
    spreads: ClosedFloatingPointRange<Float>,
    send: (MirrorTouchAction, Offset, Float) -> Unit,
) {
    val centre = first.position
    var spread = start
    send(MirrorTouchAction.Down, centre, spread)
    var turn: PointerInputChange? = first
    while (turn != null) {
        // The desktop's wheel counts down as positive: down closes the fingers.
        spread = (spread * PINCH_PER_NOTCH.pow(-turn.scrollDelta.y)).coerceIn(spreads)
        send(MirrorTouchAction.Move, centre, spread)
        turn.consume()
        turn = null
        while (turn == null) {
            val event = withTimeoutOrNull(PINCH_RELEASE_MS) { awaitPointerEvent() } ?: break
            val change = event.changes.firstOrNull() ?: continue
            when {
                event.type == PointerEventType.Scroll && event.keyboardModifiers.isCtrlPressed -> turn = change
                event.type == PointerEventType.Press || !event.keyboardModifiers.isCtrlPressed -> break
            }
        }
    }
    send(MirrorTouchAction.Up, centre, spread)
}

/**
 * Follows the pointer pressed at [down] until it's let go: [send] gets Down where it was pressed, Moves as
 * it's dragged, then Up where it was let go. Moves are sampled about 60 times a second; any that pile up
 * are merged before they cross the link.
 */
private suspend fun AwaitPointerEventScope.follow(down: PointerInputChange, send: (MirrorTouchAction, Offset) -> Unit) {
    down.consume()
    send(MirrorTouchAction.Down, down.position)
    var last = down.position
    var lastSentMs = down.uptimeMillis
    while (true) {
        val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id }
        if (change == null || !change.pressed) {
            send(MirrorTouchAction.Up, change?.position ?: last)
            change?.consume()
            return
        }
        last = change.position
        if (change.positionChanged() && change.uptimeMillis - lastSentMs >= MOVE_INTERVAL_MS) {
            send(MirrorTouchAction.Move, last)
            lastSentMs = change.uptimeMillis
        }
        change.consume()
    }
}

/** The mirror's pictures a second, or that it's starting or failed. */
@Composable
private fun MirrorPill(view: MirrorView?) {
    val colors = MaterialTheme.colorScheme
    when (view) {
        is MirrorView.Showing -> Pill(stringResource(Res.string.sm_fps, view.fps), Tone(colors.primaryContainer, colors.primary), dot = true)
        is MirrorView.Failed -> Pill(stringResource(Res.string.sm_failed), HHTheme.colors.danger, dot = true)
        null, MirrorView.Starting -> Pill(stringResource(Res.string.sm_starting), HHTheme.colors.neutral, dot = true)
    }
}

private val MirrorView?.statusLabel: StringResource
    get() = when (this) {
        is MirrorView.Showing -> Res.string.sm_mirroring
        is MirrorView.Failed -> Res.string.sm_failed
        null, MirrorView.Starting -> Res.string.sm_starting
    }

private val MirrorKey.label: StringResource
    get() = when (this) {
        MirrorKey.Back -> Res.string.sm_back
        MirrorKey.Home -> Res.string.sm_home
        MirrorKey.Recents -> Res.string.sm_recents
        MirrorKey.Power -> Res.string.sm_power
    }

private val MirrorKey.icon: ImageVector
    get() = when (this) {
        MirrorKey.Back -> Icons.AutoMirrored.Outlined.ArrowBack
        MirrorKey.Home -> Icons.Outlined.Home
        MirrorKey.Recents -> Icons.Outlined.CropSquare
        MirrorKey.Power -> Icons.Outlined.PowerSettingsNew
    }

private const val MOVE_INTERVAL_MS = 16L

/** How tall a screen stands in its card; full screen it's as tall as the page. */
private val MAX_SCREEN_HEIGHT = 640.dp

/** How far each finger of a pinch starts from the pointer, and how near it may come. */
private val PINCH_START_SPREAD = 80.dp
private val PINCH_LEAST_SPREAD = 8.dp

/** How much a wheel notch spreads a pinch's fingers (or, turned down, closes them). */
private const val PINCH_PER_NOTCH = 1.15f

/** How long the wheel rests before a pinch's fingers lift. */
private const val PINCH_RELEASE_MS = 250L
