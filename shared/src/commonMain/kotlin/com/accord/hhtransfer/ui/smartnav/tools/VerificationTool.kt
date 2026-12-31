package com.accord.hhtransfer.ui.smartnav.tools

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Navigation
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.SatelliteAlt
import androidx.compose.material.icons.outlined.HealthAndSafety
import androidx.compose.material.icons.outlined.Tag
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.PostAdd
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.FolderCopy
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.Switch
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.accord.hhtransfer.domain.model.DeviceVerification
import com.accord.hhtransfer.domain.model.Tool
import com.accord.hhtransfer.domain.model.VersionCheck
import com.accord.hhtransfer.domain.model.VersionField
import com.accord.hhtransfer.domain.model.BistVerification
import com.accord.hhtransfer.domain.model.UsbDevice
import com.accord.hhtransfer.domain.model.StagedFilesCheck
import com.accord.hhtransfer.domain.model.StagedFile
import com.accord.hhtransfer.domain.model.StagedFileProblem
import com.accord.hhtransfer.domain.model.StagedGroup
import com.accord.hhtransfer.domain.model.VerificationSources
import com.accord.hhtransfer.domain.model.StagedFileIssue
import com.accord.hhtransfer.presentation.port.DisplayFormatter
import com.accord.hhtransfer.presentation.smartnav.SmartNavUiState
import com.accord.hhtransfer.presentation.smartnav.SmartNavViewModel
import com.accord.hhtransfer.presentation.tools.LiveRead
import com.accord.hhtransfer.presentation.tools.VerificationToolUiState
import com.accord.hhtransfer.presentation.tools.VerificationToolViewModel
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.lv_failed
import com.accord.hhtransfer.resources.lv_reading
import com.accord.hhtransfer.resources.lv_start_title
import com.accord.hhtransfer.resources.lv_updated_at
import com.accord.hhtransfer.resources.vf_checking
import com.accord.hhtransfer.resources.vf_checking_body
import com.accord.hhtransfer.resources.vf_couldnt_read
import com.accord.hhtransfer.resources.vf_enter_first
import com.accord.hhtransfer.resources.vf_expected_hint
import com.accord.hhtransfer.resources.vf_expected_title
import com.accord.hhtransfer.resources.vf_expected_value
import com.accord.hhtransfer.resources.vf_failed
import com.accord.hhtransfer.resources.vf_failed_count
import com.accord.hhtransfer.resources.vf_failed_short
import com.accord.hhtransfer.resources.vf_firmware
import com.accord.hhtransfer.resources.vf_footer
import com.accord.hhtransfer.resources.vf_match
import com.accord.hhtransfer.resources.vf_mismatch
import com.accord.hhtransfer.resources.vf_no_devices
import com.accord.hhtransfer.resources.vf_not_checked
import com.accord.hhtransfer.resources.vf_not_read
import com.accord.hhtransfer.resources.vf_not_verified
import com.accord.hhtransfer.resources.vf_os
import com.accord.hhtransfer.resources.vf_outdated
import com.accord.hhtransfer.resources.vf_passed
import com.accord.hhtransfer.resources.vf_passed_count
import com.accord.hhtransfer.resources.vf_passed_short
import com.accord.hhtransfer.resources.vf_smartnav
import com.accord.hhtransfer.resources.vf_start_body
import com.accord.hhtransfer.resources.vf_subtitle
import com.accord.hhtransfer.resources.vf_verify
import com.accord.hhtransfer.resources.vf_verify_device
import com.accord.hhtransfer.resources.bi_problems
import com.accord.hhtransfer.resources.vf_bist
import com.accord.hhtransfer.resources.vf_bist_on
import com.accord.hhtransfer.resources.vf_bist_no_faults
import com.accord.hhtransfer.resources.vf_bist_not_run
import com.accord.hhtransfer.resources.vf_healthy
import com.accord.hhtransfer.resources.vf_unhealthy
import com.accord.hhtransfer.resources.vf_serial
import com.accord.hhtransfer.resources.vf_serial_with
import com.accord.hhtransfer.resources.vf_export
import com.accord.hhtransfer.resources.vf_export_running
import com.accord.hhtransfer.resources.vf_export_running_first
import com.accord.hhtransfer.resources.vf_export_running_hint
import com.accord.hhtransfer.resources.vf_export_new
import com.accord.hhtransfer.resources.vf_export_change
import com.accord.hhtransfer.resources.vf_staged
import com.accord.hhtransfer.resources.vf_staged_on
import com.accord.hhtransfer.resources.vf_staged_all
import com.accord.hhtransfer.resources.vf_staged_none
import com.accord.hhtransfer.resources.vf_staged_not_checked
import com.accord.hhtransfer.resources.vf_staged_more
import com.accord.hhtransfer.resources.vf_staged_not_matching
import com.accord.hhtransfer.resources.vf_staged_size
import com.accord.hhtransfer.resources.vf_staged_missing_file
import com.accord.hhtransfer.resources.vf_group_database
import com.accord.hhtransfer.resources.vf_group_maps
import com.accord.hhtransfer.resources.vf_group_password
import com.accord.hhtransfer.resources.vf_staged_empty
import com.accord.hhtransfer.ui.smartnav.common.FormField
import com.accord.hhtransfer.ui.smartnav.common.Pill
import com.accord.hhtransfer.ui.smartnav.common.FieldLabel
import com.accord.hhtransfer.ui.smartnav.common.FormButton
import com.accord.hhtransfer.ui.smartnav.Message
import com.accord.hhtransfer.ui.theme.HHTheme
import com.accord.hhtransfer.ui.theme.Tone
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.pluralStringResource
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import com.accord.hhtransfer.presentation.common.asString
import androidx.compose.ui.text.style.TextOverflow

