package com.accord.hhtransfer.ui.smartnav.maps

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.accord.hhtransfer.presentation.smartnav.SmartNavUiState
import com.accord.hhtransfer.presentation.smartnav.SmartNavViewModel
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.common_clear
import com.accord.hhtransfer.resources.common_select_all
import com.accord.hhtransfer.resources.maps_maps
import com.accord.hhtransfer.resources.maps_pages
import com.accord.hhtransfer.resources.maps_target_devices_a11y
import com.accord.hhtransfer.resources.smartnav_no_devices
import com.accord.hhtransfer.resources.smartnav_page_map_combine
import com.accord.hhtransfer.resources.smartnav_page_map_generation
import com.accord.hhtransfer.resources.smartnav_page_map_preview
import com.accord.hhtransfer.ui.smartnav.SmartNavPage
import com.accord.hhtransfer.ui.smartnav.common.HeroColors
import com.accord.hhtransfer.ui.smartnav.common.SMARTNAV_BRAND
import com.accord.hhtransfer.ui.smartnav.common.StagingPill
import com.accord.hhtransfer.ui.smartnav.common.drawHeroGrid
import com.accord.hhtransfer.ui.theme.brandHeadingFont
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** The three Maps pages, as the band's tabs show them. */
private enum class MapsTab(val page: SmartNavPage, val icon: ImageVector, val title: StringResource) {
    Preview(SmartNavPage.Maps, MapsIcons.Preview, Res.string.smartnav_page_map_preview),
    Combine(SmartNavPage.MapCombine, MapsIcons.Combine, Res.string.smartnav_page_map_combine),
    Generation(SmartNavPage.MapGeneration, MapsIcons.Generate, Res.string.smartnav_page_map_generation),
}

/**
 * The dark band on every Maps page: SmartNav / Maps, the staging folder and the three pages' tabs on
 * the left; on the right what the page is about ([summary]) and the target devices.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun MapsBand(
    current: SmartNavPage,
    state: SmartNavUiState,
    viewModel: SmartNavViewModel,
    onTab: (SmartNavPage) -> Unit,
    onOpenOverview: () -> Unit,
    onOpenSettings: () -> Unit,
    summary: @Composable () -> Unit,
) {
    val heading = brandHeadingFont()
    FlowRow(
        Modifier.fillMaxWidth()
            .background(HeroColors.Ink)
            .drawBehind { drawHeroGrid() }
            .padding(horizontal = 40.dp, vertical = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Breadcrumb(heading, onOpenOverview)
            StagingPill(state, onOpenSettings)
            PageTabs(current, onTab)
        }
        Spacer(Modifier.weight(1f))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.padding(end = 12.dp)) { summary() }
            TargetDevicesButton(state, viewModel)
        }
    }
}

/** SmartNav, a link back to the Overview, then a slash and Maps. */
@Composable
private fun Breadcrumb(heading: FontFamily, onOpenOverview: () -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(
            SMARTNAV_BRAND,
            color = HeroColors.Muted,
            fontFamily = heading,
            fontSize = 22.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.clip(RoundedCornerShape(6.dp)).clickable(role = Role.Button, onClick = onOpenOverview).padding(horizontal = 2.dp),
        )
        Text("/", color = HeroColors.Slot, fontSize = 22.sp)
        Text(
            stringResource(Res.string.maps_maps),
            color = Color.White,
            fontFamily = heading,
            fontSize = 26.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.semantics { heading() },
        )
    }
}

/** Map preview · Combine maps · Map generation, in a faint track; the open one in mint. */
@Composable
private fun PageTabs(current: SmartNavPage, onTab: (SmartNavPage) -> Unit) {
    val label = stringResource(Res.string.maps_pages)
    Row(
        Modifier.padding(start = 10.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(HeroColors.Fill)
            .border(1.dp, HeroColors.Line, RoundedCornerShape(12.dp))
            .padding(3.dp)
            .selectableGroup()
            .semantics { contentDescription = label },
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        MapsTab.entries.forEach { tab ->
            val on = tab.page == current
            val ink = if (on) HeroColors.OnMint else HeroColors.Soft
            Row(
                Modifier.height(34.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(if (on) HeroColors.Mint else Color.Transparent)
                    .selectable(on, role = Role.Tab, onClick = { onTab(tab.page) })
                    .padding(horizontal = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(tab.icon, contentDescription = null, tint = ink, modifier = Modifier.size(15.dp))
                Text(stringResource(tab.title), color = ink, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
            }
        }
    }
}

/** The band's summary line: [text] in the band's muted green, with each of [strong] in white. */
@Composable
internal fun BandSummary(text: String, vararg strong: String) {
    Text(
        buildAnnotatedString {
            append(text)
            strong.filter { it.isNotEmpty() }.forEach { part ->
                val at = text.indexOf(part)
                if (at >= 0) addStyle(SpanStyle(color = Color.White, fontWeight = FontWeight.SemiBold), at, at + part.length)
            }
        },
        color = HeroColors.Muted,
        fontSize = 13.sp,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

/** A button on the band: outlined in the band's line, white over a faint fill. */
@Composable
private fun BandButton(icon: ImageVector, label: String, onClick: () -> Unit, a11y: String) {
    Row(
        Modifier.height(40.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(HeroColors.Fill)
            .border(1.dp, HeroColors.Line, RoundedCornerShape(12.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = a11y }
            .padding(horizontal = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
        Text(label, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

/**
 * The phones uploads go to: how many are ticked of how many are plugged in. It opens a list to tick or
 * untick each, as the other pages' device strip does.
 */
@Composable
private fun TargetDevicesButton(state: SmartNavUiState, viewModel: SmartNavViewModel) {
    var open by remember { mutableStateOf(false) }
    val total = state.devices.size
    val ticked = state.targets.size
    Box {
        BandButton(
            Icons.Outlined.PhoneAndroid,
            if (total == 0) "0" else "$ticked / $total",
            { open = true },
            a11y = stringResource(Res.string.maps_target_devices_a11y, ticked, total),
        )
        DropdownMenu(open, onDismissRequest = { open = false }) {
            if (total == 0) {
                DropdownMenuItem(text = { Text(stringResource(Res.string.smartnav_no_devices)) }, onClick = { open = false }, enabled = false)
            }
            state.devices.forEach { device ->
                val on = device.id in state.targetDeviceIds
                DropdownMenuItem(
                    text = { Text(device.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    leadingIcon = { Checkbox(on, onCheckedChange = null) },
                    onClick = { viewModel.toggleTarget(device.id) },
                )
            }
            if (total > 1) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                DropdownMenuItem(text = { Text(stringResource(Res.string.common_select_all)) }, onClick = viewModel::selectAllTargets, enabled = ticked < total)
                DropdownMenuItem(text = { Text(stringResource(Res.string.common_clear)) }, onClick = viewModel::clearTargets, enabled = ticked > 0)
            }
        }
    }
}
