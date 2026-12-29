package com.accord.hhtransfer.ui.smartnav.credentials

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.accord.hhtransfer.domain.model.CredentialProblem
import com.accord.hhtransfer.domain.model.CredentialRules
import com.accord.hhtransfer.domain.model.CredentialsOnDevice
import com.accord.hhtransfer.domain.model.SmartNavCredential
import com.accord.hhtransfer.domain.model.UsbDevice
import com.accord.hhtransfer.presentation.common.asString
import com.accord.hhtransfer.presentation.common.labelRes
import com.accord.hhtransfer.presentation.credentials.DeviceCredentialsState
import com.accord.hhtransfer.presentation.credentials.DeviceCredentialsUiState
import com.accord.hhtransfer.presentation.credentials.DeviceCredentialsViewModel
import com.accord.hhtransfer.presentation.port.DisplayFormatter
import com.accord.hhtransfer.presentation.smartnav.SmartNavTask
import com.accord.hhtransfer.presentation.smartnav.SmartNavUiState
import com.accord.hhtransfer.presentation.smartnav.SmartNavViewModel
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.common_clear
import com.accord.hhtransfer.resources.count_changed_password
import com.accord.hhtransfer.resources.count_device
import com.accord.hhtransfer.resources.cr_all_default
import com.accord.hhtransfer.resources.cr_badge_default
import com.accord.hhtransfer.resources.cr_badge_unwritten
import com.accord.hhtransfer.resources.cr_badge_written
import com.accord.hhtransfer.resources.cr_change_before
import com.accord.hhtransfer.resources.cr_check_again
import com.accord.hhtransfer.resources.cr_check_failed
import com.accord.hhtransfer.resources.cr_checking
import com.accord.hhtransfer.resources.cr_fix_title
import com.accord.hhtransfer.resources.cr_hint_default
import com.accord.hhtransfer.resources.cr_hint_empty
import com.accord.hhtransfer.resources.cr_hint_unwritten
import com.accord.hhtransfer.resources.cr_hint_written
import com.accord.hhtransfer.resources.cr_last_at
import com.accord.hhtransfer.resources.cr_last_never
import com.accord.hhtransfer.resources.cr_length
import com.accord.hhtransfer.resources.cr_no_devices
import com.accord.hhtransfer.resources.cr_no_match
import com.accord.hhtransfer.resources.cr_not_checked
import com.accord.hhtransfer.resources.cr_note_all
import com.accord.hhtransfer.resources.cr_note_changed
import com.accord.hhtransfer.resources.cr_nothing_changed
import com.accord.hhtransfer.resources.cr_problem_characters
import com.accord.hhtransfer.resources.cr_problem_long
import com.accord.hhtransfer.resources.cr_problem_short
import com.accord.hhtransfer.resources.cr_reset_all
import com.accord.hhtransfer.resources.cr_reset_one
import com.accord.hhtransfer.resources.cr_rule
import com.accord.hhtransfer.resources.cr_search
import com.accord.hhtransfer.resources.cr_select_all
import com.accord.hhtransfer.resources.cr_some_default
import com.accord.hhtransfer.resources.cr_state_defaults
import com.accord.hhtransfer.resources.cr_state_differs
import com.accord.hhtransfer.resources.cr_state_not_set
import com.accord.hhtransfer.resources.cr_state_unknown
import com.accord.hhtransfer.resources.cr_state_up_to_date
import com.accord.hhtransfer.resources.cr_subtitle
import com.accord.hhtransfer.resources.cr_summary
import com.accord.hhtransfer.resources.cr_target_devices
import com.accord.hhtransfer.resources.cr_tick_device
import com.accord.hhtransfer.resources.cr_undo_edit
import com.accord.hhtransfer.resources.cr_write_all
import com.accord.hhtransfer.resources.cr_write_all_instead
import com.accord.hhtransfer.resources.cr_write_changed_title
import com.accord.hhtransfer.resources.cr_write_one
import com.accord.hhtransfer.resources.cr_write_to
import com.accord.hhtransfer.resources.credentials_device_passwords
import com.accord.hhtransfer.resources.credentials_hide
import com.accord.hhtransfer.resources.credentials_show
import com.accord.hhtransfer.ui.components.ErrorBanner
import com.accord.hhtransfer.ui.components.TooltipIconButton
import com.accord.hhtransfer.ui.smartnav.Message
import com.accord.hhtransfer.ui.smartnav.common.BandSummary
import com.accord.hhtransfer.ui.smartnav.common.FormButton
import com.accord.hhtransfer.ui.smartnav.common.FormButtonStyle
import com.accord.hhtransfer.ui.smartnav.common.HeroColors
import com.accord.hhtransfer.ui.smartnav.common.ListCaption
import com.accord.hhtransfer.ui.smartnav.common.Pill
import com.accord.hhtransfer.ui.smartnav.common.TaskBanner
import com.accord.hhtransfer.ui.smartnav.common.countOf
import com.accord.hhtransfer.ui.smartnav.navigation.LinkText
import com.accord.hhtransfer.ui.smartnav.navigation.SearchBox
import com.accord.hhtransfer.ui.smartnav.navigation.TickBox
import com.accord.hhtransfer.ui.theme.CodeTextStyle
import com.accord.hhtransfer.ui.theme.HHTheme
import com.accord.hhtransfer.ui.theme.Tone
import com.accord.hhtransfer.ui.theme.brandHeadingFont
import org.jetbrains.compose.resources.stringResource

