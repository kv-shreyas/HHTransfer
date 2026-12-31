package com.accord.hhtransfer.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.FlowRowScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Android
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.SystemUpdateAlt
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.accord.hhtransfer.domain.model.AppUpdateTarget
import com.accord.hhtransfer.domain.model.RemotePath
import com.accord.hhtransfer.presentation.common.asString
import com.accord.hhtransfer.presentation.port.DisplayFormatter
import com.accord.hhtransfer.presentation.updates.HHTransferUpdateUiState
import com.accord.hhtransfer.presentation.updates.HHTransferUpdateViewModel
import com.accord.hhtransfer.presentation.updates.SelfUpdateDevice
import com.accord.hhtransfer.presentation.updates.SelfUpdateStage
import com.accord.hhtransfer.presentation.updates.SelfUpdateStatus
import com.accord.hhtransfer.presentation.updates.UpdateMethod
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.common_clear
import com.accord.hhtransfer.resources.common_done
import com.accord.hhtransfer.resources.common_failed
import com.accord.hhtransfer.resources.common_remove
import com.accord.hhtransfer.resources.count_device
import com.accord.hhtransfer.resources.device_app_check_versions
import com.accord.hhtransfer.resources.device_app_checking
import com.accord.hhtransfer.resources.device_app_choose_apk
import com.accord.hhtransfer.resources.device_app_confirm_body
import com.accord.hhtransfer.resources.device_app_confirm_title
import com.accord.hhtransfer.resources.device_app_failed_at
import com.accord.hhtransfer.resources.device_app_failed_count
import com.accord.hhtransfer.resources.device_app_file_detail
import com.accord.hhtransfer.resources.device_app_finished
import com.accord.hhtransfer.resources.device_app_in_progress_count
import com.accord.hhtransfer.resources.device_app_installing
import com.accord.hhtransfer.resources.device_app_installing_hint
import com.accord.hhtransfer.resources.device_app_no_devices
import com.accord.hhtransfer.resources.device_app_no_taps
import com.accord.hhtransfer.resources.device_app_not_found
import com.accord.hhtransfer.resources.device_app_reading_version
import com.accord.hhtransfer.resources.device_app_reconnecting
import com.accord.hhtransfer.resources.device_app_reconnecting_hint
import com.accord.hhtransfer.resources.device_app_reinstalled
import com.accord.hhtransfer.resources.device_app_restarting
import com.accord.hhtransfer.resources.device_app_same_version_hint
import com.accord.hhtransfer.resources.device_app_sending
import com.accord.hhtransfer.resources.device_app_sending_percent
import com.accord.hhtransfer.resources.device_app_sent_of_total
import com.accord.hhtransfer.resources.device_app_starting_transfer
import com.accord.hhtransfer.resources.device_app_update
import com.accord.hhtransfer.resources.device_app_update_action
import com.accord.hhtransfer.resources.device_app_update_devices
import com.accord.hhtransfer.resources.device_app_update_on_the_go
import com.accord.hhtransfer.resources.device_app_updated_count
import com.accord.hhtransfer.resources.device_app_updated_from_to
import com.accord.hhtransfer.resources.device_app_updating_devices
import com.accord.hhtransfer.resources.device_app_version
import com.accord.hhtransfer.resources.device_app_version_unread
import com.accord.hhtransfer.resources.navpage_push
import com.accord.hhtransfer.resources.st_apk_detail
import com.accord.hhtransfer.resources.st_change
import com.accord.hhtransfer.resources.st_check_apk
import com.accord.hhtransfer.resources.st_check_cleared_first
import com.accord.hhtransfer.resources.st_check_copied_to
import com.accord.hhtransfer.resources.st_clear_first
import com.accord.hhtransfer.resources.st_clear_first_hint
import com.accord.hhtransfer.resources.st_clearing
import com.accord.hhtransfer.resources.st_check_restarts
import com.accord.hhtransfer.resources.st_check_same_name
import com.accord.hhtransfer.resources.st_check_signing
import com.accord.hhtransfer.resources.st_check_tap_install
import com.accord.hhtransfer.resources.st_check_ticked
import com.accord.hhtransfer.resources.st_devices_ticked
import com.accord.hhtransfer.resources.st_method_push
import com.accord.hhtransfer.resources.st_no_apk
import com.accord.hhtransfer.resources.st_not_checked
import com.accord.hhtransfer.resources.st_otg_drop_note
import com.accord.hhtransfer.resources.st_otg_each_device
import com.accord.hhtransfer.resources.st_otg_intro
import com.accord.hhtransfer.resources.st_otg_step_apk
import com.accord.hhtransfer.resources.st_otg_step_devices
import com.accord.hhtransfer.resources.st_otg_step_push
import com.accord.hhtransfer.resources.st_otg_step_update
import com.accord.hhtransfer.resources.st_push_action
import com.accord.hhtransfer.resources.st_push_confirm_body
import com.accord.hhtransfer.resources.st_push_confirm_title
import com.accord.hhtransfer.resources.st_push_intro
import com.accord.hhtransfer.resources.st_pushed
import com.accord.hhtransfer.resources.st_pushed_hint
import com.accord.hhtransfer.resources.st_pushing_devices
import com.accord.hhtransfer.resources.td_search
import com.accord.hhtransfer.resources.td_select_all
import com.accord.hhtransfer.resources.up_check_versions
import com.accord.hhtransfer.resources.up_copied_as_files
import com.accord.hhtransfer.resources.up_push_to
import com.accord.hhtransfer.ui.smartnav.common.ConfirmDialog
import com.accord.hhtransfer.ui.smartnav.common.FormButton
import com.accord.hhtransfer.ui.smartnav.common.FormButtonStyle
import com.accord.hhtransfer.ui.smartnav.common.HeroColors
import com.accord.hhtransfer.ui.smartnav.common.Pill
import com.accord.hhtransfer.ui.smartnav.common.SegmentOption
import com.accord.hhtransfer.ui.smartnav.common.SegmentTrack
import com.accord.hhtransfer.ui.smartnav.common.TransferInProgressDialog
import com.accord.hhtransfer.ui.smartnav.common.countOf
import com.accord.hhtransfer.ui.smartnav.navigation.LinkText
import com.accord.hhtransfer.ui.smartnav.navigation.SearchBox
import com.accord.hhtransfer.ui.smartnav.navigation.TickBox
import com.accord.hhtransfer.ui.smartnav.updates.CheckChip
import com.accord.hhtransfer.ui.smartnav.updates.CheckState
import com.accord.hhtransfer.ui.smartnav.updates.PreCheck
import com.accord.hhtransfer.ui.smartnav.updates.SectionTitle
import com.accord.hhtransfer.ui.theme.HHTheme
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * Update on the Go for the HHTransfer app itself: pick its APK, tick the devices, and each
 * installs the update with no taps, restarts, and reconnects on its own.
 */
