package com.accord.hhtransfer.ui.smartnav

import com.accord.hhtransfer.domain.model.OsUpdateTarget
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Switch
import androidx.compose.material.icons.outlined.PhonelinkSetup
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.InstallMobile
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.SystemUpdateAlt
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.accord.hhtransfer.domain.model.LocalFile
import com.accord.hhtransfer.domain.model.UsbDevice
import com.accord.hhtransfer.presentation.port.DisplayFormatter
import com.accord.hhtransfer.presentation.updates.AppUpdateViewModel
import com.accord.hhtransfer.presentation.updates.PhoneUpdate
import com.accord.hhtransfer.presentation.updates.UpdateKind
import com.accord.hhtransfer.presentation.updates.UpdateStage
import com.accord.hhtransfer.ui.theme.HHTheme
import com.accord.hhtransfer.ui.theme.Tone
import kotlin.time.TimeSource
import kotlinx.coroutines.delay
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.accord.hhtransfer.ui.theme.CardBorderWidth
import androidx.compose.ui.draw.clip

/**
 * The "on the Go" updates: the staged SmartNav app, the staged receiver firmware, and the staged A/B
 * OS update, each put on every ticked phone at once by the SecureQT transfer app, with nobody
 * touching the phones.
 */
@Composable
internal fun UpdateOnTheGoCards(
    apk: LocalFile?,
    firmware: LocalFile?,
    /** The staged OS update's payload.bin, when payload_properties.txt is staged next to it. */
    osPayload: LocalFile?,
    targets: List<UsbDevice>,
    viewModel: AppUpdateViewModel,
    formatter: DisplayFormatter,
) {
    val state by viewModel.state.collectAsState()
    // A file chosen from this computer takes the place of the staged one.
    val appFile = state.fileFor(UpdateKind.App, apk)
    val firmwareFile = state.fileFor(UpdateKind.Firmware, firmware)
    val osFile = state.fileFor(UpdateKind.Os, osPayload)
    // Ask the phones which SmartNav and which OS they have as soon as the cards show, and when phones change.
    LaunchedEffect(targets.map { it.id }) {
        viewModel.checkVersions(targets)
        viewModel.checkOs(targets)
    }

    state.confirm?.let { pending ->
        val file = when (pending.kind) {
            UpdateKind.App -> appFile
            UpdateKind.Firmware -> firmwareFile
            UpdateKind.Os -> osFile
        }
        val details = listOfNotNull(file?.let { "File: ${it.name} (${formatter.size(it.sizeBytes)})" }) + pending.devices.map { it.label }
        when (pending.kind) {
            UpdateKind.App -> ConfirmDialog(
                title = "Update SmartNav on ${plural(pending.devices.size, "phone")}?",
                body = "SmartNav closes and restarts on each phone while it installs, so don't run this during navigation. " +
                    "Each phone first checks the APK is SmartNav, signed with the same key, and not older than what it has.",
                details = details,
                confirmLabel = "Update",
                icon = Icons.Outlined.SystemUpdateAlt,
                onResult = viewModel::confirm,
            )
            UpdateKind.Firmware -> ConfirmDialog(
                title = "Update the receiver firmware on ${plural(pending.devices.size, "phone")}?",
                body = "Each phone checks the file and that its battery is at least 10% first. SmartNav is closed while the receiver " +
                    "is flashed, which takes up to about 3 minutes, and opened again afterwards. Keep the phones connected until it finishes.",
                details = details,
                confirmLabel = "Update firmware",
                icon = Icons.Outlined.Memory,
                onResult = viewModel::confirm,
            )
            UpdateKind.Os -> ConfirmDialog(
                title = "Update the OS on ${plural(pending.devices.size, "phone")}?",
                body = "Each phone checks its battery (at least 10%) and free space (at least 5 GB), then Android writes the new OS to its spare slot " +
                    "while the phone keeps working, usually 10 to 20 minutes. " +
                    (if (state.restartWhenDone) "Each phone then restarts into the new OS, so don't run this during navigation. " else "Restart each phone afterwards to finish. ") +
                    "Keep the phones connected and charged until it finishes.",
                details = details + listOf("payload.bin and payload_properties.txt go to ${OsUpdateTarget.DIRECTORY}"),
                confirmLabel = "Update the OS",
                icon = Icons.Outlined.PhonelinkSetup,
                onResult = viewModel::confirm,
            )
        }
    }

    val specs = listOf(
        OnTheGoSpec(
            kind = UpdateKind.App,
            icon = Icons.Outlined.Bolt,
            tone = HHTheme.colors.transferTile,
            title = "Update on the Go",
            tabLabel = "SmartNav app",
            description = "Installs the SmartNav app on every ticked phone at once. SmartNav itself needs nothing; the SecureQT transfer app installs it.",
            file = appFile,
            fromComputer = UpdateKind.App in state.chosenFiles,
            pickError = state.pickErrors[UpdateKind.App],
            fileIcon = Icons.Outlined.InstallMobile,
            missing = "No SmartNav APK staged. Add one to the SmartNav app package above, or choose an .apk from this computer.",
            phoneDetail = { device ->
                val app = state.installed[device.id]
                when {
                    app == null -> "SmartNav version not known yet"
                    !app.installed -> "SmartNav isn't installed"
                    else -> "SmartNav ${app.versionName} (${app.versionCode})"
                }
            },
            progressOf = state::progressOf,
            workingLabel = "Installing…",
            installStep = "Install",
            installHint = "Android is installing SmartNav; it restarts when done",
            onCheck = { viewModel.checkVersions(targets) },
            primaryLabel = if (targets.size == 1) "Update this phone" else "Update ${plural(targets.size, "phone")}",
            onChooseFile = { viewModel.chooseFile(UpdateKind.App) },
            onUseStaged = { viewModel.clearChosenFile(UpdateKind.App) },
            onPrimary = { appFile?.let { viewModel.askUpdate(targets, it.path) } },
        ),
        OnTheGoSpec(
            kind = UpdateKind.Firmware,
            icon = Icons.Outlined.Memory,
            tone = HHTheme.colors.mapsTile,
            title = "Firmware on the Go",
            tabLabel = "Receiver firmware",
            description = "Flashes the receiver firmware on every ticked phone at once, with SmartNav's own firmware protocol.",
            file = firmwareFile,
            fromComputer = UpdateKind.Firmware in state.chosenFiles,
            pickError = state.pickErrors[UpdateKind.Firmware],
            fileIcon = Icons.Outlined.Memory,
            missing = "No receiver firmware staged. Add a .bin file to the Receiver firmware package above, or choose one from this computer.",
            phoneDetail = { "GNSS receiver" },
            progressOf = state::firmwareProgressOf,
            workingLabel = "Flashing receiver…",
            installStep = "Flash",
            installHint = "Flashing the receiver, up to about 3 min; keep the phone connected",
            onCheck = null,
            primaryLabel = if (targets.size == 1) "Update firmware" else "Update firmware on ${plural(targets.size, "phone")}",
            onChooseFile = { viewModel.chooseFile(UpdateKind.Firmware) },
            onUseStaged = { viewModel.clearChosenFile(UpdateKind.Firmware) },
            onPrimary = { firmwareFile?.let { viewModel.askFirmwareUpdate(targets, it.path) } },
        ),
        OnTheGoSpec(
            kind = UpdateKind.Os,
            icon = Icons.Outlined.PhonelinkSetup,
            tone = HHTheme.colors.updatesTile,
            title = "OS Update on the Go",
            tabLabel = "Android OS",
            description = "Applies the Android OS update (A/B OTA) on every ticked phone at once, through Android's own updater, the way SmartNav does.",
            file = osFile?.copy(name = "payload.bin + payload_properties.txt"),
            fromComputer = UpdateKind.Os in state.chosenFiles,
            pickError = state.pickErrors[UpdateKind.Os],
            fileIcon = Icons.Outlined.PhonelinkSetup,
            missing = "No OS update staged. Add payload.bin and payload_properties.txt to the Android OS package above, or choose their folder on this computer.",
            phoneDetail = { device ->
                val check = state.osChecks[device.id]
                when {
                    check == null -> "OS version not known yet"
                    !check.reachable -> "Can't reach the OS updater: ${check.message}"
                    check.pendingRestart -> "${check.osVersion} · an update is applied and waits for a restart"
                    else -> check.osVersion.ifEmpty { "OS version unknown" }
                }
            },
            progressOf = state::osProgressOf,
            workingLabel = "Applying OS…",
            installStep = "Apply",
            installHint = "Android is writing the new OS to the spare slot, usually 10–20 min; the phone keeps working",
            onCheck = { viewModel.checkOs(targets) },
            primaryLabel = if (targets.size == 1) "Update the OS" else "Update the OS on ${plural(targets.size, "phone")}",
            onChooseFile = { viewModel.chooseFile(UpdateKind.Os) },
            onUseStaged = { viewModel.clearChosenFile(UpdateKind.Os) },
            onPrimary = { osFile?.let { viewModel.askOsUpdate(targets, it.path) } },
            chooseLabel = "Choose folder…",
            options = {
                Row(
                    Modifier.fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceContainerLow, RoundedCornerShape(10.dp))
                        .toggleable(state.restartWhenDone, enabled = !state.isBusy, role = Role.Switch, onValueChange = viewModel::setRestartWhenDone)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Restart into the new OS when applied", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                        Muted("Off: the update waits on each phone until it next restarts.")
                    }
                    Switch(state.restartWhenDone, onCheckedChange = null, enabled = !state.isBusy)
                }
            },
        ),
    )

    var selectedName by rememberSaveable { mutableStateOf(UpdateKind.App.name) }
    val selected = specs.firstOrNull { it.kind.name == selectedName } ?: specs.first()

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min).selectableGroup(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            specs.forEach { spec ->
                KindTab(spec, spec.status(targets), spec == selected, Modifier.weight(1f).fillMaxHeight()) { selectedName = spec.kind.name }
            }
        }
        OnTheGoCard(selected, targets, state.isBusy, formatter)
    }
}

