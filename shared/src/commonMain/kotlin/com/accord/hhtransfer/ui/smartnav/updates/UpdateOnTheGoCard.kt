package com.accord.hhtransfer.ui.smartnav.updates

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.PhonelinkSetup
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.SystemUpdateAlt
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.accord.hhtransfer.domain.model.LocalFile
import com.accord.hhtransfer.domain.model.OsUpdateTarget
import com.accord.hhtransfer.domain.model.UpdateRules
import com.accord.hhtransfer.domain.model.UsbDevice
import com.accord.hhtransfer.presentation.common.asString
import com.accord.hhtransfer.presentation.port.DisplayFormatter
import com.accord.hhtransfer.presentation.updates.AppUpdateUiState
import com.accord.hhtransfer.presentation.updates.AppUpdateViewModel
import com.accord.hhtransfer.presentation.updates.DeviceUpdate
import com.accord.hhtransfer.presentation.updates.UpdateKind
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.count_device
import com.accord.hhtransfer.resources.count_device
import com.accord.hhtransfer.resources.otg_android_installing_smartnav_restarts_when
import com.accord.hhtransfer.resources.otg_android_os
import com.accord.hhtransfer.resources.otg_android_writing_new_os_spare
import com.accord.hhtransfer.resources.otg_apply
import com.accord.hhtransfer.resources.otg_applying_os
import com.accord.hhtransfer.resources.otg_check_versions
import com.accord.hhtransfer.resources.otg_choose_file
import com.accord.hhtransfer.resources.otg_choose_folder
import com.accord.hhtransfer.resources.otg_each_device_checks_battery_least
import com.accord.hhtransfer.resources.otg_each_device_checks_file_battery
import com.accord.hhtransfer.resources.otg_each_device_then_restarts_into
import com.accord.hhtransfer.resources.otg_file
import com.accord.hhtransfer.resources.otg_firmware_update
import com.accord.hhtransfer.resources.otg_flash
import com.accord.hhtransfer.resources.otg_flashing_receiver
import com.accord.hhtransfer.resources.otg_flashing_receiver_up_about_3
import com.accord.hhtransfer.resources.otg_install
import com.accord.hhtransfer.resources.otg_installing
import com.accord.hhtransfer.resources.otg_keep_devices_connected_charged_until
import com.accord.hhtransfer.resources.otg_no_file_yet
import com.accord.hhtransfer.resources.otg_no_os_update_staged
import com.accord.hhtransfer.resources.otg_no_receiver_firmware_staged
import com.accord.hhtransfer.resources.otg_no_smartnav_apk_staged
import com.accord.hhtransfer.resources.otg_os_payload_goes_to
import com.accord.hhtransfer.resources.otg_os_update
import com.accord.hhtransfer.resources.otg_receiver_firmware
import com.accord.hhtransfer.resources.otg_restart_each_device_afterwards_finish
import com.accord.hhtransfer.resources.otg_smartnav_app
import com.accord.hhtransfer.resources.otg_smartnav_closes_restarts_each_device
import com.accord.hhtransfer.resources.otg_smartnav_update
import com.accord.hhtransfer.resources.otg_update
import com.accord.hhtransfer.resources.otg_update_firmware
import com.accord.hhtransfer.resources.otg_update_os
import com.accord.hhtransfer.resources.otg_update_os_2
import com.accord.hhtransfer.resources.otg_update_receiver_firmware
import com.accord.hhtransfer.resources.otg_update_smartnav
import com.accord.hhtransfer.resources.up_clear_first
import com.accord.hhtransfer.resources.up_clear_first_on
import com.accord.hhtransfer.resources.up_clear_first_off
import com.accord.hhtransfer.resources.up_check_battery
import com.accord.hhtransfer.resources.up_check_file
import com.accord.hhtransfer.resources.up_check_free_space
import com.accord.hhtransfer.resources.up_check_signing
import com.accord.hhtransfer.resources.up_check_smartnav_closes
import com.accord.hhtransfer.resources.up_check_smartnav_restarts
import com.accord.hhtransfer.resources.up_check_versions
import com.accord.hhtransfer.resources.up_chosen_meta
import com.accord.hhtransfer.resources.up_drop_folder
import com.accord.hhtransfer.resources.up_drop_release
import com.accord.hhtransfer.resources.up_drop_replace
import com.accord.hhtransfer.resources.up_duration_app
import com.accord.hhtransfer.resources.up_duration_firmware
import com.accord.hhtransfer.resources.up_duration_os
import com.accord.hhtransfer.resources.up_flash
import com.accord.hhtransfer.resources.up_install_on
import com.accord.hhtransfer.resources.up_no_taps
import com.accord.hhtransfer.resources.up_on_the_go
import com.accord.hhtransfer.resources.up_progress
import com.accord.hhtransfer.resources.up_ready_count
import com.accord.hhtransfer.resources.up_restart_applied
import com.accord.hhtransfer.resources.up_restart_applied_off
import com.accord.hhtransfer.resources.up_staged_meta
import com.accord.hhtransfer.resources.up_update_os_on
import com.accord.hhtransfer.resources.up_remove_file
import com.accord.hhtransfer.ui.components.fileDropTarget
import com.accord.hhtransfer.ui.smartnav.common.ConfirmDialog
import com.accord.hhtransfer.ui.smartnav.common.FormButton
import com.accord.hhtransfer.ui.smartnav.common.FormButtonStyle
import com.accord.hhtransfer.ui.smartnav.common.HeroColors
import com.accord.hhtransfer.ui.smartnav.common.ListCaption
import com.accord.hhtransfer.ui.smartnav.common.TransferInProgressDialog
import com.accord.hhtransfer.ui.smartnav.common.countOf
import com.accord.hhtransfer.ui.theme.CodeTextStyle
import com.accord.hhtransfer.ui.theme.HHTheme
import com.accord.hhtransfer.ui.theme.brandHeadingFont
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** The package an "on the Go" update installs: its tile's icon and name, and how long one takes. */
internal val UpdateKind.icon: ImageVector
    get() = when (this) {
        UpdateKind.App -> Icons.Outlined.TaskAlt
        UpdateKind.Firmware -> Icons.Outlined.Memory
        UpdateKind.Os -> Icons.Outlined.PhonelinkSetup
    }

