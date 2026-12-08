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
import com.accord.hhtransfer.presentation.port.DisplayFormatter
import com.accord.hhtransfer.presentation.updates.SecureQtUpdateUiState
import com.accord.hhtransfer.presentation.updates.SecureQtUpdateViewModel
import com.accord.hhtransfer.presentation.updates.SelfUpdatePhone
import com.accord.hhtransfer.presentation.updates.SelfUpdateStage
import com.accord.hhtransfer.presentation.updates.SelfUpdateStatus
import com.accord.hhtransfer.ui.smartnav.ConfirmDialog
import com.accord.hhtransfer.ui.smartnav.Muted
import com.accord.hhtransfer.ui.smartnav.Pill
import com.accord.hhtransfer.ui.smartnav.PrimaryButton
import com.accord.hhtransfer.ui.smartnav.SecondaryButton
import com.accord.hhtransfer.ui.smartnav.TextAction
import com.accord.hhtransfer.ui.smartnav.TransferInProgressDialog
import com.accord.hhtransfer.ui.theme.HHTheme

/**
 * Update on the Go for the HHTransfer app itself: pick its APK, tick the phones, and each
 * installs the update with no taps, restarts, and reconnects on its own.
 */
@Composable
internal fun SecureQtUpdateSection(viewModel: SecureQtUpdateViewModel, formatter: DisplayFormatter) {
    val state by viewModel.state.collectAsState()

    state.blockedByTransfer?.let { busy ->
        TransferInProgressDialog(busy = busy, action = "HHTransfer update", onClose = viewModel::dismissBlockedByTransfer)
    }

    state.confirm?.let { phones ->
        ConfirmDialog(
            title = "Update HHTransfer on ${if (phones.size == 1) "this phone" else "${phones.size} phones"}?",
            body = "Each phone installs ${state.apk?.name} with no taps. HHTransfer then restarts, so the phone disconnects for a moment " +
                "and any transfer to it stops. It reconnects by itself; if it doesn't, open HHTransfer on the phone or plug the cable in again.",
            confirmLabel = "Update",
            onResult = viewModel::confirm,
            details = listOfNotNull(state.apk?.let { "File: ${it.name} (${formatter.size(it.sizeBytes)})" }) + phones.map { it.label },
        )
    }

    Section("HHTransfer on the phones") {
        SettingRow(
            "Update on the Go",
            "The app restarts as it updates, then reconnects.",
        ) { Pill("No taps on the phone", HHTheme.colors.info) }

        ApkPicker(state, formatter, viewModel)
        RunSummary(state)

        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Phones", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                if (state.connected.size > 1) {
                    val all = state.selected.size == state.connected.size
                    TextAction(if (all) "Clear" else "Select all", if (all) viewModel::clearSelection else viewModel::selectAll, enabled = !state.isBusy)
                }
            }
            if (state.phones.isEmpty()) Muted("No phones connected. Connect them from the sidebar.", Modifier.padding(top = 6.dp))
            state.phones.forEachIndexed { index, phone ->
                if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.surfaceContainer)
                PhoneRow(phone, state, formatter, viewModel)
            }
        }

        @OptIn(ExperimentalLayoutApi::class)
        FlowRow(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            SecondaryButton("Check versions", viewModel::checkVersions, enabled = state.connected.isNotEmpty() && !state.isBusy, icon = Icons.Outlined.Refresh)
            PrimaryButton(
                when (val n = state.targets.size) {
                    0 -> "Update"
                    1 -> "Update 1 phone"
                    else -> "Update $n phones"
                },
                viewModel::askUpdate,
                enabled = state.apk != null && state.targets.isNotEmpty() && !state.isBusy,
                icon = Icons.Outlined.SystemUpdateAlt,
                busy = state.isBusy,
            )
        }
    }
}

/** The APK that would go on the phones, or a prompt to choose one. */
@Composable
private fun ApkPicker(state: SecureQtUpdateUiState, formatter: DisplayFormatter, viewModel: SecureQtUpdateViewModel) {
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
                if (!state.isBusy) TextAction("Remove", viewModel::clearApk)
            } else {
                Text(
                    "Choose the HHTransfer APK to install. It must be signed like the installed app and not older than it.",
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f),
                )
            }
            SecondaryButton(if (state.apk == null) "Choose APK…" else "Change…", viewModel::chooseApk, enabled = !state.isBusy, icon = Icons.Outlined.FolderOpen)
        }
        state.pickError?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = HHTheme.colors.danger.content) }
    }
}

