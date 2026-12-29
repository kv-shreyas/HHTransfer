package com.accord.hhtransfer.ui.smartnav

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DoneAll
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.accord.hhtransfer.presentation.smartnav.SmartNavUiState
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.common_clear
import com.accord.hhtransfer.resources.common_select_all
import com.accord.hhtransfer.resources.common_x_of_y
import com.accord.hhtransfer.resources.smartnav_no_devices
import com.accord.hhtransfer.resources.smartnav_no_devices_connected
import com.accord.hhtransfer.resources.smartnav_none_selected
import com.accord.hhtransfer.resources.smartnav_send_to
import com.accord.hhtransfer.resources.smartnav_targeted_count
import com.accord.hhtransfer.resources.smartnav_transfers
import com.accord.hhtransfer.ui.smartnav.common.SMARTNAV_BRAND
import com.accord.hhtransfer.ui.smartnav.navigation.color
import com.accord.hhtransfer.ui.smartnav.navigation.icon
import com.accord.hhtransfer.ui.theme.HHTheme
import com.accord.hhtransfer.ui.theme.Tone
import org.jetbrains.compose.resources.stringResource

/**
 * The bar over every SmartNav page. One row: the breadcrumb on the left, the target count (on pages
 * without the "Send to" row) and Transfers on the right. Pages that send to devices add a slim
 * "Send to" row of device chips under it.
 */
@Composable
internal fun TopBar(
    page: SmartNavPage,
    state: SmartNavUiState,
    activeTransfers: Int,
    onOpen: (SmartNavPage) -> Unit,
    onOpenTransfers: () -> Unit,
    onToggleTarget: (String) -> Unit,
    onTickAll: () -> Unit,
    onUntickAll: () -> Unit,
) {
    // The Overview has the device list in its banner; Device management picks a device of its own.
    val showTargets = page != SmartNavPage.Overview && page != SmartNavPage.DeviceManagement
    // A light, slightly see-through bar that lets the canvas's tint through, with a soft shadow under
    // it instead of a hard rule, so the page reads as scrolling beneath it.
    Surface(color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.9f), shadowElevation = 3.dp) {
        Column {
            Row(
                Modifier.fillMaxWidth().heightIn(min = 60.dp).padding(start = 24.dp, end = 32.dp, top = 10.dp, bottom = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Breadcrumb(page, onOpen, Modifier.weight(1f))
                if (!showTargets) {
                    val total = state.devices.size
                    StatusChip(
                        Icons.Outlined.PhoneAndroid,
                        if (total == 0) stringResource(Res.string.smartnav_no_devices) else stringResource(Res.string.smartnav_targeted_count, state.targets.size, total),
                        tone = if (total > 0 && state.targets.isEmpty()) HHTheme.colors.warning else HHTheme.colors.neutral,
                    )
                }
                TransfersButton(activeTransfers, onOpenTransfers)
            }
            if (showTargets) {
                HorizontalDivider(color = MaterialTheme.colorScheme.surfaceContainer)
                TargetStrip(state, onToggleTarget, onTickAll, onUntickAll)
            }
        }
    }
}

/**
 * SmartNav › Maps › Map preview. Every level above the current page is a link back to it; the current
 * page is bold and not a link.
 */
@Composable
private fun Breadcrumb(page: SmartNavPage, onOpen: (SmartNavPage) -> Unit, modifier: Modifier = Modifier) {
    val trail = generateSequence(page.parent) { it.parent }.toList().asReversed()
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.padding(start = 8.dp, end = 6.dp).size(32.dp).background(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.shapes.small),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Outlined.Explore, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
        }
        if (page == SmartNavPage.Overview) {
            CurrentPage(SMARTNAV_BRAND)
            return@Row
        }
        trail.forEach { level ->
            TextButton({ onOpen(level) }, shape = MaterialTheme.shapes.extraSmall, contentPadding = PaddingValues(horizontal = 6.dp)) {
                Text(if (level == SmartNavPage.Overview) SMARTNAV_BRAND else stringResource(level.title), style = MaterialTheme.typography.titleSmall, color = muted, maxLines = 1)
            }
            Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.outline, modifier = Modifier.size(18.dp))
        }
        CurrentPage(stringResource(page.title))
    }
}

/** A read-only status in a tinted pill, e.g. how many devices are targeted. */
@Composable
private fun StatusChip(icon: ImageVector, text: String, tone: Tone) {
    Row(
        Modifier.heightIn(min = 32.dp).background(tone.container, CircleShape).padding(horizontal = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = tone.content, modifier = Modifier.size(15.dp))
        Text(text, style = MaterialTheme.typography.labelLarge, color = tone.content, maxLines = 1)
    }
}

