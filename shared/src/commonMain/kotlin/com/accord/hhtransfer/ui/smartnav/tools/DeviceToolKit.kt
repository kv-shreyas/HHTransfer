package com.accord.hhtransfer.ui.smartnav.tools

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.accord.hhtransfer.domain.model.UsbDevice
import com.accord.hhtransfer.presentation.smartnav.SmartNavUiState
import com.accord.hhtransfer.presentation.smartnav.SmartNavViewModel
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.td_ticked
import com.accord.hhtransfer.ui.smartnav.common.HeroColors
import com.accord.hhtransfer.ui.smartnav.common.TargetDevicesAside
import org.jetbrains.compose.resources.stringResource

/*
 * What the tools that work on the ticked devices (Screenshot, Battery report) share: the page with the
 * target devices down its right, each device's white card, their notes, and the aside's rows.
 */

/**
 * A device tool's page: [header], then (on a window too narrow for the aside) the devices as chips to
 * tick, then [body], scrolling; and [aside] down the right, the design's 380 wide where there's room.
 */
@Composable
internal fun DeviceToolPage(
    state: SmartNavUiState,
    smartNav: SmartNavViewModel,
    modifier: Modifier = Modifier,
    header: @Composable ColumnScope.() -> Unit,
    aside: @Composable (Modifier) -> Unit,
    body: @Composable ColumnScope.() -> Unit,
) {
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
                header()
                if (asideWidth == null && state.devices.isNotEmpty()) DeviceChips(state, smartNav)
                body()
            }
            if (asideWidth != null) aside(Modifier.width(asideWidth).fillMaxHeight())
        }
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

/** Nothing to show yet: no device connected, or none ticked. */
@Composable
internal fun ToolStartNote(icon: ImageVector, title: String, body: String?) {
    val colors = MaterialTheme.colorScheme
    Column(
        Modifier.fillMaxWidth().padding(vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(icon, contentDescription = null, tint = colors.onSurfaceVariant, modifier = Modifier.size(30.dp))
        Text(title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
        body?.let { Text(it, fontSize = 13.sp, color = colors.onSurfaceVariant, textAlign = TextAlign.Center) }
    }
}

/** One ticked device's white card. */
@Composable
internal fun DeviceToolCard(contentPadding: PaddingValues, content: @Composable ColumnScope.() -> Unit) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(18.dp)
    Column(
        Modifier.fillMaxWidth()
            .shadow(3.dp, shape, ambientColor = HeroColors.Ink.copy(alpha = 0.25f), spotColor = HeroColors.Ink.copy(alpha = 0.25f))
            .background(colors.surfaceContainerLowest, shape)
            .border(1.dp, colors.outlineVariant, shape)
            .padding(contentPadding),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        content = content,
    )
}

/** A card's centred note: an icon (or a spinner, with none), a line, and the way on. */
@Composable
internal fun ToolCardNote(icon: ImageVector?, text: String, action: @Composable () -> Unit) {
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
 * The target devices down the right, each row saying where its device is up to ([row]), and under them
 * how many are ticked, then [footer].
 */
@Composable
internal fun ToolTargetsAside(
    state: SmartNavUiState,
    smartNav: SmartNavViewModel,
    emptyText: String,
    footer: String,
    modifier: Modifier,
    row: @Composable RowScope.(UsbDevice) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    TargetDevicesAside(
        devices = state.devices,
        ticked = state.targetDeviceIds,
        onToggle = smartNav::toggleTarget,
        onSelectAll = smartNav::selectAllTargets,
        onClear = smartNav::clearTargets,
        emptyText = emptyText,
        modifier = modifier,
        footer = {
            Text(
                buildAnnotatedString {
                    withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = colors.onSurface)) {
                        append(stringResource(Res.string.td_ticked, state.targets.size, state.devices.size))
                    }
                    append(" · ")
                    append(footer)
                },
                fontSize = 13.sp, color = colors.onSurfaceVariant,
            )
        },
        row = row,
    )
}

/** An aside row's device name and, under it, where it is up to. */
@Composable
internal fun RowScope.TargetStatus(name: String, status: String) {
    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(name, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(status, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** From this width the aside is the design's 380 wide; below [ASIDE_MIN_WIDTH] it gives way to chips. */
private val WIDE_ASIDE_MIN_WIDTH = 1200.dp
private val ASIDE_MIN_WIDTH = 900.dp
private val COMPACT_WIDTH = 640.dp