internal val UpdateKind.nameRes: StringResource
    get() = when (this) {
        UpdateKind.App -> Res.string.otg_smartnav_app
        UpdateKind.Firmware -> Res.string.otg_receiver_firmware
        UpdateKind.Os -> Res.string.otg_android_os
    }

private val UpdateKind.durationRes: StringResource
    get() = when (this) {
        UpdateKind.App -> Res.string.up_duration_app
        UpdateKind.Firmware -> Res.string.up_duration_firmware
        UpdateKind.Os -> Res.string.up_duration_os
    }

private val UpdateKind.missingRes: StringResource
    get() = when (this) {
        UpdateKind.App -> Res.string.otg_no_smartnav_apk_staged
        UpdateKind.Firmware -> Res.string.otg_no_receiver_firmware_staged
        UpdateKind.Os -> Res.string.otg_no_os_update_staged
    }

/** The update's progress on [deviceId]. */
internal fun AppUpdateUiState.progressFor(kind: UpdateKind, deviceId: String): DeviceUpdate = when (kind) {
    UpdateKind.App -> progressOf(deviceId)
    UpdateKind.Firmware -> firmwareProgressOf(deviceId)
    UpdateKind.Os -> osProgressOf(deviceId)
}

/** A pre-check the page can tell ahead of the device: met, not met, or left to the device itself. */
internal enum class CheckState { Met, NotMet, OnDevice }

internal class PreCheck(val label: String, val state: CheckState)

/**
 * Update on the Go: the three packages as tiles, and for the chosen one its file (staged, or chosen
 * from this computer), what can be checked before it starts, and the button that runs it on the
 * ticked devices that are ready. While it runs, each device's progress shows under it.
 */
