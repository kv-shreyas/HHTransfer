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
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.common_choose
import com.accord.hhtransfer.resources.common_dismiss
import com.accord.hhtransfer.resources.common_open_folder
import com.accord.hhtransfer.resources.settings_accent
import com.accord.hhtransfer.resources.settings_accent_colour
import com.accord.hhtransfer.resources.settings_application
import com.accord.hhtransfer.resources.settings_base_exists_intro
import com.accord.hhtransfer.resources.settings_base_exists_title
import com.accord.hhtransfer.resources.settings_base_ready
import com.accord.hhtransfer.resources.settings_cat_about
import com.accord.hhtransfer.resources.settings_cat_about_desc
import com.accord.hhtransfer.resources.settings_cat_account
import com.accord.hhtransfer.resources.settings_cat_account_desc
import com.accord.hhtransfer.resources.settings_cat_appearance
import com.accord.hhtransfer.resources.settings_cat_appearance_desc
import com.accord.hhtransfer.resources.settings_cat_folders
import com.accord.hhtransfer.resources.settings_cat_folders_desc
import com.accord.hhtransfer.resources.settings_cat_phone_app
import com.accord.hhtransfer.resources.settings_cat_phone_app_desc
import com.accord.hhtransfer.resources.settings_choose_category
import com.accord.hhtransfer.resources.settings_colour_mode
import com.accord.hhtransfer.resources.settings_exit
import com.accord.hhtransfer.resources.settings_exit_desc
import com.accord.hhtransfer.resources.settings_exit_section
import com.accord.hhtransfer.resources.settings_exit_title
import com.accord.hhtransfer.resources.settings_generate_base
import com.accord.hhtransfer.resources.settings_keep_existing
import com.accord.hhtransfer.resources.settings_keep_existing_hint
import com.accord.hhtransfer.resources.settings_name
import com.accord.hhtransfer.resources.settings_no_base
import com.accord.hhtransfer.resources.settings_smartnav_staging
import com.accord.hhtransfer.resources.settings_staging_desc
import com.accord.hhtransfer.resources.settings_staging_folder
import com.accord.hhtransfer.resources.settings_staging_title
import com.accord.hhtransfer.resources.settings_summary_appearance
import com.accord.hhtransfer.resources.settings_summary_no_base
import com.accord.hhtransfer.resources.settings_summary_not_signed_in
import com.accord.hhtransfer.resources.settings_summary_phone_app
import com.accord.hhtransfer.resources.settings_summary_signed_in_as
import com.accord.hhtransfer.resources.settings_summary_staging_ready
import com.accord.hhtransfer.resources.settings_summary_version
import com.accord.hhtransfer.resources.settings_theme
import com.accord.hhtransfer.resources.settings_title
import com.accord.hhtransfer.resources.settings_version
import com.accord.hhtransfer.resources.settings_work_directory
import com.accord.hhtransfer.resources.settings_work_directory_desc
import com.accord.hhtransfer.resources.settings_work_directory_move_hint
import com.accord.hhtransfer.resources.settings_work_directory_title
import com.accord.hhtransfer.resources.settings_work_directory_used_by
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.StringResource
import com.accord.hhtransfer.resources.settings_accent_content_description

/** The groups Settings is split into, each listed on the left with a summary of what it holds. */
private enum class SettingsCategory(val title: StringResource, val description: StringResource) {
    Appearance(Res.string.settings_cat_appearance, Res.string.settings_cat_appearance_desc),
    Folders(Res.string.settings_cat_folders, Res.string.settings_cat_folders_desc),
    PhoneApp(Res.string.settings_cat_phone_app, Res.string.settings_cat_phone_app_desc),
    Account(Res.string.settings_cat_account, Res.string.settings_cat_account_desc),
    About(Res.string.settings_cat_about, Res.string.settings_cat_about_desc),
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
            title = stringResource(Res.string.settings_base_exists_title),
            intro = stringResource(Res.string.settings_base_exists_intro),
            sections = mapOf("" to mapOf(stringResource(Res.string.settings_staging_folder) to confirmation.existing)),
            count = confirmation.existing.size,
            skipLabel = stringResource(Res.string.settings_keep_existing),
            skipHint = stringResource(Res.string.settings_keep_existing_hint),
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
        SettingsCategory.Appearance to stringResource(Res.string.settings_summary_appearance, state.settings.themeMode.label, state.settings.accent.label),
        SettingsCategory.Folders to if (smartNav.baseStructureReady) stringResource(Res.string.settings_summary_staging_ready) else stringResource(Res.string.settings_summary_no_base),
        SettingsCategory.PhoneApp to stringResource(Res.string.settings_summary_phone_app),
        SettingsCategory.Account to (signedIn?.session?.role?.let { stringResource(Res.string.settings_summary_signed_in_as, it.label) } ?: stringResource(Res.string.settings_summary_not_signed_in)),
        SettingsCategory.About to stringResource(Res.string.settings_summary_version, state.app.version),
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
                    ScreenHeader(title = stringResource(Res.string.settings_title), subtitle = stringResource(Res.string.settings_choose_category))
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
                    ScreenHeader(title = stringResource(Res.string.settings_title))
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
                stringResource(category.title),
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
                label = { Text(stringResource(category.title), style = MaterialTheme.typography.labelLarge) },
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
            Text(stringResource(category.title), style = MaterialTheme.typography.headlineSmall)
            Muted(stringResource(category.description))
        }
    }
}

