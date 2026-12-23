package com.accord.hhtransfer.ui

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.InstallDesktop
import androidx.compose.material.icons.outlined.KeyboardDoubleArrowLeft
import androidx.compose.material.icons.outlined.KeyboardDoubleArrowRight
import androidx.compose.material.icons.outlined.SwitchLeft
import androidx.compose.material.icons.outlined.SwitchRight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.layout.layout
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.accord.hhtransfer.presentation.connection.ConnectionUiState
import com.accord.hhtransfer.presentation.tools.FlashStationUiState
import com.accord.hhtransfer.presentation.transfer.DeviceTransferActivity
import com.accord.hhtransfer.ui.auth.LocalSignedIn
import com.accord.hhtransfer.ui.auth.SignedIn
import androidx.compose.foundation.border
import androidx.compose.material.icons.automirrored.outlined.Logout
import com.accord.hhtransfer.ui.dock.DockSide
import com.accord.hhtransfer.ui.dock.SidebarLayout
import com.accord.hhtransfer.ui.dock.horizontalResizeCursor
import com.accord.hhtransfer.ui.theme.SidebarColors
import com.accord.hhtransfer.ui.components.BrandLogo
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.graphics.SolidColor
import com.accord.hhtransfer.presentation.common.labelRes
import org.jetbrains.compose.resources.stringResource
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.presentation.common.asString
import com.accord.hhtransfer.presentation.tools.toUiText
import com.accord.hhtransfer.resources.flash_tooltip_running
import com.accord.hhtransfer.resources.flash_tooltip_unavailable
import com.accord.hhtransfer.resources.flash_tooltip_ready
import com.accord.hhtransfer.resources.flash_running
import com.accord.hhtransfer.resources.flash_unavailable
import com.accord.hhtransfer.resources.flash_opens_own_window
import com.accord.hhtransfer.resources.app_os_flash_station
import com.accord.hhtransfer.resources.app_sign_out
import com.accord.hhtransfer.resources.app_signed
import com.accord.hhtransfer.resources.app_tools
import com.accord.hhtransfer.resources.app_workspace
import com.accord.hhtransfer.resources.app_collapse_sidebar
import com.accord.hhtransfer.resources.app_dock_left
import com.accord.hhtransfer.resources.app_dock_right
import com.accord.hhtransfer.resources.app_expand_sidebar
import com.accord.hhtransfer.resources.app_resize_sidebar
import com.accord.hhtransfer.ui.components.describedAs

/**
 * The sidebar, dockable: on the left or right edge, expanded or collapsed to an icon rail, and
 * resizable by dragging its inner edge. The layout is kept between runs.
 */
@Composable
internal fun DockedSidebar(
    layout: SidebarLayout,
    onLayoutChange: (SidebarLayout) -> Unit,
    /** Called while the edge is dragged; [onResizeDone] when let go, to keep the final width. */
    onResize: (SidebarLayout) -> Unit,
    onResizeDone: () -> Unit,
    selected: Destination,
    activeTransfers: Int,
    connection: ConnectionUiState,
    transfersByDevice: Map<String, DeviceTransferActivity>,
    flashStation: FlashStationUiState,
    onOpenFlashStation: () -> Unit,
    onNavigate: (Destination) -> Unit,
    onSelectDevice: (String) -> Unit,
    devices: @Composable ColumnScope.() -> Unit,
) {
    var dragging by remember { mutableStateOf(false) }
    val targetWidth = if (layout.collapsed) SidebarLayout.RAIL_WIDTH_DP.dp else layout.widthDp.dp
    // Follow the pointer exactly while dragging; slide when collapsing or expanding.
    val width by animateDpAsState(targetWidth, if (dragging) snap() else tween(180), label = "sidebarWidth")
    val density = LocalDensity.current
    val currentLayout by rememberUpdatedState(layout)
    val dragState = rememberDraggableState { deltaPx ->
        onResize(currentLayout.resizedBy(with(density) { deltaPx.toDp().value }))
    }
    val innerEdge = if (layout.side == DockSide.Left) Alignment.CenterEnd else Alignment.CenterStart

    Box(Modifier.width(width).fillMaxHeight().background(SidebarColors.surface)) {
        if (layout.collapsed) {
            SidebarRail(layout, onLayoutChange, selected, activeTransfers, connection, transfersByDevice, flashStation, onOpenFlashStation, onNavigate, onSelectDevice)
        } else {
            Sidebar(layout, onLayoutChange, selected, activeTransfers, flashStation, onOpenFlashStation, onNavigate, devices)
        }
        // A hairline along the inner edge, so the ink sidebar ends cleanly against the canvas.
        Box(Modifier.align(innerEdge).width(1.dp).fillMaxHeight().background(SidebarColors.divider))
        // The inner edge: drag it to resize; the cursor changes over it.
        if (!layout.collapsed) {
            Box(
                Modifier.align(innerEdge)
                    .width(6.dp).fillMaxHeight()
                    .horizontalResizeCursor()
                    .describedAs(stringResource(Res.string.app_resize_sidebar))
                    .draggable(
                        dragState,
                        Orientation.Horizontal,
                        onDragStarted = { dragging = true },
                        onDragStopped = {
                            dragging = false
                            onResizeDone()
                        },
                    ),
            )
        }
    }
}

