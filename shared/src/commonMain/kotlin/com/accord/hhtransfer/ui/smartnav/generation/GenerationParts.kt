package com.accord.hhtransfer.ui.smartnav.generation

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.SatelliteAlt
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.accord.hhtransfer.domain.model.MapTool
import com.accord.hhtransfer.presentation.common.labelRes
import com.accord.hhtransfer.presentation.port.LocalPath
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.common_change
import com.accord.hhtransfer.resources.common_choose
import com.accord.hhtransfer.resources.common_remove
import com.accord.hhtransfer.resources.gen_duration_hours
import com.accord.hhtransfer.resources.gen_duration_minutes
import com.accord.hhtransfer.resources.gen_duration_under_minute
import com.accord.hhtransfer.resources.gen_generate
import com.accord.hhtransfer.resources.gen_not_ready_yet
import com.accord.hhtransfer.resources.gen_set_up_tools
import com.accord.hhtransfer.resources.gen_take_out
import com.accord.hhtransfer.resources.gen_takes_computer_roughly_estimate_learns
import com.accord.hhtransfer.ui.components.TooltipIconButton
import com.accord.hhtransfer.ui.smartnav.common.Card
import com.accord.hhtransfer.ui.smartnav.common.InfoCallout
import com.accord.hhtransfer.ui.smartnav.common.Muted
import com.accord.hhtransfer.ui.smartnav.common.PrimaryButton
import com.accord.hhtransfer.ui.smartnav.common.SecondaryButton
import com.accord.hhtransfer.ui.smartnav.common.TextAction
import com.accord.hhtransfer.ui.theme.CodeTextStyle
import com.accord.hhtransfer.ui.theme.HHTheme
import com.accord.hhtransfer.ui.theme.cardBorder
import org.jetbrains.compose.resources.stringResource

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
    Card(Modifier.fillMaxWidth(), padding = androidx.compose.foundation.layout.PaddingValues(horizontal = 20.dp, vertical = 16.dp)) {
        if (missing.isNotEmpty()) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) {
                    InfoCallout(stringResource(Res.string.gen_not_ready_yet, missing.map { stringResource(it.labelRes) }.joinToString()), tone = HHTheme.colors.warning, icon = Icons.Outlined.WarningAmber)
                }
                TextAction(stringResource(Res.string.gen_set_up_tools), onOpenTools)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(what, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Muted(detail)
                estimate?.let { Muted(stringResource(Res.string.gen_takes_computer_roughly_estimate_learns, duration(it))) }
            }
            PrimaryButton(stringResource(Res.string.gen_generate), onGenerate, enabled = missing.isEmpty() && !busy, icon = Icons.Outlined.PlayArrow, busy = busy)
        }
    }
}

@Composable
internal fun SourceRow(file: LocalPath, onRemove: () -> Unit, extra: @Composable () -> Unit = {}) {
    Row(
        Modifier.fillMaxWidth().border(cardBorder(), RoundedCornerShape(10.dp)).padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(if (file.name.endsWith(".pbf", ignoreCase = true)) Icons.Outlined.Layers else Icons.Outlined.SatelliteAlt, contentDescription = null, modifier = Modifier.size(18.dp), tint = HHTheme.colors.mapsTile.content)
        Column(Modifier.weight(1f)) {
            Text(file.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(file.path, style = CodeTextStyle.copy(fontSize = 11.sp, lineHeight = 15.sp), color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        extra()
        TooltipIconButton(Icons.Outlined.Close, stringResource(Res.string.gen_take_out, file.name), onRemove)
    }
}

@Composable
internal fun FileChoice(label: String, file: LocalPath?, help: String, onChoose: () -> Unit, onClear: () -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.labelLarge)
            Text(file?.path ?: help, style = if (file != null) CodeTextStyle.copy(fontSize = 12.sp) else MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        SecondaryButton(if (file == null) stringResource(Res.string.common_choose) else stringResource(Res.string.common_change), onChoose, icon = Icons.Outlined.FolderOpen)
        if (file != null) TextAction(stringResource(Res.string.common_remove), onClear)
    }
}

@Composable
internal fun SwitchRow(title: String, detail: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            Muted(detail)
        }
        Switch(checked, onChange)
    }
}

@Composable
internal fun LabelledField(label: String, value: String, placeholder: String, modifier: Modifier, onChange: (String) -> Unit) {
    OutlinedTextField(
        value, onChange, label = { Text(label) }, placeholder = { Text(placeholder) },
        singleLine = true, shape = MaterialTheme.shapes.small, modifier = modifier,
    )
}

@Composable
internal fun NumberField(label: String, value: String, modifier: Modifier, placeholder: String? = null, onChange: (String) -> Unit) {
    OutlinedTextField(
        value, { typed -> onChange(typed.filter { it.isDigit() || it == '.' || it == '-' || it == ',' }) },
        label = { Text(label) }, placeholder = placeholder?.let { { Text(it, maxLines = 1) } },
        singleLine = true, shape = MaterialTheme.shapes.small, modifier = modifier,
        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = KeyboardType.Decimal),
    )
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
