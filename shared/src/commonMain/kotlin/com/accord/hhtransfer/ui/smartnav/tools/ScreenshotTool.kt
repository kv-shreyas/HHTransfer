package com.accord.hhtransfer.ui.smartnav.tools

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.BrokenImage
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.accord.hhtransfer.domain.model.RemoteFile
import com.accord.hhtransfer.domain.model.Tool
import com.accord.hhtransfer.domain.model.UsbDevice
import com.accord.hhtransfer.presentation.common.asString
import com.accord.hhtransfer.presentation.files.FilePreview
import com.accord.hhtransfer.presentation.port.DisplayFormatter
import com.accord.hhtransfer.presentation.smartnav.SmartNavUiState
import com.accord.hhtransfer.presentation.smartnav.SmartNavViewModel
import com.accord.hhtransfer.presentation.tools.ScreenshotFetch
import com.accord.hhtransfer.presentation.tools.ScreenshotToolUiState
import com.accord.hhtransfer.presentation.tools.ScreenshotToolViewModel
import com.accord.hhtransfer.presentation.tools.screenshotKey
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.common_clear
import com.accord.hhtransfer.resources.count_device
import com.accord.hhtransfer.resources.tl_back
import com.accord.hhtransfer.resources.ss_failed
import com.accord.hhtransfer.resources.ss_fetch_again
import com.accord.hhtransfer.resources.ss_fetch_from
import com.accord.hhtransfer.resources.ss_fetched
import com.accord.hhtransfer.resources.ss_fetched_at
import com.accord.hhtransfer.resources.ss_fetching
import com.accord.hhtransfer.resources.ss_fetching_body
import com.accord.hhtransfer.resources.ss_footer
import com.accord.hhtransfer.resources.ss_no_devices
import com.accord.hhtransfer.resources.ss_none
import com.accord.hhtransfer.resources.ss_not_fetched
import com.accord.hhtransfer.resources.ss_not_fetched_body
import com.accord.hhtransfer.resources.ss_note
import com.accord.hhtransfer.resources.ss_on_device
import com.accord.hhtransfer.resources.ss_save_all
import com.accord.hhtransfer.resources.ss_save_n
import com.accord.hhtransfer.resources.ss_select_all
import com.accord.hhtransfer.resources.ss_show_more
import com.accord.hhtransfer.resources.ss_start_body
import com.accord.hhtransfer.resources.ss_start_title
import com.accord.hhtransfer.resources.ss_subtitle
import com.accord.hhtransfer.resources.ss_try_again
import com.accord.hhtransfer.resources.td_ticked
import com.accord.hhtransfer.ui.files.FileViewerDialog
import com.accord.hhtransfer.ui.files.IconAction
import com.accord.hhtransfer.ui.files.decoded
import com.accord.hhtransfer.ui.smartnav.Message
import com.accord.hhtransfer.ui.smartnav.common.FormButton
import com.accord.hhtransfer.ui.smartnav.common.FormButtonStyle
import com.accord.hhtransfer.ui.smartnav.common.HeroColors
import com.accord.hhtransfer.ui.smartnav.common.Pill
import com.accord.hhtransfer.ui.smartnav.common.TargetDevicesAside
import com.accord.hhtransfer.ui.smartnav.common.countOf
import com.accord.hhtransfer.ui.smartnav.navigation.LinkText
import com.accord.hhtransfer.ui.smartnav.navigation.TickBox
import com.accord.hhtransfer.ui.theme.HHTheme
import com.accord.hhtransfer.ui.theme.Tone
import org.jetbrains.compose.resources.stringResource

/**
 * The Screenshot tool: its heading with Save all and Fetch, then a card per ticked device with its
 * screenshots as phone-shaped thumbnails (click to tick for saving, double-click to look at one large),
 * and the target devices down the right. Narrow windows tick devices as chips above the cards instead.
 */