/**
 * The Verification tool: its heading with Verify; the versions every device should have, and whether
 * the staged files and BIST are checked; a card per ticked device with its serial number, its OS,
 * SmartNav and receiver firmware versions, each against the one expected, its staged database, maps
 * and passwords against the ones in [workDirectory] and the staging folder, BIST's overall result,
 * and whether the device passed; and the target devices down the right, each with its result. A
 * device ticked after a Verify is checked as it's ticked. Export saves the results to an Excel
 * workbook, by default adding them to the running file. Narrow windows tick by chips.
 */
@Composable
internal fun VerificationTool(
    state: SmartNavUiState,
    smartNav: SmartNavViewModel,
    viewModel: VerificationToolViewModel,
    formatter: DisplayFormatter,
    /** Where the database is staged (the staging folder, [SmartNavUiState.workspacePath], holds the maps and passwords). */
    workDirectory: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ui by viewModel.state.collectAsState()
    val targets = state.targets
    val sources = VerificationSources(state.workspacePath, workDirectory)
    LaunchedEffect(targets.map { it.id }) { viewModel.verifyNew(targets, sources) }
    DeviceToolPage(
        state, smartNav, modifier,
        header = {
            ReadToolHeading(
                Tool.Verification, stringResource(Res.string.vf_subtitle), targets.any { ui.isRunning(it.id) }, targets, onBack,
                { viewModel.verify(targets, sources) }, again = Res.string.vf_verify, enabled = ui.canVerify,
            ) { ExportMenu(ui, viewModel, targets) }
            ui.message?.let { Message(it.asString(), viewModel::dismissMessage) }
        },
        aside = { Targets(state, smartNav, ui, formatter, it) },
    ) {
        ExpectedVersionsCard(ui, viewModel)
        when {
            state.devices.isEmpty() -> ToolStartNote(Tool.Verification.icon, stringResource(Res.string.vf_no_devices), null)
            targets.isEmpty() -> ToolStartNote(Tool.Verification.icon, stringResource(Res.string.lv_start_title), stringResource(Res.string.vf_start_body))
            else -> LiveCardGrid(targets) { device ->
                ReadDeviceCard(
                    device, ui.runs[device.id], live = false, formatter, Tool.Verification.icon, { viewModel.verify(device, sources) },
                    readingBody = Res.string.vf_checking_body, readDevice = Res.string.vf_verify_device,
                ) { result -> Result(result, formatter) }
            }
        }
    }
}

/**
 * Export: adds the ticked devices' results to the running file (chosen the first time), or saves them
 * as a new file, or picks another running file and adds them there.
 */
