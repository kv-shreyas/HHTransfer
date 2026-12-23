package com.accord.hhtransfer.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ExitToApp
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Check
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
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
import com.accord.hhtransfer.presentation.common.asString
import com.accord.hhtransfer.presentation.common.labelRes
import com.accord.hhtransfer.presentation.settings.AppInfo
import com.accord.hhtransfer.presentation.settings.SettingsViewModel
import com.accord.hhtransfer.presentation.smartnav.SmartNavUiState
import com.accord.hhtransfer.presentation.smartnav.SmartNavViewModel
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.common_choose
import com.accord.hhtransfer.resources.common_open_folder
import com.accord.hhtransfer.resources.settings_accent
import com.accord.hhtransfer.resources.settings_accent_colour
import com.accord.hhtransfer.resources.settings_accent_content_description
import com.accord.hhtransfer.resources.settings_application
import com.accord.hhtransfer.resources.settings_base_ready
import com.accord.hhtransfer.resources.settings_colour_mode
import com.accord.hhtransfer.resources.settings_exit
import com.accord.hhtransfer.resources.settings_exit_desc
import com.accord.hhtransfer.resources.settings_exit_section
import com.accord.hhtransfer.resources.settings_exit_title
import com.accord.hhtransfer.resources.settings_generate_base
import com.accord.hhtransfer.resources.settings_name
import com.accord.hhtransfer.resources.settings_no_base
import com.accord.hhtransfer.resources.settings_smartnav_staging
import com.accord.hhtransfer.resources.settings_staging_desc
import com.accord.hhtransfer.resources.settings_staging_title
import com.accord.hhtransfer.resources.settings_theme
import com.accord.hhtransfer.resources.settings_version
import com.accord.hhtransfer.resources.settings_work_directory
import com.accord.hhtransfer.resources.settings_work_directory_desc
import com.accord.hhtransfer.resources.settings_work_directory_move_hint
import com.accord.hhtransfer.resources.settings_work_directory_title
import com.accord.hhtransfer.resources.settings_work_directory_used_by
import com.accord.hhtransfer.ui.components.BrandLogo
import com.accord.hhtransfer.ui.components.ErrorBanner
import com.accord.hhtransfer.ui.smartnav.common.Card
import com.accord.hhtransfer.ui.smartnav.common.Eyebrow
import com.accord.hhtransfer.ui.smartnav.common.Muted
import com.accord.hhtransfer.ui.smartnav.common.Pill
import com.accord.hhtransfer.ui.smartnav.common.SecondaryButton
import com.accord.hhtransfer.ui.theme.CodeTextStyle
import com.accord.hhtransfer.ui.theme.HHTheme
import com.accord.hhtransfer.ui.theme.onSwatch
import com.accord.hhtransfer.ui.theme.swatch
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun AppearanceSection(settings: AppSettings, darkTheme: Boolean, viewModel: SettingsViewModel) {
    Section(stringResource(Res.string.settings_theme)) {
        SettingRow(stringResource(Res.string.settings_colour_mode), null) {
            SingleChoiceSegmentedButtonRow {
                ThemeMode.entries.forEachIndexed { i, mode ->
                    SegmentedButton(
                        selected = settings.themeMode == mode,
                        onClick = { viewModel.setThemeMode(mode) },
                        shape = SegmentedButtonDefaults.itemShape(i, ThemeMode.entries.size),
                        modifier = Modifier.height(36.dp),
                    ) { Text(stringResource(mode.labelRes), style = MaterialTheme.typography.labelLarge, maxLines = 1) }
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
internal fun WorkDirectorySection(path: String, viewModel: SettingsViewModel) {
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
internal fun WorkspaceSection(smartNav: SmartNavUiState, viewModel: SmartNavViewModel, onOpenFolder: () -> Unit) {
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
        smartNav.error?.let { ErrorBanner(it.asString(), onDismiss = viewModel::dismissMessage) }
        smartNav.message?.let { SuccessBanner(it.asString(), viewModel::dismissMessage) }
    }
}

@Composable
internal fun AboutSection(app: AppInfo, onExit: () -> Unit) {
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
            val accentDescription = stringResource(Res.string.settings_accent_content_description, stringResource(accent.labelRes))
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
                    stringResource(accent.labelRes),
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
