package com.accord.hhtransfer.ui.smartnav.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.accord.hhtransfer.domain.model.ThemeEdit
import com.accord.hhtransfer.domain.model.ThemeFeature
import com.accord.hhtransfer.domain.model.ThemeNumbers
import com.accord.hhtransfer.domain.model.ThemeProperty
import com.accord.hhtransfer.domain.model.ThemeStyle
import com.accord.hhtransfer.presentation.common.labelRes
import com.accord.hhtransfer.presentation.common.labelResOf
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.theme_clear_search
import com.accord.hhtransfer.resources.theme_less
import com.accord.hhtransfer.resources.theme_more_2
import com.accord.hhtransfer.resources.theme_none
import com.accord.hhtransfer.resources.theme_not_set
import com.accord.hhtransfer.resources.theme_rules
import com.accord.hhtransfer.resources.theme_zoom
import com.accord.hhtransfer.ui.components.TooltipIconButton
import com.accord.hhtransfer.ui.smartnav.common.Pill
import com.accord.hhtransfer.ui.theme.CodeTextStyle
import com.accord.hhtransfer.ui.theme.HHTheme
import com.accord.hhtransfer.ui.theme.cardBorder
import org.jetbrains.compose.resources.stringResource

/** Every property of one style: a swatch for each colour, a stepper for each size. */
@Composable
internal fun StyleEditor(feature: ThemeFeature, style: ThemeStyle, onEdit: (ThemeEdit) -> Unit, pick: (ColorRequest) -> Unit) {
    Column(
        Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainerLow, RoundedCornerShape(10.dp)).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(style.kind.labelRes), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            style.zoomMin?.let { Pill(stringResource(Res.string.theme_zoom, it), HHTheme.colors.neutral) }
            if (style.ids.size > 1) Pill(stringResource(Res.string.theme_rules, style.ids.size), HHTheme.colors.info)
        }
        style.kind.properties.forEach { property ->
            val label = stringResource(style.kind.labelResOf(property))
            val value = style.values[property]
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(92.dp))
                if (property.isColor) {
                    ColorValue(value) {
                        pick(ColorRequest("${feature.title}: ${label.lowercase()}", null, value) { ThemeEdit.SetProperty(style.ids, property, it) })
                    }
                } else {
                    NumberField(value, stepOf(property), property.max) { onEdit(ThemeEdit.SetProperty(style.ids, property, it)) }
                }
            }
        }
    }
}

private fun stepOf(property: ThemeProperty) = when (property) {
    ThemeProperty.FontSize -> 1.0
    ThemeProperty.Radius -> 0.5
    else -> 0.25
}

@Composable
private fun ColorValue(argb: String?, onClick: () -> Unit) {
    Row(
        Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick = onClick).padding(end = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ColorSwatch(argb, size = 26.dp)
        Text(argb?.let(::describeColor) ?: stringResource(Res.string.theme_none), style = CodeTextStyle.copy(fontSize = 12.sp, lineHeight = 16.sp))
    }
}

/**
 * A number with − and + either side. Typing takes effect on Enter or on leaving the field, so the map
 * isn't redrawn for every keystroke of "1.25".
 */
@Composable
private fun NumberField(value: String?, step: Double, max: Double, onChange: (String) -> Unit) {
    var text by remember(value) { mutableStateOf(value.orEmpty()) }
    fun commit(number: Double?) {
        val clamped = number?.takeIf { !it.isNaN() }?.coerceIn(0.0, max) ?: return
        val formatted = ThemeNumbers.format(clamped)
        text = formatted
        if (formatted != value) onChange(formatted)
    }
    val current = text.toDoubleOrNull() ?: value?.toDoubleOrNull() ?: 0.0
    Row(verticalAlignment = Alignment.CenterVertically) {
        StepButton(Icons.Outlined.Remove, stringResource(Res.string.theme_less), enabled = current > 0) { commit(current - step) }
        BasicTextField(
            value = text,
            onValueChange = { typed -> text = typed.filter { it.isDigit() || it == '.' }.take(6) },
            singleLine = true,
            textStyle = CodeTextStyle.copy(fontSize = 13.sp, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurface),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { commit(text.toDoubleOrNull()) }),
            modifier = Modifier.width(64.dp)
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(6.dp))
                .padding(vertical = 6.dp, horizontal = 6.dp)
                .onFocusChanged { if (!it.isFocused && text != value.orEmpty()) commit(text.toDoubleOrNull()) },
        )
        StepButton(Icons.Outlined.Add, stringResource(Res.string.theme_more_2), enabled = current < max) { commit(current + step) }
    }
}

@Composable
private fun StepButton(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, enabled: Boolean, onClick: () -> Unit) {
    IconButton(onClick, enabled = enabled, modifier = Modifier.size(32.dp)) {
        Icon(icon, contentDescription = label, modifier = Modifier.size(16.dp))
    }
}

// ---- Shared bits ----------------------------------------------------------------------------------

@Composable
internal fun SectionTitle(title: String, detail: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
internal fun ColorField(label: String, argb: String?, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).border(cardBorder(), RoundedCornerShape(10.dp)).clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ColorSwatch(argb, size = 30.dp)
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Text(argb?.let(::describeColor) ?: stringResource(Res.string.theme_not_set), style = CodeTextStyle.copy(fontSize = 12.sp, lineHeight = 16.sp), color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
internal fun SearchField(query: String, placeholder: String, onQuery: (String) -> Unit) {
    OutlinedTextField(
        value = query,
        onValueChange = onQuery,
        placeholder = { Text(placeholder, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
        trailingIcon = if (query.isNotEmpty()) {
            { TooltipIconButton(Icons.Outlined.Close, stringResource(Res.string.theme_clear_search), { onQuery("") }) }
        } else {
            null
        },
        singleLine = true,
        shape = MaterialTheme.shapes.small,
        modifier = Modifier.fillMaxWidth(),
    )
}
