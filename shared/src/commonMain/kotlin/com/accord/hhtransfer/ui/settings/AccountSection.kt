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
import com.accord.hhtransfer.presentation.common.asString
import com.accord.hhtransfer.presentation.common.labelRes
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.account_account
import com.accord.hhtransfer.resources.account_account_desc
import com.accord.hhtransfer.resources.account_change_password
import com.accord.hhtransfer.resources.account_change_password_section
import com.accord.hhtransfer.resources.account_confirm_password
import com.accord.hhtransfer.resources.account_current_password
import com.accord.hhtransfer.resources.account_new_password
import com.accord.hhtransfer.resources.account_new_role_password
import com.accord.hhtransfer.resources.account_other_needs_new_password
import com.accord.hhtransfer.resources.account_password_decides_role
import com.accord.hhtransfer.resources.account_password_rules
import com.accord.hhtransfer.resources.account_role_you
import com.accord.hhtransfer.resources.account_signed_in
import com.accord.hhtransfer.resources.account_your_role_password
import com.accord.hhtransfer.resources.login_hide_password
import com.accord.hhtransfer.resources.login_show_password
import com.accord.hhtransfer.ui.components.ErrorBanner
import com.accord.hhtransfer.ui.smartnav.common.Muted
import com.accord.hhtransfer.ui.smartnav.common.PrimaryButton
import org.jetbrains.compose.resources.stringResource

/** Who is signed in, and changing a password: one's own, or (for a Developer) the User's too. */
@Composable
internal fun AccountSection(viewModel: ChangePasswordViewModel) {
    val state by viewModel.state.collectAsState()
    val me = state.signedInAs ?: return
    val target = state.target ?: return
    val forMe = target == me

    Section(stringResource(Res.string.account_signed_in)) {
        Column {
            Text(stringResource(me.labelRes), style = MaterialTheme.typography.titleSmall)
            Muted(stringResource(Res.string.account_password_decides_role))
        }
    }

    Section(stringResource(Res.string.account_change_password_section)) {
        if (state.targets.size > 1) {
            SettingRow(stringResource(Res.string.account_account), stringResource(Res.string.account_account_desc)) {
                SingleChoiceSegmentedButtonRow {
                    state.targets.forEachIndexed { index, role ->
                        SegmentedButton(
                            selected = role == target,
                            onClick = { viewModel.selectTarget(role) },
                            enabled = !state.isSaving,
                            shape = SegmentedButtonDefaults.itemShape(index, state.targets.size),
                        ) { Text(if (role == me) stringResource(Res.string.account_role_you, stringResource(role.labelRes)) else stringResource(role.labelRes)) }
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.surfaceContainer)
        }
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            PasswordField(
                label = if (forMe) stringResource(Res.string.account_current_password) else stringResource(Res.string.account_your_role_password, stringResource(me.labelRes)),
                value = state.current,
                onValueChange = viewModel::setCurrent,
                enabled = !state.isSaving && !state.isLocked,
            )
            PasswordField(
                label = if (forMe) stringResource(Res.string.account_new_password) else stringResource(Res.string.account_new_role_password, stringResource(target.labelRes)),
                value = state.new,
                onValueChange = viewModel::setNew,
                enabled = !state.isSaving && !state.isLocked,
                supporting = stringResource(Res.string.account_password_rules, state.minLength),
            )
            PasswordField(
                label = stringResource(Res.string.account_confirm_password),
                value = state.confirm,
                onValueChange = viewModel::setConfirm,
                enabled = !state.isSaving && !state.isLocked,
                onDone = viewModel::save,
            )
        }
        state.error?.let { ErrorBanner(it.asString()) }
        state.message?.let { SuccessBanner(it.asString(), viewModel::dismissMessage) }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            PrimaryButton(stringResource(Res.string.account_change_password), viewModel::save, enabled = state.canSubmit, icon = Icons.Outlined.Key, busy = state.isSaving)
        }
        if (!forMe) Muted(stringResource(Res.string.account_other_needs_new_password, stringResource(target.labelRes)))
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
                    contentDescription = if (visible) stringResource(Res.string.login_hide_password) else stringResource(Res.string.login_show_password),
                    modifier = Modifier.size(20.dp),
                )
            }
        },
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.fillMaxWidth(),
    )
}
