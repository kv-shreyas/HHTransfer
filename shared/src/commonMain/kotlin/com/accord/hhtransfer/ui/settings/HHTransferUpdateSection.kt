package com.accord.hhtransfer.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.accord.hhtransfer.presentation.common.asString
import com.accord.hhtransfer.presentation.port.DisplayFormatter
import com.accord.hhtransfer.presentation.updates.HHTransferUpdateUiState
import com.accord.hhtransfer.presentation.updates.HHTransferUpdateViewModel
import com.accord.hhtransfer.presentation.updates.SelfUpdateDevice
import com.accord.hhtransfer.presentation.updates.SelfUpdateStage
import com.accord.hhtransfer.presentation.updates.SelfUpdateStatus
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.common_change
import com.accord.hhtransfer.resources.common_clear
import com.accord.hhtransfer.resources.common_done
import com.accord.hhtransfer.resources.common_failed
import com.accord.hhtransfer.resources.common_remove
import com.accord.hhtransfer.resources.common_select_all
import com.accord.hhtransfer.resources.device_app_check_versions
import com.accord.hhtransfer.resources.device_app_checking
import com.accord.hhtransfer.resources.device_app_choose_apk
import com.accord.hhtransfer.resources.device_app_choose_apk_hint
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
import com.accord.hhtransfer.resources.device_app_devices
import com.accord.hhtransfer.resources.device_app_reading_version
import com.accord.hhtransfer.resources.device_app_reconnecting
import com.accord.hhtransfer.resources.device_app_reconnecting_hint
import com.accord.hhtransfer.resources.device_app_reinstalled
import com.accord.hhtransfer.resources.device_app_restarting
import com.accord.hhtransfer.resources.device_app_restarts_hint
import com.accord.hhtransfer.resources.device_app_same_version_hint
import com.accord.hhtransfer.resources.device_app_section
import com.accord.hhtransfer.resources.device_app_sending
import com.accord.hhtransfer.resources.device_app_sending_percent
import com.accord.hhtransfer.resources.device_app_sent_of_total
import com.accord.hhtransfer.resources.device_app_starting_transfer
import com.accord.hhtransfer.resources.device_app_update
import com.accord.hhtransfer.resources.device_app_update_action
import com.accord.hhtransfer.resources.device_app_update_on_the_go
import com.accord.hhtransfer.resources.device_app_update_devices
import com.accord.hhtransfer.resources.device_app_updated_count
import com.accord.hhtransfer.resources.device_app_updated_from_to
import com.accord.hhtransfer.resources.device_app_updating_devices
import com.accord.hhtransfer.resources.device_app_version
import com.accord.hhtransfer.resources.device_app_version_unread
import com.accord.hhtransfer.ui.smartnav.common.ConfirmDialog
import com.accord.hhtransfer.ui.smartnav.common.Muted
import com.accord.hhtransfer.ui.smartnav.common.Pill
import com.accord.hhtransfer.ui.smartnav.common.PrimaryButton
import com.accord.hhtransfer.ui.smartnav.common.SecondaryButton
import com.accord.hhtransfer.ui.smartnav.common.TextAction
import com.accord.hhtransfer.ui.smartnav.common.TransferInProgressDialog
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

    state.blockedByTransfer?.let { busy ->
        TransferInProgressDialog(busy = busy, action = stringResource(Res.string.device_app_update_action), onClose = viewModel::dismissBlockedByTransfer)
    }

    state.confirm?.let { devices ->
        ConfirmDialog(
            title = pluralStringResource(Res.plurals.device_app_confirm_title, devices.size, devices.size),
            body = stringResource(Res.string.device_app_confirm_body, state.apk?.name.orEmpty()),
            confirmLabel = stringResource(Res.string.device_app_update),
            onResult = viewModel::confirm,
            details = listOfNotNull(state.apk?.let { stringResource(Res.string.device_app_file_detail, it.name, formatter.size(it.sizeBytes)) }) + devices.map { it.label },
        )
    }

    Section(stringResource(Res.string.device_app_section)) {
        SettingRow(
            stringResource(Res.string.device_app_update_on_the_go),
            stringResource(Res.string.device_app_restarts_hint),
        ) { Pill(stringResource(Res.string.device_app_no_taps), HHTheme.colors.info) }

        ApkPicker(state, formatter, viewModel)
        RunSummary(state)

        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(Res.string.device_app_devices), style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                if (state.connected.size > 1) {
                    val all = state.selected.size == state.connected.size
                    TextAction(if (all) stringResource(Res.string.common_clear) else stringResource(Res.string.common_select_all), if (all) viewModel::clearSelection else viewModel::selectAll, enabled = !state.isBusy)
                }
            }
            if (state.devices.isEmpty()) Muted(stringResource(Res.string.device_app_no_devices), Modifier.padding(top = 6.dp))
            state.devices.forEachIndexed { index, device ->
                if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.surfaceContainer)
                DeviceRow(device, state, formatter, viewModel)
            }
        }

        @OptIn(ExperimentalLayoutApi::class)
        FlowRow(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            SecondaryButton(stringResource(Res.string.device_app_check_versions), viewModel::checkVersions, enabled = state.connected.isNotEmpty() && !state.isBusy, icon = Icons.Outlined.Refresh)
            PrimaryButton(
                when (val n = state.targets.size) {
                    0 -> stringResource(Res.string.device_app_update)
                    else -> pluralStringResource(Res.plurals.device_app_update_devices, n, n)
                },
                viewModel::askUpdate,
                enabled = state.apk != null && state.targets.isNotEmpty() && !state.isBusy,
                icon = Icons.Outlined.SystemUpdateAlt,
                busy = state.isBusy,
            )
        }
    }
}