@Composable
internal fun OnTheGoSection(
    kind: UpdateKind,
    onKind: (UpdateKind) -> Unit,
    /** The staged file of each package: for the OS, its payload.bin when payload_properties.txt is next to it. */
    staged: Map<UpdateKind, LocalFile?>,
    /** Deletes [UpdateKind]'s staged file(s) from its package. */
    onRemoveStaged: (UpdateKind) -> Unit,
    updates: AppUpdateUiState,
    appUpdates: AppUpdateViewModel,
    targets: List<UsbDevice>,
    /** The ticked devices an update started now would run on. */
    ready: List<UsbDevice>,
    batteryOf: (String) -> Int?,
    versionOf: @Composable (UpdateKind, UsbDevice) -> String,
    onCheckVersions: () -> Unit,
    formatter: DisplayFormatter,
) {
    val file = updates.fileFor(kind, staged[kind])
    val busy = updates.isBusy
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        SectionTitle(stringResource(Res.string.up_on_the_go), stringResource(Res.string.up_no_taps))
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min).selectableGroup(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            UpdateKind.entries.forEach { entry ->
                KindTile(entry, updates.fileFor(entry, staged[entry]), entry == kind, Modifier.weight(1f).fillMaxHeight()) { onKind(entry) }
            }
        }
        val colors = MaterialTheme.colorScheme
        val shape = RoundedCornerShape(20.dp)
        Column(Modifier.fillMaxWidth().clip(shape).background(colors.surfaceContainerLowest).border(1.dp, colors.outlineVariant, shape)) {
            FileRow(kind, file, kind in updates.chosenFiles, updates, appUpdates, busy, formatter) { onRemoveStaged(kind) }
            HorizontalDivider(color = colors.outlineVariant)
            ActionBar(kind, file, updates, appUpdates, targets, ready, batteryOf, onCheckVersions, busy)
            ProgressList(kind, updates, targets, versionOf, formatter)
        }
    }
}

/** A section's heading with its pill: "Update on the Go · No taps on the device". */
@Composable
internal fun SectionTitle(title: String, pill: String) {
    val tone = HHTheme.colors.success
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, fontFamily = brandHeadingFont(), fontSize = 24.sp, fontWeight = FontWeight.SemiBold)
        Text(
            pill,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = tone.content,
            modifier = Modifier.background(tone.container, RoundedCornerShape(999.dp)).padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}

