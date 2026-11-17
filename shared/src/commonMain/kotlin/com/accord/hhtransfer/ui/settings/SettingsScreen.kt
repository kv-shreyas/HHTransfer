package com.accord.hhtransfer.ui.settings

import com.accord.hhtransfer.presentation.port.DisplayFormatter
import com.accord.hhtransfer.presentation.updates.SecureQtUpdateViewModel
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ExitToApp
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DriveFolderUpload
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.accord.hhtransfer.domain.model.AccentColor
import com.accord.hhtransfer.domain.model.AppSettings
import com.accord.hhtransfer.domain.model.ThemeMode
import com.accord.hhtransfer.presentation.settings.AppInfo
import com.accord.hhtransfer.presentation.settings.SettingsViewModel
import com.accord.hhtransfer.presentation.smartnav.SmartNavConfirmation
import com.accord.hhtransfer.presentation.smartnav.SmartNavUiState
import com.accord.hhtransfer.presentation.smartnav.SmartNavViewModel
import com.accord.hhtransfer.ui.components.ErrorBanner
import com.accord.hhtransfer.ui.components.ScreenHeader
import com.accord.hhtransfer.ui.components.TooltipIconButton
import com.accord.hhtransfer.ui.smartnav.Card
import com.accord.hhtransfer.ui.smartnav.ConflictDialog
import com.accord.hhtransfer.ui.smartnav.Eyebrow
import com.accord.hhtransfer.ui.smartnav.Muted
import com.accord.hhtransfer.ui.smartnav.Pill
import com.accord.hhtransfer.ui.smartnav.SecondaryButton
import com.accord.hhtransfer.ui.theme.CodeTextStyle
import com.accord.hhtransfer.ui.theme.HHTheme
import com.accord.hhtransfer.ui.theme.onSwatch
import com.accord.hhtransfer.ui.theme.swatch

/**
 * Appearance, the two folders (SmartNav staging for Clone, and the work directory for this computer's
 * own data) and app details. The staging actions are SmartNav's own,
 * so choosing a folder here or on the SmartNav screen is the same thing.
 */
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    smartNavViewModel: SmartNavViewModel,
    darkTheme: Boolean,
    onExit: () -> Unit,
    /** Update on the Go for the SecureQT app on the phones; left out where it isn't wired up. */
    secureQtUpdate: SecureQtUpdateViewModel? = null,
    formatter: DisplayFormatter? = null,
) {
    val state by viewModel.state.collectAsState()
    val smartNav by smartNavViewModel.state.collectAsState()

    // Only the workspace's own question is asked here; an upload's is answered on the SmartNav screen.
    (smartNav.confirmation as? SmartNavConfirmation.ReplaceLocalFiles)?.let { confirmation ->
        ConflictDialog(
            title = "Base files already exist",
            intro = "The staging folder already has these files.",
            sections = mapOf("" to mapOf("Staging folder" to confirmation.existing)),
            count = confirmation.existing.size,
            skipLabel = "Keep existing",
            skipHint = "Keep existing only adds the files that are missing.",
            onChoice = smartNavViewModel::resolveLocalConflict,
        )
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        // Two columns once both fit at a comfortable width; one below that, with tighter margins when narrow.
        val twoColumns = maxWidth >= TWO_COLUMN_MIN_WIDTH
        val compact = maxWidth < COMPACT_MAX_WIDTH
        val appearance: @Composable () -> Unit = { AppearanceSection(state.settings, darkTheme, viewModel) }
        val workspace: @Composable () -> Unit = {
            Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
                WorkspaceSection(smartNav, smartNavViewModel, onOpenFolder = { viewModel.openFolder(smartNav.workspacePath) })
                WorkDirectorySection(state.workDirectory, viewModel)
            }
        }
        val about: @Composable () -> Unit = { AboutSection(state.app, onExit) }
        val phoneApp: @Composable () -> Unit = {
            if (secureQtUpdate != null && formatter != null) SecureQtUpdateSection(secureQtUpdate, formatter)
        }

        Box(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), contentAlignment = Alignment.TopCenter) {
            Column(
                Modifier.widthIn(max = if (twoColumns) 1120.dp else 760.dp).fillMaxWidth()
                    .padding(horizontal = if (compact) 16.dp else 32.dp, vertical = if (compact) 16.dp else 28.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                ScreenHeader(title = "Settings", subtitle = "Appearance, folders, the phone app and app details")
                state.error?.let { ErrorBanner(it, onDismiss = viewModel::dismissError) }
                if (twoColumns) {
                    Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(20.dp)) {
                            appearance()
                            phoneApp()
                            about()
                        }
                        Column(Modifier.weight(1f)) { workspace() }
                    }
                } else {
                    appearance()
                    workspace()
                    phoneApp()
                    about()
                }
            }
        }
    }
}