/** Everything one "on the Go" update needs to show its card. */
private class OnTheGoSpec(
    val kind: UpdateKind,
    val icon: ImageVector,
    val tone: Tone,
    val title: String,
    val tabLabel: String,
    val description: String,
    val file: LocalFile?,
    val fromComputer: Boolean,
    val pickError: String?,
    val fileIcon: ImageVector,
    val missing: String,
    val phoneDetail: (UsbDevice) -> String,
    val progressOf: (String) -> PhoneUpdate,
    val workingLabel: String,
    val installStep: String,
    val installHint: String,
    val onCheck: (() -> Unit)?,
    val primaryLabel: String,
    val onChooseFile: () -> Unit,
    val onUseStaged: () -> Unit,
    val onPrimary: () -> Unit,
    val chooseLabel: String = "Choose file…",
    /** Settings shown between the file and the phones. */
    val options: (@Composable () -> Unit)? = null,
)

/** What a tab says about its update, worst news first. */
private enum class KindStatus { Running, Failed, Done, Ready, Missing }

private fun OnTheGoSpec.status(targets: List<UsbDevice>): KindStatus {
    val progress = targets.map { progressOf(it.id) }
    return when {
        progress.any { it.stage != null && it !is PhoneUpdate.Failed } -> KindStatus.Running
        progress.any { it is PhoneUpdate.Failed } -> KindStatus.Failed
        progress.isNotEmpty() && progress.all { it is PhoneUpdate.Updated } -> KindStatus.Done
        file != null -> KindStatus.Ready
        else -> KindStatus.Missing
    }
}