/** From this many devices, the list gets a search box. */
private const val SEARCH_FROM = 6

/** The symbols SmartNav allows, spaced out to read: "! @ # $ % ^ * _". */
private val SYMBOLS_SHOWN = CredentialRules.SYMBOLS.toList().joinToString(" ")

/** "1 of 4 changed" in the dark band: how many passwords are no longer the SmartNav default. */
@Composable
internal fun CredentialsSummary(state: SmartNavUiState) {
    val all = SmartNavCredential.entries
    val changed = all.count { state.credentials[it] != it.defaultValue }
    BandSummary(stringResource(Res.string.cr_summary, changed, all.size), changed.toString())
}

/**
 * Credentials: the four device passwords as cards on the left (each one's file, whether it is still
 * the default or edited here and not written yet), and on the right the devices to write them to,
 * each with what it holds, and the write buttons.
 */
@Composable
internal fun CredentialsPage(
    state: SmartNavUiState,
    viewModel: SmartNavViewModel,
    devices: DeviceCredentialsUiState,
    deviceCredentials: DeviceCredentialsViewModel,
    formatter: DisplayFormatter,
    onOpenTransfers: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // Closing the page drops what was typed and not written; the fields start afresh next time.
    DisposableEffect(viewModel) { onDispose { viewModel.discardCredentialEdits() } }

    // Each device is read once while the page is open, and again once passwords have been written to it.
    val connected = state.devices.map { it.id }
    LaunchedEffect(connected) { deviceCredentials.checkUnread(connected) }
    var seenWrites by remember { mutableStateOf(state.credentialWrites) }
    LaunchedEffect(state.credentialWrites) {
        state.credentialWrites.filter { (id, at) -> seenWrites[id] != at }.keys.forEach(deviceCredentials::check)
        seenWrites = state.credentialWrites
    }

    BoxWithConstraints(modifier.fillMaxWidth()) {
        val roomy = maxWidth >= 1100.dp
        Row(Modifier.fillMaxSize()) {
            PasswordsColumn(state, viewModel, onOpenTransfers, Modifier.weight(1f).fillMaxHeight())
            VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            DevicesColumn(state, viewModel, devices, deviceCredentials, formatter, Modifier.width(if (roomy) 400.dp else 340.dp).fillMaxHeight())
        }
    }
}

