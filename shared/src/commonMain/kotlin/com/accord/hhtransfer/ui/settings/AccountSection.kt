package com.accord.hhtransfer.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.accord.hhtransfer.presentation.auth.ChangePasswordViewModel
import com.accord.hhtransfer.ui.components.ErrorBanner
import com.accord.hhtransfer.ui.smartnav.Muted
import com.accord.hhtransfer.ui.smartnav.PrimaryButton

/** Who is signed in, and changing a password: one's own, or (for a Developer) the User's too. */
@Composable
internal fun AccountSection(viewModel: ChangePasswordViewModel) {
    val state by viewModel.state.collectAsState()
    val me = state.signedInAs ?: return
    val target = state.target ?: return
    val forMe = target == me

    Section("Signed in") {
        Column {
            Text(me.label, style = MaterialTheme.typography.titleSmall)
            Muted("Sign-in asks for a password alone: the password decides whether you are a User or a Developer.")
        }
    }

    Section("Change password") {
        if (state.targets.size > 1) {
            SettingRow("Account", "Whose password to change.") {
                SingleChoiceSegmentedButtonRow {
                    state.targets.forEachIndexed { index, role ->
                        SegmentedButton(
                            selected = role == target,
                            onClick = { viewModel.selectTarget(role) },
                            enabled = !state.isSaving,
                            shape = SegmentedButtonDefaults.itemShape(index, state.targets.size),
                        ) { Text(if (role == me) "${role.label} (you)" else role.label) }
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.surfaceContainer)
        }
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            PasswordField(
                label = if (forMe) "Current password" else "Your ${me.label} password",
                value = state.current,
                onValueChange = viewModel::setCurrent,
                enabled = !state.isSaving && !state.isLocked,
            )
            PasswordField(
                label = if (forMe) "New password" else "New ${target.label} password",
                value = state.new,
                onValueChange = viewModel::setNew,
                enabled = !state.isSaving && !state.isLocked,
                supporting = "At least ${state.minLength} characters, and not another account's password.",
            )
            PasswordField(
                label = "Confirm new password",
                value = state.confirm,
                onValueChange = viewModel::setConfirm,
                enabled = !state.isSaving && !state.isLocked,
                onDone = viewModel::save,
            )
        }
        state.error?.let { ErrorBanner(it) }
        state.message?.let { SuccessBanner(it, viewModel::dismissMessage) }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            PrimaryButton("Change password", viewModel::save, enabled = state.canSubmit, icon = Icons.Outlined.Key, busy = state.isSaving)
        }
        if (!forMe) Muted("The ${target.label} will need the new password the next time they sign in.")
    }
}

@Composable
private fun PasswordField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    enabled: Boolean,
    supporting: String? = null,
    onDone: (() -> Unit)? = null,
) {
    var visible by remember { mutableStateOf(false) }
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        enabled = enabled,
        supportingText = supporting?.let { { Text(it) } },
        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        keyboardActions = KeyboardActions(onDone = { onDone?.invoke() }),
        trailingIcon = {
            IconButton(onClick = { visible = !visible }) {
                Icon(
                    if (visible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                    contentDescription = if (visible) "Hide password" else "Show password",
                    modifier = Modifier.size(20.dp),
                )
            }
        },
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.fillMaxWidth(),
    )
}