/** The dock controls: collapse towards the docked edge, and move to the other edge. */
@Composable
internal fun DockButtons(layout: SidebarLayout, onLayoutChange: (SidebarLayout) -> Unit, vertical: Boolean) {
    val collapseIcon = when {
        // Collapsing points at the docked edge; expanding points away from it.
        layout.collapsed == (layout.side == DockSide.Left) -> Icons.Outlined.KeyboardDoubleArrowRight
        else -> Icons.Outlined.KeyboardDoubleArrowLeft
    }
    val moveIcon = if (layout.side == DockSide.Left) Icons.Outlined.SwitchRight else Icons.Outlined.SwitchLeft
    val buttons: @Composable () -> Unit = {
        SidebarIconButton(collapseIcon, stringResource(if (layout.collapsed) Res.string.app_expand_sidebar else Res.string.app_collapse_sidebar)) { onLayoutChange(layout.toggledCollapsed()) }
        SidebarIconButton(moveIcon, stringResource(if (layout.side == DockSide.Left) Res.string.app_dock_right else Res.string.app_dock_left)) {
            onLayoutChange(layout.movedToOtherSide())
        }
    }
    if (vertical) Column(horizontalAlignment = Alignment.CenterHorizontally) { buttons() } else Row { buttons() }
}

/** A small icon button on the ink, named by a tooltip as well as for screen readers. */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun SidebarIconButton(icon: ImageVector, description: String, onClick: () -> Unit) {
    TooltipBox(
        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Below),
        tooltip = { PlainTooltip { Text(description) } },
        state = rememberTooltipState(),
    ) {
        IconButton(
            onClick,
            modifier = Modifier.size(32.dp),
            colors = IconButtonDefaults.iconButtonColors(contentColor = SidebarColors.textMuted),
        ) {
            Icon(icon, contentDescription = description, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
internal fun SidebarLogo(compact: Boolean = false) {
    // The sidebar is always ink, so the logo with light text, straight on it; smaller on the rail.
    // Too small here for the tagline to read, so the logo without it.
    BrandLogo(maxWidth = if (compact) 48.dp else 92.dp, onDark = true, tagline = false)
}

/** A count on the ink, in the accent: the Transfers badge. */
@Composable
internal fun CountBadge(count: Int, modifier: Modifier = Modifier) {
    Text(
        "$count",
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.SemiBold,
        color = SidebarColors.textStrong,
        modifier = modifier.background(SidebarColors.logo, CircleShape).padding(horizontal = 6.dp, vertical = 1.dp),
    )
}

/** The selected item's fill: one flat accent tint, lighter than the sidebar so the selection shows. */
@Composable
internal fun selectedFill(): Brush = SolidColor(SidebarColors.selected)

/**
 * One row of the expanded sidebar: an accent bar on its outer edge and a tint while selected, a
 * softer tint on hover. Used for the pages and for the Flash Station, so they all look and act alike.
 */
@Composable
private fun SidebarNavItem(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    role: Role = Role.Tab,
    dimmed: Boolean = false,
    trailing: @Composable () -> Unit = {},
) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val background by animateColorAsState(
        when {
            selected -> Color.Transparent
            hovered -> SidebarColors.card
            else -> Color.Transparent
        },
        label = "navItem",
    )
    val content = when {
        selected -> SidebarColors.textStrong
        dimmed -> SidebarColors.textMuted
        else -> SidebarColors.text
    }
    Row(
        Modifier.fillMaxWidth().height(40.dp).clip(MaterialTheme.shapes.small).background(background)
            .then(if (selected) Modifier.background(selectedFill()) else Modifier)
            .selectable(selected, interactionSource = interaction, indication = LocalIndication.current, role = role, onClick = onClick)
            .padding(end = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.width(3.dp).height(20.dp)
                .background(if (selected) SidebarColors.activeIcon else Color.Transparent, RoundedCornerShape(topEnd = 2.dp, bottomEnd = 2.dp)),
        )
        Icon(icon, contentDescription = null, tint = if (selected) SidebarColors.activeIcon else content, modifier = Modifier.padding(start = 11.dp, end = 12.dp).size(18.dp))
        Text(
            label,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = content,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        trailing()
    }
}

/** The ink sidebar: dark in light and dark mode alike. */
@Composable
private fun Sidebar(
    layout: SidebarLayout,
    onLayoutChange: (SidebarLayout) -> Unit,
    selected: Destination,
    activeTransfers: Int,
    flashStation: FlashStationUiState,
    onOpenFlashStation: () -> Unit,
    onNavigate: (Destination) -> Unit,
    devices: @Composable ColumnScope.() -> Unit,
) {
    Column(Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 16.dp)) {
        // Brand on the left, the dock controls on the right of the same row.
        Row(
            Modifier.fillMaxWidth().padding(start = 6.dp, bottom = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SidebarLogo()
            Text(
                "HHTransfer",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = SidebarColors.textStrong,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            DockButtons(layout, onLayoutChange, vertical = false)
        }

        SidebarLabel(stringResource(Res.string.app_workspace))
        Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            availableDestinations().forEach { item ->
                SidebarNavItem(item.icon, stringResource(item.title), selected = item == selected, onClick = { onNavigate(item) }) {
                    if (item == Destination.Transfers && activeTransfers > 0) CountBadge(activeTransfers)
                }
            }
        }

        SidebarLabel(stringResource(Res.string.app_tools), Modifier.padding(top = 16.dp))
        FlashStationItem(flashStation, onOpenFlashStation)

        HorizontalDivider(Modifier.padding(horizontal = 4.dp, vertical = 16.dp), color = SidebarColors.divider)
        devices()
        LocalSignedIn.current?.let { AccountFooter(it) }
    }
}

/** Who is signed in, at the foot of the sidebar, with the way to sign out. */
@Composable
private fun AccountFooter(account: SignedIn) {
    val shape = RoundedCornerShape(12.dp)
    Row(
        Modifier.padding(top = 12.dp).fillMaxWidth()
            .background(SidebarColors.cardSubtle, shape)
            .border(1.dp, SidebarColors.cardBorder, shape)
            .padding(start = 10.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(32.dp).background(SidebarColors.logo, CircleShape), contentAlignment = Alignment.Center) {
            Text(
                stringResource(account.session.role.labelRes).take(1).uppercase(),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = SidebarColors.textStrong,
            )
        }
        Column(Modifier.weight(1f)) {
            Text(
                stringResource(account.session.role.labelRes),
                style = MaterialTheme.typography.titleSmall,
                color = if (account.session.isDeveloper) SidebarColors.link else SidebarColors.textStrong,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(stringResource(Res.string.app_signed), style = MaterialTheme.typography.labelSmall, color = SidebarColors.textMuted)
        }
        SidebarIconButton(Icons.AutoMirrored.Outlined.Logout, stringResource(Res.string.app_sign_out), account.signOut)
    }
}

/**
 * The OS Flash Station, a separate program: opens it, or raises its window when it is already open.
 * Says whether it is running, or why it can't run here.
 */
@Composable
private fun FlashStationItem(state: FlashStationUiState, onOpen: () -> Unit) {
    Column {
        SidebarNavItem(
            Icons.Outlined.InstallDesktop, stringResource(Res.string.app_os_flash_station),
            selected = false, onClick = onOpen, role = Role.Button, dimmed = !state.isAvailable,
        ) {
            when {
                state.isRunning -> Row(
                    Modifier.background(SidebarColors.encrypted.container, CircleShape).padding(horizontal = 7.dp, vertical = 1.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(6.dp).background(SidebarColors.online, CircleShape))
                    Text(stringResource(Res.string.flash_running), style = MaterialTheme.typography.labelSmall, color = SidebarColors.encrypted.content)
                }
                !state.isAvailable -> Text(stringResource(Res.string.flash_unavailable), style = MaterialTheme.typography.labelSmall, color = SidebarColors.textMuted)
                else -> Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = stringResource(Res.string.flash_opens_own_window), tint = SidebarColors.textMuted, modifier = Modifier.size(14.dp))
            }
        }
        state.message?.let { message ->
            Text(
                message.asString(),
                style = MaterialTheme.typography.bodySmall,
                color = if (state.isError) SidebarColors.error else SidebarColors.textMuted,
                modifier = Modifier.padding(start = 14.dp, end = 12.dp, top = 2.dp, bottom = 4.dp),
            )
        }
    }
}

@Composable
internal fun flashStationTooltip(state: FlashStationUiState): String = when {
    state.isRunning -> stringResource(Res.string.flash_tooltip_running)
    state.unavailableReason != null -> stringResource(Res.string.flash_tooltip_unavailable, state.unavailableReason.toUiText().asString())
    else -> stringResource(Res.string.flash_tooltip_ready)
}

@Composable
internal fun SidebarLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.SemiBold,
        color = SidebarColors.textMuted,
        modifier = modifier.padding(start = 14.dp, end = 12.dp, top = 4.dp, bottom = 8.dp),
    )
}
