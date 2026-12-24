package com.accord.hhtransfer.ui.smartnav.common

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.accord.hhtransfer.presentation.smartnav.SmartNavUiState
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.overview_staging_a11y
import com.accord.hhtransfer.resources.settings_no_base
import com.accord.hhtransfer.resources.smartnav_ready
import com.accord.hhtransfer.ui.smartnav.overview.OverviewIcons
import org.jetbrains.compose.resources.stringResource

/**
 * The dark band at the top of the Overview and of Maps. It is dark ink in light and dark mode alike, as
 * in the design, so its colours are fixed rather than part of the theme.
 */
internal object HeroColors {
    val Ink = Color(0xFF0F2A26)
    val Line = Color(0xFF2C4A45)
    val Mint = Color(0xFF5FD3B5)
    val Amber = Color(0xFFF2B33D)
    val Muted = Color(0xFFA9C4BF)
    val Slot = Color(0xFF4A746D)
    val SlotLabel = Color(0xFF7FA59D)
    val Slash = Color(0xFF5E8A82)
    /** Text and icons on the band's pills and buttons. */
    val Soft = Color(0xFFCFE3DE)
    /** Text on the band's mint, such as the open Maps tab. */
    val OnMint = Color(0xFF0A1F1B)
    /** A pill's or button's fill on the band. */
    val Fill = Color.White.copy(alpha = 0.06f)
}

/** The band's faint 40 dp grid, as in the design. */
internal fun DrawScope.drawHeroGrid() {
    val gridLine = Color.White.copy(alpha = 0.035f)
    val step = 40.dp.toPx()
    var x = 0f
    while (x < size.width) { drawLine(gridLine, Offset(x, 0f), Offset(x, size.height), 1f); x += step }
    var y = 0f
    while (y < size.height) { drawLine(gridLine, Offset(0f, y), Offset(size.width, y), 1f); y += step }
}

/** The staging folder as a pill: its name and a dot (mint when ready). Opens Settings, where it is chosen. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun StagingPill(state: SmartNavUiState, onOpenSettings: () -> Unit) {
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
                .border(1.dp, HeroColors.Line, CircleShape)
                .clickable(onClick = onOpenSettings)
                .semantics { contentDescription = a11y }
                .padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(OverviewIcons.Folder, contentDescription = null, tint = HeroColors.Soft, modifier = Modifier.size(15.dp))
            if (name.isNotEmpty()) {
                Text(name, color = HeroColors.Soft, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 220.dp))
            }
            Box(Modifier.size(7.dp).background(if (ready) HeroColors.Mint else HeroColors.Amber, CircleShape))
        }
    }
}
