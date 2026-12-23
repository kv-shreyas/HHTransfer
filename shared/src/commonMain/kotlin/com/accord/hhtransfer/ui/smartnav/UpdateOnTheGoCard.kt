package com.accord.hhtransfer.ui.smartnav

import com.accord.hhtransfer.domain.model.OsUpdateTarget
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Switch
import androidx.compose.material.icons.outlined.PhonelinkSetup
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.InstallMobile
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.SystemUpdateAlt
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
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
import com.accord.hhtransfer.ui.theme.HHTheme
import com.accord.hhtransfer.ui.theme.Tone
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
import com.accord.hhtransfer.presentation.common.UiText
import com.accord.hhtransfer.presentation.common.asString
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.count_phone
import org.jetbrains.compose.resources.stringResource
import com.accord.hhtransfer.resources.otg_android_installing_smartnav_restarts_when
import com.accord.hhtransfer.resources.otg_android_os
import com.accord.hhtransfer.resources.otg_android_writing_new_os_spare
import com.accord.hhtransfer.resources.otg_apply
import com.accord.hhtransfer.resources.otg_applying_os
import com.accord.hhtransfer.resources.otg_check_versions
import com.accord.hhtransfer.resources.otg_choose_folder
import com.accord.hhtransfer.resources.otg_choose_update_file_first
import com.accord.hhtransfer.resources.otg_each_phone_checks_battery_least
import com.accord.hhtransfer.resources.otg_each_phone_checks_file_battery
import com.accord.hhtransfer.resources.otg_each_phone_then_restarts_into
import com.accord.hhtransfer.resources.otg_failed_phone
import com.accord.hhtransfer.resources.otg_file
import com.accord.hhtransfer.resources.otg_file_ready
import com.accord.hhtransfer.resources.otg_firmware_go
import com.accord.hhtransfer.resources.otg_firmware_update
import com.accord.hhtransfer.resources.otg_flash
import com.accord.hhtransfer.resources.otg_flashes_receiver_firmware_every_ticked
import com.accord.hhtransfer.resources.otg_flashing_receiver
import com.accord.hhtransfer.resources.otg_flashing_receiver_up_about_3
import com.accord.hhtransfer.resources.otg_from_computer
import com.accord.hhtransfer.resources.otg_install
import com.accord.hhtransfer.resources.otg_installing
import com.accord.hhtransfer.resources.otg_installs_smartnav_app_every_ticked
import com.accord.hhtransfer.resources.otg_keep_phones_connected_charged_until
import com.accord.hhtransfer.resources.otg_no_file_yet
import com.accord.hhtransfer.resources.otg_no_os_update_staged
import com.accord.hhtransfer.resources.otg_no_phone_ticked
import com.accord.hhtransfer.resources.otg_no_receiver_firmware_staged
import com.accord.hhtransfer.resources.otg_no_smartnav_apk_staged
import com.accord.hhtransfer.resources.otg_off_waits_next_restart
import com.accord.hhtransfer.resources.otg_options
import com.accord.hhtransfer.resources.otg_os_update
import com.accord.hhtransfer.resources.otg_os_update_go
import com.accord.hhtransfer.resources.otg_phones
import com.accord.hhtransfer.resources.otg_phones_2
import com.accord.hhtransfer.resources.otg_ready_update
import com.accord.hhtransfer.resources.otg_receiver_firmware
import com.accord.hhtransfer.resources.otg_restart_each_phone_afterwards_finish
import com.accord.hhtransfer.resources.otg_restart_into_new_os_when
import com.accord.hhtransfer.resources.otg_smartnav_app
import com.accord.hhtransfer.resources.otg_smartnav_closes_restarts_each_phone
import com.accord.hhtransfer.resources.otg_smartnav_update
import com.accord.hhtransfer.resources.otg_staged
import com.accord.hhtransfer.resources.otg_tick_target_phone_first
import com.accord.hhtransfer.resources.otg_update
import com.accord.hhtransfer.resources.otg_update_2
import com.accord.hhtransfer.resources.otg_update_file
import com.accord.hhtransfer.resources.otg_update_firmware
import com.accord.hhtransfer.resources.otg_update_firmware_2
import com.accord.hhtransfer.resources.otg_update_go
import com.accord.hhtransfer.resources.otg_update_os
import com.accord.hhtransfer.resources.otg_update_os_2
import com.accord.hhtransfer.resources.otg_update_os_3
import com.accord.hhtransfer.resources.otg_update_phone
import com.accord.hhtransfer.resources.otg_update_receiver_firmware
import com.accord.hhtransfer.resources.otg_update_smartnav
import com.accord.hhtransfer.resources.otg_updated
import com.accord.hhtransfer.resources.otg_updating
import com.accord.hhtransfer.resources.otg_use_staged
import com.accord.hhtransfer.resources.otg_app_not_installed
import com.accord.hhtransfer.resources.otg_app_version
import com.accord.hhtransfer.resources.otg_app_version_unknown
import com.accord.hhtransfer.resources.otg_choose_file
import com.accord.hhtransfer.resources.otg_gnss_receiver
import com.accord.hhtransfer.resources.otg_os_description
import com.accord.hhtransfer.resources.otg_os_payload_goes_to
import com.accord.hhtransfer.resources.otg_os_pending_restart
import com.accord.hhtransfer.resources.otg_os_unreachable
import com.accord.hhtransfer.resources.otg_os_version_unknown
import com.accord.hhtransfer.resources.otg_os_version_unknown_yet

