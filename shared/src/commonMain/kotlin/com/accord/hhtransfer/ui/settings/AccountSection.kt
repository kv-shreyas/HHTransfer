package com.accord.hhtransfer.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.accord.hhtransfer.domain.model.UserRole
import com.accord.hhtransfer.presentation.auth.ChangePasswordViewModel
import com.accord.hhtransfer.presentation.common.asString
import com.accord.hhtransfer.presentation.common.labelRes
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.account_change_password
import com.accord.hhtransfer.resources.account_change_password_section
import com.accord.hhtransfer.resources.account_current_password
import com.accord.hhtransfer.resources.account_new_password
import com.accord.hhtransfer.resources.account_new_role_password
import com.accord.hhtransfer.resources.account_other_needs_new_password
import com.accord.hhtransfer.resources.account_role_you
import com.accord.hhtransfer.resources.account_signed_in
import com.accord.hhtransfer.resources.account_your_role_password
import com.accord.hhtransfer.resources.app_sign_out
import com.accord.hhtransfer.resources.login_hide_password
import com.accord.hhtransfer.resources.login_show_password
import com.accord.hhtransfer.resources.st_confirm
import com.accord.hhtransfer.resources.st_password_note
import com.accord.hhtransfer.resources.st_placeholder_confirm
import com.accord.hhtransfer.resources.st_placeholder_current
import com.accord.hhtransfer.resources.st_placeholder_new
import com.accord.hhtransfer.resources.st_role
import com.accord.hhtransfer.resources.st_role_developer_desc
import com.accord.hhtransfer.resources.st_role_user_desc
import com.accord.hhtransfer.resources.st_session
import com.accord.hhtransfer.resources.st_session_desc
import com.accord.hhtransfer.resources.st_whose_password
import com.accord.hhtransfer.ui.components.ErrorBanner
import com.accord.hhtransfer.ui.smartnav.common.FieldLabel
import com.accord.hhtransfer.ui.smartnav.common.FormButton
import com.accord.hhtransfer.ui.smartnav.common.FormButtonStyle
import com.accord.hhtransfer.ui.smartnav.common.HeroColors
import com.accord.hhtransfer.ui.smartnav.common.SegmentOption
import com.accord.hhtransfer.ui.smartnav.common.SegmentTrack
import org.jetbrains.compose.resources.stringResource

/**
 * Who is signed in (the role and what it may use) with Sign out, then changing a password: one's
 * own, or for a Developer the User's too.
 */
