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
import com.accord.hhtransfer.ui.components.BrandLogo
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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Key
import com.accord.hhtransfer.presentation.auth.ChangePasswordViewModel
import com.accord.hhtransfer.ui.auth.LocalSignedIn
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material3.FilterChip
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import com.accord.hhtransfer.ui.smartnav.Tile
import com.accord.hhtransfer.ui.theme.CardBorderWidth
import com.accord.hhtransfer.ui.theme.Tone

/** The groups Settings is split into, each listed on the left with a summary of what it holds. */
private enum class SettingsCategory(val title: String, val description: String) {
    Appearance("Appearance", "How HHTransfer looks: light or dark, and the accent colour."),
    Folders("Folders", "Where Clone's staging files and this computer's own data are kept."),
    PhoneApp("Phone app", "Keep the HHTransfer app on the phones up to date, with no taps on them."),
    Account("Account", "Who is signed in, and changing passwords."),
    About("About", "Version details, and closing the app."),
}

/**
 * Settings, split into categories: a list on the left (a row of tabs when the window is narrow)
 * and the chosen category's options on the right. The staging actions are SmartNav's own, so
 * choosing a folder here or on the SmartNav screen is the same thing.
 */
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    smartNavViewModel: SmartNavViewModel,
    darkTheme: Boolean,
    onExit: () -> Unit,
    /** Update on the Go for the HHTransfer app on the phones; left out where it isn't wired up. */
    secureQtUpdate: SecureQtUpdateViewModel? = null,
    formatter: DisplayFormatter? = null,
    /** Changing passwords; left out where sign-in isn't wired up. */
    changePassword: ChangePasswordViewModel? = null,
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

    val phoneAppAvailable = secureQtUpdate != null && formatter != null
    val signedIn = LocalSignedIn.current
    val accountAvailable = changePassword != null && signedIn != null
    val categories = SettingsCategory.entries.filter {
        (it != SettingsCategory.PhoneApp || phoneAppAvailable) && (it != SettingsCategory.Account || accountAvailable)
    }
    var selectedName by rememberSaveable { mutableStateOf(SettingsCategory.Appearance.name) }
    val selected = categories.firstOrNull { it.name == selectedName } ?: categories.first()

    // A one-line summary of each category's current values, shown under its name in the list.
    val summaries = mapOf(
        SettingsCategory.Appearance to "${state.settings.themeMode.label} theme · ${state.settings.accent.label}",
        SettingsCategory.Folders to if (smartNav.baseStructureReady) "Staging ready" else "No base structure yet",
        SettingsCategory.PhoneApp to "Update on the Go",
        SettingsCategory.Account to (signedIn?.session?.role?.let { "Signed in as ${it.label}" } ?: "Not signed in"),
        SettingsCategory.About to "Version ${state.app.version}",
    )
    val warnings = setOfNotNull(SettingsCategory.Folders.takeIf { !smartNav.baseStructureReady })

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val sideList = maxWidth >= SIDE_LIST_MIN_WIDTH
        val compact = maxWidth < COMPACT_MAX_WIDTH
        val content: @Composable () -> Unit = {
            Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
                CategoryHeading(selected)
                state.error?.let { ErrorBanner(it, onDismiss = viewModel::dismissError) }
                when (selected) {
                    SettingsCategory.Appearance -> AppearanceSection(state.settings, darkTheme, viewModel)
                    SettingsCategory.Folders -> {
                        WorkspaceSection(smartNav, smartNavViewModel, onOpenFolder = { viewModel.openFolder(smartNav.workspacePath) })
                        WorkDirectorySection(state.workDirectory, viewModel)
                    }
                    SettingsCategory.PhoneApp -> if (secureQtUpdate != null && formatter != null) SecureQtUpdateSection(secureQtUpdate, formatter)
                    SettingsCategory.Account -> if (changePassword != null) AccountSection(changePassword)
                    SettingsCategory.About -> AboutSection(state.app, onExit)
                }
            }
        }

        if (sideList) {
            Row(Modifier.fillMaxSize()) {
                Column(
                    Modifier.width(SIDE_LIST_WIDTH).fillMaxHeight().verticalScroll(rememberScrollState())
                        .padding(start = 24.dp, end = 8.dp, top = 28.dp, bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    ScreenHeader(title = "Settings", subtitle = "Choose a category")
                    Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        categories.forEach { category ->
                            CategoryItem(category, summaries.getValue(category), category == selected, category in warnings) { selectedName = category.name }
                        }
                    }
                }
                Box(Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()), contentAlignment = Alignment.TopCenter) {
                    Box(Modifier.widthIn(max = 820.dp).fillMaxWidth().padding(horizontal = 24.dp, vertical = 28.dp)) { content() }
                }
            }
        } else {
            Box(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), contentAlignment = Alignment.TopCenter) {
                Column(
                    Modifier.widthIn(max = 820.dp).fillMaxWidth()
                        .padding(horizontal = if (compact) 16.dp else 32.dp, vertical = if (compact) 16.dp else 28.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp),
                ) {
                    ScreenHeader(title = "Settings")
                    CategoryTabs(categories, selected, warnings) { selectedName = it.name }
                    content()
                }
            }
        }
    }
}

