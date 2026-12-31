package com.accord.hhtransfer.ui.smartnav.updates

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.BatteryStd
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.accord.hhtransfer.domain.model.AppUpdateTarget
import com.accord.hhtransfer.domain.model.FileExtensions
import com.accord.hhtransfer.domain.model.LocalFile
import com.accord.hhtransfer.domain.model.OsUpdateTarget
import com.accord.hhtransfer.domain.model.SmartNavPackage
import com.accord.hhtransfer.domain.model.UpdateRules
import com.accord.hhtransfer.domain.model.UsbDevice
import com.accord.hhtransfer.presentation.common.asString
import com.accord.hhtransfer.presentation.common.labelRes
import com.accord.hhtransfer.presentation.devicemanagement.DeviceInfoUiState
import com.accord.hhtransfer.presentation.devicemanagement.DeviceInfoViewModel
import com.accord.hhtransfer.presentation.port.DisplayFormatter
import com.accord.hhtransfer.presentation.port.LocalPath
import com.accord.hhtransfer.presentation.smartnav.SmartNavTask
import com.accord.hhtransfer.presentation.smartnav.SmartNavUiState
import com.accord.hhtransfer.presentation.smartnav.SmartNavViewModel
import com.accord.hhtransfer.presentation.updates.AppUpdateUiState
import com.accord.hhtransfer.presentation.updates.AppUpdateViewModel
import com.accord.hhtransfer.presentation.updates.DeviceReadiness
import com.accord.hhtransfer.presentation.updates.UpdateKind
import com.accord.hhtransfer.presentation.updates.readinessOf
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.common_status
import com.accord.hhtransfer.resources.count_device
import com.accord.hhtransfer.resources.count_file
import com.accord.hhtransfer.resources.count_package
import com.accord.hhtransfer.resources.otg_app_not_installed
import com.accord.hhtransfer.resources.otg_app_version
import com.accord.hhtransfer.resources.otg_app_version_unknown
import com.accord.hhtransfer.resources.otg_os_pending_restart
import com.accord.hhtransfer.resources.otg_os_unreachable
import com.accord.hhtransfer.resources.otg_os_version_unknown
import com.accord.hhtransfer.resources.otg_os_version_unknown_yet
import com.accord.hhtransfer.resources.otg_tick_target_device_first
import com.accord.hhtransfer.resources.td_ticked
import com.accord.hhtransfer.resources.up_clear_first_each_package
import com.accord.hhtransfer.resources.up_add_files
import com.accord.hhtransfer.resources.up_battery
import com.accord.hhtransfer.resources.up_both_go
import com.accord.hhtransfer.resources.up_col_files
import com.accord.hhtransfer.resources.up_col_package
import com.accord.hhtransfer.resources.up_copied_as_files
import com.accord.hhtransfer.resources.up_drop_here
import com.accord.hhtransfer.resources.up_drop_to
import com.accord.hhtransfer.resources.up_firmware_unknown
import com.accord.hhtransfer.resources.up_firmware_version
import com.accord.hhtransfer.resources.up_keep_connected
import com.accord.hhtransfer.resources.up_no_files
import com.accord.hhtransfer.resources.up_push_summary
import com.accord.hhtransfer.resources.up_push_to
import com.accord.hhtransfer.resources.up_remove_file
import com.accord.hhtransfer.resources.up_same_name
import com.accord.hhtransfer.resources.up_state_checking
import com.accord.hhtransfer.resources.up_state_empty
import com.accord.hhtransfer.resources.up_state_failed
import com.accord.hhtransfer.resources.up_state_install
import com.accord.hhtransfer.resources.up_state_low_battery
import com.accord.hhtransfer.resources.up_state_ready
import com.accord.hhtransfer.resources.up_state_restart_pending
import com.accord.hhtransfer.resources.up_state_running
import com.accord.hhtransfer.resources.up_state_unreachable
import com.accord.hhtransfer.resources.up_state_update
import com.accord.hhtransfer.resources.up_state_updated
import com.accord.hhtransfer.resources.up_summary
import com.accord.hhtransfer.resources.updates_push_packages
import com.accord.hhtransfer.resources.updates_tick_target
import com.accord.hhtransfer.ui.components.ErrorBanner
import com.accord.hhtransfer.ui.components.fileDropTarget
import com.accord.hhtransfer.ui.smartnav.Message
import com.accord.hhtransfer.ui.smartnav.common.BandSummary
import com.accord.hhtransfer.ui.smartnav.common.FormButton
import com.accord.hhtransfer.ui.smartnav.common.FormButtonStyle
import com.accord.hhtransfer.ui.smartnav.common.Pill
import com.accord.hhtransfer.ui.smartnav.common.TargetDevicesAside
import com.accord.hhtransfer.ui.smartnav.common.TaskBanner
import com.accord.hhtransfer.ui.smartnav.common.countOf
import com.accord.hhtransfer.ui.smartnav.navigation.TickBox
import com.accord.hhtransfer.ui.theme.CodeTextStyle
import com.accord.hhtransfer.ui.theme.HHTheme
import org.jetbrains.compose.resources.stringResource

