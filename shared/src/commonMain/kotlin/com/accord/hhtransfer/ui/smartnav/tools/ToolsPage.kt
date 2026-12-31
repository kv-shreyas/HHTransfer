package com.accord.hhtransfer.ui.smartnav.tools

import com.accord.hhtransfer.presentation.tools.ScreenMirrorViewModel
import com.accord.hhtransfer.presentation.tools.BistToolViewModel
import com.accord.hhtransfer.presentation.tools.OthersToolViewModel
import com.accord.hhtransfer.presentation.tools.AntennaInfoViewModel
import com.accord.hhtransfer.presentation.tools.BatteryReportViewModel
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Handyman
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.accord.hhtransfer.domain.model.Tool
import com.accord.hhtransfer.domain.model.ToolCategory
import com.accord.hhtransfer.presentation.common.asString
import com.accord.hhtransfer.presentation.devicemanagement.DeviceStorageUiState
import com.accord.hhtransfer.presentation.port.DisplayFormatter
import com.accord.hhtransfer.presentation.smartnav.SmartNavUiState
import com.accord.hhtransfer.presentation.smartnav.SmartNavViewModel
import com.accord.hhtransfer.presentation.tools.ScreenshotToolViewModel
import com.accord.hhtransfer.presentation.tools.ToolSection
import com.accord.hhtransfer.presentation.tools.ToolsUiState
import com.accord.hhtransfer.presentation.tools.ToolsViewModel
import com.accord.hhtransfer.presentation.tools.isAvailable
import com.accord.hhtransfer.presentation.tools.toolSections
import com.accord.hhtransfer.presentation.tools.VerificationToolViewModel
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.overview_tools
import com.accord.hhtransfer.resources.tl_all_tools
import com.accord.hhtransfer.resources.tl_choose_devices
import com.accord.hhtransfer.resources.tl_clear_search
import com.accord.hhtransfer.resources.tl_coming_soon
import com.accord.hhtransfer.resources.tl_count
import com.accord.hhtransfer.resources.tl_find
import com.accord.hhtransfer.resources.tl_no_match
import com.accord.hhtransfer.resources.tl_pin
import com.accord.hhtransfer.resources.tl_pinned
import com.accord.hhtransfer.resources.tl_section
import com.accord.hhtransfer.resources.tl_shortcut
import com.accord.hhtransfer.resources.tl_subtitle
import com.accord.hhtransfer.resources.tl_unpin
import com.accord.hhtransfer.ui.components.ErrorBanner
import com.accord.hhtransfer.ui.smartnav.Message
import com.accord.hhtransfer.ui.smartnav.common.BandSummary
import com.accord.hhtransfer.ui.smartnav.common.HeroColors
import com.accord.hhtransfer.ui.smartnav.common.Pill
import com.accord.hhtransfer.ui.smartnav.common.countOf
import com.accord.hhtransfer.ui.theme.HHTheme
import com.accord.hhtransfer.ui.theme.brandHeadingFont
import org.jetbrains.compose.resources.stringResource

/** "10 tools" in the dark band over the page. */
@Composable
internal fun ToolsSummary() {
    val count = countOf(Res.plurals.tl_count, Tool.entries.size)
    BandSummary(count, Tool.entries.size.toString())
}

/**
 * Tools: a heading with "Find a tool" (Ctrl K), the pinned tools as chips, then every tool as a tile,
 * grouped by where it works. A tile opens its tool in place of the list; one not built yet says it is
 * coming. Each tile's star pins it, and the pins are kept between runs.
 */