/**
 * The "on the Go" updates: the staged SmartNav app, the staged receiver firmware, and the staged A/B
 * OS update, each put on every ticked phone at once by the HHTransfer app, with nobody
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

    state.blockedByTransfer?.let { blocked ->
        TransferInProgressDialog(
            busy = blocked.busy,
            action = when (blocked.kind) {
                UpdateKind.App -> stringResource(Res.string.otg_smartnav_update)
                UpdateKind.Firmware -> stringResource(Res.string.otg_firmware_update)
                UpdateKind.Os -> stringResource(Res.string.otg_os_update)
            },
            onClose = viewModel::dismissBlockedByTransfer,
        )
    }

    state.confirm?.let { pending ->
        val file = when (pending.kind) {
            UpdateKind.App -> appFile
            UpdateKind.Firmware -> firmwareFile
            UpdateKind.Os -> osFile
        }
        val details = listOfNotNull(file?.let { stringResource(Res.string.otg_file, it.name, formatter.size(it.sizeBytes)) }) + pending.devices.map { it.label }
        when (pending.kind) {
            UpdateKind.App -> ConfirmDialog(
                title = stringResource(Res.string.otg_update_smartnav, countOf(Res.plurals.count_phone, pending.devices.size)),
                body = stringResource(Res.string.otg_smartnav_closes_restarts_each_phone),
                details = details,
                confirmLabel = stringResource(Res.string.otg_update),
                icon = Icons.Outlined.SystemUpdateAlt,
                onResult = viewModel::confirm,
            )
            UpdateKind.Firmware -> ConfirmDialog(
                title = stringResource(Res.string.otg_update_receiver_firmware, countOf(Res.plurals.count_phone, pending.devices.size)),
                body = stringResource(Res.string.otg_each_phone_checks_file_battery),
                details = details,
                confirmLabel = stringResource(Res.string.otg_update_firmware),
                icon = Icons.Outlined.Memory,
                onResult = viewModel::confirm,
            )
            UpdateKind.Os -> ConfirmDialog(
                title = stringResource(Res.string.otg_update_os, countOf(Res.plurals.count_phone, pending.devices.size)),
                body = stringResource(Res.string.otg_each_phone_checks_battery_least) + " " +
                    (if (state.restartWhenDone) stringResource(Res.string.otg_each_phone_then_restarts_into) + " " else stringResource(Res.string.otg_restart_each_phone_afterwards_finish) + " ") +
                    stringResource(Res.string.otg_keep_phones_connected_charged_until),
                details = details + listOf(stringResource(Res.string.otg_os_payload_goes_to, OsUpdateTarget.DIRECTORY)),
                confirmLabel = stringResource(Res.string.otg_update_os_2),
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
            title = stringResource(Res.string.otg_update_go),
            tabLabel = stringResource(Res.string.otg_smartnav_app),
            description = stringResource(Res.string.otg_installs_smartnav_app_every_ticked),
            file = appFile,
            fromComputer = UpdateKind.App in state.chosenFiles,
            pickError = state.pickErrors[UpdateKind.App],
            fileIcon = Icons.Outlined.InstallMobile,
            missing = stringResource(Res.string.otg_no_smartnav_apk_staged),
            phoneDetail = { device ->
                val app = state.installed[device.id]
                when {
                    app == null -> stringResource(Res.string.otg_app_version_unknown)
                    !app.installed -> stringResource(Res.string.otg_app_not_installed)
                    else -> stringResource(Res.string.otg_app_version, app.versionName, app.versionCode)
                }
            },
            progressOf = state::progressOf,
            workingLabel = stringResource(Res.string.otg_installing),
            installStep = stringResource(Res.string.otg_install),
            installHint = stringResource(Res.string.otg_android_installing_smartnav_restarts_when),
            onCheck = { viewModel.checkVersions(targets) },
            primaryLabel = if (targets.size == 1) stringResource(Res.string.otg_update_phone) else stringResource(Res.string.otg_update_2, countOf(Res.plurals.count_phone, targets.size)),
            onChooseFile = { viewModel.chooseFile(UpdateKind.App) },
            onUseStaged = { viewModel.clearChosenFile(UpdateKind.App) },
            onPrimary = { appFile?.let { viewModel.askUpdate(targets, it.path) } },
        ),
        OnTheGoSpec(
            kind = UpdateKind.Firmware,
            icon = Icons.Outlined.Memory,
            tone = HHTheme.colors.mapsTile,
            title = stringResource(Res.string.otg_firmware_go),
            tabLabel = stringResource(Res.string.otg_receiver_firmware),
            description = stringResource(Res.string.otg_flashes_receiver_firmware_every_ticked),
            file = firmwareFile,
            fromComputer = UpdateKind.Firmware in state.chosenFiles,
            pickError = state.pickErrors[UpdateKind.Firmware],
            fileIcon = Icons.Outlined.Memory,
            missing = stringResource(Res.string.otg_no_receiver_firmware_staged),
            phoneDetail = { stringResource(Res.string.otg_gnss_receiver) },
            progressOf = state::firmwareProgressOf,
            workingLabel = stringResource(Res.string.otg_flashing_receiver),
            installStep = stringResource(Res.string.otg_flash),
            installHint = stringResource(Res.string.otg_flashing_receiver_up_about_3),
            onCheck = null,
            primaryLabel = if (targets.size == 1) stringResource(Res.string.otg_update_firmware) else stringResource(Res.string.otg_update_firmware_2, countOf(Res.plurals.count_phone, targets.size)),
            onChooseFile = { viewModel.chooseFile(UpdateKind.Firmware) },
            onUseStaged = { viewModel.clearChosenFile(UpdateKind.Firmware) },
            onPrimary = { firmwareFile?.let { viewModel.askFirmwareUpdate(targets, it.path) } },
        ),
        OnTheGoSpec(
            kind = UpdateKind.Os,
            icon = Icons.Outlined.PhonelinkSetup,
            tone = HHTheme.colors.updatesTile,
            title = stringResource(Res.string.otg_os_update_go),
            tabLabel = stringResource(Res.string.otg_android_os),
            description = stringResource(Res.string.otg_os_description),
            file = osFile?.copy(name = "payload.bin + payload_properties.txt"),
            fromComputer = UpdateKind.Os in state.chosenFiles,
            pickError = state.pickErrors[UpdateKind.Os],
            fileIcon = Icons.Outlined.PhonelinkSetup,
            missing = stringResource(Res.string.otg_no_os_update_staged),
            phoneDetail = { device ->
                val check = state.osChecks[device.id]
                when {
                    check == null -> stringResource(Res.string.otg_os_version_unknown_yet)
                    !check.reachable -> stringResource(Res.string.otg_os_unreachable, check.message)
                    check.pendingRestart -> stringResource(Res.string.otg_os_pending_restart, check.osVersion)
                    else -> check.osVersion.ifEmpty { stringResource(Res.string.otg_os_version_unknown) }
                }
            },
            progressOf = state::osProgressOf,
            workingLabel = stringResource(Res.string.otg_applying_os),
            installStep = stringResource(Res.string.otg_apply),
            installHint = stringResource(Res.string.otg_android_writing_new_os_spare),
            onCheck = { viewModel.checkOs(targets) },
            primaryLabel = if (targets.size == 1) stringResource(Res.string.otg_update_os_2) else stringResource(Res.string.otg_update_os_3, countOf(Res.plurals.count_phone, targets.size)),
            onChooseFile = { viewModel.chooseFile(UpdateKind.Os) },
            onUseStaged = { viewModel.clearChosenFile(UpdateKind.Os) },
            onPrimary = { osFile?.let { viewModel.askOsUpdate(targets, it.path) } },
            chooseLabel = stringResource(Res.string.otg_choose_folder),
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
                        Text(stringResource(Res.string.otg_restart_into_new_os_when), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                        Muted(stringResource(Res.string.otg_off_waits_next_restart))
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
    val pickError: UiText?,
    val fileIcon: ImageVector,
    val missing: String,
    val phoneDetail: @Composable (UsbDevice) -> String,
    val progressOf: (String) -> PhoneUpdate,
    val workingLabel: String,
    val installStep: String,
    val installHint: String,
    val onCheck: (() -> Unit)?,
    val primaryLabel: String,
    val onChooseFile: () -> Unit,
    val onUseStaged: () -> Unit,
    val onPrimary: () -> Unit,
    /** The choose button's label; "Choose file…" when not set. */
    val chooseLabel: String? = null,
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
                    KindStatus.Running -> Pill(stringResource(Res.string.otg_updating), HHTheme.colors.info, dot = true)
                    KindStatus.Failed -> Pill(stringResource(Res.string.otg_failed_phone), HHTheme.colors.danger, dot = true)
                    KindStatus.Done -> Pill(stringResource(Res.string.otg_updated), HHTheme.colors.success, icon = Icons.Outlined.CheckCircle)
                    KindStatus.Ready -> Pill(stringResource(Res.string.otg_file_ready), HHTheme.colors.neutral, dot = true)
                    KindStatus.Missing -> Pill(stringResource(Res.string.otg_no_file_yet), HHTheme.colors.warning)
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
                    Text(spec.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.surfaceContainer)
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
                    FieldRow(stringResource(Res.string.otg_update_file), wide) { FileBox(spec, busy, formatter) }
                    spec.options?.let { options -> FieldRow(stringResource(Res.string.otg_options), wide) { options() } }
                    FieldRow(if (targets.isEmpty()) stringResource(Res.string.otg_phones) else stringResource(Res.string.otg_phones_2, targets.size), wide) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            RunSummary(targets.map { spec.progressOf(it.id) })
                            if (targets.isEmpty()) {
                                Muted(stringResource(Res.string.otg_no_phone_ticked), Modifier.padding(top = 10.dp))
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
            spec.file?.let { stringResource(Res.string.otg_ready_update, countOf(Res.plurals.count_phone, targets.size)) } ?: stringResource(Res.string.otg_choose_update_file_first),
            if (targets.isEmpty()) stringResource(Res.string.otg_tick_target_phone_first) else null,
        ) {
            spec.onCheck?.let { SecondaryButton(stringResource(Res.string.otg_check_versions), it, enabled = targets.isNotEmpty() && !busy, icon = Icons.Outlined.Refresh) }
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
                        Pill(if (spec.fromComputer) stringResource(Res.string.otg_from_computer) else stringResource(Res.string.otg_staged), if (spec.fromComputer) HHTheme.colors.info else HHTheme.colors.neutral)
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
            if (spec.fromComputer) SecondaryButton(stringResource(Res.string.otg_use_staged), spec.onUseStaged, enabled = !busy)
            SecondaryButton(spec.chooseLabel ?: stringResource(Res.string.otg_choose_file), spec.onChooseFile, enabled = !busy, icon = Icons.Outlined.FolderOpen)
        }
        spec.pickError?.let { Text(it.asString(), style = MaterialTheme.typography.bodySmall, color = HHTheme.colors.danger.content) }
    }
}

private val FORM_MIN_WIDTH = 720.dp