/** "3 of 3 staged" in the dark band: how many of the packages have a file staged. */
@Composable
internal fun UpdatesSummary(state: SmartNavUiState) {
    val staged = SmartNavPackage.entries.count { state.stagedFiles(it) > 0 }
    BandSummary(stringResource(Res.string.up_summary, staged, SmartNavPackage.entries.size), staged.toString())
}

/** What is staged in a package's folder. */
private fun SmartNavUiState.stagedIn(pkg: SmartNavPackage): List<LocalFile> =
    folders.firstOrNull { it.name == pkg.folderName }?.contentFiles.orEmpty()

/**
 * App & firmware: on the left, Update on the Go (installs on the devices straight away, with no taps
 * on them) and Push packages (copies the staged files to their folders, for later); on the right the
 * devices both go to, each with the version and battery that matter for the chosen update.
 */
@Composable
internal fun UpdatesPage(
    state: SmartNavUiState,
    viewModel: SmartNavViewModel,
    appUpdates: AppUpdateViewModel,
    deviceInfo: DeviceInfoViewModel,
    formatter: DisplayFormatter,
    onOpenTransfers: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val updates by appUpdates.state.collectAsState()
    val info by deviceInfo.state.collectAsState()
    var kindName by rememberSaveable { mutableStateOf(UpdateKind.App.name) }
    val kind = UpdateKind.valueOf(kindName)

    // Every connected device's SmartNav, OS and battery, read once and again when devices change.
    LaunchedEffect(state.devices.map { it.id }) {
        state.devices.forEach { deviceInfo.load(it.id) }
        appUpdates.checkVersions(state.devices)
        appUpdates.checkOs(state.devices)
    }

    // The staged SmartNav APK (the usual name first), receiver firmware (.bin), and OS update (both files).
    fun staged(pkg: SmartNavPackage, suffix: String) = state.stagedIn(pkg).filter { it.name.endsWith(suffix, ignoreCase = true) }
    val apks = staged(SmartNavPackage.App, FileExtensions.APK_SUFFIX)
    val stagedFiles = mapOf(
        UpdateKind.App to (apks.firstOrNull { it.name == AppUpdateTarget.APK_NAME } ?: apks.firstOrNull()),
        UpdateKind.Firmware to staged(SmartNavPackage.Firmware, FileExtensions.BIN_SUFFIX).firstOrNull(),
        UpdateKind.Os to staged(SmartNavPackage.Os, FileExtensions.TXT_SUFFIX).takeIf { it.any { f -> f.name == OsUpdateTarget.PROPERTIES } }
            ?.let { staged(SmartNavPackage.Os, FileExtensions.BIN_SUFFIX).firstOrNull { it.name == OsUpdateTarget.PAYLOAD } },
    )
    val batteryOf = { id: String -> info.devices[id]?.info?.battery?.levelPercent }
    val readiness = { device: UsbDevice -> updates.readinessOf(kind, device.id, batteryOf(device.id)) }
    val ready = state.targets.filter { readiness(it).canStart }
    val versionOf: @Composable (UpdateKind, UsbDevice) -> String = { k, device -> deviceVersion(k, device, updates, info) }

    UpdateDialogs(updates, appUpdates, stagedFiles, formatter)

    Row(modifier.fillMaxSize()) {
        Column(
            Modifier.weight(1f).fillMaxHeight().background(MaterialTheme.colorScheme.surfaceContainerLow).verticalScroll(rememberScrollState())
                .padding(horizontal = 40.dp, vertical = 28.dp),
            verticalArrangement = Arrangement.spacedBy(36.dp),
        ) {
            if (state.error != null || state.message != null) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    state.error?.let { ErrorBanner(it.asString(), onDismiss = viewModel::dismissMessage) }
                    state.message?.let { Message(it.asString(), viewModel::dismissMessage) }
                }
            }
            OnTheGoSection(
                kind = kind,
                onKind = { kindName = it.name },
                staged = stagedFiles,
                // The staged files themselves, as a push package row's × removes them: for the OS, the pair.
                onRemoveStaged = { k ->
                    val files = when (k) {
                        UpdateKind.Os -> state.stagedIn(SmartNavPackage.Os).filter { it.name == OsUpdateTarget.PAYLOAD || it.name == OsUpdateTarget.PROPERTIES }
                        else -> listOfNotNull(stagedFiles[k])
                    }
                    files.forEach(viewModel::removePackageFile)
                },
                updates = updates,
                appUpdates = appUpdates,
                targets = state.targets,
                ready = ready,
                batteryOf = batteryOf,
                versionOf = versionOf,
                onCheckVersions = {
                    when (kind) {
                        UpdateKind.App -> appUpdates.checkVersions(state.targets)
                        UpdateKind.Firmware -> state.targets.forEach { deviceInfo.refresh(it.id) }
                        UpdateKind.Os -> appUpdates.checkOs(state.targets)
                    }
                },
                formatter = formatter,
            )
            PushSection(state, viewModel, formatter, onOpenTransfers)
        }
        VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        UpdateDevices(state, viewModel, kind, updates, info, readiness, Modifier.width(380.dp).fillMaxHeight())
    }
}