@Composable
internal fun AccountSection(viewModel: ChangePasswordViewModel, onSignOut: () -> Unit) {
    val state by viewModel.state.collectAsState()
    val me = state.signedInAs ?: return
    val target = state.target ?: return
    val forMe = target == me
    val enabled = !state.isSaving && !state.isLocked

    Section(stringResource(Res.string.account_signed_in)) {
        SettingRow(
            stringResource(Res.string.st_role),
            stringResource(if (me == UserRole.Developer) Res.string.st_role_developer_desc else Res.string.st_role_user_desc),
        ) { RolePill(stringResource(me.labelRes)) }
        Hairline()
        SettingRow(stringResource(Res.string.st_session), stringResource(Res.string.st_session_desc)) {
            FormButton(stringResource(Res.string.app_sign_out), onSignOut, icon = Icons.AutoMirrored.Outlined.Logout, height = 40.dp)
        }
    }

    Section(stringResource(Res.string.account_change_password_section)) {
        CardPart {
            if (state.targets.size > 1) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(Res.string.st_whose_password), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                    SegmentTrack {
                        state.targets.forEach { role ->
                            SegmentOption(
                                if (role == me) stringResource(Res.string.account_role_you, stringResource(role.labelRes)) else stringResource(role.labelRes),
                                count = null,
                                selected = role == target,
                            ) { if (!state.isSaving) viewModel.selectTarget(role) }
                        }
                    }
                }
            }
            // Three across when there is room, one under another when not.
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                val fields: List<@Composable (Modifier) -> Unit> = listOf(
                    { m ->
                        PasswordBox(
                            if (forMe) stringResource(Res.string.account_current_password) else stringResource(Res.string.account_your_role_password, stringResource(me.labelRes)),
                            state.current, viewModel::setCurrent, stringResource(Res.string.st_placeholder_current), enabled, m,
                        )
                    },
                    { m ->
                        PasswordBox(
                            if (forMe) stringResource(Res.string.account_new_password) else stringResource(Res.string.account_new_role_password, stringResource(target.labelRes)),
                            state.new, viewModel::setNew, stringResource(Res.string.st_placeholder_new, state.minLength), enabled, m,
                        )
                    },
                    { m ->
                        PasswordBox(
                            stringResource(Res.string.st_confirm), state.confirm, viewModel::setConfirm, stringResource(Res.string.st_placeholder_confirm), enabled, m,
                            onDone = viewModel::save,
                        )
                    },
                )
                if (maxWidth >= PASSWORDS_IN_A_ROW_MIN_WIDTH) {
                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) { fields.forEach { it(Modifier.weight(1f)) } }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) { fields.forEach { it(Modifier.fillMaxWidth()) } }
                }
            }
            state.error?.let { ErrorBanner(it.asString()) }
            state.message?.let { SuccessBanner(it.asString(), viewModel::dismissMessage) }
            Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    listOfNotNull(
                        stringResource(Res.string.st_password_note),
                        stringResource(Res.string.account_other_needs_new_password, stringResource(target.labelRes)).takeIf { !forMe },
                    ).joinToString(" "),
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                FormButton(
                    stringResource(Res.string.account_change_password),
                    viewModel::save,
                    icon = Icons.Outlined.Key,
                    enabled = state.canSubmit,
                    busy = state.isSaving,
                    style = FormButtonStyle.Dark,
                    height = 40.dp,
                )
            }
        }
    }
}

/** The role in a dark pill, as the band's chrome. */
@Composable
private fun RolePill(text: String) {
    Row(
        Modifier.background(HeroColors.Ink, CircleShape).padding(horizontal = 10.dp, vertical = 3.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(6.dp).background(Color.White, CircleShape))
        Text(text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
    }
}

/** A password field the design's way: its label above, a 44 dp box with Show / Hide at its end. */
@Composable
private fun PasswordBox(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    placeholder: String,
    enabled: Boolean,
    modifier: Modifier,
    onDone: (() -> Unit)? = null,
) {
    val colors = MaterialTheme.colorScheme
    var visible by remember { mutableStateOf(false) }
    val style = TextStyle(fontSize = 14.sp, color = if (enabled) colors.onSurface else colors.onSurfaceVariant)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        FieldLabel(label)
        BasicTextField(
            value,
            onChange,
            Modifier.fillMaxWidth().semantics { contentDescription = label },
            enabled = enabled,
            singleLine = true,
            textStyle = style,
            cursorBrush = SolidColor(colors.primary),
            visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = if (onDone != null) ImeAction.Done else ImeAction.Next),
            keyboardActions = KeyboardActions(onDone = { onDone?.invoke() }),
            decorationBox = { field ->
                Row(
                    Modifier.fillMaxWidth().height(44.dp)
                        .background(if (enabled) colors.surfaceContainerLowest else colors.surfaceContainerLow, RoundedCornerShape(12.dp))
                        .border(1.dp, colors.surfaceContainerHighest, RoundedCornerShape(12.dp))
                        .padding(start = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.weight(1f)) {
                        if (value.isEmpty()) Text(placeholder, style = style.copy(color = colors.outline), maxLines = 1)
                        field()
                    }
                    IconButton(onClick = { visible = !visible }, modifier = Modifier.size(40.dp)) {
                        Icon(
                            if (visible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                            contentDescription = stringResource(if (visible) Res.string.login_hide_password else Res.string.login_show_password),
                            tint = colors.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            },
        )
    }
}

/** Below this the three password fields go one under another. */
private val PASSWORDS_IN_A_ROW_MIN_WIDTH = 640.dp
