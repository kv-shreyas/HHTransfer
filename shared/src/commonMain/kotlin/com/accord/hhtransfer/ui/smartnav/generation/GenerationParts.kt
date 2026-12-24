package com.accord.hhtransfer.ui.smartnav.generation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.accord.hhtransfer.domain.model.MapTool
import com.accord.hhtransfer.presentation.common.labelRes
import com.accord.hhtransfer.presentation.port.DisplayFormatter
import com.accord.hhtransfer.presentation.port.LocalPath
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.gen_duration_hours
import com.accord.hhtransfer.resources.gen_duration_minutes
import com.accord.hhtransfer.resources.gen_duration_under_minute
import com.accord.hhtransfer.resources.gen_generate
import com.accord.hhtransfer.resources.gen_not_ready_yet
import com.accord.hhtransfer.resources.gen_set_up_tools
import com.accord.hhtransfer.resources.gen_take_out
import com.accord.hhtransfer.resources.gen_takes_computer_roughly_estimate_learns
import com.accord.hhtransfer.ui.smartnav.common.FormButton
import com.accord.hhtransfer.ui.smartnav.common.FormButtonStyle
import com.accord.hhtransfer.ui.smartnav.common.HeroColors
import com.accord.hhtransfer.ui.smartnav.common.SquareButton
import com.accord.hhtransfer.ui.smartnav.common.WarningNote
import com.accord.hhtransfer.ui.theme.HHTheme
import org.jetbrains.compose.resources.stringResource

/**
 * The foot of a form, as the design's dark bar: about how long it takes on this computer (or what will
 * be made, until that is known) and Generate in mint. While a tool it needs is missing, an amber note
 * above says which, with the way to the Tools tab.
 */
@Composable
internal fun GenerateFooter(
    what: String,
    detail: String,
    missing: List<MapTool>,
    busy: Boolean,
    /** About how many seconds it would take on this computer, when known. */
    estimate: Long?,
    onOpenTools: () -> Unit,
    onGenerate: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (missing.isNotEmpty()) {
            WarningNote(stringResource(Res.string.gen_not_ready_yet, missing.map { stringResource(it.labelRes) }.joinToString())) {
                Text(
                    stringResource(Res.string.gen_set_up_tools),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = HHTheme.colors.warning.content,
                    modifier = Modifier.clip(RoundedCornerShape(6.dp)).clickable(role = Role.Button, onClick = onOpenTools).padding(horizontal = 6.dp, vertical = 2.dp),
                )
            }
        }
        Row(
            Modifier.fillMaxWidth().background(HeroColors.Ink, RoundedCornerShape(14.dp)).padding(horizontal = 18.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Outlined.Schedule, contentDescription = null, tint = HeroColors.Mint, modifier = Modifier.size(18.dp))
            Text(
                estimate?.let { stringResource(Res.string.gen_takes_computer_roughly_estimate_learns, duration(it)) } ?: "$what · $detail",
                fontSize = 13.sp,
                color = HeroColors.Soft,
                modifier = Modifier.weight(1f),
            )
            FormButton(stringResource(Res.string.gen_generate), onGenerate, enabled = missing.isEmpty(), busy = busy, style = FormButtonStyle.Mint, height = 40.dp)
        }
    }
}

/** A file in a form's list: on a pale ground, its name in monospace, its size, [extra] and Take out. */
@Composable
internal fun SourceRow(file: LocalPath, formatter: DisplayFormatter, onRemove: () -> Unit, extra: @Composable () -> Unit = {}) {
    val colors = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth()
            .background(colors.surfaceContainerLow, RoundedCornerShape(10.dp))
            .border(1.dp, colors.outlineVariant, RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Outlined.Description, contentDescription = null, modifier = Modifier.size(15.dp), tint = colors.onSurfaceVariant)
        Text(file.name, fontFamily = FontFamily.Monospace, fontSize = 12.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        file.sizeBytes.takeIf { it > 0 }?.let { Text(formatter.size(it), fontSize = 12.sp, color = colors.onSurfaceVariant) }
        extra()
        SquareButton(Icons.Outlined.Close, stringResource(Res.string.gen_take_out, file.name), onRemove)
    }
}

/** A number of seconds as people say it: "under a minute", "about 25 minutes", "about 2 h 10 min". */
@Composable
internal fun duration(seconds: Long): String = when {
    seconds < 60 -> stringResource(Res.string.gen_duration_under_minute)
    seconds < 3_600 -> stringResource(Res.string.gen_duration_minutes, (seconds + 30) / 60)
    else -> {
        val minutes = (seconds + 30) / 60
        stringResource(Res.string.gen_duration_hours, minutes / 60, minutes % 60)
    }
}