@Composable
internal fun ToolsPage(
    tools: ToolsViewModel,
    screenshots: ScreenshotToolViewModel,
    mirror: ScreenMirrorViewModel,
    battery: BatteryReportViewModel,
    antenna: AntennaInfoViewModel,
    others: OthersToolViewModel,
    bist: BistToolViewModel,
    verification: VerificationToolViewModel,
    state: SmartNavUiState,
    /** Device management's storage reads, for each log folder's size. */
    storage: DeviceStorageUiState,
    viewModel: SmartNavViewModel,
    formatter: DisplayFormatter,
    /** Where SmartNav's own files are kept here: Verification finds the staged database there. */
    workDirectory: String,
    onOpenTransfers: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ui by tools.state.collectAsState()
    // The next visit starts at the list with an empty search.
    DisposableEffect(Unit) { onDispose { tools.leave() } }

    val search = remember { FocusRequester() }
    val page = remember { FocusRequester() }
    // The page holds focus so Ctrl K (⌘ K on a Mac) reaches it before anything is clicked.
    LaunchedEffect(Unit) { runCatching { page.requestFocus() } }
    BoxWithConstraints(
        modifier.fillMaxSize()
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .focusRequester(page)
            .onPreviewKeyEvent { event ->
                val shortcut = event.type == KeyEventType.KeyDown && event.key == Key.K && (event.isCtrlPressed || event.isMetaPressed)
                if (shortcut && ui.open == null) runCatching { search.requestFocus() }
                shortcut
            }
            .focusable(),
    ) {
        // Edge to edge, as the design: only the padding narrows on a small window.
        val compact = maxWidth < COMPACT_WIDTH
        // The device tools lay themselves out, with the target devices down their right side.
        if (ui.open == Tool.Screenshot) {
            ScreenshotTool(state, viewModel, screenshots, formatter, onBack = tools::close)
            return@BoxWithConstraints
        }

        if (ui.open == Tool.Bist) {
            BistTool(state, viewModel, bist, formatter, onBack = tools::close)
            return@BoxWithConstraints
        }

        if (ui.open == Tool.Verification) {
            VerificationTool(state, viewModel, verification, formatter, workDirectory, onBack = tools::close)
            return@BoxWithConstraints
        }

        if (ui.open == Tool.ScreenMirror) {
            ScreenMirrorTool(state, viewModel, mirror, onBack = tools::close)
            return@BoxWithConstraints
        }
        if (ui.open == Tool.BatteryReport) {
            BatteryReportTool(state, viewModel, battery, formatter, onBack = tools::close)
            return@BoxWithConstraints
        }
        if (ui.open == Tool.AntennaInfo) {
            AntennaInfoTool(state, viewModel, antenna, formatter, onBack = tools::close)
            return@BoxWithConstraints
        }


        if (ui.open == Tool.Others) {
            OthersTool(state, viewModel, others, formatter, onBack = tools::close)
            return@BoxWithConstraints
        }
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                .padding(horizontal = if (compact) 20.dp else 40.dp, vertical = if (compact) 20.dp else 32.dp),
            verticalArrangement = Arrangement.spacedBy(26.dp),
        ) {
            state.error?.let { ErrorBanner(it.asString(), onDismiss = viewModel::dismissMessage) }
            state.message?.let { Message(it.asString(), viewModel::dismissMessage) }
            if (state.isWorking) LinearProgressIndicator(Modifier.fillMaxWidth())
            when (ui.open) {
                Tool.Logs -> LogsTool(state, storage, viewModel, formatter, onOpenTransfers, onBack = tools::close)
                else -> ToolList(ui, tools, search, compact)
            }
        }
    }
}

// ---- The list

@Composable
private fun ToolList(ui: ToolsUiState, tools: ToolsViewModel, search: FocusRequester, compact: Boolean) {
    // Searched by name and line as shown, so a search finds what is on screen.
    val texts = Tool.entries.associateWith { "${stringResource(it.nameRes)} ${stringResource(it.hintRes)}" }
    val sections = toolSections(ui.query) { texts.getValue(it) }

    Column(verticalArrangement = Arrangement.spacedBy(26.dp)) {
        ListHeading(ui.query, tools::setQuery, search, compact)
        if (ui.pinned.isNotEmpty() && ui.query.isBlank()) PinnedRow(ui.pinnedInOrder, tools::open)
        if (sections.isEmpty()) {
            Text(
                stringResource(Res.string.tl_no_match, ui.query.trim()),
                fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 24.dp),
            )
        }
        sections.forEach { section -> SectionGrid(section, ui.pinned, tools) }
    }
}

/** The page's icon, "Tools", how many there are, and "Find a tool". */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ListHeading(query: String, onQuery: (String) -> Unit, search: FocusRequester, compact: Boolean) {
    FlowRow(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        ToolHeading(
            Icons.Outlined.Handyman, stringResource(Res.string.overview_tools),
            stringResource(Res.string.tl_subtitle, countOf(Res.plurals.tl_count, Tool.entries.size)),
            Modifier.weight(1f).widthIn(min = 280.dp),
        )
        // Beside the heading at 320 wide; across the page when the window is narrow.
        FindField(query, onQuery, search, if (compact) Modifier.fillMaxWidth() else Modifier.width(320.dp))
    }
}

