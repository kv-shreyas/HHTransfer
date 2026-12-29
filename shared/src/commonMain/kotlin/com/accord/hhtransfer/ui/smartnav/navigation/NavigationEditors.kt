package com.accord.hhtransfer.ui.smartnav.navigation

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.accord.hhtransfer.domain.model.WaypointCategory
import com.accord.hhtransfer.ui.theme.CodeTextStyle
import org.jetbrains.compose.resources.painterResource

@Composable
internal fun SymbolChoice(name: String, category: WaypointCategory, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.size(52.dp).clip(RoundedCornerShape(10.dp))
            .background(if (selected) category.color.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceContainerLowest)
            .border(if (selected) 2.dp else 1.dp, if (selected) category.color else MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(10.dp))
            .selectable(selected, role = Role.RadioButton, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Image(painterResource(symbolIconOrCategory(name, category)), contentDescription = name, modifier = Modifier.size(34.dp))
    }
}

@Composable
internal fun Field(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier.fillMaxWidth(),
    error: String? = null,
    code: Boolean = false,
    singleLine: Boolean = true,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        isError = error != null,
        supportingText = error?.let { { Text(it) } },
        singleLine = singleLine,
        minLines = if (singleLine) 1 else 2,
        shape = MaterialTheme.shapes.small,
        textStyle = if (code) CodeTextStyle else MaterialTheme.typography.bodyMedium,
        modifier = modifier,
    )
}

@Composable
internal fun SwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(checked, onCheckedChange = onChange)
    }
}

// ---- Confirmations