/** The version on [device] that the [kind] update changes. */
@Composable
private fun deviceVersion(kind: UpdateKind, device: UsbDevice, updates: AppUpdateUiState, info: DeviceInfoUiState): String = when (kind) {
    UpdateKind.App -> {
        val app = updates.installed[device.id]
        when {
            app == null -> stringResource(Res.string.otg_app_version_unknown)
            !app.installed -> stringResource(Res.string.otg_app_not_installed)
            else -> stringResource(Res.string.otg_app_version, app.versionName, app.versionCode)
        }
    }
    UpdateKind.Firmware -> info.devices[device.id]?.info?.firmwareVersion?.let { stringResource(Res.string.up_firmware_version, it) }
        ?: stringResource(Res.string.up_firmware_unknown)
    UpdateKind.Os -> {
        val check = updates.osChecks[device.id]
        when {
            check == null -> stringResource(Res.string.otg_os_version_unknown_yet)
            !check.reachable -> stringResource(Res.string.otg_os_unreachable, check.message)
            check.pendingRestart -> stringResource(Res.string.otg_os_pending_restart, check.osVersion)
            else -> check.osVersion.ifEmpty { stringResource(Res.string.otg_os_version_unknown) }
        }
    }
}

// ---- Push packages

/**
 * Push packages: a table of the three packages, each with the folder it goes to on the device, its
 * staged files as chips (each can be taken out), where it stands and a button to add files; then
 * what a push sends and the button.
 */