@Composable
internal fun HHTransferUpdateSection(viewModel: HHTransferUpdateViewModel, formatter: DisplayFormatter) {
    val state by viewModel.state.collectAsState()

    val pushing = state.method == UpdateMethod.Push
    state.blockedByTransfer?.let { busy ->
        TransferInProgressDialog(
            busy = busy,
            action = stringResource(if (pushing) Res.string.st_push_action else Res.string.device_app_update_action),
            onClose = viewModel::dismissBlockedByTransfer,
        )
    }

    state.confirm?.let { devices ->
        if (pushing) {
            ConfirmDialog(
                title = stringResource(Res.string.st_push_confirm_title, countOf(Res.plurals.count_device, devices.size)),
                body = stringResource(Res.string.st_push_confirm_body, state.apk?.name.orEmpty(), PUSH_PATH),
                confirmLabel = stringResource(Res.string.navpage_push),
                onResult = viewModel::confirm,
                details = listOfNotNull(state.apk?.let { stringResource(Res.string.device_app_file_detail, it.name, formatter.size(it.sizeBytes)) }) + devices.map { it.label },
            )
            return@let
        }
        ConfirmDialog(
            title = pluralStringResource(Res.plurals.device_app_confirm_title, devices.size, devices.size),
            body = stringResource(Res.string.device_app_confirm_body, state.apk?.name.orEmpty()),
            confirmLabel = stringResource(Res.string.device_app_update),
            onResult = viewModel::confirm,
            details = listOfNotNull(state.apk?.let { stringResource(Res.string.device_app_file_detail, it.name, formatter.size(it.sizeBytes)) }) + devices.map { it.label },
        )
    }

    // One card, read top to bottom: 1 the APK, 2 the devices, 3 the button, each step ticked once it's done.
    var query by remember { mutableStateOf("") }
    val shown = state.devices.filter { query.isBlank() || it.label.contains(query.trim(), ignoreCase = true) }
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        MethodChoice(state, viewModel)
        Column(Modifier.padding(horizontal = 4.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (pushing) {
                SectionTitle(stringResource(Res.string.st_method_push), stringResource(Res.string.up_copied_as_files))
                Text(stringResource(Res.string.st_push_intro, PUSH_PATH), fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                SectionTitle(stringResource(Res.string.device_app_update_on_the_go), stringResource(Res.string.device_app_no_taps))
                Text(stringResource(Res.string.st_otg_intro), fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            ClearFirstOption(state, viewModel)
        }
        Section(null) {
            // 1 · the APK
            CardPart {
                StepHeader(1, stringResource(Res.string.st_otg_step_apk), done = state.apk != null)
                ApkPicker(state, formatter, viewModel)
            }
            Hairline()
            // 2 · the devices
            DevicesHeader(state, query, { query = it }, viewModel)
            RunSummary(state)
            if (state.devices.isEmpty()) {
                Text(
                    stringResource(Res.string.device_app_no_devices),
                    fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = STEP_INDENT, end = 24.dp, bottom = 16.dp),
                )
            }
            shown.forEachIndexed { index, device ->
                Hairline()
                DeviceRow(device, state, formatter, viewModel)
            }
            Hairline()
            // 3 · update
            UpdateBar(state, viewModel)
        }
    }
}

/** Whether the device's update folder is emptied before anything is sent; fixed while a run is going. */
@Composable
private fun ClearFirstOption(state: HHTransferUpdateUiState, viewModel: HHTransferUpdateViewModel) {
    Row(
        Modifier.fillMaxWidth().padding(top = 6.dp).toggleable(
            value = state.clearFirst,
            enabled = !state.isBusy,
            role = Role.Checkbox,
            onValueChange = viewModel::setClearFirst,
        ),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TickBox(state.clearFirst)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(stringResource(Res.string.st_clear_first), fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Text(stringResource(Res.string.st_clear_first_hint, AppUpdateTarget.INBOX), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** Update on the Go or Push package, side by side; fixed while a run is going. */
@Composable
private fun MethodChoice(state: HHTransferUpdateUiState, viewModel: HHTransferUpdateViewModel) {
    SegmentTrack {
        UpdateMethod.entries.forEach { method ->
            SegmentOption(
                stringResource(if (method == UpdateMethod.Push) Res.string.st_method_push else Res.string.device_app_update_on_the_go),
                count = null,
                selected = state.method == method,
                icon = if (method == UpdateMethod.Push) Icons.Outlined.Upload else Icons.Outlined.SystemUpdateAlt,
            ) { viewModel.setMethod(method) }
        }
    }
}

/** A step's number in a dark circle (a tick once it's done) and its name, with anything else on the right. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StepHeader(number: Int, title: String, done: Boolean, modifier: Modifier = Modifier, trailing: @Composable FlowRowScope.() -> Unit = {}) {
    FlowRow(
        modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(26.dp).background(if (done) HHTheme.colors.success.container else HeroColors.Ink, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                if (done) {
                    Icon(Icons.Outlined.Check, contentDescription = stringResource(Res.string.common_done), tint = HHTheme.colors.success.content, modifier = Modifier.size(15.dp))
                } else {
                    Text("$number", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                }
            }
            Text(title, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        }
        trailing()
    }
}

/** Step 2's header: "2 of 8 ticked", Select all (or Clear), a search once there are many, and Check versions. */
@Composable
private fun DevicesHeader(state: HHTransferUpdateUiState, query: String, onQuery: (String) -> Unit, viewModel: HHTransferUpdateViewModel) {
    val connected = state.connected.size
    val ticked = state.targets.size
    StepHeader(2, stringResource(Res.string.st_otg_step_devices), done = ticked > 0, Modifier.padding(horizontal = 24.dp, vertical = 16.dp)) {
        Text(stringResource(Res.string.st_devices_ticked, ticked, connected), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (connected > 1) {
            val all = state.selected.containsAll(state.connected.map { it.id })
            LinkText(
                if (all) stringResource(Res.string.common_clear) else stringResource(Res.string.td_select_all, connected),
                enabled = !state.isBusy,
                fontSize = 13,
                onClick = if (all) viewModel::clearSelection else viewModel::selectAll,
            )
        }
        Spacer(Modifier.weight(1f))
        if (state.devices.size >= SEARCH_FROM) Box(Modifier.width(240.dp)) { SearchBox(query, stringResource(Res.string.td_search, state.devices.size), onQuery) }
        FormButton(
            stringResource(Res.string.device_app_check_versions),
            viewModel::checkVersions,
            icon = Icons.Outlined.Refresh,
            enabled = connected > 0 && !state.isBusy,
            height = 38.dp,
        )
    }
}

/**
 * Step 3, on a pale band: what is already met (and what each device checks for itself), the four
 * steps each device goes through, and the button that starts it on the ticked devices.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun UpdateBar(state: HHTransferUpdateUiState, viewModel: HHTransferUpdateViewModel) {
    val targets = state.targets
    val pushing = state.method == UpdateMethod.Push
    val ready = listOf(
        PreCheck(stringResource(Res.string.st_check_apk), if (state.apk != null) CheckState.Met else CheckState.NotMet),
        PreCheck(stringResource(Res.string.st_check_ticked), if (targets.isNotEmpty()) CheckState.Met else CheckState.NotMet),
    )
    val cleared = if (state.clearFirst) listOf(PreCheck(stringResource(Res.string.st_check_cleared_first), CheckState.OnDevice)) else emptyList()
    val checks = ready + cleared + if (pushing) {
        listOf(
            PreCheck(stringResource(Res.string.st_check_copied_to, PUSH_PATH), CheckState.OnDevice),
            PreCheck(stringResource(Res.string.st_check_same_name), CheckState.OnDevice),
            PreCheck(stringResource(Res.string.st_check_tap_install), CheckState.OnDevice),
        )
    } else {
        listOf(
            PreCheck(
                stringResource(Res.string.up_check_versions),
                if (targets.isNotEmpty() && targets.all { state.versions[it.id] != null }) CheckState.Met else CheckState.OnDevice,
            ),
            PreCheck(stringResource(Res.string.st_check_signing), CheckState.OnDevice),
            PreCheck(stringResource(Res.string.st_check_restarts), CheckState.OnDevice),
        )
    }
    val stages = SelfUpdateStage.entries.map { stringResource(it.label) }.joinToString("  →  ")
    Column(
        Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainerLow).padding(horizontal = 24.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        StepHeader(3, stringResource(if (pushing) Res.string.st_otg_step_push else Res.string.st_otg_step_update), done = false)
        Row(
            Modifier.padding(start = STEP_INDENT - 24.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    checks.forEach { CheckChip(it) }
                }
                if (!pushing) Text(stringResource(Res.string.st_otg_each_device, stages), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            FormButton(
                when {
                    pushing -> stringResource(Res.string.up_push_to, countOf(Res.plurals.count_device, targets.size))
                    targets.isEmpty() -> stringResource(Res.string.device_app_update)
                    else -> pluralStringResource(Res.plurals.device_app_update_devices, targets.size, targets.size)
                },
                viewModel::askUpdate,
                icon = if (pushing) Icons.Outlined.Upload else Icons.Outlined.SystemUpdateAlt,
                enabled = state.apk != null && targets.isNotEmpty() && !state.isBusy,
                busy = state.isBusy,
                style = FormButtonStyle.Dark,
                height = 44.dp,
            )
        }
    }
}

/** Where a step's content starts, under its title rather than its number. */
private val STEP_INDENT = 62.dp

/** A search box shows once there are this many devices, as in the target-device lists. */
private const val SEARCH_FROM = 6

/** Step 1: the APK that would go on the devices (its name, size and the rule it must meet), or a prompt to choose one. */
@Composable
private fun ApkPicker(state: HHTransferUpdateUiState, formatter: DisplayFormatter, viewModel: HHTransferUpdateViewModel) {
    val colors = MaterialTheme.colorScheme
    val apk = state.apk
    Column(Modifier.padding(start = STEP_INDENT - 24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            Modifier.fillMaxWidth()
                .background(colors.surfaceContainerLow, RoundedCornerShape(14.dp))
                .border(1.dp, if (apk == null) HHTheme.colors.warning.content.copy(alpha = 0.4f) else colors.outlineVariant, RoundedCornerShape(14.dp))
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(44.dp).background(HeroColors.Ink, RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
                Icon(Icons.Outlined.Android, contentDescription = null, tint = HeroColors.Mint, modifier = Modifier.size(22.dp))
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    apk?.name ?: stringResource(Res.string.st_no_apk),
                    fontSize = 15.sp, fontWeight = FontWeight.SemiBold, fontFamily = if (apk != null) FontFamily.Monospace else FontFamily.Default,
                    color = if (apk == null) HHTheme.colors.warning.content else colors.onSurface,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                Text(
                    if (apk != null) stringResource(Res.string.st_apk_detail, formatter.size(apk.sizeBytes)) else stringResource(Res.string.st_otg_drop_note),
                    fontSize = 12.sp, color = colors.onSurfaceVariant,
                )
            }
            if (apk != null && !state.isBusy) LinkText(stringResource(Res.string.common_remove), fontSize = 13, onClick = viewModel::clearApk)
            FormButton(
                if (apk == null) stringResource(Res.string.device_app_choose_apk) else stringResource(Res.string.st_change),
                viewModel::chooseApk,
                icon = Icons.Outlined.FolderOpen,
                enabled = !state.isBusy,
                style = if (apk == null) FormButtonStyle.Dark else FormButtonStyle.Outline,
                height = 38.dp,
            )
        }
        state.pickError?.let { Text(it.asString(), fontSize = 12.sp, color = HHTheme.colors.danger.content) }
    }
}

/** How the whole run is going, once one has started. */
@Composable
private fun RunSummary(state: HHTransferUpdateUiState) {
    val statuses = state.devices.map { state.statusOf(it.id) }.filter { it.stage != null || it is SelfUpdateStatus.Updated || it is SelfUpdateStatus.Pushed }
    if (statuses.isEmpty()) return
    val pushRun = state.runMethod == UpdateMethod.Push
    val updated = statuses.count { it is SelfUpdateStatus.Updated || it is SelfUpdateStatus.Pushed }
    val failed = statuses.count { it is SelfUpdateStatus.Failed }
    val running = statuses.size - updated - failed
    val overall = statuses.sumOf { it.fraction().toDouble() }.toFloat() / statuses.size
    Column(
        Modifier.fillMaxWidth().padding(start = STEP_INDENT, end = 24.dp, bottom = 14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                if (running > 0) {
                    pluralStringResource(if (pushRun) Res.plurals.st_pushing_devices else Res.plurals.device_app_updating_devices, statuses.size, statuses.size)
                } else {
                    stringResource(Res.string.device_app_finished)
                },
                style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f),
            )
            Text(
                listOfNotNull(stringResource(Res.string.device_app_updated_count, updated).takeIf { updated > 0 }, stringResource(Res.string.device_app_in_progress_count, running).takeIf { running > 0 }, stringResource(Res.string.device_app_failed_count, failed).takeIf { failed > 0 }).joinToString(" · "),
                style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        LinearProgressIndicator(
            progress = { overall },
            modifier = Modifier.fillMaxWidth().height(6.dp),
            color = if (running == 0 && failed > 0) HHTheme.colors.danger.content else MaterialTheme.colorScheme.primary,
            drawStopIndicator = {},
        )
    }
}

/** A rough share of one device's update done; sending is the part the desktop can measure. */
private fun SelfUpdateStatus.fraction(): Float = when (this) {
    SelfUpdateStatus.Checking -> 0.05f
    is SelfUpdateStatus.Sending -> 0.05f + 0.6f * (fraction ?: 0f)
    SelfUpdateStatus.Installing -> 0.7f
    SelfUpdateStatus.Reconnecting -> 0.85f
    is SelfUpdateStatus.Updated, is SelfUpdateStatus.Pushed, is SelfUpdateStatus.Failed -> 1f
    else -> 0f
}

@Composable
private fun DeviceRow(device: SelfUpdateDevice, state: HHTransferUpdateUiState, formatter: DisplayFormatter, viewModel: HHTransferUpdateViewModel) {
    val status = state.statusOf(device.id)
    val version = state.versions[device.id]
    Column(Modifier.padding(start = STEP_INDENT, end = 24.dp, top = 12.dp, bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            Modifier.fillMaxWidth().toggleable(
                value = device.id in state.selected,
                enabled = device.connected && !state.isBusy,
                role = Role.Checkbox,
                onValueChange = { viewModel.toggle(device.id) },
            ),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TickBox(device.id in state.selected && device.connected)
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.PhoneAndroid, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(18.dp))
                Text(device.label, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Text(
                when {
                    !device.connected && status.isBusy -> stringResource(Res.string.device_app_restarting)
                    version == null -> stringResource(Res.string.device_app_version_unread)
                    !version.installed -> stringResource(Res.string.device_app_not_found)
                    else -> stringResource(Res.string.device_app_version, version.versionName.ifEmpty { "?" }, version.versionCode)
                },
                fontSize = 13.sp, fontFamily = FontFamily.Monospace, color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.width(220.dp),
            )
            Box(Modifier.width(170.dp), contentAlignment = Alignment.CenterEnd) {
                if (status == SelfUpdateStatus.Idle && version == null) Pill(stringResource(Res.string.st_not_checked), HHTheme.colors.neutral, dot = true) else StatusPill(status)
            }
        }
        if (status is SelfUpdateStatus.Pushed) {
            Hint(stringResource(Res.string.st_pushed_hint, status.path), Modifier.padding(start = 38.dp))
        } else if (status.stage != null || status is SelfUpdateStatus.Updated) {
            Column(Modifier.padding(start = 38.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                // A push is only the sending; an update on the go has all four steps.
                if (state.runMethod == UpdateMethod.OnTheGo) StepTracker(status)
                when (status) {
                    is SelfUpdateStatus.Sending -> {
                        val f = status.fraction
                        if (f != null) LinearProgressIndicator(progress = { f }, modifier = Modifier.fillMaxWidth().height(4.dp), drawStopIndicator = {})
                        else LinearProgressIndicator(Modifier.fillMaxWidth().height(4.dp))
                        Hint(if (status.totalBytes > 0) stringResource(Res.string.device_app_sent_of_total, formatter.size(status.sentBytes), formatter.size(status.totalBytes)) else stringResource(Res.string.device_app_starting_transfer))
                    }
                    SelfUpdateStatus.Installing -> {
                        LinearProgressIndicator(Modifier.fillMaxWidth().height(4.dp))
                        Hint(stringResource(Res.string.device_app_installing_hint))
                    }
                    SelfUpdateStatus.Reconnecting -> {
                        LinearProgressIndicator(Modifier.fillMaxWidth().height(4.dp))
                        Hint(stringResource(Res.string.device_app_reconnecting_hint))
                    }
                    is SelfUpdateStatus.Updated -> if (!status.changed) Hint(stringResource(Res.string.device_app_same_version_hint))
                    is SelfUpdateStatus.Failed -> Text(status.reason.asString(), style = MaterialTheme.typography.bodySmall, color = HHTheme.colors.danger.content)
                    else -> Unit
                }
            }
        } else if (status is SelfUpdateStatus.Failed) {
            Text(status.reason.asString(), style = MaterialTheme.typography.bodySmall, color = HHTheme.colors.danger.content, modifier = Modifier.padding(start = 38.dp))
        }
    }
}

@Composable
private fun StatusPill(status: SelfUpdateStatus) {
    when (status) {
        SelfUpdateStatus.Idle -> Unit
        SelfUpdateStatus.ReadingVersion -> Pill(stringResource(Res.string.device_app_reading_version), HHTheme.colors.neutral, dot = true)
        SelfUpdateStatus.Checking -> Pill(stringResource(Res.string.device_app_checking), HHTheme.colors.neutral, dot = true)
        SelfUpdateStatus.Clearing -> Pill(stringResource(Res.string.st_clearing), HHTheme.colors.neutral, dot = true)
        is SelfUpdateStatus.Sending -> Pill(status.fraction?.let { stringResource(Res.string.device_app_sending_percent, (it * 100).toInt()) } ?: stringResource(Res.string.device_app_sending), HHTheme.colors.info, dot = true)
        SelfUpdateStatus.Installing -> Pill(stringResource(Res.string.device_app_installing), HHTheme.colors.info, dot = true)
        SelfUpdateStatus.Reconnecting -> Pill(stringResource(Res.string.device_app_reconnecting), HHTheme.colors.warning, dot = true)
        is SelfUpdateStatus.Updated -> Pill(
            if (status.changed) stringResource(Res.string.device_app_updated_from_to, status.from.ifEmpty { "?" }, status.to) else stringResource(Res.string.device_app_reinstalled, status.to),
            HHTheme.colors.success, icon = Icons.Outlined.CheckCircle,
        )
        is SelfUpdateStatus.Pushed -> Pill(stringResource(Res.string.st_pushed), HHTheme.colors.success, icon = Icons.Outlined.CheckCircle)
        is SelfUpdateStatus.Failed -> Pill(status.at?.let { stringResource(Res.string.device_app_failed_at, stringResource(it.label).lowercase()) } ?: stringResource(Res.string.common_failed), HHTheme.colors.danger)
    }
}

@Composable
private fun Hint(text: String, modifier: Modifier = Modifier) =
    Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = modifier)

/** Check → Send → Install → Reconnect, with the device's current step marked. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StepTracker(status: SelfUpdateStatus) {
    val current = if (status is SelfUpdateStatus.Updated) SelfUpdateStage.entries.size else status.stage?.ordinal ?: 0
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp), itemVerticalAlignment = Alignment.CenterVertically) {
        SelfUpdateStage.entries.forEachIndexed { index, stage ->
            if (index > 0) {
                Box(
                    Modifier.width(20.dp).height(2.dp)
                        .background(if (index <= current) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(1.dp)),
                )
            }
            val done = index < current
            val failed = index == current && status is SelfUpdateStatus.Failed
            val active = index == current && !failed && status !is SelfUpdateStatus.Updated
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                val mark = Modifier.size(18.dp)
                when {
                    done -> Box(mark.background(HHTheme.colors.success.container, CircleShape), contentAlignment = Alignment.Center) {
                        Icon(Icons.Outlined.Check, contentDescription = stringResource(Res.string.common_done), tint = HHTheme.colors.success.content, modifier = Modifier.size(12.dp))
                    }
                    failed -> Box(mark.background(HHTheme.colors.danger.container, CircleShape), contentAlignment = Alignment.Center) {
                        Icon(Icons.Outlined.Close, contentDescription = stringResource(Res.string.common_failed), tint = HHTheme.colors.danger.content, modifier = Modifier.size(12.dp))
                    }
                    active -> CircularProgressIndicator(mark.padding(2.dp), strokeWidth = 2.dp)
                    else -> Box(mark.border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape), contentAlignment = Alignment.Center) {
                        Text("${index + 1}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Text(
                    stringResource(stage.label),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                    color = when {
                        failed -> HHTheme.colors.danger.content
                        done || active -> MaterialTheme.colorScheme.onSurface
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
        }
    }
}

/** Where Push package leaves the APK on a device. */
private val PUSH_PATH = RemotePath.join(AppUpdateTarget.INBOX, AppUpdateTarget.HHTRANSFER_APK_NAME)
