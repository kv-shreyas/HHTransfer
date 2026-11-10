package com.accord.hhtransfer.ui.smartnav

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.Article
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.AddLocationAlt
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.TravelExplore
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.accord.hhtransfer.domain.model.SmartNavPackage
import com.accord.hhtransfer.presentation.port.DisplayFormatter
import com.accord.hhtransfer.presentation.smartnav.SmartNavTask
import com.accord.hhtransfer.presentation.navigation.NavigationUiState
import com.accord.hhtransfer.presentation.smartnav.SmartNavUiState
import com.accord.hhtransfer.presentation.smartnav.SmartNavViewModel
import com.accord.hhtransfer.presentation.smartnav.TaskState
import com.accord.hhtransfer.presentation.transfer.TransferItem
import com.accord.hhtransfer.presentation.transfer.TransferStatus
import com.accord.hhtransfer.ui.theme.CodeTextStyle
import com.accord.hhtransfer.ui.theme.HHTheme
import com.accord.hhtransfer.ui.theme.Tone

@Composable
internal fun OverviewPage(
    state: SmartNavUiState,
    viewModel: SmartNavViewModel,
    formatter: DisplayFormatter,
    open: (SmartNavPage) -> Unit,
    onOpenTransfers: () -> Unit,
    navigation: NavigationUiState,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.Bottom) {
        Column(Modifier.weight(1f)) {
            Eyebrow("SmartNav handheld")
            Text("Device setup", style = MaterialTheme.typography.headlineMedium)
            Text(
                "Pick a task to prepare the target handhelds. Each task stages files in your workspace, then copies them to every selected device.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        WorkspaceChip(state.workspacePath, viewModel::chooseWorkspace)
    }

    Columns(minWidth = 340) {
        listOf<@Composable () -> Unit>(/*{ SetupProgress(state, open) },*/ { TargetDevices(state, viewModel) })
    }

    Section("Setup tasks", "Run them in any order. Progress is for this session.") {
        Columns(minWidth = 300) {
            listOf<@Composable () -> Unit>(
                {
                    val folders = state.folders
                    TaskCard(
                        icon = Icons.Outlined.SwapHoriz, tone = HHTheme.colors.transferTile,
                        title = "File transfer", description = "Clone the SmartNav base folders from your workspace to the device.",
                        status = state.task(SmartNavTask.Clone), doneLabel = "Cloned",
                        facts = listOf(
                            "Staged" to "${plural(folders.size, "folder")} · ${plural(folders.sumOf { it.contentFiles.size }, "file")}",
                            "Goes to" to "…/SmartNavV3, /sdcard",
                        ),
                        formatter = formatter, action = "Open file transfer", onClick = { open(SmartNavPage.Transfer) },
                    )
                },
                {
                    val sets = state.mapSets
                    TaskCard(
                        icon = Icons.Outlined.Map, tone = HHTheme.colors.mapsTile,
                        title = "Maps", description = "Upload vector and raster map tiles, and see what is already on the device.",
                        status = state.task(SmartNavTask.Maps), doneLabel = "Uploaded",
                        facts = listOf(
                            "Staged" to "${plural(sets.size, "set")} · ${formatter.size(sets.sumOf { it.sizeBytes })}",
                            "Goes to" to "…/SmartNavV3/maps",
                        ),
                        formatter = formatter, action = "Manage maps", onClick = { open(SmartNavPage.Maps) },
                    )
                },
                {
                    val ready = SmartNavPackage.entries.filter { state.stagedFiles(it) > 0 }
                    TaskCard(
                        icon = Icons.Outlined.Inventory2, tone = HHTheme.colors.updatesTile,
                        title = "App & firmware updates", description = "Push the SmartNav app, Android OS and receiver firmware packages.",
                        status = state.task(SmartNavTask.Updates), doneLabel = "Pushed",
                        idlePill = if (ready.isEmpty()) "Nothing staged" to HHTheme.colors.neutral else "${ready.size} ready to push" to HHTheme.colors.info,
                        facts = listOf(
                            "Staged" to (ready.joinToString(" · ") { it.title }.ifEmpty { "None" }),
                            "Goes to" to "/sdcard, …/firmwareUpgrade",
                        ),
                        formatter = formatter, action = "Review updates", onClick = { open(SmartNavPage.Updates) },
                    )
                },
            )
        }
    }

    Section("More tools", null) {
        Columns(minWidth = 320) {
            listOf<@Composable () -> Unit>(
                {
                    ToolCard(
                        Icons.Outlined.Key, HHTheme.colors.credentialsTile, "Credentials",
                        "Device, maintenance, KMM and security ID passwords.",
                        if (state.credentialsAreDefaults) "Defaults in use" to HHTheme.colors.warning else "Changed" to HHTheme.colors.success,
                    ) { open(SmartNavPage.Credentials) }
                },
                {
                    val used = state.storage.values.firstNotNullOfOrNull { it.report }?.totalBytes
                    ToolCard(
                        Icons.AutoMirrored.Outlined.Article, HHTheme.colors.logsTile, "Logs & storage",
                        "Pull dev and GNSS logs. See what each folder uses.",
                        (used?.let { "${formatter.size(it)} used" } ?: "Not checked") to HHTheme.colors.neutral,
                    ) { open(SmartNavPage.Logs) }
                },
                {
                    val maps = state.offlineMaps.size
                    ToolCard(
                        Icons.Outlined.TravelExplore, HHTheme.colors.mapsTile, "Map preview",
                        "Open a vector or raster map full screen, offline.",
                        (if (maps == 0) "No maps staged" else plural(maps, "map file")) to HHTheme.colors.neutral,
                    ) { open(SmartNavPage.MapPreview) }
                },
                {
                    ToolCard(
                        Icons.Outlined.AddLocationAlt, HHTheme.colors.mapsTile, "Waypoints & routes",
                        "Create, edit and delete them on a map, then push them to the phones.",
                        when {
                            !navigation.hasDatabase -> "No database yet" to HHTheme.colors.neutral
                            else -> "${plural(navigation.waypoints.size, "waypoint")} · ${plural(navigation.routes.size, "route")}" to HHTheme.colors.info
                        },
                    ) { open(SmartNavPage.Navigation) }
                },
            )
        }
    }

    RecentActivity(state.recentActivity, formatter, onOpenTransfers)
}

@Composable
private fun WorkspaceChip(path: String, onChange: () -> Unit) {
    Row(
        Modifier
            .background(MaterialTheme.colorScheme.surfaceContainerLowest, RoundedCornerShape(10.dp))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(10.dp))
            .padding(start = 12.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Outlined.Folder, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
        Column(Modifier.widthIn(max = 260.dp)) {
            Text("Workspace", style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.sp), color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(path, style = CodeTextStyle.copy(fontSize = 12.sp, lineHeight = 18.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        SecondaryButton("Change", onChange)
    }
}

/** The five steps that make a handheld ready, worked out from this session's tasks. */
@Composable
private fun SetupProgress(state: SmartNavUiState, open: (SmartNavPage) -> Unit) {
    data class Step(val label: String, val done: Boolean, val action: String, val page: SmartNavPage)
    val steps = listOf(
        Step("Workspace generated", state.baseStructureReady, "Generate", SmartNavPage.Transfer),
        Step("Base folders cloned", state.task(SmartNavTask.Clone) is TaskState.Done, "Clone", SmartNavPage.Transfer),
        Step("Maps uploaded", state.task(SmartNavTask.Maps) is TaskState.Done, "Upload maps", SmartNavPage.Maps),
        Step("Updates pushed", state.task(SmartNavTask.Updates) is TaskState.Done, "Push updates", SmartNavPage.Updates),
        Step(
            "Passwords changed from defaults",
            !state.credentialsAreDefaults && state.task(SmartNavTask.Credentials) is TaskState.Done,
            "Set passwords",
            SmartNavPage.Credentials,
        ),
    )
    val done = steps.count { it.done }
    Card(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Setup progress", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            Text("$done of ${steps.size} done this session", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        LinearProgressIndicator(
            progress = { done / steps.size.toFloat() },
            modifier = Modifier.fillMaxWidth().height(8.dp),
            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            drawStopIndicator = {},
            gapSize = 0.dp,
        )
        Column {
            steps.forEachIndexed { index, step ->
                if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.surfaceContainer)
                Row(Modifier.fillMaxWidth().heightIn(min = 36.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (step.done) {
                        Box(Modifier.size(22.dp).background(HHTheme.colors.success.container, CircleShape), contentAlignment = Alignment.Center) {
                            Icon(Icons.Outlined.Check, contentDescription = "Done", tint = HHTheme.colors.success.content, modifier = Modifier.size(14.dp))
                        }
                    } else {
                        Box(Modifier.size(22.dp).border(1.5.dp, MaterialTheme.colorScheme.outline, CircleShape), contentAlignment = Alignment.Center) {
                            Text("${index + 1}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Text(step.label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    if (step.done) {
                        Muted("Done")
                    } else {
                        TextButton({ open(step.page) }, contentPadding = PaddingValues(horizontal = 6.dp)) {
                            Text(step.action, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TargetDevices(state: SmartNavUiState, viewModel: SmartNavViewModel) {
    val devices = state.devices
    Card(Modifier.fillMaxWidth()) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Target devices", style = MaterialTheme.typography.titleMedium)
            if (devices.isNotEmpty()) {
                Pill("${state.targets.size} of ${devices.size} selected", if (state.targets.isEmpty()) HHTheme.colors.danger else HHTheme.colors.info)
            }
            Spacer(Modifier.weight(1f))
            if (devices.size > 1) {
                TextAction("Select all", viewModel::selectAllTargets, enabled = state.targets.size < devices.size)
                TextAction("Clear", viewModel::clearTargets, enabled = state.targets.isNotEmpty())
            }
        }
        if (devices.isEmpty()) {
            Muted("Connect phones in the sidebar to upload or download. You can still prepare the workspace.")
            return@Card
        }
        Muted("Every task runs on all selected devices in parallel.")
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            devices.forEach { device ->
                val selected = device.id in state.targetDeviceIds
                val shape = RoundedCornerShape(10.dp)
                Row(
                    Modifier
                        .fillMaxWidth()
                        .background(if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f) else MaterialTheme.colorScheme.surfaceContainerLowest, shape)
                        .border(1.5.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant, shape)
                        .toggleable(selected, role = Role.Checkbox) { viewModel.toggleTarget(device.id) }
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(selected, onCheckedChange = null, modifier = Modifier.padding(start = 4.dp))
                    Tile(Icons.Outlined.PhoneAndroid, HHTheme.colors.neutral, size = 36.dp)
                    Column(Modifier.weight(1f)) {
                        Text(device.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        if (device.location.isNotEmpty()) {
                            Text("USB · ${device.location}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Pill("Connected", HHTheme.colors.success, dot = true)
                    Pill("", HHTheme.colors.neutral, icon = Icons.Outlined.Lock)
                }
            }
        }
    }
}

@Composable
private fun Section(title: String, subtitle: String?, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.Bottom) {
            Text(title, style = MaterialTheme.typography.titleLarge)
            subtitle?.let { Muted(it) }
        }
        content()
    }
}

@Composable
private fun TaskCard(
    icon: ImageVector,
    tone: Tone,
    title: String,
    description: String,
    status: TaskState,
    doneLabel: String,
    facts: List<Pair<String, String>>,
    formatter: DisplayFormatter,
    action: String,
    onClick: () -> Unit,
    idlePill: Pair<String, Tone>? = null,
) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = 1.dp,
        modifier = Modifier.fillMaxWidth().fillMaxHeight(),
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Tile(icon, tone)
                Spacer(Modifier.weight(1f))
                TaskPill(status, doneLabel, idlePill)
            }
            Column {
                Text(title, style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp, lineHeight = 24.sp))
                Muted(description, Modifier.padding(top = 4.dp))
            }
            Column(
                Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainerLow, RoundedCornerShape(10.dp)).padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                (facts + ("Last run" to lastRun(status, formatter))).forEach { (label, value) ->
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(64.dp))
                        Text(
                            value,
                            style = if (label == "Goes to") CodeTextStyle.copy(fontSize = 12.sp, lineHeight = 18.sp) else MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.surfaceContainer)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(action, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary, modifier = Modifier.weight(1f))
                Icon(Icons.AutoMirrored.Outlined.ArrowForward, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
internal fun TaskPill(status: TaskState, doneLabel: String, idle: Pair<String, Tone>? = null) {
    when (status) {
        is TaskState.Done -> Pill(doneLabel, HHTheme.colors.success, icon = Icons.Outlined.Check)
        is TaskState.Running -> Pill("${status.finished} of ${status.total} done", HHTheme.colors.info, dot = true)
        is TaskState.Failed -> Pill("${status.failed} failed", HHTheme.colors.danger)
        TaskState.NotRun -> Pill(idle?.first ?: "Not run yet", idle?.second ?: HHTheme.colors.neutral)
    }
}

internal fun lastRun(status: TaskState, formatter: DisplayFormatter): String = when (status) {
    TaskState.NotRun -> "Not run yet"
    is TaskState.Running -> "In progress"
    is TaskState.Failed -> "Some transfers failed"
    is TaskState.Done -> status.finishedAtEpochMs?.let(formatter::date) ?: "Already up to date"
}

@Composable
private fun ToolCard(icon: ImageVector, tone: Tone, title: String, description: String, pill: Pair<String, Tone>, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = 1.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(horizontal = 18.dp, vertical = 16.dp), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Tile(icon, tone, size = 40.dp)
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Muted(description)
            }
            Pill(pill.first, pill.second)
            Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun RecentActivity(items: List<TransferItem>, formatter: DisplayFormatter, onOpenTransfers: () -> Unit) {
    Card(Modifier.fillMaxWidth(), padding = PaddingValues(0.dp)) {
        Column {
            Row(Modifier.padding(horizontal = 20.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Recent activity", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                TextButton(onOpenTransfers) { Text("View all in Transfers", fontWeight = FontWeight.SemiBold) }
            }
            ActivityRow("Task", "Device", null, "Time", header = true)
            if (items.isEmpty()) {
                Muted("Nothing transferred yet this session.", Modifier.padding(horizontal = 20.dp, vertical = 14.dp))
            }
            items.forEach { item ->
                ActivityRow(item.request.displayName, item.deviceName, item.status, item.finishedAtEpochMs?.let(formatter::date) ?: "—")
            }
        }
    }
}

@Composable
private fun ActivityRow(task: String, device: String, status: TransferStatus?, time: String, header: Boolean = false) {
    val textStyle = if (header) MaterialTheme.typography.labelMedium else MaterialTheme.typography.bodyMedium
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Column {
        HorizontalDivider(color = MaterialTheme.colorScheme.surfaceContainer)
        Row(
            Modifier.fillMaxWidth()
                .then(if (header) Modifier.background(MaterialTheme.colorScheme.surfaceContainerLow) else Modifier)
                .padding(horizontal = 20.dp, vertical = if (header) 10.dp else 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(task, style = textStyle, fontWeight = if (header) null else FontWeight.Medium, color = if (header) muted else MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(2f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(device, style = textStyle, color = muted, modifier = Modifier.weight(1.4f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Box(Modifier.weight(1f)) {
                if (header) Text("Status", style = textStyle, color = muted) else status?.let { StatusPill(it) }
            }
            Text(time, style = textStyle, color = muted, modifier = Modifier.width(120.dp), textAlign = TextAlign.End)
        }
    }
}

@Composable
private fun StatusPill(status: TransferStatus) {
    when (status) {
        TransferStatus.Queued -> Pill("Queued", HHTheme.colors.neutral)
        is TransferStatus.Running -> Pill("In progress", HHTheme.colors.info, dot = true)
        is TransferStatus.Completed -> Pill("Completed", HHTheme.colors.success)
        is TransferStatus.Failed -> Pill("Failed", HHTheme.colors.danger)
        TransferStatus.Cancelled -> Pill("Cancelled", HHTheme.colors.neutral)
    }
}

/** Lays out [cells] in as many equal columns of at least [minWidth] dp as fit, rows matching height. */
@Composable
internal fun Columns(minWidth: Int, cells: () -> List<@Composable () -> Unit>) {
    val all = cells()
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val columns = (maxWidth.value / minWidth).toInt().coerceIn(1, all.size.coerceAtLeast(1))
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            all.chunked(columns).forEach { row ->
                Row(Modifier.height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    row.forEach { Box(Modifier.weight(1f).fillMaxHeight()) { it() } }
                    repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}