/** One update to choose: its tile, name and where it stands, so all three can be read at a glance. */
@Composable
private fun KindTab(spec: OnTheGoSpec, status: KindStatus, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val shape = MaterialTheme.shapes.medium
    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(if (selected) 2.dp else CardBorderWidth, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = if (selected) 2.dp else 1.dp,
        modifier = modifier.clip(shape).selectable(selected, role = Role.Tab, onClick = onClick),
    ) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Tile(spec.icon, spec.tone, size = 36.dp)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    spec.tabLabel,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                when (status) {
                    KindStatus.Running -> Pill("Updating…", HHTheme.colors.info, dot = true)
                    KindStatus.Failed -> Pill("Failed on a phone", HHTheme.colors.danger, dot = true)
                    KindStatus.Done -> Pill("Updated", HHTheme.colors.success, icon = Icons.Outlined.CheckCircle)
                    KindStatus.Ready -> Pill("File ready", HHTheme.colors.neutral, dot = true)
                    KindStatus.Missing -> Pill("No file yet", HHTheme.colors.warning)
                }
            }
        }
    }
}

/**
 * The chosen update as a form: a heading, then File, Options and Phones, each with its label in the
 * same left column, and the actions in a footer.
 */
@Composable
private fun OnTheGoCard(spec: OnTheGoSpec, targets: List<UsbDevice>, busy: Boolean, formatter: DisplayFormatter) {
    Card(Modifier.fillMaxWidth(), padding = PaddingValues(0.dp)) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val wide = maxWidth >= FORM_MIN_WIDTH
            Column {
                Row(Modifier.padding(20.dp), horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Tile(spec.icon, spec.tone, size = 44.dp)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(spec.title, style = MaterialTheme.typography.titleMedium)
                        Muted(spec.description)
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.surfaceContainer)
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
                    FieldRow("Update file", wide) { FileBox(spec, busy, formatter) }
                    spec.options?.let { options -> FieldRow("Options", wide) { options() } }
                    FieldRow(if (targets.isEmpty()) "Phones" else "Phones (${targets.size})", wide) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            RunSummary(targets.map { spec.progressOf(it.id) })
                            if (targets.isEmpty()) {
                                Muted("No phone ticked. Tick the phones to update on the overview.", Modifier.padding(top = 10.dp))
                            }
                            targets.forEachIndexed { index, device ->
                                if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.surfaceContainer)
                                PhoneRow(device, spec.phoneDetail(device), spec.progressOf(device.id), spec.workingLabel, spec.installStep, spec.installHint, formatter)
                            }
                        }
                    }
                }
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        ActionFooter(
            spec.file?.let { "Ready to update ${plural(targets.size, "phone")}" } ?: "Choose an update file first",
            if (targets.isEmpty()) "Tick the phones to update on the overview." else null,
        ) {
            spec.onCheck?.let { SecondaryButton("Check versions", it, enabled = targets.isNotEmpty() && !busy, icon = Icons.Outlined.Refresh) }
            PrimaryButton(spec.primaryLabel, spec.onPrimary, enabled = spec.file != null && targets.isNotEmpty() && !busy, icon = Icons.Outlined.SystemUpdateAlt, busy = busy)
        }
    }
}