private val SettingsCategory.icon: ImageVector
    get() = when (this) {
        SettingsCategory.Appearance -> Icons.Outlined.Palette
        SettingsCategory.Folders -> Icons.Outlined.FolderOpen
        SettingsCategory.PhoneApp -> Icons.Outlined.PhoneAndroid
        SettingsCategory.Account -> Icons.Outlined.Key
        SettingsCategory.About -> Icons.Outlined.Info
    }

private val SettingsCategory.tone: Tone
    @Composable get() = when (this) {
        SettingsCategory.Appearance -> HHTheme.colors.transferTile
        SettingsCategory.Folders -> HHTheme.colors.credentialsTile
        SettingsCategory.PhoneApp -> HHTheme.colors.updatesTile
        SettingsCategory.Account -> HHTheme.colors.mapsTile
        SettingsCategory.About -> HHTheme.colors.logsTile
    }

/** One category in the side list: its tile, name, and a summary of what it is set to. */
@Composable
private fun CategoryItem(category: SettingsCategory, summary: String, selected: Boolean, warning: Boolean, onClick: () -> Unit) {
    val shape = MaterialTheme.shapes.small
    Row(
        Modifier.fillMaxWidth().clip(shape)
            .background(if (selected) MaterialTheme.colorScheme.surfaceContainerLowest else Color.Transparent, shape)
            .border(CardBorderWidth, if (selected) MaterialTheme.colorScheme.outlineVariant else Color.Transparent, shape)
            .selectable(selected, role = Role.Tab, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Tile(category.icon, category.tone, size = 36.dp)
        Column(Modifier.weight(1f)) {
            Text(
                category.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            )
            Text(
                summary,
                style = MaterialTheme.typography.bodySmall,
                color = if (warning) HHTheme.colors.warning.content else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** The categories as a row of tabs, for windows too narrow for the side list. */
@Composable
private fun CategoryTabs(categories: List<SettingsCategory>, selected: SettingsCategory, warnings: Set<SettingsCategory>, onSelect: (SettingsCategory) -> Unit) {
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        categories.forEach { category ->
            val isSelected = category == selected
            FilterChip(
                selected = isSelected,
                onClick = { onSelect(category) },
                label = { Text(category.title, style = MaterialTheme.typography.labelLarge) },
                leadingIcon = { Icon(category.icon, contentDescription = null, modifier = Modifier.size(16.dp)) },
                trailingIcon = if (category in warnings) {
                    { Box(Modifier.size(6.dp).background(HHTheme.colors.warning.content, CircleShape)) }
                } else null,
                modifier = Modifier.height(36.dp),
            )
        }
    }
}

/** The chosen category's title row, like a task page's heading. */
@Composable
private fun CategoryHeading(category: SettingsCategory) {
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
        Tile(category.icon, category.tone, size = 48.dp)
        Column(Modifier.weight(1f)) {
            Text(category.title, style = MaterialTheme.typography.headlineSmall)
            Muted(category.description)
        }
    }
}

@Composable
private fun AppearanceSection(settings: AppSettings, darkTheme: Boolean, viewModel: SettingsViewModel) {
    Section("Theme") {
        SettingRow("Colour mode", null) {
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
    }
    Section("Accent colour") {
        Text("Accent", style = MaterialTheme.typography.titleSmall)
        AccentPicker(settings.accent, darkTheme, viewModel::setAccent)
    }
}

/**
 * This computer's own data: the waypoints and routes database, fetched track logs, and what Device
 * management saves to This Computer. Kept apart from the staging folder, which only holds what Clone sends.
 */
@Composable
private fun WorkDirectorySection(path: String, viewModel: SettingsViewModel) {
    Section("Work directory") {
        SettingRow("This computer's data", "Database, track logs and data saved from phones.") {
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
        SettingRow("Staging folder for Clone", "What Clone sends to the phones.") {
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
    BrandLogo(Modifier.padding(start = 4.dp, top = 4.dp, bottom = 4.dp), maxWidth = 220.dp)
    Section("Application") {
        InfoRow("Name", app.name)
        HorizontalDivider(color = MaterialTheme.colorScheme.surfaceContainer)
        InfoRow("Version", app.version)
    }
    Section("Exit") {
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
internal fun SettingRow(title: String, description: String?, control: @Composable () -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val label: @Composable (Modifier) -> Unit = { modifier ->
            Column(modifier) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                description?.let { Muted(it) }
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

// Wide enough for the category list beside a comfortably wide options pane.
private val SIDE_LIST_MIN_WIDTH = 860.dp
private val SIDE_LIST_WIDTH = 300.dp
private val COMPACT_MAX_WIDTH = 600.dp
// A card narrower than this stacks each setting's control under its description.
private val STACKED_ROW_MAX_WIDTH = 460.dp

@Composable
internal fun SuccessBanner(text: String, onDismiss: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().background(HHTheme.colors.success.container, MaterialTheme.shapes.small).padding(start = 14.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text, style = MaterialTheme.typography.bodyMedium, color = HHTheme.colors.success.content, modifier = Modifier.weight(1f).padding(vertical = 10.dp))
        TooltipIconButton(Icons.Outlined.Close, "Dismiss", onDismiss, tint = HHTheme.colors.success.content)
    }
}
