package com.accord.hhtransfer.ui.settings

import com.accord.hhtransfer.presentation.common.asString
import com.accord.hhtransfer.presentation.common.labelRes
import com.accord.hhtransfer.presentation.port.DisplayFormatter
import com.accord.hhtransfer.presentation.updates.SecureQtUpdateViewModel
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.accord.hhtransfer.presentation.settings.SettingsViewModel
import com.accord.hhtransfer.presentation.smartnav.SmartNavConfirmation
import com.accord.hhtransfer.presentation.smartnav.SmartNavViewModel
import com.accord.hhtransfer.ui.components.ErrorBanner
import com.accord.hhtransfer.ui.components.ScreenHeader
import com.accord.hhtransfer.ui.components.TooltipIconButton
import com.accord.hhtransfer.ui.smartnav.ConflictDialog
import com.accord.hhtransfer.ui.smartnav.Muted
import com.accord.hhtransfer.ui.theme.HHTheme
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
import com.accord.hhtransfer.resources.common_dismiss
import com.accord.hhtransfer.resources.settings_base_exists_intro
import com.accord.hhtransfer.resources.settings_base_exists_title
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
import com.accord.hhtransfer.resources.settings_keep_existing
import com.accord.hhtransfer.resources.settings_keep_existing_hint
import com.accord.hhtransfer.resources.settings_staging_folder
import com.accord.hhtransfer.resources.settings_summary_appearance
import com.accord.hhtransfer.resources.settings_summary_no_base
import com.accord.hhtransfer.resources.settings_summary_not_signed_in
import com.accord.hhtransfer.resources.settings_summary_phone_app
import com.accord.hhtransfer.resources.settings_summary_signed_in_as
import com.accord.hhtransfer.resources.settings_summary_staging_ready
import com.accord.hhtransfer.resources.settings_summary_version
import com.accord.hhtransfer.resources.settings_title
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.StringResource

/** The groups Settings is split into, each listed on the left with a summary of what it holds. */
enum class SettingsCategory(val title: StringResource, val description: StringResource) {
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
        SettingsCategory.Appearance to stringResource(Res.string.settings_summary_appearance, stringResource(state.settings.themeMode.labelRes), stringResource(state.settings.accent.labelRes)),
        SettingsCategory.Folders to if (smartNav.baseStructureReady) stringResource(Res.string.settings_summary_staging_ready) else stringResource(Res.string.settings_summary_no_base),
        SettingsCategory.PhoneApp to stringResource(Res.string.settings_summary_phone_app),
        SettingsCategory.Account to (signedIn?.session?.role?.let { stringResource(Res.string.settings_summary_signed_in_as, stringResource(it.labelRes)) } ?: stringResource(Res.string.settings_summary_not_signed_in)),
        SettingsCategory.About to stringResource(Res.string.settings_summary_version, state.app.version),
    )
    val warnings = setOfNotNull(SettingsCategory.Folders.takeIf { !smartNav.baseStructureReady })

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val sideList = maxWidth >= SIDE_LIST_MIN_WIDTH
        val compact = maxWidth < COMPACT_MAX_WIDTH
        val content: @Composable () -> Unit = {
            Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
                CategoryHeading(selected)
                state.error?.let { ErrorBanner(it.asString(), onDismiss = viewModel::dismissError) }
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

internal val SettingsCategory.icon: ImageVector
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

private val SIDE_LIST_MIN_WIDTH = 860.dp

private val SIDE_LIST_WIDTH = 300.dp

private val COMPACT_MAX_WIDTH = 600.dp
// A card narrower than this stacks each setting's control under its description.

internal val STACKED_ROW_MAX_WIDTH = 460.dp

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