@Composable
internal fun ScreenshotTool(
    state: SmartNavUiState,
    smartNav: SmartNavViewModel,
    viewModel: ScreenshotToolViewModel,
    formatter: DisplayFormatter,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ui by viewModel.state.collectAsState()
    val targets = state.targets
    BoxWithConstraints(modifier.fillMaxSize()) {
        // Read here: the scopes below can't see BoxWithConstraints' own values.
        val asideWidth: Dp? = when {
            maxWidth >= WIDE_ASIDE_MIN_WIDTH -> 380.dp
            maxWidth >= ASIDE_MIN_WIDTH -> 300.dp
            else -> null
        }
        val compact = maxWidth < COMPACT_WIDTH
        Row(Modifier.fillMaxSize()) {
            Column(
                Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState())
                    .padding(horizontal = if (compact) 20.dp else 40.dp, vertical = if (compact) 20.dp else 32.dp),
                verticalArrangement = Arrangement.spacedBy(22.dp),
            ) {
                Heading(ui, targets, viewModel, onBack)
                Text(stringResource(Res.string.ss_note), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                ui.message?.let { Message(it.asString(), viewModel::dismissMessage) }
                if (asideWidth == null && state.devices.isNotEmpty()) DeviceChips(state, smartNav)
                when {
                    state.devices.isEmpty() -> StartNote(stringResource(Res.string.ss_no_devices), null)
                    targets.isEmpty() -> StartNote(stringResource(Res.string.ss_start_title), stringResource(Res.string.ss_start_body))
                    else -> targets.forEach { device -> DeviceCard(device, ui, viewModel, formatter) }
                }
            }
            if (asideWidth != null) Targets(state, smartNav, ui, formatter, Modifier.width(asideWidth).fillMaxHeight())
        }
    }

    ui.viewer?.let { open ->
        FileViewerDialog(
            viewer = open.viewer,
            photos = ui.screenshotsOf(open.deviceId),
            formatter = formatter,
            onOpen = { viewModel.openViewer(open.deviceId, it) },
            onDownload = { viewModel.saveOne(open.deviceId, it) },
            onClose = viewModel::closeViewer,
        )
    }
}

// ---- Heading