/** The file that would go on the phones, where it comes from, and the buttons to change it. */
@Composable
private fun FileBox(spec: OnTheGoSpec, busy: Boolean, formatter: DisplayFormatter) {
    val file = spec.file
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            Modifier.fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceContainerLow, RoundedCornerShape(10.dp))
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(spec.fileIcon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                if (file != null) {
                    Text(file.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Pill(if (spec.fromComputer) "From this computer" else "Staged", if (spec.fromComputer) HHTheme.colors.info else HHTheme.colors.neutral)
                        val meta = listOfNotNull(
                            formatter.size(file.sizeBytes).takeIf { file.sizeBytes > 0 },
                            file.path.takeIf { spec.fromComputer },
                        ).joinToString(" · ")
                        if (meta.isNotEmpty()) {
                            Text(meta, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                } else {
                    Text(spec.missing, style = MaterialTheme.typography.bodyMedium, color = HHTheme.colors.warning.content)
                }
            }
            if (spec.fromComputer) SecondaryButton("Use staged", spec.onUseStaged, enabled = !busy)
            SecondaryButton(spec.chooseLabel, spec.onChooseFile, enabled = !busy, icon = Icons.Outlined.FolderOpen)
        }
        spec.pickError?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = HHTheme.colors.danger.content) }
    }
}

private val FORM_MIN_WIDTH = 720.dp