@Composable
private fun ExportMenu(ui: VerificationToolUiState, viewModel: VerificationToolViewModel, targets: List<UsbDevice>) {
    var open by remember { mutableStateOf(false) }
    val running = ui.runningFileName
    Box {
        FormButton(
            stringResource(Res.string.vf_export), { open = true },
            icon = Icons.Outlined.Download, enabled = ui.canExport(targets), busy = ui.isExporting, height = 40.dp,
        )
        DropdownMenu(open, onDismissRequest = { open = false }) {
            val choose = { action: () -> Unit -> { open = false; action() } }
            DropdownMenuItem(
                text = {
                    Column {
                        Text(if (running == null) stringResource(Res.string.vf_export_running_first) else stringResource(Res.string.vf_export_running, running))
                        Text(stringResource(Res.string.vf_export_running_hint), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                },
                onClick = choose { viewModel.exportToRunningFile(targets) },
                leadingIcon = { Icon(Icons.Outlined.PostAdd, contentDescription = null) },
            )
            DropdownMenuItem(
                text = { Text(stringResource(Res.string.vf_export_new)) },
                onClick = choose { viewModel.exportToNewFile(targets) },
                leadingIcon = { Icon(Icons.Outlined.Download, contentDescription = null) },
            )
            if (running != null) {
                DropdownMenuItem(
                    text = { Text(stringResource(Res.string.vf_export_change)) },
                    onClick = choose { viewModel.changeRunningFile(targets) },
                    leadingIcon = { Icon(Icons.Outlined.FolderOpen, contentDescription = null) },
                )
            }
        }
    }
}

/**
 * What to check: the versions, a field each; then staged files and BIST, a switch each (they have no
 * expected value: the staged database, maps and passwords must be on the device at the same size,
 * and BIST must find it healthy).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ExpectedVersionsCard(ui: VerificationToolUiState, viewModel: VerificationToolViewModel) {
    val colors = MaterialTheme.colorScheme
    DeviceToolCard(PaddingValues(horizontal = 22.dp, vertical = 20.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(stringResource(Res.string.vf_expected_title), fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            Text(stringResource(Res.string.vf_expected_hint), fontSize = 13.sp, color = colors.onSurfaceVariant)
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp), maxItemsInEachRow = VersionField.entries.size + 2) {
            VersionField.entries.forEach { field ->
                FormField(
                    stringResource(field.label), ui.plan.versions.of(field), { viewModel.setExpected(field, it) },
                    Modifier.weight(1f).widthIn(min = 200.dp), placeholder = stringResource(Res.string.vf_not_checked), mono = true,
                )
            }
            CheckSwitch(
                Res.string.vf_staged, ui.plan.stagedFiles, viewModel::setStagedFiles,
                onText = stringResource(Res.string.vf_staged_on), modifier = Modifier.weight(1f).widthIn(min = 200.dp),
            )
            CheckSwitch(Res.string.vf_bist, ui.plan.bist, viewModel::setBist, stringResource(Res.string.vf_bist_on), Modifier.weight(1f).widthIn(min = 200.dp))
        }
        when {
            !ui.canVerify -> Text(stringResource(Res.string.vf_enter_first), fontSize = 12.sp, color = colors.onSurfaceVariant)
            ui.isOutdated -> Text(stringResource(Res.string.vf_outdated), fontSize = 12.sp, color = HHTheme.colors.warning.content)
        }
    }
}

/**
 * Passed or failed, the device's serial number, then each version checked (what the device has,
 * whether it matches, and what was expected when it doesn't), the staged files group by group, and BIST.
 */
@Composable
private fun Result(result: DeviceVerification, formatter: DisplayFormatter) {
    val colors = MaterialTheme.colorScheme
    Column {
        Row(Modifier.padding(bottom = 10.dp)) {
            if (result.passed) Pill(stringResource(Res.string.vf_passed), Tone(colors.primaryContainer, colors.primary), dot = true)
            else Pill(stringResource(Res.string.vf_failed, result.failures), HHTheme.colors.danger, dot = true)
        }
        InfoLine(Icons.Outlined.Tag, Res.string.vf_serial) { PlainValue(result.serialNumber) }
        result.checks.forEach { check -> CheckLine(check) }
        result.staged?.let { StagedLines(it, formatter) }
        result.bist?.let { BistLine(it) }
        HorizontalDivider(color = colors.outlineVariant)
    }
}

@Composable
private fun CheckLine(check: VersionCheck) = InfoLine(check.field.icon, check.field.label) {
    val colors = MaterialTheme.colorScheme
    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            PlainValue(check.actual)
            when {
                check.passed -> Pill(stringResource(Res.string.vf_match), Tone(colors.primaryContainer, colors.primary), dot = true)
                check.actual == null -> Pill(stringResource(Res.string.vf_not_read), HHTheme.colors.danger, dot = true)
                else -> Pill(stringResource(Res.string.vf_mismatch), HHTheme.colors.danger, dot = true)
            }
        }
        if (!check.passed) Text(stringResource(Res.string.vf_expected_value, check.expected), fontSize = 12.sp, color = colors.onSurfaceVariant)
    }
}

