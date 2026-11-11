package com.accord.hhtransfer.ui.smartnav

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.accord.hhtransfer.domain.model.SmartNavCredential
import com.accord.hhtransfer.presentation.smartnav.SmartNavUiState
import com.accord.hhtransfer.presentation.smartnav.SmartNavViewModel
import com.accord.hhtransfer.ui.components.TooltipIconButton
import com.accord.hhtransfer.ui.theme.CodeTextStyle
import com.accord.hhtransfer.ui.theme.HHTheme

@Composable
internal fun CredentialsPage(state: SmartNavUiState, viewModel: SmartNavViewModel, onOverview: () -> Unit) {
    PageHeading(
        Icons.Outlined.Key, HHTheme.colors.credentialsTile, "Credentials",
        "Each value is written as a text file in ${displayPath(SmartNavCredential.REMOTE_DIRECTORY)}.",
        onOverview,
    )
    CredentialsEditor(state, viewModel)
}

/** The defaults warning and the four password fields, each writable on its own or all at once. */
@Composable
internal fun CredentialsEditor(state: SmartNavUiState, viewModel: SmartNavViewModel) {
    val defaults = SmartNavCredential.entries.count { state.credentials[it] == it.defaultValue }
    if (defaults > 0) {
        InfoCallout(
            if (defaults == SmartNavCredential.entries.size) {
                "All four fields still hold the SmartNav defaults. Change them before handing the device over."
            } else {
                "${plural(defaults, "field")} still ${if (defaults == 1) "holds" else "hold"} the SmartNav default. Change them before handing the device over."
            },
            tone = HHTheme.colors.warning,
            icon = Icons.Outlined.WarningAmber,
        )
    }

    val targets = state.targets.size
    val enabled = targets > 0 && !state.isWorking
    Card(Modifier.fillMaxWidth()) {
        CardHeader("Device passwords") {
            TextAction("Reset to defaults", viewModel::resetCredentials, enabled = defaults < SmartNavCredential.entries.size)
        }
        SmartNavCredential.entries.forEachIndexed { index, credential ->
            if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.surfaceContainer)
            CredentialRow(
                credential,
                value = state.credentials.getValue(credential),
                onValueChange = { viewModel.updateCredential(credential, it) },
                onWrite = { viewModel.uploadCredentials(listOf(credential)) },
                enabled = enabled,
            )
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.surfaceContainer)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Muted("If a password file already exists on the device, you are asked before it is replaced.", Modifier.weight(1f))
            PrimaryButton(
                "Write all 4 to ${plural(targets, "phone")}",
                { viewModel.uploadCredentials() },
                enabled = enabled,
                icon = Icons.Outlined.Edit,
                busy = state.isWorking,
            )
        }
    }
}

@Composable
private fun CredentialRow(credential: SmartNavCredential, value: String, onValueChange: (String) -> Unit, onWrite: () -> Unit, enabled: Boolean) {
    var visible by remember { mutableStateOf(false) }
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            label = { Text(credential.label) },
            singleLine = true,
            textStyle = CodeTextStyle,
            shape = MaterialTheme.shapes.small,
            visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = {
                TooltipIconButton(
                    if (visible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                    if (visible) "Hide ${credential.label}" else "Show ${credential.label}",
                    { visible = !visible },
                )
            },
            modifier = Modifier.weight(1f),
        )
        Text(
            credential.fileName,
            style = CodeTextStyle.copy(fontSize = 12.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(190.dp),
        )
        Box(Modifier.width(80.dp)) {
            if (value == credential.defaultValue) Pill("Default", HHTheme.colors.warning) else Pill("Changed", HHTheme.colors.success)
        }
        SecondaryButton("Write", onWrite, enabled = enabled && value.isNotEmpty(), icon = Icons.Outlined.Edit)
    }
}
