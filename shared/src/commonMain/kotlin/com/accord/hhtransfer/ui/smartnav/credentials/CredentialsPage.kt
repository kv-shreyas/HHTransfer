package com.accord.hhtransfer.ui.smartnav.credentials

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.WarningAmber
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.accord.hhtransfer.domain.model.SmartNavCredential
import com.accord.hhtransfer.presentation.common.labelRes
import com.accord.hhtransfer.presentation.smartnav.SmartNavTask
import com.accord.hhtransfer.presentation.smartnav.SmartNavUiState
import com.accord.hhtransfer.presentation.smartnav.SmartNavViewModel
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.count_phone
import com.accord.hhtransfer.resources.credentials_all_default
import com.accord.hhtransfer.resources.credentials_changed
import com.accord.hhtransfer.resources.credentials_default
import com.accord.hhtransfer.resources.credentials_device_passwords
import com.accord.hhtransfer.resources.credentials_hide
import com.accord.hhtransfer.resources.credentials_reset_defaults
import com.accord.hhtransfer.resources.credentials_show
import com.accord.hhtransfer.resources.credentials_some_default
import com.accord.hhtransfer.resources.credentials_tick_target
import com.accord.hhtransfer.resources.credentials_write
import com.accord.hhtransfer.resources.credentials_write_all
import com.accord.hhtransfer.resources.credentials_write_to_phones
import com.accord.hhtransfer.resources.overview_changed_count
import com.accord.hhtransfer.resources.smartnav_page_credentials
import com.accord.hhtransfer.ui.components.TooltipIconButton
import com.accord.hhtransfer.ui.smartnav.common.ActionFooter
import com.accord.hhtransfer.ui.smartnav.common.Card
import com.accord.hhtransfer.ui.smartnav.common.InfoCallout
import com.accord.hhtransfer.ui.smartnav.common.PageHeading
import com.accord.hhtransfer.ui.smartnav.common.Pill
import com.accord.hhtransfer.ui.smartnav.common.PrimaryButton
import com.accord.hhtransfer.ui.smartnav.common.SecondaryButton
import com.accord.hhtransfer.ui.smartnav.common.TaskBanner
import com.accord.hhtransfer.ui.smartnav.common.TextAction
import com.accord.hhtransfer.ui.smartnav.common.countOf
import com.accord.hhtransfer.ui.smartnav.navigation.color
import com.accord.hhtransfer.ui.smartnav.navigation.icon
import com.accord.hhtransfer.ui.theme.CodeTextStyle
import com.accord.hhtransfer.ui.theme.HHTheme
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** Credentials, opened from the Overview. */
@Composable
internal fun CredentialsPage(state: SmartNavUiState, viewModel: SmartNavViewModel, onBack: () -> Unit, onOpenTransfers: () -> Unit) {
    PageHeading(Icons.Outlined.Key, HHTheme.colors.credentialsTile, stringResource(Res.string.smartnav_page_credentials), null, onBack)
    TaskBanner(state, SmartNavTask.Credentials, onOpenTransfers)
    CredentialsEditor(state, viewModel)
}

/**
 * The four device passwords in a two-by-two grid on a wide window, each with the file it is written
 * to under it, and one footer that writes them all. A count up top says how many still hold the default.
 */
@Composable
internal fun CredentialsEditor(state: SmartNavUiState, viewModel: SmartNavViewModel) {
    val all = SmartNavCredential.entries
    val defaults = all.count { state.credentials[it] == it.defaultValue }
    val targets = state.targets.size
    val enabled = targets > 0 && !state.isWorking

    if (defaults > 0) {
        InfoCallout(
            if (defaults == all.size) stringResource(Res.string.credentials_all_default)
            else pluralStringResource(Res.plurals.credentials_some_default, defaults, defaults),
            tone = HHTheme.colors.warning,
            icon = Icons.Outlined.WarningAmber,
        )
    }

    Card(Modifier.fillMaxWidth(), padding = PaddingValues(0.dp)) {
        Column {
            Row(
                Modifier.fillMaxWidth().padding(start = 20.dp, end = 12.dp, top = 16.dp, bottom = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(stringResource(Res.string.credentials_device_passwords), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Pill(
                    stringResource(Res.string.overview_changed_count, all.size - defaults, all.size),
                    if (defaults == 0) HHTheme.colors.success else HHTheme.colors.neutral,
                    dot = true,
                )
                Spacer(Modifier.weight(1f))
                TextAction(stringResource(Res.string.credentials_reset_defaults), viewModel::resetCredentials, enabled = defaults < all.size)
            }

            BoxWithConstraints(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp)) {
                val perRow = if (maxWidth >= 760.dp) 2 else 1
                Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
                    all.chunked(perRow).forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                            row.forEach { credential ->
                                Box(Modifier.weight(1f)) {
                                    CredentialField(
                                        credential,
                                        value = state.credentials.getValue(credential),
                                        onValueChange = { viewModel.updateCredential(credential, it) },
                                        onWrite = { viewModel.uploadCredentials(listOf(credential)) },
                                        enabled = enabled,
                                    )
                                }
                            }
                            repeat(perRow - row.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
            }

            ActionFooter(
                stringResource(Res.string.credentials_write_all, all.size),
                // Only when it explains why the button is off; existing files are asked about at the time.
                if (targets == 0) stringResource(Res.string.credentials_tick_target) else null,
            ) {
                PrimaryButton(
                    stringResource(Res.string.credentials_write_to_phones, countOf(Res.plurals.count_phone, targets)),
                    { viewModel.uploadCredentials() },
                    enabled = enabled,
                    icon = Icons.Outlined.Edit,
                    busy = state.isWorking,
                )
            }
        }
    }
}

/**
 * One password: the field (labelled, with show/hide), its file and whether it is still the default
 * underneath, and a Write button level with the field.
 */
@Composable
private fun CredentialField(credential: SmartNavCredential, value: String, onValueChange: (String) -> Unit, onWrite: () -> Unit, enabled: Boolean) {
    var visible by remember { mutableStateOf(false) }
    val isDefault = value == credential.defaultValue
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            label = { Text(stringResource(credential.labelRes)) },
            singleLine = true,
            textStyle = CodeTextStyle,
            shape = MaterialTheme.shapes.small,
            visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = {
                TooltipIconButton(
                    if (visible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                    if (visible) stringResource(Res.string.credentials_hide, stringResource(credential.labelRes)) else stringResource(Res.string.credentials_show, stringResource(credential.labelRes)),
                    { visible = !visible },
                )
            },
            supportingText = {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        credential.fileName,
                        style = CodeTextStyle.copy(fontSize = 12.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        if (isDefault) stringResource(Res.string.credentials_default) else stringResource(Res.string.credentials_changed),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isDefault) HHTheme.colors.warning.content else HHTheme.colors.success.content,
                    )
                }
            },
            modifier = Modifier.weight(1f),
        )
        // The field's box is 56 dp tall and the button 40 dp, so 8 dp sets it level with the field.
        SecondaryButton(stringResource(Res.string.credentials_write), onWrite, enabled = enabled && value.isNotEmpty(), icon = Icons.Outlined.Edit, modifier = Modifier.padding(top = 8.dp))
    }
}