/** A check with no expected value, as a switch under its [label]: [onText] while on. */
@Composable
private fun CheckSwitch(label: StringResource, on: Boolean, onChange: (Boolean) -> Unit, onText: String, modifier: Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(5.dp)) {
        FieldLabel(stringResource(label))
        Row(
            Modifier.clip(RoundedCornerShape(10.dp))
                .toggleable(on, role = Role.Switch, onValueChange = onChange)
                .padding(vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Switch(on, onCheckedChange = null)
            Text(if (on) onText else stringResource(Res.string.vf_not_checked), fontSize = 13.sp)
        }
    }
}

/**
 * The staged files, a line per group (database, maps, passwords): how many match on the device and their size here, and
 * under it each file missing, empty or of another size, by its file name. One line when nothing could be checked.
 */
@Composable
private fun StagedLines(staged: StagedFilesCheck, formatter: DisplayFormatter) {
    if (staged.problems == null) {
        InfoLine(Icons.Outlined.FolderCopy, Res.string.vf_staged) {
            Pill(stringResource(Res.string.vf_staged_not_checked), HHTheme.colors.danger, dot = true)
        }
        return
    }
    // The groups that count toward the result: the database is only reported, in the export.
    StagedGroup.counted.forEach { group -> StagedGroupLine(group, staged.filesIn(group), staged.problemsIn(group).orEmpty(), formatter) }
}

@Composable
private fun StagedGroupLine(
    group: StagedGroup,
    files: List<StagedFile>,
    problems: List<StagedFileProblem>,
    formatter: DisplayFormatter,
) {
    val colors = MaterialTheme.colorScheme
    InfoLine(group.icon, group.label) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            if (files.isNotEmpty()) PlainValue("${files.size - problems.size} / ${files.size}  ·  ${formatter.size(files.sumOf { it.sizeBytes })}")
            when {
                files.isEmpty() -> Pill(stringResource(Res.string.vf_staged_none), HHTheme.colors.neutral, dot = true)
                problems.isEmpty() -> Pill(stringResource(Res.string.vf_staged_all), Tone(colors.primaryContainer, colors.primary), dot = true)
                else -> Pill(pluralStringResource(Res.plurals.vf_staged_not_matching, problems.size, problems.size), HHTheme.colors.danger, dot = true)
            }
        }
    }
    if (problems.isNotEmpty()) {
        Column(Modifier.padding(start = 28.dp, bottom = 10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            problems.take(PROBLEMS_SHOWN).forEach { problem ->
                val onDevice = problem.deviceSizeBytes?.let(formatter::size).orEmpty()
                val what = when (problem.issue) {
                    StagedFileIssue.Missing -> stringResource(Res.string.vf_staged_missing_file)
                    StagedFileIssue.Empty -> stringResource(Res.string.vf_staged_empty, onDevice, formatter.size(problem.file.sizeBytes))
                    StagedFileIssue.SizeDiffers -> stringResource(Res.string.vf_staged_size, onDevice, formatter.size(problem.file.sizeBytes))
                }
                Text(
                    "${problem.file.fileName}  ·  $what", fontSize = 12.sp, fontFamily = FontFamily.Monospace,
                    color = HHTheme.colors.danger.content, maxLines = 2, overflow = TextOverflow.Ellipsis,
                )
            }
            if (problems.size > PROBLEMS_SHOWN) {
                Text(stringResource(Res.string.vf_staged_more, problems.size - PROBLEMS_SHOWN), fontSize = 12.sp, color = colors.onSurfaceVariant)
            }
        }
    }
}