/** A tool's (or the page's) dark icon tile, its name, large, and the line under it. */
@Composable
internal fun ToolHeading(icon: ImageVector, title: String, subtitle: String, modifier: Modifier = Modifier, light: Boolean = false) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
        // Dark with the mint icon, or (as an open tool's heading in the design) pale with the icon in ink.
        val tile = if (light) HHTheme.colors.neutral.container else HeroColors.Ink
        Box(Modifier.size(52.dp).background(tile, RoundedCornerShape(15.dp)), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = if (light) MaterialTheme.colorScheme.onSurface else HeroColors.Mint, modifier = Modifier.size(24.dp))
        }
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                title, fontFamily = brandHeadingFont(), fontSize = 30.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.3).sp,
                modifier = Modifier.semantics { heading() },
            )
            Text(subtitle, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** "← All tools", above an open tool. */
@Composable
internal fun BackToTools(onBack: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Row(
        Modifier.clip(RoundedCornerShape(8.dp)).clickable(role = Role.Button, onClick = onBack).padding(horizontal = 6.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, tint = colors.primary, modifier = Modifier.size(16.dp))
        Text(stringResource(Res.string.tl_all_tools), fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = colors.primary)
    }
}

/** "Find a tool", with its shortcut shown until something is typed, then a button to clear it. */
@Composable
private fun FindField(query: String, onQuery: (String) -> Unit, search: FocusRequester, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    val label = stringResource(Res.string.tl_find)
    val style = TextStyle(fontSize = 14.sp, color = colors.onSurface)
    BasicTextField(
        query,
        onQuery,
        modifier.focusRequester(search).semantics { contentDescription = label },
        singleLine = true,
        textStyle = style,
        cursorBrush = SolidColor(colors.primary),
        decorationBox = { field ->
            Row(
                Modifier.fillMaxWidth().height(42.dp)
                    .background(colors.surfaceContainerLowest, RoundedCornerShape(12.dp))
                    .border(1.dp, colors.outlineVariant, RoundedCornerShape(12.dp))
                    .padding(start = 14.dp, end = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Outlined.Search, contentDescription = null, tint = colors.onSurfaceVariant, modifier = Modifier.size(16.dp))
                Box(Modifier.weight(1f)) {
                    if (query.isEmpty()) Text(label, style = style.copy(color = colors.onSurfaceVariant), maxLines = 1)
                    field()
                }
                if (query.isEmpty()) {
                    Text(
                        stringResource(Res.string.tl_shortcut),
                        fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = colors.onSurfaceVariant,
                        modifier = Modifier.background(colors.surfaceContainer, RoundedCornerShape(6.dp)).padding(horizontal = 7.dp, vertical = 1.dp),
                    )
                } else {
                    Box(
                        Modifier.size(26.dp).clip(RoundedCornerShape(7.dp)).clickable(role = Role.Button) { onQuery("") },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Outlined.Close, contentDescription = stringResource(Res.string.tl_clear_search), tint = colors.onSurfaceVariant, modifier = Modifier.size(15.dp))
                    }
                }
            }
        },
    )
}

/** "PINNED" and a chip per pinned tool; a chip opens its tool. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PinnedRow(pinned: List<Tool>, onOpen: (Tool) -> Unit) {
    val colors = MaterialTheme.colorScheme
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            stringResource(Res.string.tl_pinned).uppercase(),
            fontSize = 12.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.84.sp, color = colors.onSurface,
            modifier = Modifier.padding(end = 6.dp),
        )
        pinned.forEach { tool ->
            val available = tool.isAvailable
            val shape = RoundedCornerShape(12.dp)
            Row(
                Modifier.height(36.dp).clip(shape)
                    .background(colors.surfaceContainerLowest)
                    .border(1.dp, colors.outlineVariant, shape)
                    .clickable(enabled = available, role = Role.Button) { onOpen(tool) }
                    .padding(start = 6.dp, end = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(26.dp).background(colors.primaryContainer, RoundedCornerShape(8.dp)), contentAlignment = Alignment.Center) {
                    Icon(tool.icon, contentDescription = null, tint = colors.primary, modifier = Modifier.size(14.dp))
                }
                Text(
                    stringResource(tool.nameRes), fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                    color = if (available) colors.onSurface else colors.onSurfaceVariant,
                )
            }
        }
    }
}

/** "DEVICE · 3" and where its tools work, then its tiles. */
@Composable
private fun SectionGrid(section: ToolSection, pinned: Set<Tool>, tools: ToolsViewModel) {
    val colors = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Bottom) {
            Text(
                stringResource(Res.string.tl_section, stringResource(section.category.titleRes), section.tools.size).uppercase(),
                fontSize = 12.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.84.sp, color = colors.onSurface,
                modifier = Modifier.semantics { heading() },
            )
            Text(stringResource(section.category.hintRes), fontSize = 13.sp, color = colors.onSurfaceVariant)
        }
        ToolGrid(section.tools) { tool -> ToolTile(tool, tool in pinned, onOpen = { tools.open(tool) }, onPin = { tools.togglePin(tool) }) }
    }
}