@Composable
private fun AppearanceSection(settings: AppSettings, darkTheme: Boolean, viewModel: SettingsViewModel) {
    Section("Appearance") {
        SettingRow("Theme", "Follow the system, or always use light or dark.") {
            SingleChoiceSegmentedButtonRow {
                ThemeMode.entries.forEachIndexed { i, mode ->
                    SegmentedButton(
                        selected = settings.themeMode == mode,
                        onClick = { viewModel.setThemeMode(mode) },
                        shape = SegmentedButtonDefaults.itemShape(i, ThemeMode.entries.size),
                        modifier = Modifier.height(36.dp),
                    ) { Text(mode.label, style = MaterialTheme.typography.labelLarge, maxLines = 1) }
                }
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Column {
                Text("Accent colour", style = MaterialTheme.typography.titleSmall)
                Muted("Used across the app: the sidebar, buttons, links, highlights and selection.")
            }
            AccentPicker(settings.accent, darkTheme, viewModel::setAccent)
        }
    }
}

/**
 * This computer's own data: the waypoints and routes database, fetched track logs, and what Device
 * management saves to This Computer. Kept apart from the staging folder, which only holds what Clone sends.
 */
@Composable
private fun WorkDirectorySection(path: String, viewModel: SettingsViewModel) {
    Section("Work directory") {
        SettingRow("This computer's data", "The SmartNav database (waypoints, routes, zones), fetched track logs, and anything saved to This Computer from a phone.") {
            Pill("Used by Waypoints, Tracks, Device management", HHTheme.colors.info)
        }
        Text(
            path,
            style = CodeTextStyle,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceContainer, MaterialTheme.shapes.small)
                .padding(horizontal = 12.dp, vertical = 10.dp),
        )
        @OptIn(ExperimentalLayoutApi::class)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SecondaryButton("Choose…", viewModel::chooseWorkDirectory, icon = Icons.Outlined.DriveFolderUpload)
            SecondaryButton("Open folder", { viewModel.openFolder(path) }, icon = Icons.Outlined.FolderOpen)
        }
        Muted("Choosing another folder doesn't move anything: what is in the current one stays there.")
    }
}

/** The only place the staging folder is chosen or generated; SmartNav's pages show it and link here. */
@Composable
private fun WorkspaceSection(smartNav: SmartNavUiState, viewModel: SmartNavViewModel, onOpenFolder: () -> Unit) {
    Section("SmartNav staging") {
        SettingRow("Staging folder for Clone", "Mirrors SmartNav's folders on the phone: base folders, maps, passwords and update packages that Clone sends to the phones.") {
            if (smartNav.baseStructureReady) {
                Pill("Base structure ready", HHTheme.colors.success, dot = true)
            } else {
                Pill("No base structure", HHTheme.colors.warning, dot = true)
            }
        }
        Text(
            smartNav.workspacePath,
            style = CodeTextStyle,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceContainer, MaterialTheme.shapes.small)
                .padding(horizontal = 12.dp, vertical = 10.dp),
        )
        @OptIn(ExperimentalLayoutApi::class)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SecondaryButton("Choose…", viewModel::chooseWorkspace, icon = Icons.Outlined.DriveFolderUpload)
            SecondaryButton(
                "Generate base structure",
                viewModel::generateBaseStructure,
                enabled = !smartNav.isWorking,
                icon = Icons.Outlined.Build,
            )
            SecondaryButton("Open folder", onOpenFolder, icon = Icons.Outlined.FolderOpen)
        }
        smartNav.error?.let { ErrorBanner(it, onDismiss = viewModel::dismissMessage) }
        smartNav.message?.let { SuccessBanner(it, viewModel::dismissMessage) }
    }
}

@Composable
private fun AboutSection(app: AppInfo, onExit: () -> Unit) {
    Section("About") {
        InfoRow("Application", app.name)
        InfoRow("Version", app.version)
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        SettingRow("Exit HHTransfer", "Disconnects every phone and closes the app.") {
            TextButton(onExit, shape = MaterialTheme.shapes.small) {
                Icon(Icons.AutoMirrored.Outlined.ExitToApp, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                Text("Exit", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(start = 8.dp))
            }
        }
    }
}

@Composable
internal fun Section(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(Modifier.padding(start = 4.dp)) { Eyebrow(title) }
        Card(Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) { content() }
        }
    }
}

/** A setting's name and description with its control beside it, or below it when the card is narrow. */
@Composable
internal fun SettingRow(title: String, description: String, control: @Composable () -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val label: @Composable (Modifier) -> Unit = { modifier ->
            Column(modifier) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Muted(description)
            }
        }
        if (maxWidth < STACKED_ROW_MAX_WIDTH) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                label(Modifier)
                control()
            }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                label(Modifier.weight(1f))
                control()
            }
        }
    }
}

/** One swatch per accent, named underneath, so the choice never rests on colour alone. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AccentPicker(selected: AccentColor, darkTheme: Boolean, onSelect: (AccentColor) -> Unit) {
    FlowRow(Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        AccentColor.entries.forEach { accent ->
            val isSelected = accent == selected
            Column(
                Modifier.width(68.dp)
                    .selectable(isSelected, role = Role.RadioButton, onClick = { onSelect(accent) })
                    .semantics { contentDescription = "${accent.label} accent" }
                    .padding(vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    Modifier.size(36.dp)
                        .border(2.dp, if (isSelected) MaterialTheme.colorScheme.onSurface else Color.Transparent, CircleShape)
                        .padding(4.dp)
                        .background(accent.swatch(darkTheme), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    if (isSelected) Icon(Icons.Outlined.Check, contentDescription = null, tint = accent.onSwatch(darkTheme), modifier = Modifier.size(16.dp))
                }
                Text(
                    accent.label,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Muted(label, Modifier.weight(1f))
        Text(value, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

private val TWO_COLUMN_MIN_WIDTH = 2080.dp
private val COMPACT_MAX_WIDTH = 600.dp
// A card narrower than this stacks each setting's control under its description.
private val STACKED_ROW_MAX_WIDTH = 460.dp

@Composable
private fun SuccessBanner(text: String, onDismiss: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().background(HHTheme.colors.success.container, MaterialTheme.shapes.small).padding(start = 14.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text, style = MaterialTheme.typography.bodyMedium, color = HHTheme.colors.success.content, modifier = Modifier.weight(1f).padding(vertical = 10.dp))
        TooltipIconButton(Icons.Outlined.Close, "Dismiss", onDismiss, tint = HHTheme.colors.success.content)
    }
}