/** How many files not matching a card lists for each group; the rest are counted. */
private const val PROBLEMS_SHOWN = 8

private val StagedGroup.label: StringResource
    get() = when (this) {
        StagedGroup.Database -> Res.string.vf_group_database
        StagedGroup.Maps -> Res.string.vf_group_maps
        StagedGroup.Password -> Res.string.vf_group_password
    }

private val StagedGroup.icon: ImageVector
    get() = when (this) {
        StagedGroup.Database -> Icons.Outlined.Storage
        StagedGroup.Maps -> Icons.Outlined.Map
        StagedGroup.Password -> Icons.Outlined.Key
    }

/** BIST's overall result: how many faults it found, and healthy or not. */
@Composable
private fun BistLine(bist: BistVerification) = InfoLine(Icons.Outlined.HealthAndSafety, Res.string.vf_bist) {
    val colors = MaterialTheme.colorScheme
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        val report = bist.report
        PlainValue(report?.let { if (it.problems == 0) stringResource(Res.string.vf_bist_no_faults) else pluralStringResource(Res.plurals.bi_problems, it.problems, it.problems) })
        when {
            report == null -> Pill(stringResource(Res.string.vf_bist_not_run), HHTheme.colors.danger, dot = true)
            bist.passed -> Pill(stringResource(Res.string.vf_healthy), Tone(colors.primaryContainer, colors.primary), dot = true)
            else -> Pill(stringResource(Res.string.vf_unhealthy), HHTheme.colors.danger, dot = true)
        }
    }
}

/** The devices to verify, each with its result as a pill; and once checked, the totals. */
@Composable
private fun Targets(state: SmartNavUiState, smartNav: SmartNavViewModel, ui: VerificationToolUiState, formatter: DisplayFormatter, modifier: Modifier) {
    val footer = if (ui.verifiedAgainst == null) {
        stringResource(Res.string.vf_footer)
    } else {
        stringResource(Res.string.vf_passed_count, ui.passedOf(state.targets)) + " · " + stringResource(Res.string.vf_failed_count, ui.failedOf(state.targets))
    }
    ToolTargetsAside(state, smartNav, stringResource(Res.string.vf_no_devices), footer, modifier) { device ->
        val run = ui.runs[device.id]
        TargetStatus(
            device.label,
            when (run) {
                is LiveRead.Read -> {
                    val updated = stringResource(Res.string.lv_updated_at, formatter.date(run.atEpochMs))
                    run.value.serialNumber?.let { stringResource(Res.string.vf_serial_with, it, updated) } ?: updated
                }
                LiveRead.Reading -> stringResource(Res.string.lv_reading)
                is LiveRead.Failed -> stringResource(Res.string.lv_failed)
                null -> stringResource(Res.string.vf_not_verified)
            },
        )
        val colors = MaterialTheme.colorScheme
        when (run) {
            is LiveRead.Read ->
                if (run.value.passed) Pill(stringResource(Res.string.vf_passed_short), Tone(colors.primaryContainer, colors.primary), dot = true)
                else Pill(stringResource(Res.string.vf_failed_short), HHTheme.colors.danger, dot = true)
            LiveRead.Reading -> Pill(stringResource(Res.string.vf_checking), HHTheme.colors.neutral, dot = true)
            is LiveRead.Failed -> Pill(stringResource(Res.string.vf_couldnt_read), HHTheme.colors.danger, dot = true)
            null -> Pill(stringResource(Res.string.vf_not_verified), HHTheme.colors.neutral, dot = true)
        }
    }
}

private val VersionField.label: StringResource
    get() = when (this) {
        VersionField.Os -> Res.string.vf_os
        VersionField.SmartNav -> Res.string.vf_smartnav
        VersionField.Firmware -> Res.string.vf_firmware
    }

private val VersionField.icon: ImageVector
    get() = when (this) {
        VersionField.Os -> Icons.Outlined.PhoneAndroid
        VersionField.SmartNav -> Icons.Outlined.Navigation
        VersionField.Firmware -> Icons.Outlined.SatelliteAlt
    }