/** One package to choose: its icon, name and file. The chosen one is outlined in the accent and its icon goes dark. */
@Composable
private fun KindTile(kind: UpdateKind, file: LocalFile?, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(18.dp)
    Row(
        modifier.clip(shape).background(colors.surfaceContainerLowest)
            .border(if (selected) 2.dp else 1.dp, if (selected) colors.primary else colors.outlineVariant, shape)
            .selectable(selected, role = Role.Tab, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(44.dp).background(if (selected) HeroColors.Ink else colors.surfaceContainer, RoundedCornerShape(14.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(kind.icon, contentDescription = null, tint = if (selected) Color.White else colors.onSurface, modifier = Modifier.size(21.dp))
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(stringResource(kind.nameRes), fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                file?.let { displayName(kind, it) } ?: stringResource(Res.string.otg_no_file_yet),
                style = CodeTextStyle.copy(fontSize = 12.sp),
                color = if (file == null) HHTheme.colors.warning.content else colors.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** An OS update is the pair, payload.bin with payload_properties.txt; the others are their one file. */
private fun displayName(kind: UpdateKind, file: LocalFile): String =
    if (kind == UpdateKind.Os) "${OsUpdateTarget.PAYLOAD} + ${OsUpdateTarget.PROPERTIES}" else file.name

/**
 * The file that goes on the devices, in a dashed box, with where it comes from and the buttons to change it.
 * Its × takes it away: one chosen on this computer is forgotten (the staged one, if any, shows again), a
 * staged one is deleted from its package, as a push package row's × does.
 */
@Composable
private fun FileRow(
    kind: UpdateKind,
    file: LocalFile?,
    fromComputer: Boolean,
    updates: AppUpdateUiState,
    appUpdates: AppUpdateViewModel,
    busy: Boolean,
    formatter: DisplayFormatter,
    onRemoveStaged: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    // A file (for the OS, its folder) dragged onto the box replaces the one shown.
    var hovering by remember { mutableStateOf(false) }
    Column(Modifier.padding(horizontal = 20.dp, vertical = 18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            Modifier.fillMaxWidth()
                .fileDropTarget(enabled = !busy, onHover = { hovering = it }) { appUpdates.useDroppedFiles(kind, it) }
                .background(if (hovering) colors.primaryContainer else colors.surfaceContainerLow, RoundedCornerShape(14.dp))
                .dashedBorder(if (hovering) colors.primary else colors.outline.copy(alpha = 0.6f), 14.dp, if (hovering) 2.dp else 1.5.dp)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(40.dp).background(colors.surfaceContainerLowest, RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
                Icon(Icons.Outlined.Description, contentDescription = null, tint = colors.onSurface, modifier = Modifier.size(18.dp))
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                if (file != null) {
                    Text(displayName(kind, file), style = CodeTextStyle.copy(fontSize = 15.sp, fontWeight = FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    val size = formatter.size(file.sizeBytes)
                    val duration = stringResource(kind.durationRes)
                    Text(
                        if (fromComputer) stringResource(Res.string.up_chosen_meta, size, duration) else stringResource(Res.string.up_staged_meta, size, duration),
                        fontSize = 12.sp,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                } else {
                    Text(stringResource(kind.missingRes), fontSize = 14.sp, color = HHTheme.colors.warning.content)
                }
            }
            Text(
                stringResource(
                    when {
                        hovering -> Res.string.up_drop_release
                        kind == UpdateKind.Os -> Res.string.up_drop_folder
                        else -> Res.string.up_drop_replace
                    },
                ),
                fontSize = 12.sp,
                fontWeight = if (hovering) FontWeight.SemiBold else FontWeight.Normal,
                color = if (hovering) colors.primary else colors.onSurfaceVariant,
                maxLines = 1,
            )
            FormButton(
                stringResource(if (kind == UpdateKind.Os) Res.string.otg_choose_folder else Res.string.otg_choose_file),
                { appUpdates.chooseFile(kind) },
                icon = Icons.Outlined.FolderOpen,
                enabled = !busy,
                height = 38.dp,
            )
            if (file != null) {
                SquareIconButton(
                    Icons.Outlined.Close, stringResource(Res.string.up_remove_file, displayName(kind, file)), 38.dp, bordered = true, enabled = !busy,
                    onClick = { if (fromComputer) appUpdates.clearChosenFile(kind) else onRemoveStaged() },
                )
            }
        }
        updates.pickErrors[kind]?.let { Text(it.asString(), fontSize = 12.sp, color = HHTheme.colors.danger.content) }
    }
}

/**
 * How many ticked devices are ready and what was checked, then (for the OS) whether to restart into
 * it, Check versions, and the button that starts the update on the ready devices.
 */
@Composable
private fun ActionBar(
    kind: UpdateKind,
    file: LocalFile?,
    updates: AppUpdateUiState,
    appUpdates: AppUpdateViewModel,
    targets: List<UsbDevice>,
    ready: List<UsbDevice>,
    batteryOf: (String) -> Int?,
    onCheckVersions: () -> Unit,
    busy: Boolean,
) {
    val colors = MaterialTheme.colorScheme
    val checks = preChecks(kind, file, updates, targets, batteryOf)
    Row(
        Modifier.fillMaxWidth().background(colors.surfaceContainerLow).padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(stringResource(Res.string.up_ready_count, ready.size, targets.size), fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                checks.forEach { CheckChip(it) }
            }
        }
        ClearFirstSwitch(updates.clearFirst, enabled = !busy, folders = kind.deviceFolder, onChange = appUpdates::setClearFirst)
        if (kind == UpdateKind.Os) {
            Row(
                Modifier.clip(RoundedCornerShape(10.dp))
                    .toggleable(updates.restartWhenDone, enabled = !busy, role = Role.Switch, onValueChange = appUpdates::setRestartWhenDone)
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Switch(updates.restartWhenDone, onCheckedChange = null, enabled = !busy)
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(stringResource(Res.string.up_restart_applied), fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    if (!updates.restartWhenDone) Text(stringResource(Res.string.up_restart_applied_off), fontSize = 12.sp, color = colors.onSurfaceVariant)
                }
            }
        }
        FormButton(stringResource(Res.string.otg_check_versions), onCheckVersions, icon = Icons.Outlined.Refresh, enabled = targets.isNotEmpty() && !busy, height = 44.dp)
        val devices = countOf(Res.plurals.count_device, ready.size)
        FormButton(
            when (kind) {
                UpdateKind.App -> stringResource(Res.string.up_install_on, devices)
                UpdateKind.Firmware -> stringResource(Res.string.up_flash, devices)
                UpdateKind.Os -> stringResource(Res.string.up_update_os_on, devices)
            },
            {
                if (file != null) when (kind) {
                    UpdateKind.App -> appUpdates.askUpdate(ready, file.path)
                    UpdateKind.Firmware -> appUpdates.askFirmwareUpdate(ready, file.path)
                    UpdateKind.Os -> appUpdates.askOsUpdate(ready, file.path)
                }
            },
            icon = Icons.Outlined.Download,
            enabled = file != null && ready.isNotEmpty() && !busy,
            busy = busy,
            style = FormButtonStyle.Dark,
            height = 44.dp,
        )
    }
}

/** What the page can tell before an update starts; the rest each device checks for itself. */
@Composable
private fun preChecks(kind: UpdateKind, file: LocalFile?, updates: AppUpdateUiState, targets: List<UsbDevice>, batteryOf: (String) -> Int?): List<PreCheck> {
    val fileCheck = PreCheck(stringResource(Res.string.up_check_file), if (file != null) CheckState.Met else CheckState.NotMet)
    val batteries = targets.map { batteryOf(it.id) }
    val battery = PreCheck(
        stringResource(Res.string.up_check_battery, UpdateRules.MIN_BATTERY_PERCENT),
        when {
            batteries.any { !UpdateRules.hasBatteryFor(it) } -> CheckState.NotMet
            batteries.isNotEmpty() && batteries.all { it != null } -> CheckState.Met
            else -> CheckState.OnDevice
        },
    )
    return when (kind) {
        UpdateKind.App -> listOf(
            fileCheck,
            PreCheck(
                stringResource(Res.string.up_check_versions),
                if (targets.isNotEmpty() && targets.all { updates.installed[it.id] != null }) CheckState.Met else CheckState.OnDevice,
            ),
            PreCheck(stringResource(Res.string.up_check_signing), CheckState.OnDevice),
            PreCheck(stringResource(Res.string.up_check_smartnav_restarts), CheckState.OnDevice),
        )
        UpdateKind.Firmware -> listOf(fileCheck, battery, PreCheck(stringResource(Res.string.up_check_smartnav_closes), CheckState.OnDevice))
        UpdateKind.Os -> listOf(fileCheck, battery, PreCheck(stringResource(Res.string.up_check_free_space, "5 GB"), CheckState.OnDevice))
    }
}

@Composable
internal fun CheckChip(check: PreCheck) {
    val (icon, color) = when (check.state) {
        CheckState.Met -> Icons.Outlined.Check to MaterialTheme.colorScheme.primary
        CheckState.NotMet -> Icons.Outlined.WarningAmber to HHTheme.colors.danger.content
        CheckState.OnDevice -> Icons.Outlined.Info to MaterialTheme.colorScheme.onSurfaceVariant
    }
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(13.dp))
        Text(check.label, fontSize = 12.sp, color = color, fontWeight = if (check.state == CheckState.NotMet) FontWeight.SemiBold else FontWeight.Normal)
    }
}

/** While an update runs (and after it, until the next), each ticked device's steps and progress. */
@Composable
private fun ProgressList(
    kind: UpdateKind,
    updates: AppUpdateUiState,
    targets: List<UsbDevice>,
    versionOf: @Composable (UpdateKind, UsbDevice) -> String,
    formatter: DisplayFormatter,
) {
    val inRun = targets.filter { updates.progressFor(kind, it.id).let { p -> p.stage != null || p is DeviceUpdate.Updated } }
    if (inRun.isEmpty()) return
    val (working, step, hint) = when (kind) {
        UpdateKind.App -> Triple(Res.string.otg_installing, Res.string.otg_install, Res.string.otg_android_installing_smartnav_restarts_when)
        UpdateKind.Firmware -> Triple(Res.string.otg_flashing_receiver, Res.string.otg_flash, Res.string.otg_flashing_receiver_up_about_3)
        UpdateKind.Os -> Triple(Res.string.otg_applying_os, Res.string.otg_apply, Res.string.otg_android_writing_new_os_spare)
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    Column(Modifier.padding(horizontal = 20.dp, vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        ListCaption(stringResource(Res.string.up_progress))
        RunSummary(inRun.map { updates.progressFor(kind, it.id) })
        inRun.forEachIndexed { index, device ->
            if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.surfaceContainer)
            DeviceRow(device, versionOf(kind, device), updates.progressFor(kind, device.id), stringResource(working), stringResource(step), stringResource(hint), kind.deviceFolder, formatter)
        }
    }
}

/** The "are you sure" for an update about to start, and the note when a target is busy transferring. */
@Composable
internal fun UpdateDialogs(updates: AppUpdateUiState, appUpdates: AppUpdateViewModel, staged: Map<UpdateKind, LocalFile?>, formatter: DisplayFormatter) {
    updates.blockedByTransfer?.let { blocked ->
        TransferInProgressDialog(
            busy = blocked.busy,
            action = when (blocked.kind) {
                UpdateKind.App -> stringResource(Res.string.otg_smartnav_update)
                UpdateKind.Firmware -> stringResource(Res.string.otg_firmware_update)
                UpdateKind.Os -> stringResource(Res.string.otg_os_update)
            },
            onClose = appUpdates::dismissBlockedByTransfer,
        )
    }
    val pending = updates.confirm ?: return
    val file = updates.fileFor(pending.kind, staged[pending.kind])
    val details = listOfNotNull(file?.let { stringResource(Res.string.otg_file, displayName(pending.kind, it), formatter.size(it.sizeBytes)) }) + pending.devices.map { it.label }
    val devices = countOf(Res.plurals.count_device, pending.devices.size)
    when (pending.kind) {
        UpdateKind.App -> ConfirmDialog(
            title = stringResource(Res.string.otg_update_smartnav, devices),
            body = stringResource(Res.string.otg_smartnav_closes_restarts_each_device),
            details = details,
            confirmLabel = stringResource(Res.string.otg_update),
            icon = Icons.Outlined.SystemUpdateAlt,
            onResult = appUpdates::confirm,
        )
        UpdateKind.Firmware -> ConfirmDialog(
            title = stringResource(Res.string.otg_update_receiver_firmware, devices),
            body = stringResource(Res.string.otg_each_device_checks_file_battery),
            details = details,
            confirmLabel = stringResource(Res.string.otg_update_firmware),
            icon = Icons.Outlined.Memory,
            onResult = appUpdates::confirm,
        )
        UpdateKind.Os -> ConfirmDialog(
            title = stringResource(Res.string.otg_update_os, devices),
            body = stringResource(Res.string.otg_each_device_checks_battery_least) + " " +
                stringResource(if (updates.restartWhenDone) Res.string.otg_each_device_then_restarts_into else Res.string.otg_restart_each_device_afterwards_finish) + " " +
                stringResource(Res.string.otg_keep_devices_connected_charged_until),
            details = details + listOf(stringResource(Res.string.otg_os_payload_goes_to, OsUpdateTarget.DIRECTORY)),
            confirmLabel = stringResource(Res.string.otg_update_os_2),
            icon = Icons.Outlined.PhonelinkSetup,
            onResult = appUpdates::confirm,
        )
    }
}

/** "Clear the folder first", as a switch like the OS restart one, naming the device [folders] it empties. */
@Composable
internal fun ClearFirstSwitch(on: Boolean, enabled: Boolean, folders: String, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.clip(RoundedCornerShape(10.dp))
            .toggleable(on, enabled = enabled, role = Role.Switch, onValueChange = onChange)
            .padding(horizontal = 6.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Switch(on, onCheckedChange = null, enabled = enabled)
        Column(Modifier.widthIn(max = 260.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(stringResource(Res.string.up_clear_first), fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Text(
                stringResource(if (on) Res.string.up_clear_first_on else Res.string.up_clear_first_off, folders),
                fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** A dashed outline, as the design draws a place to put a file. */
internal fun Modifier.dashedBorder(color: Color, radius: Dp, width: Dp = 1.5.dp): Modifier = drawBehind {
    val stroke = width.toPx()
    drawRoundRect(
        color = color,
        topLeft = Offset(stroke / 2, stroke / 2),
        size = Size(size.width - stroke, size.height - stroke),
        cornerRadius = CornerRadius(radius.toPx()),
        style = Stroke(width = stroke, pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx()))),
    )
}
