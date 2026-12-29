package com.accord.hhtransfer.ui.smartnav.common

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PhoneAndroid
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.accord.hhtransfer.domain.model.UsbDevice
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.common_clear
import com.accord.hhtransfer.resources.td_caption
import com.accord.hhtransfer.resources.td_no_match
import com.accord.hhtransfer.resources.td_search
import com.accord.hhtransfer.resources.td_select_all
import com.accord.hhtransfer.ui.smartnav.navigation.LinkText
import com.accord.hhtransfer.ui.smartnav.navigation.SearchBox
import com.accord.hhtransfer.ui.smartnav.navigation.TickBox
import org.jetbrains.compose.resources.stringResource

/** From this many devices, the list gets a search box. */
private const val SEARCH_FROM = 6

/**
 * The devices a SmartNav page sends to, down its right side: "Target devices" with Select all (or
 * Clear), a search box once there are many, a row per device with its tick and device icon followed
 * by the page's own [row] content, and the page's [footer] along the bottom.
 */
@Composable
internal fun TargetDevicesAside(
    devices: List<UsbDevice>,
    ticked: Set<String>,
    onToggle: (String) -> Unit,
    onSelectAll: () -> Unit,
    onClear: () -> Unit,
    /** Shown when no device is connected. */
    emptyText: String,
    modifier: Modifier = Modifier,
    headerActions: @Composable RowScope.() -> Unit = {},
    footer: @Composable ColumnScope.() -> Unit,
    row: @Composable RowScope.(UsbDevice) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    var query by remember { mutableStateOf("") }
    val shown = devices.filter { query.isBlank() || it.label.contains(query.trim(), ignoreCase = true) }
    val allTicked = devices.isNotEmpty() && devices.all { it.id in ticked }
    val line = colors.outlineVariant
    Column(modifier.background(colors.surfaceContainerLowest)) {
        Row(
            Modifier.fillMaxWidth().padding(start = 22.dp, end = 22.dp, top = 20.dp, bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ListCaption(stringResource(Res.string.td_caption), Modifier.weight(1f))
            if (devices.isNotEmpty()) {
                headerActions()
                if (allTicked) LinkText(stringResource(Res.string.common_clear), onClick = onClear)
                else LinkText(stringResource(Res.string.td_select_all, devices.size), onClick = onSelectAll)
            }
        }
        if (devices.size >= SEARCH_FROM) {
            Box(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 10.dp)) { SearchBox(query, stringResource(Res.string.td_search, devices.size)) { query = it } }
        }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            when {
                devices.isEmpty() -> AsideNote(emptyText)
                shown.isEmpty() -> AsideNote(stringResource(Res.string.td_no_match, query.trim()))
            }
            LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(horizontal = 10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                items(shown, key = { it.id }) { device ->
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable(role = Role.Checkbox) { onToggle(device.id) }.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TickBox(device.id in ticked)
                        Icon(Icons.Outlined.PhoneAndroid, contentDescription = null, tint = colors.onSurface, modifier = Modifier.size(18.dp))
                        row(device)
                    }
                }
            }
        }
        Column(
            Modifier.fillMaxWidth().background(colors.surfaceContainerLow)
                .drawBehind { drawLine(line, Offset(0f, 0.5f), Offset(size.width, 0.5f), 1.dp.toPx()) }
                .padding(horizontal = 22.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = footer,
        )
    }
}

@Composable
private fun AsideNote(text: String) {
    Text(text, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 22.dp, vertical = 16.dp))
}