/** Back, the tool's pale tile, name and line, then Save all to… and Fetch from N devices. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Heading(ui: ScreenshotToolUiState, targets: List<UsbDevice>, viewModel: ScreenshotToolViewModel, onBack: () -> Unit) {
    val ids = targets.map { it.id }
    val fetching = ids.any(ui::isFetching)
    FlowRow(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        IconAction(Icons.AutoMirrored.Filled.ArrowBack, stringResource(Res.string.tl_back), enabled = true, bordered = true, size = 40.dp, onClick = onBack)
        ToolHeading(
            Tool.Screenshot.icon, stringResource(Tool.Screenshot.nameRes), stringResource(Res.string.ss_subtitle),
            Modifier.weight(1f).widthIn(min = 300.dp), light = true,
        )
        FormButton(
            stringResource(Res.string.ss_save_all), { viewModel.save(targets) },
            icon = Icons.Outlined.Download, enabled = ui.tickedCount(ids) > 0, height = 40.dp,
        )
        FormButton(
            stringResource(Res.string.ss_fetch_from, countOf(Res.plurals.count_device, targets.size)), { viewModel.fetch(targets) },
            icon = Icons.Outlined.Refresh, style = FormButtonStyle.Dark, enabled = targets.isNotEmpty() && !fetching, busy = fetching, height = 40.dp,
        )
    }
}

/** Nothing to show yet: no device connected, or none ticked. */
@Composable
private fun StartNote(title: String, body: String?) {
    val colors = MaterialTheme.colorScheme
    Column(
        Modifier.fillMaxWidth().padding(vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(Icons.Outlined.PhotoCamera, contentDescription = null, tint = colors.onSurfaceVariant, modifier = Modifier.size(30.dp))
        Text(title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
        body?.let { Text(it, fontSize = 13.sp, color = colors.onSurfaceVariant, textAlign = TextAlign.Center) }
    }
}

/** The devices as chips to tick, for a window too narrow for the aside. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DeviceChips(state: SmartNavUiState, smartNav: SmartNavViewModel) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        state.devices.forEach { device ->
            FilterChip(
                selected = device.id in state.targetDeviceIds,
                onClick = { smartNav.toggleTarget(device.id) },
                label = { Text(device.label, maxLines = 1) },
            )
        }
    }
}

// ---- A device's card

/**
 * One ticked device on a white card: its name, what fetching found and Save N to…, then its
 * screenshots; before fetching (or after it fails, or while it runs) a note and the way on instead.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DeviceCard(device: UsbDevice, ui: ScreenshotToolUiState, viewModel: ScreenshotToolViewModel, formatter: DisplayFormatter) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(18.dp)
    val fetch = ui.fetches[device.id]
    Column(
        Modifier.fillMaxWidth()
            .shadow(3.dp, shape, ambientColor = HeroColors.Ink.copy(alpha = 0.25f), spotColor = HeroColors.Ink.copy(alpha = 0.25f))
            .background(colors.surfaceContainerLowest, shape)
            .border(1.dp, colors.outlineVariant, shape)
            .padding(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        FlowRow(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                device.label, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).widthIn(min = 140.dp),
            )
            when (fetch) {
                is ScreenshotFetch.Fetched -> {
                    Text(stringResource(Res.string.ss_on_device, fetch.screenshots.size, formatter.date(fetch.atEpochMs)), fontSize = 12.sp, color = colors.onSurfaceVariant)
                    if (fetch.screenshots.isNotEmpty()) {
                        val all = ui.tickedOf(device.id).size == fetch.screenshots.size
                        LinkText(stringResource(if (all) Res.string.common_clear else Res.string.ss_select_all), fontSize = 13) { viewModel.tickAll(device.id, !all) }
                    }
                    IconAction(Icons.Outlined.Refresh, stringResource(Res.string.ss_fetch_again), enabled = true, bordered = true, size = 34.dp) { viewModel.fetch(device) }
                    val ticked = ui.tickedOf(device.id).size
                    FormButton(
                        stringResource(Res.string.ss_save_n, ticked), { viewModel.save(listOf(device)) },
                        icon = Icons.Outlined.Download, style = FormButtonStyle.Dark, enabled = ticked > 0, height = 34.dp,
                    )
                }
                ScreenshotFetch.Fetching -> Pill(stringResource(Res.string.ss_fetching), HHTheme.colors.neutral, dot = true)
                is ScreenshotFetch.Failed -> Pill(stringResource(Res.string.ss_failed), HHTheme.colors.danger, dot = true)
                null -> Pill(stringResource(Res.string.ss_not_fetched), HHTheme.colors.neutral, dot = true)
            }
        }
        when (fetch) {
            is ScreenshotFetch.Fetched ->
                if (fetch.screenshots.isEmpty()) {
                    CardNote(Icons.Outlined.PhotoCamera, stringResource(Res.string.ss_none)) {
                        FormButton(stringResource(Res.string.ss_fetch_again), { viewModel.fetch(device) }, icon = Icons.Outlined.Refresh, height = 36.dp)
                    }
                } else {
                    ShotGrid(device.id, fetch.screenshots, ui, viewModel, formatter)
                }
            ScreenshotFetch.Fetching -> CardNote(null, stringResource(Res.string.ss_fetching_body, device.label)) {}
            is ScreenshotFetch.Failed -> CardNote(Icons.Outlined.ErrorOutline, fetch.reason.asString()) {
                FormButton(stringResource(Res.string.ss_try_again), { viewModel.fetch(device) }, icon = Icons.Outlined.Refresh, height = 36.dp)
            }
            null -> CardNote(Icons.Outlined.PhotoCamera, stringResource(Res.string.ss_not_fetched_body)) {
                FormButton(stringResource(Res.string.ss_fetch_from, device.label), { viewModel.fetch(device) }, icon = Icons.Outlined.Refresh, height = 36.dp)
            }
        }
    }
}

/** A card's centred note: an icon (or a spinner, with none), a line, and the way on. */
@Composable
private fun CardNote(icon: androidx.compose.ui.graphics.vector.ImageVector?, text: String, action: @Composable () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Column(
        Modifier.fillMaxWidth().padding(vertical = 34.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (icon != null) Icon(icon, contentDescription = null, tint = colors.onSurfaceVariant, modifier = Modifier.size(26.dp))
        else CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.5.dp)
        Text(text, fontSize = 13.sp, color = colors.onSurfaceVariant, textAlign = TextAlign.Center)
        action()
    }
}

/**
 * The screenshots, as many across as fit at 118 wide or more. Only the first [PAGE] are shown (so
 * only they are fetched for thumbnails) until "Show more" asks for the next.
 */
@Composable
private fun ShotGrid(deviceId: String, shots: List<RemoteFile>, ui: ScreenshotToolUiState, viewModel: ScreenshotToolViewModel, formatter: DisplayFormatter) {
    var limit by remember(deviceId) { mutableIntStateOf(PAGE) }
    val shown = shots.take(limit)
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val columns = ((maxWidth + GRID_GAP) / (TILE_MIN_WIDTH + GRID_GAP)).toInt().coerceAtLeast(1)
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                shown.chunked(columns).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(GRID_GAP)) {
                        row.forEach { file ->
                            Box(Modifier.weight(1f)) { ShotTile(deviceId, file, ui, viewModel, formatter) }
                        }
                        // Keeps the last row's tiles the width of the others.
                        repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
        if (shots.size > limit) {
            LinkText(stringResource(Res.string.ss_show_more, minOf(PAGE, shots.size - limit)), fontSize = 13) { limit += PAGE }
        }
    }
}

/**
 * A screenshot in a dark phone frame, its tick in the corner and an accent ring when ticked, then its
 * name and size. Clicking ticks it; double-clicking shows it large.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ShotTile(deviceId: String, file: RemoteFile, ui: ScreenshotToolUiState, viewModel: ScreenshotToolViewModel, formatter: DisplayFormatter) {
    val colors = MaterialTheme.colorScheme
    val ticked = ui.isTicked(deviceId, file)
    DisposableEffect(screenshotKey(deviceId, file)) {
        viewModel.want(deviceId, file)
        onDispose { viewModel.release(deviceId, file) }
    }
    val preview = ui.thumbnailOf(deviceId, file)
    val image = decoded((preview as? FilePreview.Ready)?.bytes)
    Column(
        Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .combinedClickable(role = Role.Checkbox, onClick = { viewModel.toggle(deviceId, file) }, onDoubleClick = { viewModel.openViewer(deviceId, file) }),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        val ring = RoundedCornerShape(15.dp)
        Box(
            Modifier.fillMaxWidth()
                .then(if (ticked) Modifier.border(2.5.dp, colors.primary, ring) else Modifier)
                .padding(4.5.dp),
        ) {
            Box(Modifier.fillMaxWidth().aspectRatio(9f / 18f).clip(RoundedCornerShape(12.dp)).background(PHONE).padding(5.dp)) {
                Box(
                    Modifier.fillMaxSize().clip(RoundedCornerShape(8.dp)).background(HHTheme.colors.neutral.container),
                    contentAlignment = Alignment.Center,
                ) {
                    when {
                        image != null -> Image(image, contentDescription = file.name, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                        preview == FilePreview.Unavailable -> Icon(Icons.Outlined.BrokenImage, contentDescription = null, tint = colors.onSurfaceVariant, modifier = Modifier.size(22.dp))
                        else -> CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                    }
                }
                TickBox(ticked, Modifier.align(Alignment.TopEnd).padding(4.dp).size(18.dp))
            }
        }
        Text(file.name, fontFamily = FontFamily.Monospace, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = 2.dp))
        Text(formatter.size(file.sizeBytes), fontSize = 11.sp, color = colors.onSurfaceVariant, modifier = Modifier.padding(horizontal = 2.dp))
    }
}

// ---- Target devices

/** The devices to fetch from, each with what fetching found so far, and how many are ticked. */
@Composable
private fun Targets(state: SmartNavUiState, smartNav: SmartNavViewModel, ui: ScreenshotToolUiState, formatter: DisplayFormatter, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    TargetDevicesAside(
        devices = state.devices,
        ticked = state.targetDeviceIds,
        onToggle = smartNav::toggleTarget,
        onSelectAll = smartNav::selectAllTargets,
        onClear = smartNav::clearTargets,
        emptyText = stringResource(Res.string.ss_no_devices),
        modifier = modifier,
        footer = {
            Text(
                buildAnnotatedString {
                    withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = colors.onSurface)) {
                        append(stringResource(Res.string.td_ticked, state.targets.size, state.devices.size))
                    }
                    append(" · ")
                    append(stringResource(Res.string.ss_footer))
                },
                fontSize = 13.sp, color = colors.onSurfaceVariant,
            )
        },
    ) { device ->
        val fetch = ui.fetches[device.id]
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(device.label, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                when (fetch) {
                    is ScreenshotFetch.Fetched -> stringResource(Res.string.ss_fetched_at, formatter.date(fetch.atEpochMs))
                    ScreenshotFetch.Fetching -> stringResource(Res.string.ss_fetching)
                    is ScreenshotFetch.Failed -> stringResource(Res.string.ss_failed)
                    null -> stringResource(Res.string.ss_not_fetched)
                },
                fontSize = 12.sp, color = colors.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
        when (fetch) {
            is ScreenshotFetch.Fetched -> Pill(stringResource(Res.string.ss_fetched), Tone(colors.primaryContainer, colors.primary), dot = true)
            ScreenshotFetch.Fetching -> Pill(stringResource(Res.string.ss_fetching), HHTheme.colors.neutral, dot = true)
            is ScreenshotFetch.Failed -> Pill(stringResource(Res.string.ss_failed), HHTheme.colors.danger, dot = true)
            null -> Pill(stringResource(Res.string.ss_not_fetched), HHTheme.colors.neutral, dot = true)
        }
    }
}

/** The phone frame around each screenshot, dark in both themes as the design draws it. */
private val PHONE = HeroColors.Ink

private val TILE_MIN_WIDTH = 118.dp
private val GRID_GAP = 14.dp

/** How many screenshots a card shows at first, and how many more each "Show more" adds. */
private const val PAGE = 24

/** From this width the aside is the design's 380 wide; below [ASIDE_MIN_WIDTH] it gives way to chips. */
private val WIDE_ASIDE_MIN_WIDTH = 1200.dp
private val ASIDE_MIN_WIDTH = 900.dp
private val COMPACT_WIDTH = 640.dp