/** How far the whole run has got across the card's phones; shown once an update has started. */
@Composable
private fun RunSummary(statuses: List<PhoneUpdate>) {
    val inRun = statuses.filter { it.stage != null || it is PhoneUpdate.Updated }
    if (inRun.isEmpty()) return
    val updated = inRun.count { it is PhoneUpdate.Updated }
    val failed = inRun.count { it is PhoneUpdate.Failed }
    val running = inRun.size - updated - failed
    val overall = inRun.sumOf { it.overallFraction().toDouble() }.toFloat() / inRun.size
    val headline = if (running > 0) "Updating ${plural(inRun.size, "phone")}" else "Finished on ${plural(inRun.size, "phone")}"
    val counts = listOfNotNull(
        "$updated updated".takeIf { updated > 0 },
        "$running in progress".takeIf { running > 0 },
        "$failed failed".takeIf { failed > 0 },
    ).joinToString(" · ")
    Column(
        Modifier.padding(bottom = 4.dp).fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainerLow, RoundedCornerShape(10.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(headline, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
            Text(counts, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("${(overall * 100).toInt()}%", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
        }
        LinearProgressIndicator(
            progress = { overall },
            modifier = Modifier.fillMaxWidth().height(6.dp),
            color = if (running == 0 && failed > 0) HHTheme.colors.danger.content else MaterialTheme.colorScheme.primary,
            drawStopIndicator = {},
        )
    }
}

/** A rough share of one phone's update done: sending is most of the time the host can measure. */
private fun PhoneUpdate.overallFraction(): Float = when (this) {
    PhoneUpdate.Checking -> 0.05f
    is PhoneUpdate.Uploading -> 0.05f + 0.75f * (fraction ?: 0f)
    is PhoneUpdate.Installing -> 0.8f + 0.2f * ((percent ?: 25) / 100f)
    is PhoneUpdate.Updated, is PhoneUpdate.Failed -> 1f
    else -> 0f
}

@Composable
private fun PhoneRow(
    device: UsbDevice,
    detail: String,
    progress: PhoneUpdate,
    workingLabel: String,
    installStep: String,
    installHint: String,
    formatter: DisplayFormatter,
) {
    Column(Modifier.padding(vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.PhoneAndroid, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
            Column(Modifier.weight(1f)) {
                Text(device.label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Box(Modifier.width(190.dp), contentAlignment = Alignment.CenterEnd) {
                when (progress) {
                    PhoneUpdate.Idle -> Unit
                    PhoneUpdate.ReadingVersion -> Pill("Reading version…", HHTheme.colors.neutral, dot = true)
                    PhoneUpdate.Checking -> Pill("Checking…", HHTheme.colors.neutral, dot = true)
                    is PhoneUpdate.Uploading -> Pill(progress.fraction?.let { "Sending ${(it * 100).toInt()}%" } ?: "Sending…", HHTheme.colors.info, dot = true)
                    is PhoneUpdate.Installing -> Pill(
                        progress.percent?.let { "${workingLabel.removeSuffix("…")} $it%" } ?: workingLabel,
                        HHTheme.colors.info,
                        dot = true,
                    )
                    is PhoneUpdate.Updated -> Pill(
                        if (progress.versionName.isEmpty()) "Updated" else "Updated to ${progress.versionName}",
                        HHTheme.colors.success,
                        icon = Icons.Outlined.CheckCircle,
                    )
                    is PhoneUpdate.Failed -> Pill(
                        when (progress.at) {
                            null -> "Failed"
                            UpdateStage.Check -> "Failed checking"
                            UpdateStage.Send -> "Failed sending"
                            UpdateStage.Install -> "Failed at ${installStep.lowercase()}"
                        },
                        HHTheme.colors.danger,
                    )
                }
            }
        }

        val inUpdate = progress.stage != null || progress is PhoneUpdate.Updated
        if (inUpdate) {
            Column(Modifier.padding(start = 32.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                StepTracker(progress, installStep)
                when (progress) {
                    PhoneUpdate.Checking -> StatusLine("Asking the SecureQT transfer app on the phone", elapsed = null)
                    is PhoneUpdate.Uploading -> UploadStatus(progress, formatter)
                    is PhoneUpdate.Installing -> InstallStatus(progress, installHint, formatter)
                    else -> Unit
                }
            }
        }
        if (progress is PhoneUpdate.Failed) {
            Text(
                progress.reason,
                style = MaterialTheme.typography.bodySmall,
                color = HHTheme.colors.danger.content,
                modifier = Modifier.padding(start = 32.dp),
            )
        }
    }
}

/** Bytes sent, speed and time left while the file goes to the phone. */
@Composable
private fun UploadStatus(progress: PhoneUpdate.Uploading, formatter: DisplayFormatter) {
    val elapsedMs = rememberElapsedMillis(UpdateStage.Send)
    val fraction = progress.fraction
    if (fraction != null) {
        LinearProgressIndicator(progress = { fraction }, modifier = Modifier.fillMaxWidth().height(4.dp), drawStopIndicator = {})
    } else {
        LinearProgressIndicator(Modifier.fillMaxWidth().height(4.dp))
    }
    val text = if (progress.totalBytes > 0) {
        val bytesPerSecond = if (elapsedMs >= 1_000) progress.sentBytes * 1_000 / elapsedMs else 0L
        val left = if (bytesPerSecond > 0) (progress.totalBytes - progress.sentBytes).coerceAtLeast(0) * 1_000 / bytesPerSecond else null
        listOfNotNull(
            "${formatter.size(progress.sentBytes)} of ${formatter.size(progress.totalBytes)}",
            bytesPerSecond.takeIf { it > 0 }?.let { "${formatter.size(it)}/s" },
            left?.let { "about ${formatter.duration(it)} left" },
        ).joinToString(" · ")
    } else {
        "Starting the transfer"
    }
    StatusLine(text, elapsed = formatter.duration(elapsedMs))
}

/** Installing or flashing: the phone's own percentage and step when it reports them, otherwise a moving bar. */
@Composable
private fun InstallStatus(progress: PhoneUpdate.Installing, hint: String, formatter: DisplayFormatter) {
    val elapsed = formatter.duration(rememberElapsedMillis(UpdateStage.Install))
    val percent = progress.percent
    if (percent != null) {
        LinearProgressIndicator(progress = { percent / 100f }, modifier = Modifier.fillMaxWidth().height(4.dp), drawStopIndicator = {})
        StatusLine("${progress.detail ?: hint} · $percent%", elapsed = elapsed)
    } else {
        LinearProgressIndicator(Modifier.fillMaxWidth().height(4.dp))
        StatusLine(hint, elapsed = elapsed)
    }
}

@Composable
private fun StatusLine(text: String, elapsed: String?) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
        if (elapsed != null) Text(elapsed, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** Milliseconds since this step started showing, ticking once a second. */
@Composable
private fun rememberElapsedMillis(step: UpdateStage): Long {
    val started = remember(step) { TimeSource.Monotonic.markNow() }
    val elapsed by produceState(0L, started) {
        while (true) {
            value = started.elapsedNow().inWholeMilliseconds
            delay(1_000)
        }
    }
    return elapsed
}

private enum class StepState { Done, Active, Failed, Pending }

/** Check → Send → Install/Flash, with the phone's current step marked. */
@Composable
private fun StepTracker(progress: PhoneUpdate, installStep: String) {
    val labels = listOf("Check", "Send", installStep)
    val current = if (progress is PhoneUpdate.Updated) labels.size else progress.stage?.ordinal ?: 0
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        labels.forEachIndexed { index, label ->
            if (index > 0) {
                Box(
                    Modifier.width(24.dp).height(2.dp).background(
                        if (index <= current) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                        RoundedCornerShape(1.dp),
                    ),
                )
            }
            val state = when {
                index < current -> StepState.Done
                index > current -> StepState.Pending
                progress is PhoneUpdate.Failed -> StepState.Failed
                else -> StepState.Active
            }
            Step(index + 1, label, state)
        }
    }
}

@Composable
private fun Step(number: Int, label: String, state: StepState) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        val mark = Modifier.size(18.dp)
        when (state) {
            StepState.Done -> Box(mark.background(HHTheme.colors.success.container, CircleShape), contentAlignment = Alignment.Center) {
                Icon(Icons.Outlined.Check, contentDescription = "Done", tint = HHTheme.colors.success.content, modifier = Modifier.size(12.dp))
            }
            StepState.Active -> CircularProgressIndicator(mark.padding(2.dp), strokeWidth = 2.dp)
            StepState.Failed -> Box(mark.background(HHTheme.colors.danger.container, CircleShape), contentAlignment = Alignment.Center) {
                Icon(Icons.Outlined.Close, contentDescription = "Failed", tint = HHTheme.colors.danger.content, modifier = Modifier.size(12.dp))
            }
            StepState.Pending -> Box(mark.border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape), contentAlignment = Alignment.Center) {
                Text("$number", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (state == StepState.Active) FontWeight.SemiBold else FontWeight.Normal,
            color = when (state) {
                StepState.Pending -> MaterialTheme.colorScheme.onSurfaceVariant
                StepState.Failed -> HHTheme.colors.danger.content
                else -> MaterialTheme.colorScheme.onSurface
            },
        )
    }
}
