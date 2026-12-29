package com.accord.hhtransfer.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ExitToApp
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import com.accord.hhtransfer.resources.common_open_folder
import com.accord.hhtransfer.resources.settings_accent_colour
import com.accord.hhtransfer.resources.settings_accent_content_description
import com.accord.hhtransfer.resources.settings_application
import com.accord.hhtransfer.resources.settings_colour_mode
import com.accord.hhtransfer.resources.settings_exit
import com.accord.hhtransfer.resources.settings_exit_desc
import com.accord.hhtransfer.resources.settings_exit_section
import com.accord.hhtransfer.resources.settings_exit_title
import com.accord.hhtransfer.resources.settings_generate_base
import com.accord.hhtransfer.resources.settings_no_base
import com.accord.hhtransfer.resources.settings_staging_desc
import com.accord.hhtransfer.resources.settings_summary_staging_ready
import com.accord.hhtransfer.resources.settings_version
import com.accord.hhtransfer.resources.settings_work_directory
import com.accord.hhtransfer.resources.settings_work_directory_move_hint
import com.accord.hhtransfer.resources.st_accent_hint
import com.accord.hhtransfer.resources.st_actions
import com.accord.hhtransfer.resources.st_app_version
import com.accord.hhtransfer.resources.st_base_structure
import com.accord.hhtransfer.resources.st_change
import com.accord.hhtransfer.resources.st_clone_staging
import com.accord.hhtransfer.resources.st_copied
import com.accord.hhtransfer.resources.st_copy_details
import com.accord.hhtransfer.resources.st_data
import com.accord.hhtransfer.resources.st_data_desc
import com.accord.hhtransfer.resources.st_generate_again
import com.accord.hhtransfer.resources.st_keep_existing_note
import com.accord.hhtransfer.resources.st_location
import com.accord.hhtransfer.resources.st_open_staging
import com.accord.hhtransfer.resources.st_preview
import com.accord.hhtransfer.resources.st_preview_brand
import com.accord.hhtransfer.resources.st_preview_device
import com.accord.hhtransfer.resources.st_preview_ready
import com.accord.hhtransfer.resources.st_preview_send
import com.accord.hhtransfer.resources.st_work_location_desc
import com.accord.hhtransfer.ui.components.ErrorBanner
import com.accord.hhtransfer.ui.components.TooltipIconButton
import com.accord.hhtransfer.ui.smartnav.common.FormButton
import com.accord.hhtransfer.ui.smartnav.common.HeroColors
import com.accord.hhtransfer.ui.smartnav.common.ListCaption
import com.accord.hhtransfer.ui.smartnav.common.Pill
import com.accord.hhtransfer.ui.theme.HHTheme
import com.accord.hhtransfer.ui.theme.brandHeadingFont
import com.accord.hhtransfer.ui.theme.swatch
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource

// ---- The card kit every category is built from

/** A small upper-case [title], then a white rounded card holding [content] (rows split by [Hairline]s). */
@Composable
internal fun Section(title: String?, content: @Composable ColumnScope.() -> Unit) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(18.dp)
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (title != null) ListCaption(title, Modifier.padding(horizontal = 4.dp))
        Column(Modifier.fillMaxWidth().clip(shape).background(colors.surfaceContainerLowest).border(1.dp, colors.outlineVariant, shape), content = content)
    }
}

/** The line between two rows of a card. */
@Composable
internal fun Hairline() {
    Box(Modifier.fillMaxWidth().height(1.dp).background(MaterialTheme.colorScheme.outlineVariant))
}

/** A part of a card that isn't a [SettingRow]: its own padding, its [content] stacked. */
@Composable
internal fun CardPart(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 20.dp), verticalArrangement = Arrangement.spacedBy(18.dp), content = content)
}