@Composable
private fun PushSection(state: SmartNavUiState, viewModel: SmartNavViewModel, formatter: DisplayFormatter, onOpenTransfers: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val chosen = state.selectedPackages.filter { state.stagedFiles(it) > 0 }
    val files = chosen.sumOf { state.stagedFiles(it) }
    val shape = RoundedCornerShape(20.dp)
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        SectionTitle(stringResource(Res.string.updates_push_packages), stringResource(Res.string.up_copied_as_files))
        TaskBanner(state, SmartNavTask.Updates, onOpenTransfers)
        Column(Modifier.fillMaxWidth().clip(shape).background(colors.surfaceContainerLowest).border(1.dp, colors.outlineVariant, shape)) {
            Row(
                Modifier.fillMaxWidth().background(colors.surfaceContainerLow).padding(horizontal = 20.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(COLUMN_GAP),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.width(20.dp + COLUMN_GAP + 44.dp))
                HeaderCell(stringResource(Res.string.up_col_package), Modifier.weight(1.1f))
                HeaderCell(stringResource(Res.string.up_col_files), Modifier.weight(2f))
                HeaderCell(stringResource(Res.string.common_status), Modifier.width(STATUS_COLUMN))
            }
            SmartNavPackage.entries.forEach { pkg ->
                HorizontalDivider(color = colors.outlineVariant)
                PackageRow(
                    pkg,
                    files = state.stagedIn(pkg),
                    checked = pkg in state.selectedPackages,
                    enabled = !state.isWorking,
                    formatter = formatter,
                    onToggle = { viewModel.togglePackage(pkg) },
                    onAdd = { viewModel.addPackageFile(pkg) },
                    onRemove = viewModel::removePackageFile,
                    onDrop = { viewModel.stageDroppedFiles(pkg, it) },
                )
            }
            HorizontalDivider(color = colors.outlineVariant)
            Row(
                Modifier.fillMaxWidth().background(colors.surfaceContainerLow).padding(horizontal = 20.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        stringResource(Res.string.up_push_summary, countOf(Res.plurals.count_package, chosen.size), countOf(Res.plurals.count_file, files)),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        stringResource(if (state.targets.isEmpty()) Res.string.updates_tick_target else Res.string.up_same_name),
                        fontSize = 12.sp,
                        color = colors.onSurfaceVariant,
                    )
                }
                ClearFirstSwitch(
                    state.clearPackagesFirst, enabled = !state.isWorking,
                    folders = chosen.joinToString { it.remoteDirectory }.ifEmpty { stringResource(Res.string.up_clear_first_each_package) },
                    onChange = viewModel::setClearPackagesFirst,
                )
                FormButton(
                    stringResource(Res.string.up_push_to, countOf(Res.plurals.count_device, state.targets.size)),
                    viewModel::pushSelectedPackages,
                    icon = Icons.Outlined.Upload,
                    enabled = chosen.isNotEmpty() && state.targets.isNotEmpty() && !state.isWorking,
                    busy = state.isWorking,
                    style = FormButtonStyle.Dark,
                    height = 44.dp,
                )
            }
        }
    }
}

@Composable
private fun HeaderCell(text: String, modifier: Modifier) {
    Text(
        text.uppercase(),
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.08.em,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier,
    )
}