/** Transfers: outlined when idle; tinted with a count while anything is queued or running. */
@Composable
private fun TransfersButton(active: Int, onClick: () -> Unit) {
    val busy = active > 0
    OutlinedButton(
        onClick = onClick,
        shape = MaterialTheme.shapes.small,
        border = BorderStroke(1.dp, if (busy) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outline),
        contentPadding = PaddingValues(start = 12.dp, end = if (busy) 8.dp else 14.dp),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = if (busy) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f) else Color.Transparent,
            contentColor = if (busy) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
        ),
        modifier = Modifier.heightIn(min = 36.dp),
    ) {
        Icon(Icons.Outlined.SwapVert, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(Modifier.size(8.dp))
        Text(stringResource(Res.string.smartnav_transfers), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
        if (busy) {
            Spacer(Modifier.size(8.dp))
            Text(
                "$active",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.background(MaterialTheme.colorScheme.primary, CircleShape).padding(horizontal = 7.dp, vertical = 1.dp),
            )
        }
    }
}

/**
 * The devices every send, push and fetch on this page goes to, to tick and untick without going back
 * to the Overview: "Send to", a count, a chip per device, and Select all. Devices are named by where they
 * are plugged in (bus and port), which tells identical handhelds apart. Changing targets affects what
 * is started next; transfers already queued carry on to the devices they were started for.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TargetStrip(state: SmartNavUiState, onToggle: (String) -> Unit, onTickAll: () -> Unit, onUntickAll: () -> Unit) {
    val devices = state.devices
    val count = state.targets.size
    val none = devices.isNotEmpty() && count == 0
    val background by animateColorAsState(
        if (none) HHTheme.colors.warning.container.copy(alpha = 0.6f) else MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.5f),
        label = "targetStrip",
    )
    FlowRow(
        Modifier.fillMaxWidth().background(background).padding(horizontal = 32.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        Text(stringResource(Res.string.smartnav_send_to), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
        StatusChip(
            if (none) Icons.Outlined.WarningAmber else Icons.Outlined.PhoneAndroid,
            when {
                devices.isEmpty() -> stringResource(Res.string.smartnav_no_devices_connected)
                none -> stringResource(Res.string.smartnav_none_selected)
                else -> stringResource(Res.string.common_x_of_y, count, devices.size)
            },
            tone = when {
                none -> HHTheme.colors.warning
                devices.isEmpty() -> HHTheme.colors.neutral
                else -> HHTheme.colors.info
            },
        )
        if (devices.isNotEmpty()) {
            Box(Modifier.padding(horizontal = 4.dp).size(width = 1.dp, height = 20.dp).background(MaterialTheme.colorScheme.outlineVariant))
        }
        devices.forEach { device ->
            TargetChip(device.label, ticked = device.id in state.targetDeviceIds) { onToggle(device.id) }
        }
        if (devices.size > 1) {
            val all = count == devices.size
            TextButton(if (all) onUntickAll else onTickAll, shape = MaterialTheme.shapes.small, contentPadding = PaddingValues(horizontal = 10.dp)) {
                Icon(if (all) Icons.Outlined.Close else Icons.Outlined.DoneAll, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.size(6.dp))
                Text(if (all) stringResource(Res.string.common_clear) else stringResource(Res.string.common_select_all), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

/** One device, by bus and port: tinted in the accent with a tick when it is a target, outlined when not. */
@Composable
private fun TargetChip(name: String, ticked: Boolean, onToggle: () -> Unit) {
    val shape = MaterialTheme.shapes.small
    val primary = MaterialTheme.colorScheme.primary
    val background by animateColorAsState(if (ticked) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLowest, label = "chipBg")
    val border by animateColorAsState(if (ticked) primary else MaterialTheme.colorScheme.outline, label = "chipBorder")
    Row(
        Modifier.heightIn(min = 36.dp).clip(shape)
            .background(background, shape)
            .border(if (ticked) 1.5.dp else 1.dp, border, shape)
            .toggleable(ticked, role = Role.Checkbox, onValueChange = { onToggle() })
            .padding(start = 10.dp, end = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            if (ticked) Icons.Filled.CheckCircle else Icons.Outlined.PhoneAndroid,
            contentDescription = null,
            tint = if (ticked) primary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
        )
        Text(
            name,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = if (ticked) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
        )
    }
}