/**
 * One row of a card: the setting's [title] with its [description] (or [detail], for one that is more
 * than text) on the left, its [control] on the right; stacked when the card is narrow.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SettingRow(
    title: String,
    description: String?,
    detail: (@Composable () -> Unit)? = null,
    control: @Composable RowScope.() -> Unit = {},
) {
    BoxWithConstraints(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 20.dp)) {
        val label: @Composable (Modifier) -> Unit = { modifier ->
            Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                description?.let { Text(it, fontSize = 13.sp, lineHeight = 19.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                detail?.invoke()
            }
        }
        if (maxWidth < STACKED_ROW_MAX_WIDTH) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                label(Modifier)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp), itemVerticalAlignment = Alignment.CenterVertically) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically, content = control)
                }
            }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(24.dp), verticalAlignment = Alignment.CenterVertically) {
                label(Modifier.weight(1f))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically, content = control)
            }
        }
    }
}

/** A folder's path in a grey mono chip, with the whole path read out to a screen reader. */
@Composable
private fun PathChip(path: String) {
    Box(
        Modifier.widthIn(max = 380.dp).height(40.dp).background(MaterialTheme.colorScheme.surfaceContainerLow, RoundedCornerShape(10.dp)).padding(horizontal = 12.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Text(path, fontFamily = FontFamily.Monospace, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

// ---- Appearance

/** Colour mode as three pictures of the app (light, dark, following the system), then the accents with a preview. */
@Composable
internal fun AppearanceSection(settings: AppSettings, darkTheme: Boolean, viewModel: SettingsViewModel) {
    Section(stringResource(Res.string.settings_colour_mode)) {
        CardPart {
            Row(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                listOf(ThemeMode.Light, ThemeMode.Dark, ThemeMode.System).forEach { mode ->
                    ModeOption(mode, settings.themeMode == mode, Modifier.weight(1f)) { viewModel.setThemeMode(mode) }
                }
            }
        }
    }
    Section(stringResource(Res.string.settings_accent_colour)) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val wide = maxWidth >= ACCENT_PREVIEW_MIN_WIDTH
            val swatches: @Composable (Modifier) -> Unit = { modifier ->
                Column(modifier, verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text(stringResource(Res.string.st_accent_hint), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    AccentGrid(settings.accent, darkTheme, viewModel::setAccent)
                }
            }
            if (wide) {
                Row(Modifier.padding(horizontal = 24.dp, vertical = 22.dp), horizontalArrangement = Arrangement.spacedBy(32.dp)) {
                    swatches(Modifier.weight(1f))
                    AccentPreview(settings.accent.swatch(darkTheme), Modifier.width(280.dp))
                }
            } else {
                Column(Modifier.padding(horizontal = 24.dp, vertical = 22.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
                    swatches(Modifier)
                    AccentPreview(settings.accent.swatch(darkTheme), Modifier.fillMaxWidth())
                }
            }
        }
    }
}

/** A colour mode as a small picture of the app in it, with its name and a radio mark. */
@Composable
private fun ModeOption(mode: ThemeMode, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier.clip(shape)
            .border(if (selected) BorderStroke(2.dp, colors.primary) else BorderStroke(1.dp, colors.outlineVariant), shape)
            .selectable(selected, role = Role.RadioButton, onClick = onClick)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ModePicture(mode)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(mode.labelRes), fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            RadioMark(selected)
        }
    }
}

/** The picture: a dark rail, a heading bar and three cards, in the mode's own colours (System is half each). */
@Composable
private fun ModePicture(mode: ThemeMode) {
    val light = ModeInk(Color(0xFFF3F5F4), Color(0xFF0F2A26), Color.White)
    val dark = ModeInk(Color(0xFF16201E), Color(0xFF0A1513), Color(0xFF22302E))
    val ink = if (mode == ThemeMode.Dark) dark else light
    val canvas = when (mode) {
        ThemeMode.System -> Brush.horizontalGradient(0f to light.canvas, 0.5f to light.canvas, 0.5f to dark.canvas, 1f to dark.canvas)
        else -> Brush.linearGradient(listOf(ink.canvas, ink.canvas))
    }
    val card = if (mode == ThemeMode.System) Color.White.copy(alpha = 0.6f) else ink.card
    Row(Modifier.fillMaxWidth().height(120.dp).clip(RoundedCornerShape(10.dp)).background(canvas)) {
        Box(Modifier.width(22.dp).fillMaxHeight().background(ink.chrome))
        Column(Modifier.weight(1f).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.fillMaxWidth(0.6f).height(14.dp).background(ink.chrome, RoundedCornerShape(4.dp)))
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                repeat(3) { Box(Modifier.weight(1f).fillMaxHeight().background(card, RoundedCornerShape(6.dp))) }
            }
        }
    }
}

private class ModeInk(val canvas: Color, val chrome: Color, val card: Color)