/** A package to push: its tick, name and device folder, its staged files, where it stands, and Add. A ticked row is tinted. */
@Composable
private fun PackageRow(
    pkg: SmartNavPackage,
    files: List<LocalFile>,
    checked: Boolean,
    enabled: Boolean,
    formatter: DisplayFormatter,
    onToggle: () -> Unit,
    onAdd: () -> Unit,
    onRemove: (LocalFile) -> Unit,
    onDrop: (List<LocalPath>) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val name = stringResource(pkg.labelRes)
    // The whole row takes dropped files; its files box shows where they go while they are over it.
    var hovering by remember { mutableStateOf(false) }
    Row(
        Modifier.fillMaxWidth()
            .fileDropTarget(enabled = enabled, onHover = { hovering = it }, onDrop = onDrop)
            .background(if (checked && files.isNotEmpty()) colors.primaryContainer.copy(alpha = 0.18f) else colors.surfaceContainerLowest)
            .toggleable(checked, role = Role.Checkbox, onValueChange = { onToggle() })
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(COLUMN_GAP),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TickBox(checked)
        Box(Modifier.size(44.dp).background(colors.surfaceContainer, RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) {
            Icon(pkg.kind.icon, contentDescription = null, tint = colors.onSurface, modifier = Modifier.size(20.dp))
        }
        Column(Modifier.weight(1.1f).widthIn(min = 160.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(name, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("→ ${pkg.remoteDirectory}", style = CodeTextStyle.copy(fontSize = 12.sp), color = colors.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        FlowRow(
            Modifier.weight(2f).heightIn(min = 44.dp)
                .background(if (hovering) colors.primaryContainer else colors.surfaceContainerLow, RoundedCornerShape(12.dp))
                .dashedBorder(if (hovering) colors.primary else colors.outlineVariant, 12.dp, if (hovering) 2.dp else 1.5.dp)
                .padding(horizontal = 10.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            if (hovering) {
                Text(
                    stringResource(Res.string.up_drop_to, pkg.remoteDirectory),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.primary,
                    modifier = Modifier.padding(start = 4.dp, top = 6.dp, bottom = 6.dp),
                )
            } else {
                files.forEach { file -> FileChip(file, enabled, formatter) { onRemove(file) } }
                Text(
                    stringResource(if (files.isEmpty()) Res.string.up_no_files else Res.string.up_drop_here),
                    fontSize = 12.sp,
                    color = colors.onSurfaceVariant,
                    modifier = Modifier.padding(start = 4.dp, top = 6.dp, bottom = 6.dp),
                )
            }
        }
        Row(Modifier.width(STATUS_COLUMN), horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End), verticalAlignment = Alignment.CenterVertically) {
            if (files.isNotEmpty()) Pill(stringResource(Res.string.up_state_ready), HHTheme.colors.success, dot = true)
            else Pill(stringResource(Res.string.up_state_empty), HHTheme.colors.neutral, dot = true)
            SquareIconButton(Icons.Outlined.Add, stringResource(Res.string.up_add_files, name), 40.dp, bordered = true, enabled = enabled, onClick = onAdd)
        }
    }
}

/** A staged file: its name and size, and a button that takes it out of the package. */
@Composable
private fun FileChip(file: LocalFile, enabled: Boolean, formatter: DisplayFormatter, onRemove: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(8.dp)
    Row(
        Modifier.height(30.dp).background(colors.surfaceContainerLowest, shape).border(1.dp, colors.outlineVariant, shape).padding(start = 10.dp, end = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(file.name, style = CodeTextStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 240.dp))
        Text(formatter.size(file.sizeBytes), fontSize = 12.sp, color = colors.onSurfaceVariant)
        SquareIconButton(Icons.Outlined.Close, stringResource(Res.string.up_remove_file, file.name), 22.dp, bordered = false, enabled = enabled, onClick = onRemove)
    }
}

/** A square icon button of [size], named [label] for screen readers, optionally outlined. */
@Composable
internal fun SquareIconButton(icon: ImageVector, label: String, size: Dp, bordered: Boolean, enabled: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(if (bordered) 10.dp else 6.dp)
    Box(
        Modifier.size(size).clip(shape)
            .then(if (bordered) Modifier.background(colors.surfaceContainerLowest, shape).border(1.dp, colors.outlineVariant, shape) else Modifier)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        val tint = if (bordered) colors.onSurface else colors.onSurfaceVariant
        Icon(icon, contentDescription = null, tint = if (enabled) tint else tint.copy(alpha = 0.38f), modifier = Modifier.size(if (bordered) 18.dp else 14.dp))
    }
}

/** The package that Update on the Go installs from the same folder, for its icon. */
private val SmartNavPackage.kind: UpdateKind
    get() = when (this) {
        SmartNavPackage.App -> UpdateKind.App
        SmartNavPackage.Os -> UpdateKind.Os
        SmartNavPackage.Firmware -> UpdateKind.Firmware
    }

// ---- Target devices

/** The devices both sections go to, each with its version and battery for the chosen update and whether it is ready. */
@Composable
private fun UpdateDevices(
    state: SmartNavUiState,
    viewModel: SmartNavViewModel,
    kind: UpdateKind,
    updates: AppUpdateUiState,
    info: DeviceInfoUiState,
    readiness: (UsbDevice) -> DeviceReadiness,
    modifier: Modifier,
) {
    TargetDevicesAside(
        devices = state.devices,
        ticked = state.targetDeviceIds,
        onToggle = viewModel::toggleTarget,
        onSelectAll = viewModel::selectAllTargets,
        onClear = viewModel::clearTargets,
        emptyText = stringResource(Res.string.otg_tick_target_device_first),
        modifier = modifier,
        footer = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(Res.string.td_ticked, state.targets.size, state.devices.size), fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                Text(stringResource(Res.string.up_both_go), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.WarningAmber, contentDescription = null, tint = HHTheme.colors.warning.content, modifier = Modifier.size(14.dp))
                    Text(stringResource(Res.string.up_keep_connected), fontSize = 12.sp, color = HHTheme.colors.warning.content)
                }
            }
        },
    ) { device -> DeviceDetails(device, kind, deviceVersion(kind, device, updates, info), info.devices[device.id]?.info?.battery?.levelPercent, readiness(device)) }
}

/** After a device's tick: its name, its version for the chosen update, its battery (red when too low), and whether it is ready. */
@Composable
private fun RowScope.DeviceDetails(device: UsbDevice, kind: UpdateKind, version: String, battery: Int?, readiness: DeviceReadiness) {
    val colors = MaterialTheme.colorScheme
    val low = !UpdateRules.hasBatteryFor(battery)
    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(device.label, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(version, style = CodeTextStyle.copy(fontSize = 12.sp), color = colors.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (battery != null) {
            val tint = if (low) HHTheme.colors.danger.content else colors.onSurfaceVariant
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.BatteryStd, contentDescription = null, tint = tint, modifier = Modifier.size(13.dp))
                Text(stringResource(Res.string.up_battery, battery), fontSize = 12.sp, color = tint, fontWeight = if (low) FontWeight.Bold else FontWeight.Normal)
            }
        }
    }
    when (readiness) {
        DeviceReadiness.Checking -> Pill(stringResource(Res.string.up_state_checking), HHTheme.colors.neutral, dot = true)
        DeviceReadiness.Running -> Pill(stringResource(Res.string.up_state_running), HHTheme.colors.info, dot = true)
        DeviceReadiness.Failed -> Pill(stringResource(Res.string.up_state_failed), HHTheme.colors.danger, dot = true)
        DeviceReadiness.Updated -> Pill(stringResource(Res.string.up_state_updated), HHTheme.colors.success, dot = true)
        DeviceReadiness.LowBattery -> Pill(stringResource(Res.string.up_state_low_battery), HHTheme.colors.danger, dot = true)
        DeviceReadiness.Unreachable -> Pill(stringResource(Res.string.up_state_unreachable), HHTheme.colors.danger, dot = true)
        DeviceReadiness.RestartPending -> Pill(stringResource(Res.string.up_state_restart_pending), HHTheme.colors.warning, dot = true)
        DeviceReadiness.NotInstalled -> Pill(stringResource(Res.string.up_state_install), HHTheme.colors.success, dot = true)
        DeviceReadiness.Ready -> Pill(stringResource(if (kind == UpdateKind.App) Res.string.up_state_update else Res.string.up_state_ready), HHTheme.colors.success, dot = true)
    }
}

private val COLUMN_GAP = 16.dp
private val STATUS_COLUMN = 150.dp