/** How the whole run is going, once one has started. */
@Composable
private fun RunSummary(state: SecureQtUpdateUiState) {
    val statuses = state.phones.map { state.statusOf(it.id) }.filter { it.stage != null || it is SelfUpdateStatus.Updated }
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
                if (running > 0) "Updating HHTransfer on ${statuses.size} phone${if (statuses.size == 1) "" else "s"}" else "Finished",
                style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f),
            )
            Text(
                listOfNotNull("$updated updated".takeIf { updated > 0 }, "$running in progress".takeIf { running > 0 }, "$failed failed".takeIf { failed > 0 }).joinToString(" · "),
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

/** A rough share of one phone's update done; sending is the part the desktop can measure. */
private fun SelfUpdateStatus.fraction(): Float = when (this) {
    SelfUpdateStatus.Checking -> 0.05f
    is SelfUpdateStatus.Sending -> 0.05f + 0.6f * (fraction ?: 0f)
    SelfUpdateStatus.Installing -> 0.7f
    SelfUpdateStatus.Reconnecting -> 0.85f
    is SelfUpdateStatus.Updated, is SelfUpdateStatus.Failed -> 1f
    else -> 0f
}

@Composable
private fun PhoneRow(phone: SelfUpdatePhone, state: SecureQtUpdateUiState, formatter: DisplayFormatter, viewModel: SecureQtUpdateViewModel) {
    val status = state.statusOf(phone.id)
    val version = state.versions[phone.id]
    Column(Modifier.padding(vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            Modifier.fillMaxWidth().toggleable(
                value = phone.id in state.selected,
                enabled = phone.connected && !state.isBusy,
                role = Role.Checkbox,
                onValueChange = { viewModel.toggle(phone.id) },
            ),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Checkbox(phone.id in state.selected && phone.connected, onCheckedChange = null, enabled = phone.connected && !state.isBusy)
            Icon(Icons.Outlined.PhoneAndroid, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
            Column(Modifier.weight(1f)) {
                Text(phone.label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    when {
                        !phone.connected && status.isBusy -> "Restarting HHTransfer…"
                        version == null -> "HHTransfer version not read yet"
                        !version.installed -> "HHTransfer not found"
                        else -> "HHTransfer ${version.versionName.ifEmpty { "?" }} (${version.versionCode})"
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
                        Hint(if (status.totalBytes > 0) "${formatter.size(status.sentBytes)} of ${formatter.size(status.totalBytes)}" else "Starting the transfer")
                    }
                    SelfUpdateStatus.Installing -> {
                        LinearProgressIndicator(Modifier.fillMaxWidth().height(4.dp))
                        Hint("Android is installing the update. HHTransfer stops while it is replaced; that is expected.")
                    }
                    SelfUpdateStatus.Reconnecting -> {
                        LinearProgressIndicator(Modifier.fillMaxWidth().height(4.dp))
                        Hint("HHTransfer is restarting on the phone and opens again by itself; reconnecting (up to 3 minutes).")
                    }
                    is SelfUpdateStatus.Updated -> if (!status.changed) Hint("The phone came back with the same version: the APK was probably that version too.")
                    is SelfUpdateStatus.Failed -> Text(status.reason, style = MaterialTheme.typography.bodySmall, color = HHTheme.colors.danger.content)
                    else -> Unit
                }
            }
        } else if (status is SelfUpdateStatus.Failed) {
            Text(status.reason, style = MaterialTheme.typography.bodySmall, color = HHTheme.colors.danger.content, modifier = Modifier.padding(start = 48.dp))
        }
    }
}

@Composable
private fun StatusPill(status: SelfUpdateStatus) {
    when (status) {
        SelfUpdateStatus.Idle -> Unit
        SelfUpdateStatus.ReadingVersion -> Pill("Reading version…", HHTheme.colors.neutral, dot = true)
        SelfUpdateStatus.Checking -> Pill("Checking…", HHTheme.colors.neutral, dot = true)
        is SelfUpdateStatus.Sending -> Pill(status.fraction?.let { "Sending ${(it * 100).toInt()}%" } ?: "Sending…", HHTheme.colors.info, dot = true)
        SelfUpdateStatus.Installing -> Pill("Installing…", HHTheme.colors.info, dot = true)
        SelfUpdateStatus.Reconnecting -> Pill("Reconnecting…", HHTheme.colors.warning, dot = true)
        is SelfUpdateStatus.Updated -> Pill(
            if (status.changed) "Updated ${status.from.ifEmpty { "?" }} → ${status.to}" else "Reinstalled ${status.to}",
            HHTheme.colors.success, icon = Icons.Outlined.CheckCircle,
        )
        is SelfUpdateStatus.Failed -> Pill(status.at?.let { "Failed at ${it.label.lowercase()}" } ?: "Failed", HHTheme.colors.danger)
    }
}

@Composable
private fun Hint(text: String) = Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

/** Check → Send → Install → Reconnect, with the phone's current step marked. */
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
                        Icon(Icons.Outlined.Check, contentDescription = "Done", tint = HHTheme.colors.success.content, modifier = Modifier.size(12.dp))
                    }
                    failed -> Box(mark.background(HHTheme.colors.danger.container, CircleShape), contentAlignment = Alignment.Center) {
                        Icon(Icons.Outlined.Close, contentDescription = "Failed", tint = HHTheme.colors.danger.content, modifier = Modifier.size(12.dp))
                    }
                    active -> CircularProgressIndicator(mark.padding(2.dp), strokeWidth = 2.dp)
                    else -> Box(mark.border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape), contentAlignment = Alignment.Center) {
                        Text("${index + 1}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Text(
                    stage.label,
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