@Composable
private fun RadioMark(selected: Boolean) {
    val colors = MaterialTheme.colorScheme
    Box(
        Modifier.size(18.dp)
            .border(1.5.dp, if (selected) colors.primary else colors.outline, CircleShape)
            .background(if (selected) colors.primary else colors.surfaceContainerLowest, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (selected) Icon(Icons.Outlined.Check, contentDescription = null, tint = colors.onPrimary, modifier = Modifier.size(12.dp))
    }
}

/** Every accent, three to a row: its swatch (ticked when chosen), name and colour code. */
@Composable
private fun AccentGrid(selected: AccentColor, darkTheme: Boolean, onSelect: (AccentColor) -> Unit) {
    Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        AccentColor.entries.chunked(3).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { accent -> AccentOption(accent, accent == selected, darkTheme, Modifier.weight(1f)) { onSelect(accent) } }
                repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun AccentOption(accent: AccentColor, selected: Boolean, darkTheme: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val swatch = accent.swatch(darkTheme)
    val shape = RoundedCornerShape(12.dp)
    val name = stringResource(accent.labelRes)
    val description = stringResource(Res.string.settings_accent_content_description, name)
    Row(
        modifier.clip(shape)
            .background(colors.surfaceContainerLowest)
            .border(if (selected) BorderStroke(2.dp, swatch) else BorderStroke(1.dp, colors.outlineVariant), shape)
            .selectable(selected, role = Role.RadioButton, onClick = onClick)
            .semantics { contentDescription = description }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(28.dp).background(swatch, CircleShape), contentAlignment = Alignment.Center) {
            if (selected) Icon(Icons.Outlined.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
        }
        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(name, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(swatch.hex(), fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = colors.onSurfaceVariant, maxLines = 1)
        }
    }
}

/** "#0E7C6B": the colour's red, green and blue. */
private fun Color.hex(): String = "#" + (toArgb() and 0xFFFFFF).toString(16).padStart(6, '0').uppercase()

/** A little SmartNav page in the [accent]: a ticked device, a progress bar, a switch and a button. */
@Composable
private fun AccentPreview(accent: Color, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(16.dp)
    val label = stringResource(Res.string.st_preview)
    Column(modifier.clip(shape).border(1.dp, colors.outlineVariant, shape).semantics { contentDescription = label }) {
        Row(
            Modifier.fillMaxWidth().height(44.dp).background(HeroColors.Ink).padding(horizontal = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(22.dp).background(accent, RoundedCornerShape(7.dp)))
            Text(stringResource(Res.string.st_preview_brand), fontFamily = brandHeadingFont(), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
        }
        Column(Modifier.fillMaxWidth().background(colors.surfaceContainerLow).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                Modifier.fillMaxWidth().background(colors.surfaceContainerLowest, RoundedCornerShape(12.dp)).border(1.5.dp, accent, RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(18.dp).background(accent, RoundedCornerShape(5.dp)), contentAlignment = Alignment.Center) {
                    Icon(Icons.Outlined.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(12.dp))
                }
                Text(stringResource(Res.string.st_preview_device), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                Text(
                    stringResource(Res.string.st_preview_ready),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = accent,
                    modifier = Modifier.background(accent.copy(alpha = 0.14f), CircleShape).padding(horizontal = 8.dp, vertical = 2.dp),
                )
            }
            Box(Modifier.fillMaxWidth().height(6.dp).background(colors.surfaceContainer, RoundedCornerShape(3.dp))) {
                Box(Modifier.fillMaxWidth(0.64f).fillMaxHeight().background(accent, RoundedCornerShape(3.dp)))
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.width(40.dp).height(24.dp).background(accent, RoundedCornerShape(12.dp)).padding(3.dp), contentAlignment = Alignment.CenterEnd) {
                    Box(Modifier.size(18.dp).background(Color.White, CircleShape))
                }
                Spacer(Modifier.weight(1f))
                Box(Modifier.height(34.dp).background(accent, RoundedCornerShape(10.dp)).padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
                    Text(stringResource(Res.string.st_preview_send), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                }
            }
        }
    }
}

// ---- Folders

/**
 * This computer's own data (the database, fetched track logs, what Device management saves) and,
 * apart from it, Clone's staging folder: the only place the staging folder is chosen or generated.
 */
@Composable
internal fun FoldersSection(
    workDirectory: String,
    smartNav: SmartNavUiState,
    viewModel: SettingsViewModel,
    smartNavViewModel: SmartNavViewModel,
) {
    Section(stringResource(Res.string.settings_work_directory)) {
        SettingRow(stringResource(Res.string.st_location), stringResource(Res.string.st_work_location_desc)) { PathChip(workDirectory) }
        Hairline()
        SettingRow(stringResource(Res.string.st_actions), stringResource(Res.string.settings_work_directory_move_hint)) {
            FormButton(stringResource(Res.string.common_open_folder), { viewModel.openFolder(workDirectory) }, icon = Icons.Outlined.FolderOpen, height = 40.dp)
            FormButton(stringResource(Res.string.st_change), viewModel::chooseWorkDirectory, height = 40.dp)
        }
    }
    Section(stringResource(Res.string.st_clone_staging)) {
        SettingRow(stringResource(Res.string.st_location), stringResource(Res.string.settings_staging_desc)) {
            PathChip(smartNav.workspacePath)
            TooltipIconButton(Icons.Outlined.FolderOpen, stringResource(Res.string.st_open_staging), { viewModel.openFolder(smartNav.workspacePath) })
        }
        Hairline()
        SettingRow(
            stringResource(Res.string.st_base_structure),
            description = null,
            detail = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (smartNav.baseStructureReady) Pill(stringResource(Res.string.settings_summary_staging_ready), HHTheme.colors.success, dot = true)
                    else Pill(stringResource(Res.string.settings_no_base), HHTheme.colors.warning, dot = true)
                    Text(stringResource(Res.string.st_keep_existing_note), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
        ) {
            FormButton(
                stringResource(if (smartNav.baseStructureReady) Res.string.st_generate_again else Res.string.settings_generate_base),
                smartNavViewModel::generateBaseStructure,
                icon = Icons.Outlined.Build,
                enabled = !smartNav.isWorking,
                busy = smartNav.isWorking,
                height = 40.dp,
            )
            FormButton(stringResource(Res.string.st_change), smartNavViewModel::chooseWorkspace, height = 40.dp)
        }
        if (smartNav.error != null || smartNav.message != null) {
            CardPart {
                smartNav.error?.let { ErrorBanner(it.asString(), onDismiss = smartNavViewModel::dismissMessage) }
                smartNav.message?.let { SuccessBanner(it.asString(), smartNavViewModel::dismissMessage) }
            }
        }
    }
}

// ---- About

/** The version (with Copy details), where the data is kept, and Exit. */
@Composable
internal fun AboutSection(app: AppInfo, workDirectory: String, viewModel: SettingsViewModel, onExit: () -> Unit) {
    val clipboard = LocalClipboardManager.current
    var copied by remember { mutableStateOf(false) }
    LaunchedEffect(copied) {
        if (copied) {
            delay(COPIED_FOR_MS)
            copied = false
        }
    }
    val version = stringResource(Res.string.st_app_version, app.name, app.version)
    Section(stringResource(Res.string.settings_application)) {
        SettingRow(stringResource(Res.string.settings_version), version) {
            FormButton(
                stringResource(if (copied) Res.string.st_copied else Res.string.st_copy_details),
                {
                    clipboard.setText(AnnotatedString(version))
                    copied = true
                },
                icon = if (copied) Icons.Outlined.Check else Icons.Outlined.ContentCopy,
                height = 40.dp,
            )
        }
        Hairline()
        SettingRow(stringResource(Res.string.st_data), stringResource(Res.string.st_data_desc)) {
            FormButton(stringResource(Res.string.common_open_folder), { viewModel.openFolder(workDirectory) }, icon = Icons.Outlined.FolderOpen, height = 40.dp)
        }
    }
    Section(stringResource(Res.string.settings_exit_section)) {
        SettingRow(stringResource(Res.string.settings_exit_title), stringResource(Res.string.settings_exit_desc)) {
            FormButton(stringResource(Res.string.settings_exit), onExit, icon = Icons.AutoMirrored.Outlined.ExitToApp, height = 40.dp)
        }
    }
}

/** How long "Copied" shows before the button says Copy details again. */
private const val COPIED_FOR_MS = 2_000L

/** Below this, the accent preview goes under the swatches. */
private val ACCENT_PREVIEW_MIN_WIDTH = 720.dp