/**
 * The design's grid: as many columns of at least [TILE_MIN_WIDTH] as fit across, the same for every
 * group, so a group of one keeps a tile's width rather than stretching across the page. Tiles in a
 * row share the tallest one's height.
 */
@Composable
private fun ToolGrid(items: List<Tool>, cell: @Composable (Tool) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val columns = ((maxWidth + TILE_GAP) / (TILE_MIN_WIDTH + TILE_GAP)).toInt().coerceAtLeast(1)
        Column(verticalArrangement = Arrangement.spacedBy(TILE_GAP)) {
            items.chunked(columns).forEach { row ->
                Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(TILE_GAP)) {
                    row.forEach { Box(Modifier.weight(1f).fillMaxHeight()) { cell(it) } }
                    repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

/**
 * A tool: its icon and star, name and line, and at the foot what it needs (devices, for a device
 * tool) or that it is coming. The border darkens under the pointer when it can be opened.
 */
@Composable
private fun ToolTile(tool: Tool, pinned: Boolean, onOpen: () -> Unit, onPin: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val available = tool.isAvailable
    val name = stringResource(tool.nameRes)
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val shape = RoundedCornerShape(18.dp)
    Column(
        Modifier.fillMaxSize().heightIn(min = 150.dp)
            .shadow(4.dp, shape, ambientColor = TileShadow, spotColor = TileShadow)
            .clip(shape)
            .background(colors.surfaceContainerLowest)
            .border(1.dp, if (hovered && available) colors.outline else colors.outlineVariant, shape)
            .hoverable(interaction)
            .clickable(interaction, indication = null, enabled = available, role = Role.Button, onClick = onOpen)
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
            Box(Modifier.size(44.dp).background(colors.surfaceContainer, RoundedCornerShape(13.dp)), contentAlignment = Alignment.Center) {
                Icon(tool.icon, contentDescription = null, tint = colors.onSurface, modifier = Modifier.size(21.dp))
            }
            Spacer(Modifier.weight(1f))
            PinButton(name, pinned, onPin)
        }
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(name, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(stringResource(tool.hintRes), fontSize = 13.sp, color = colors.onSurfaceVariant)
        }
        Spacer(Modifier.weight(1f))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            when {
                !available -> Pill(stringResource(Res.string.tl_coming_soon), HHTheme.colors.neutral)
                tool.category == ToolCategory.Device -> {
                    Icon(Icons.Outlined.PhoneAndroid, contentDescription = null, tint = colors.onSurfaceVariant, modifier = Modifier.size(13.dp))
                    Text(stringResource(Res.string.tl_choose_devices), fontSize = 12.sp, color = colors.onSurfaceVariant)
                }
            }
            Spacer(Modifier.weight(1f))
            if (available) Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = colors.primary, modifier = Modifier.size(16.dp))
        }
    }
}

/** The star on a tile: gold and filled while pinned. */
@Composable
private fun PinButton(name: String, pinned: Boolean, onPin: () -> Unit) {
    val label = stringResource(if (pinned) Res.string.tl_unpin else Res.string.tl_pin, name)
    Box(
        Modifier.size(30.dp).clip(RoundedCornerShape(8.dp))
            .clickable(role = Role.Checkbox, onClick = onPin)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            if (pinned) Icons.Filled.Star else Icons.Outlined.StarOutline,
            contentDescription = null,
            tint = if (pinned) PinnedStar else MaterialTheme.colorScheme.outline,
            modifier = Modifier.size(18.dp),
        )
    }
}

/** The design's gold for a pinned tool's star. */
private val PinnedStar = Color(0xFFE0A526)

/** Tiles are at least this wide; as many fit across as the page allows. */
private val TILE_MIN_WIDTH = 240.dp

private val TILE_GAP = 14.dp

/** The design's soft, ink-tinted tile shadow. */
private val TileShadow = Color(0x330F1F1D)

/** Below this the page's padding tightens and the search goes across the page. */
private val COMPACT_WIDTH = 640.dp