/** The APK that would go on the devices, or a prompt to choose one. */
@Composable
private fun ApkPicker(state: HHTransferUpdateUiState, formatter: DisplayFormatter, viewModel: HHTransferUpdateViewModel) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainerLow, RoundedCornerShape(10.dp)).padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Outlined.Android, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
            val apk = state.apk
            if (apk != null) {
                Column(Modifier.weight(1f)) {
                    Text(apk.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        listOfNotNull(formatter.size(apk.sizeBytes).takeIf { apk.sizeBytes > 0 }, apk.path).joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                }
                if (!state.isBusy) TextAction(stringResource(Res.string.common_remove), viewModel::clearApk)
            } else {
                Text(
                    stringResource(Res.string.device_app_choose_apk_hint),
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f),
                )
            }
            SecondaryButton(if (state.apk == null) stringResource(Res.string.device_app_choose_apk) else stringResource(Res.string.common_change), viewModel::chooseApk, enabled = !state.isBusy, icon = Icons.Outlined.FolderOpen)
        }
        state.pickError?.let { Text(it.asString(), style = MaterialTheme.typography.bodySmall, color = HHTheme.colors.danger.content) }
    }
}

/** How the whole run is going, once one has started. */
@Composable
private fun RunSummary(state: HHTransferUpdateUiState) {
    val statuses = state.devices.map { state.statusOf(it.id) }.filter { it.stage != null || it is SelfUpdateStatus.Updated }
    if (statuses.isEmpty()) return
    val updated = statuses.count { it is SelfUpdateStatus.Updated }
    val failed = statuses.count { it is SelfUpdateStatus.Failed }
    val running = statuses.size - updated - failed
    val overall = statuses.sumOf { it.fraction().toDouble() }.toFloat() / statuses.size
    Column(
        Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainerLow, RoundedCornerShape(10.dp)).padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                if (running > 0) {
                    pluralStringResource(Res.plurals.device_app_updating_devices, statuses.size, statuses.size)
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
    is SelfUpdateStatus.Updated, is SelfUpdateStatus.Failed -> 1f
    else -> 0f
}

@Composable
private fun DeviceRow(device: SelfUpdateDevice, state: HHTransferUpdateUiState, formatter: DisplayFormatter, viewModel: HHTransferUpdateViewModel) {
    val status = state.statusOf(device.id)
    val version = state.versions[device.id]
    Column(Modifier.padding(vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            Modifier.fillMaxWidth().toggleable(
                value = device.id in state.selected,
                enabled = device.connected && !state.isBusy,
                role = Role.Checkbox,
                onValueChange = { viewModel.toggle(device.id) },
            ),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Checkbox(device.id in state.selected && device.connected, onCheckedChange = null, enabled = device.connected && !state.isBusy)
            Icon(Icons.Outlined.PhoneAndroid, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
            Column(Modifier.weight(1f)) {
                Text(device.label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    when {
                        !device.connected && status.isBusy -> stringResource(Res.string.device_app_restarting)
                        version == null -> stringResource(Res.string.device_app_version_unread)
                        !version.installed -> stringResource(Res.string.device_app_not_found)
                        else -> stringResource(Res.string.device_app_version, version.versionName.ifEmpty { "?" }, version.versionCode)
                    },
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Box(Modifier.width(200.dp), contentAlignment = Alignment.CenterEnd) { StatusPill(status) }
        }
        if (status.stage != null || status is SelfUpdateStatus.Updated) {
            Column(Modifier.padding(start = 48.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                StepTracker(status)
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
            Text(status.reason.asString(), style = MaterialTheme.typography.bodySmall, color = HHTheme.colors.danger.content, modifier = Modifier.padding(start = 48.dp))
        }
    }
}

@Composable
private fun StatusPill(status: SelfUpdateStatus) {
    when (status) {
        SelfUpdateStatus.Idle -> Unit
        SelfUpdateStatus.ReadingVersion -> Pill(stringResource(Res.string.device_app_reading_version), HHTheme.colors.neutral, dot = true)
        SelfUpdateStatus.Checking -> Pill(stringResource(Res.string.device_app_checking), HHTheme.colors.neutral, dot = true)
        is SelfUpdateStatus.Sending -> Pill(status.fraction?.let { stringResource(Res.string.device_app_sending_percent, (it * 100).toInt()) } ?: stringResource(Res.string.device_app_sending), HHTheme.colors.info, dot = true)
        SelfUpdateStatus.Installing -> Pill(stringResource(Res.string.device_app_installing), HHTheme.colors.info, dot = true)
        SelfUpdateStatus.Reconnecting -> Pill(stringResource(Res.string.device_app_reconnecting), HHTheme.colors.warning, dot = true)
        is SelfUpdateStatus.Updated -> Pill(
            if (status.changed) stringResource(Res.string.device_app_updated_from_to, status.from.ifEmpty { "?" }, status.to) else stringResource(Res.string.device_app_reinstalled, status.to),
            HHTheme.colors.success, icon = Icons.Outlined.CheckCircle,
        )
        is SelfUpdateStatus.Failed -> Pill(status.at?.let { stringResource(Res.string.device_app_failed_at, stringResource(it.label).lowercase()) } ?: stringResource(Res.string.common_failed), HHTheme.colors.danger)
    }
}

@Composable
private fun Hint(text: String) = Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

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