@Composable
private fun AppearanceSection(settings: AppSettings, darkTheme: Boolean, viewModel: SettingsViewModel) {
    Section(stringResource(Res.string.settings_theme)) {
        SettingRow(stringResource(Res.string.settings_colour_mode), null) {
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
    Section(stringResource(Res.string.settings_accent_colour)) {
        Text(stringResource(Res.string.settings_accent), style = MaterialTheme.typography.titleSmall)
        AccentPicker(settings.accent, darkTheme, viewModel::setAccent)
    }
}

/**
 * This computer's own data: the waypoints and routes database, fetched track logs, and what Device
 * management saves to This Computer. Kept apart from the staging folder, which only holds what Clone sends.
 */
@Composable
private fun WorkDirectorySection(path: String, viewModel: SettingsViewModel) {
    Section(stringResource(Res.string.settings_work_directory)) {
        SettingRow(stringResource(Res.string.settings_work_directory_title), stringResource(Res.string.settings_work_directory_desc)) {
            Pill(stringResource(Res.string.settings_work_directory_used_by), HHTheme.colors.info)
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
            SecondaryButton(stringResource(Res.string.common_choose), viewModel::chooseWorkDirectory, icon = Icons.Outlined.DriveFolderUpload)
            SecondaryButton(stringResource(Res.string.common_open_folder), { viewModel.openFolder(path) }, icon = Icons.Outlined.FolderOpen)
        }
        Muted(stringResource(Res.string.settings_work_directory_move_hint))
    }
}

/** The only place the staging folder is chosen or generated; SmartNav's pages show it and link here. */
@Composable
private fun WorkspaceSection(smartNav: SmartNavUiState, viewModel: SmartNavViewModel, onOpenFolder: () -> Unit) {
    Section(stringResource(Res.string.settings_smartnav_staging)) {
        SettingRow(stringResource(Res.string.settings_staging_title), stringResource(Res.string.settings_staging_desc)) {
            if (smartNav.baseStructureReady) {
                Pill(stringResource(Res.string.settings_base_ready), HHTheme.colors.success, dot = true)
            } else {
                Pill(stringResource(Res.string.settings_no_base), HHTheme.colors.warning, dot = true)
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
            SecondaryButton(stringResource(Res.string.common_choose), viewModel::chooseWorkspace, icon = Icons.Outlined.DriveFolderUpload)
            SecondaryButton(
                stringResource(Res.string.settings_generate_base),
                viewModel::generateBaseStructure,
                enabled = !smartNav.isWorking,
                icon = Icons.Outlined.Build,
            )
            SecondaryButton(stringResource(Res.string.common_open_folder), onOpenFolder, icon = Icons.Outlined.FolderOpen)
        }
        smartNav.error?.let { ErrorBanner(it, onDismiss = viewModel::dismissMessage) }
        smartNav.message?.let { SuccessBanner(it, viewModel::dismissMessage) }
    }
}

@Composable
private fun AboutSection(app: AppInfo, onExit: () -> Unit) {
    BrandLogo(Modifier.padding(start = 4.dp, top = 4.dp, bottom = 4.dp), maxWidth = 220.dp)
    Section(stringResource(Res.string.settings_application)) {
        InfoRow(stringResource(Res.string.settings_name), app.name)
        HorizontalDivider(color = MaterialTheme.colorScheme.surfaceContainer)
        InfoRow(stringResource(Res.string.settings_version), app.version)
    }
    Section(stringResource(Res.string.settings_exit_section)) {
        SettingRow(stringResource(Res.string.settings_exit_title), stringResource(Res.string.settings_exit_desc)) {
            TextButton(onExit, shape = MaterialTheme.shapes.small) {
                Icon(Icons.AutoMirrored.Outlined.ExitToApp, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                Text(stringResource(Res.string.settings_exit), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(start = 8.dp))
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
            val accentDescription = stringResource(Res.string.settings_accent_content_description, accent.label)
            Column(
                Modifier.width(68.dp)
                    .selectable(isSelected, role = Role.RadioButton, onClick = { onSelect(accent) })
                    .semantics { contentDescription = accentDescription }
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
        TooltipIconButton(Icons.Outlined.Close, stringResource(Res.string.common_dismiss), onDismiss, tint = HHTheme.colors.success.content)
    }
}