// ---- Passwords

@Composable
private fun PasswordsColumn(state: SmartNavUiState, viewModel: SmartNavViewModel, onOpenTransfers: () -> Unit, modifier: Modifier) {
    val all = SmartNavCredential.entries
    val defaults = all.count { state.credentials[it] == it.defaultValue }
    Column(
        modifier.background(MaterialTheme.colorScheme.surfaceContainerLow).verticalScroll(rememberScrollState()).padding(horizontal = 40.dp, vertical = 28.dp),
        verticalArrangement = Arrangement.spacedBy(22.dp),
    ) {
        state.error?.let { ErrorBanner(it.asString(), onDismiss = viewModel::dismissMessage) }
        state.message?.let { Message(it.asString(), viewModel::dismissMessage) }
        TaskBanner(state, SmartNavTask.Credentials, onOpenTransfers)

        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(stringResource(Res.string.credentials_device_passwords), fontFamily = brandHeadingFont(), fontSize = 28.sp, fontWeight = FontWeight.SemiBold)
                Text(stringResource(Res.string.cr_subtitle), fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    stringResource(Res.string.cr_rule, CredentialRules.MIN_LENGTH, CredentialRules.MAX_LENGTH, SYMBOLS_SHOWN),
                    style = CodeTextStyle.copy(fontSize = 12.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            FormButton(stringResource(Res.string.cr_reset_all), viewModel::resetCredentials, enabled = defaults < all.size && !state.isWorking, height = 40.dp)
        }

        if (defaults > 0) DefaultsWarning(defaults, all.size)

        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val perRow = if (maxWidth >= 640.dp) 2 else 1
            Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
                all.chunked(perRow).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                        row.forEach { credential ->
                            PasswordCard(
                                credential,
                                value = state.credentials.getValue(credential),
                                written = state.writtenCredentials.getValue(credential),
                                problem = state.credentialProblems[credential],
                                onChange = { viewModel.updateCredential(credential, it) },
                                onReset = { viewModel.resetCredential(credential) },
                                onUndo = { viewModel.updateCredential(credential, state.writtenCredentials.getValue(credential)) },
                                // Just this one password, to the ticked devices.
                                onWrite = { viewModel.uploadCredentials(listOf(credential)) },
                                canWrite = state.targets.isNotEmpty() && !state.isWorking && credential !in state.credentialProblems,
                                busy = state.isWorking,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        repeat(perRow - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
    }
}

/** "3 of 4 passwords are still the SmartNav defaults. Change them before the devices go out." */
@Composable
private fun DefaultsWarning(defaults: Int, total: Int) {
    val tone = HHTheme.colors.warning
    val lead = if (defaults == total) stringResource(Res.string.cr_all_default, total) else stringResource(Res.string.cr_some_default, defaults, total)
    val rest = stringResource(Res.string.cr_change_before)
    Row(
        Modifier.fillMaxWidth().background(tone.container, RoundedCornerShape(14.dp)).padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Outlined.WarningAmber, contentDescription = null, tint = tone.content, modifier = Modifier.size(18.dp))
        Text(
            buildAnnotatedString {
                withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) { append(lead) }
                append(" ")
                append(rest)
            },
            fontSize = 14.sp,
            color = tone.content,
        )
    }
}

/**
 * One password: its name and file, whether it is the default, edited here and not written yet, or
 * written; the field with show and hide; under it what that means, with Reset to default; and a
 * button that writes this one password alone to the ticked devices. A card edited and not written
 * yet is outlined in the accent.
 */
@Composable
private fun PasswordCard(
    credential: SmartNavCredential,
    value: String,
    written: String,
    problem: CredentialProblem?,
    onChange: (String) -> Unit,
    onReset: () -> Unit,
    onUndo: () -> Unit,
    onWrite: () -> Unit,
    canWrite: Boolean,
    busy: Boolean,
    modifier: Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val isDefault = value == credential.defaultValue
    val unwritten = value != written
    val name = stringResource(credential.labelRes)
    val shape = RoundedCornerShape(18.dp)
    val danger = HHTheme.colors.danger.content
    val outline = when {
        problem != null -> danger
        unwritten -> colors.primary
        else -> colors.outlineVariant
    }
    Column(
        modifier.background(colors.surfaceContainerLowest, shape)
            .border(if (problem != null || unwritten) 2.dp else 1.dp, outline, shape)
            .padding(horizontal = 22.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
            Box(Modifier.size(40.dp).background(colors.surfaceContainer, RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
                Icon(Icons.Outlined.Lock, contentDescription = null, tint = colors.onSurface, modifier = Modifier.size(18.dp))
            }
            Column(Modifier.weight(1f).padding(start = 2.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(name, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(credential.fileName, style = CodeTextStyle.copy(fontSize = 12.sp), color = colors.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            when {
                unwritten -> Pill(stringResource(Res.string.cr_badge_unwritten), Tone(HeroColors.Ink, Color.White), dot = true)
                isDefault -> Pill(stringResource(Res.string.cr_badge_default), HHTheme.colors.warning, dot = true)
                else -> Pill(stringResource(Res.string.cr_badge_written), HHTheme.colors.success, dot = true)
            }
        }
        PasswordField(name, value, problem != null, onChange)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                when (problem) {
                    CredentialProblem.Empty -> stringResource(Res.string.cr_hint_empty)
                    CredentialProblem.TooShort -> stringResource(Res.string.cr_problem_short, CredentialRules.MIN_LENGTH, value.length)
                    CredentialProblem.TooLong -> stringResource(Res.string.cr_problem_long, CredentialRules.MAX_LENGTH)
                    CredentialProblem.NotAllowedCharacters -> stringResource(Res.string.cr_problem_characters, SYMBOLS_SHOWN)
                    null -> stringResource(
                        when {
                            unwritten -> Res.string.cr_hint_unwritten
                            isDefault -> Res.string.cr_hint_default
                            else -> Res.string.cr_hint_written
                        },
                    )
                },
                fontSize = 12.sp,
                fontWeight = if (problem != null) FontWeight.Medium else FontWeight.Normal,
                color = if (problem != null) danger else colors.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            // Undo goes back to what was last written, when that is not simply the default.
            if (unwritten && written != credential.defaultValue) LinkText(stringResource(Res.string.cr_undo_edit), onClick = onUndo)
            if (!isDefault) LinkText(stringResource(Res.string.cr_reset_one), onClick = onReset)
        }
        FormButton(
            stringResource(Res.string.cr_write_one),
            onWrite,
            Modifier.fillMaxWidth(),
            icon = Icons.Outlined.Upload,
            enabled = canWrite,
            busy = busy,
            style = if (unwritten) FormButtonStyle.Primary else FormButtonStyle.Outline,
            height = 36.dp,
        )
    }
}

/**
 * The password, hidden (spaced dots) until shown, in a 44 dp box with how many of the 15 characters
 * it uses and the show/hide button inside. Outlined in red while SmartNav would not accept it.
 */
@Composable
private fun PasswordField(name: String, value: String, invalid: Boolean, onChange: (String) -> Unit) {
    val colors = MaterialTheme.colorScheme
    var visible by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(12.dp)
    Row(
        Modifier.fillMaxWidth().height(44.dp).background(colors.surfaceContainerLowest, shape)
            .border(1.dp, if (invalid) HHTheme.colors.danger.content else colors.surfaceContainerHighest, shape)
            .padding(start = 14.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicTextField(
            value = value,
            onValueChange = onChange,
            singleLine = true,
            textStyle = CodeTextStyle.copy(fontSize = 15.sp, color = colors.onSurface, letterSpacing = if (visible) 0.sp else 0.15.em),
            visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
            cursorBrush = SolidColor(colors.primary),
            modifier = Modifier.weight(1f).semantics { contentDescription = name },
        )
        Text(
            stringResource(Res.string.cr_length, value.length, CredentialRules.MAX_LENGTH),
            fontSize = 11.sp,
            color = if (invalid) HHTheme.colors.danger.content else colors.onSurfaceVariant,
            modifier = Modifier.padding(start = 8.dp),
        )
        TooltipIconButton(
            if (visible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
            stringResource(if (visible) Res.string.credentials_hide else Res.string.credentials_show, name),
            { visible = !visible },
        )
    }
}

// ---- Devices

@Composable
private fun DevicesColumn(
    state: SmartNavUiState,
    viewModel: SmartNavViewModel,
    devices: DeviceCredentialsUiState,
    deviceCredentials: DeviceCredentialsViewModel,
    formatter: DisplayFormatter,
    modifier: Modifier,
) {
    val colors = MaterialTheme.colorScheme
    var query by remember { mutableStateOf("") }
    val all = state.devices
    val shown = all.filter { query.isBlank() || it.label.contains(query.trim(), ignoreCase = true) }
    val allTicked = all.isNotEmpty() && all.all { it.id in state.targetDeviceIds }
    Column(modifier.background(colors.surfaceContainerLowest)) {
        Row(Modifier.fillMaxWidth().padding(start = 22.dp, end = 22.dp, top = 20.dp, bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            ListCaption(stringResource(Res.string.cr_target_devices), Modifier.weight(1f))
            if (all.isNotEmpty()) {
                LinkText(stringResource(Res.string.cr_check_again), enabled = all.none { devices.devices[it.id] == DeviceCredentialsState.Checking }) {
                    all.forEach { deviceCredentials.check(it.id) }
                }
                if (allTicked) LinkText(stringResource(Res.string.common_clear), onClick = viewModel::clearTargets)
                else LinkText(stringResource(Res.string.cr_select_all, all.size), onClick = viewModel::selectAllTargets)
            }
        }
        if (all.size >= SEARCH_FROM) {
            Box(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 10.dp)) { SearchBox(query, stringResource(Res.string.cr_search, all.size)) { query = it } }
        }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            when {
                all.isEmpty() -> EmptyNote(stringResource(Res.string.cr_no_devices))
                shown.isEmpty() -> EmptyNote(stringResource(Res.string.cr_no_match, query.trim()))
            }
            LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(horizontal = 10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                items(shown, key = { it.id }) { device ->
                    DeviceRow(device, device.id in state.targetDeviceIds, devices.devices[device.id], state, formatter) { viewModel.toggleTarget(device.id) }
                }
            }
        }
        WriteFooter(state, viewModel)
    }
}

@Composable
private fun EmptyNote(text: String) {
    Text(text, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 22.dp, vertical = 16.dp))
}

/** A device to write to: its tick, its name, when it was last written, and what it holds now. */
@Composable
private fun DeviceRow(device: UsbDevice, ticked: Boolean, read: DeviceCredentialsState?, state: SmartNavUiState, formatter: DisplayFormatter, onToggle: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val writtenAt = state.credentialWrites[device.id]
    val detail = when {
        read == DeviceCredentialsState.Checking -> stringResource(Res.string.cr_checking)
        read is DeviceCredentialsState.Failed -> stringResource(Res.string.cr_check_failed, read.reason.asString())
        writtenAt != null -> stringResource(Res.string.cr_last_at, formatter.date(writtenAt))
        read is DeviceCredentialsState.Read -> stringResource(Res.string.cr_last_never)
        else -> stringResource(Res.string.cr_not_checked)
    }
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable(role = Role.Checkbox, onClick = onToggle).padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TickBox(ticked)
        Icon(Icons.Outlined.PhoneAndroid, contentDescription = null, tint = colors.onSurface, modifier = Modifier.size(18.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(device.label, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(detail, fontSize = 12.sp, color = colors.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        if (read is DeviceCredentialsState.Read) {
            val comparison = read.credentials.compareWith(state.writtenCredentials)
            when (comparison.status) {
                CredentialsOnDevice.NotSet -> Pill(stringResource(Res.string.cr_state_not_set, comparison.count), HHTheme.colors.danger, dot = true)
                CredentialsOnDevice.Defaults -> Pill(stringResource(Res.string.cr_state_defaults), HHTheme.colors.warning, dot = true)
                CredentialsOnDevice.UpToDate -> Pill(stringResource(Res.string.cr_state_up_to_date), HHTheme.colors.success, dot = true)
                CredentialsOnDevice.Differs -> Pill(stringResource(Res.string.cr_state_differs, comparison.count), Tone(HeroColors.Ink, Color.White), dot = true)
            }
        } else {
            Pill(stringResource(Res.string.cr_state_unknown), HHTheme.colors.neutral, dot = true)
        }
    }
}

/**
 * What a write will do and the buttons: write the passwords edited since the last write (or, when
 * none were, all four) to the ticked devices, or all four instead.
 */
@Composable
private fun WriteFooter(state: SmartNavUiState, viewModel: SmartNavViewModel) {
    val colors = MaterialTheme.colorScheme
    val line = colors.outlineVariant
    val total = SmartNavCredential.entries.size
    val targets = state.targets.size
    val changed = state.unwrittenCredentials
    val devicesText = countOf(Res.plurals.count_device, targets)
    val ready = targets > 0 && !state.isWorking
    // A write that includes a password SmartNav would refuse waits until it is fixed.
    val changedValid = changed.none { it in state.credentialProblems }
    val allValid = state.credentialProblems.isEmpty()
    val blocked = if (changed.isNotEmpty()) !changedValid else !allValid
    Column(
        Modifier.fillMaxWidth().background(colors.surfaceContainerLow)
            .drawBehind { drawLine(line, Offset(0f, 0.5f), Offset(size.width, 0.5f), 1.dp.toPx()) }
            .padding(horizontal = 22.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                when {
                    targets == 0 -> stringResource(Res.string.cr_tick_device)
                    blocked -> stringResource(Res.string.cr_fix_title)
                    changed.isEmpty() -> stringResource(Res.string.cr_nothing_changed)
                    else -> stringResource(Res.string.cr_write_changed_title, countOf(Res.plurals.count_changed_password, changed.size), devicesText)
                },
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (blocked && targets > 0) HHTheme.colors.danger.content else colors.onSurface,
            )
            Text(
                if (changed.isNotEmpty()) stringResource(Res.string.cr_note_changed) else stringResource(Res.string.cr_note_all, total),
                fontSize = 12.sp,
                color = colors.onSurfaceVariant,
            )
        }
        if (changed.isNotEmpty()) {
            FormButton(
                stringResource(Res.string.cr_write_to, devicesText),
                viewModel::uploadChangedCredentials,
                Modifier.fillMaxWidth(),
                icon = Icons.Outlined.Upload,
                enabled = ready && changedValid,
                busy = state.isWorking,
                style = FormButtonStyle.Dark,
                height = 48.dp,
            )
            if (changed.size < total) {
                FormButton(stringResource(Res.string.cr_write_all_instead, total), { viewModel.uploadCredentials() }, Modifier.fillMaxWidth(), enabled = ready && allValid, height = 40.dp)
            }
        } else {
            FormButton(
                stringResource(Res.string.cr_write_all, total),
                { viewModel.uploadCredentials() },
                Modifier.fillMaxWidth(),
                icon = Icons.Outlined.Upload,
                enabled = ready && allValid,
                busy = state.isWorking,
                style = FormButtonStyle.Dark,
                height = 48.dp,
            )
        }
    }
}
