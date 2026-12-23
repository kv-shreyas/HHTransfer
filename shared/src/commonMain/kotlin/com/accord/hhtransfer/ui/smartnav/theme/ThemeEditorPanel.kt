package com.accord.hhtransfer.ui.smartnav.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.MenuOpen
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.accord.hhtransfer.domain.model.ThemeEdit
import com.accord.hhtransfer.domain.model.ThemeNames
import com.accord.hhtransfer.domain.model.themeMapName
import com.accord.hhtransfer.presentation.maps.ThemeEditorUiState
import com.accord.hhtransfer.presentation.maps.ThemeEditorViewModel
import com.accord.hhtransfer.presentation.maps.ThemeSession
import com.accord.hhtransfer.ui.navigation.BackHandler
import com.accord.hhtransfer.ui.components.TooltipIconButton
import com.accord.hhtransfer.ui.components.dialog.InputDialog
import com.accord.hhtransfer.ui.smartnav.ConfirmDialog
import com.accord.hhtransfer.ui.smartnav.Muted
import com.accord.hhtransfer.ui.smartnav.Pill
import com.accord.hhtransfer.ui.smartnav.PrimaryButton
import com.accord.hhtransfer.ui.smartnav.Tile
import com.accord.hhtransfer.ui.theme.HHTheme
import com.accord.hhtransfer.presentation.common.toUiText
import com.accord.hhtransfer.presentation.common.uiText
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.theme_name_taken
import com.accord.hhtransfer.resources.count_change
import com.accord.hhtransfer.ui.smartnav.countOf
import org.jetbrains.compose.resources.stringResource
import com.accord.hhtransfer.resources.theme_all_changes_saved
import com.accord.hhtransfer.resources.theme_click_anything_map_find_how
import com.accord.hhtransfer.resources.theme_discard_changes
import com.accord.hhtransfer.resources.theme_hide_editor_so_map_fills
import com.accord.hhtransfer.resources.theme_leave_theme_editor
import com.accord.hhtransfer.resources.theme_leave_without_saving
import com.accord.hhtransfer.resources.theme_not_saved
import com.accord.hhtransfer.resources.theme_not_saved_yet
import com.accord.hhtransfer.resources.theme_redrawing_map
import com.accord.hhtransfer.resources.theme_save
import com.accord.hhtransfer.resources.theme_save_2
import com.accord.hhtransfer.resources.theme_save_new_theme
import com.accord.hhtransfer.resources.theme_save_theme
import com.accord.hhtransfer.resources.theme_saved
import com.accord.hhtransfer.resources.theme_saved_themes_go_library_handhelds
import com.accord.hhtransfer.resources.theme_start_over
import com.accord.hhtransfer.resources.theme_start_over_2
import com.accord.hhtransfer.resources.theme_start_over_from
import com.accord.hhtransfer.resources.theme_theme_editor
import com.accord.hhtransfer.resources.theme_theme_name
import com.accord.hhtransfer.resources.theme_undo_last_change
import com.accord.hhtransfer.resources.theme_undoes_all_goes_back
import com.accord.hhtransfer.resources.theme_your_will_lost_map_goes
import com.accord.hhtransfer.resources.theme_tab_colours
import com.accord.hhtransfer.resources.theme_tab_features
import com.accord.hhtransfer.resources.theme_tab_labels
import org.jetbrains.compose.resources.StringResource

private enum class EditorTab(val title: StringResource) {
    Colours(Res.string.theme_tab_colours),
    Labels(Res.string.theme_tab_labels),
    Features(Res.string.theme_tab_features),
}

/** A colour being picked: what the dialog says, and the change a chosen colour makes (null for none). */
internal class ColorRequest(val title: String, val message: String?, val initial: String?, val edit: (String) -> ThemeEdit?)

/**
 * The theme editor, in place of the map list while a vector map's theme is edited. Every change shows
 * on the map straight away. Three tabs, from the broadest change to the finest: Colours (change a
 * colour everywhere), Labels (text size, and each label's look) and Features (how each kind of road,
 * water or land is drawn).
 */
@Composable
internal fun ThemeEditorPanel(
    session: ThemeSession,
    editor: ThemeEditorUiState,
    viewModel: ThemeEditorViewModel,
    onHide: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var tab by remember { mutableStateOf(EditorTab.Colours) }
    var picking by remember { mutableStateOf<ColorRequest?>(null) }
    var naming by remember { mutableStateOf(false) }
    var confirmLeave by remember { mutableStateOf(false) }
    var confirmReset by remember { mutableStateOf(false) }
    val theme = session.theme
    val palette = remember(theme) { theme.colors.map { it.argb } }
    val pick: (ColorRequest) -> Unit = { picking = it }
    // Back does what the arrow in the header does: leave the editor, asking first when changes are unsaved.
    BackHandler { if (session.hasUnsavedChanges) confirmLeave = true else viewModel.stopEditing() }
    // Declared after, so it answers first: a click on the map shows what is there, and Back closes that.
    BackHandler(editor.pick != null) { viewModel.clearPick() }

    Column(modifier.background(MaterialTheme.colorScheme.surfaceContainerLowest)) {
        // Header: where you are, and the ways back.
        Column(Modifier.padding(start = 8.dp, end = 8.dp, top = 14.dp, bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TooltipIconButton(Icons.AutoMirrored.Outlined.ArrowBack, stringResource(Res.string.theme_leave_theme_editor), { if (session.hasUnsavedChanges) confirmLeave = true else viewModel.stopEditing() })
                Tile(Icons.Outlined.Palette, HHTheme.colors.mapsTile, size = 36.dp)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(stringResource(Res.string.theme_theme_editor), style = MaterialTheme.typography.titleMedium)
                    Text(
                        "${session.map.name} · ${session.baseName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                TooltipIconButton(Icons.AutoMirrored.Outlined.Undo, stringResource(Res.string.theme_undo_last_change), viewModel::undo, enabled = session.edits.isNotEmpty())
                TooltipIconButton(Icons.Outlined.RestartAlt, stringResource(Res.string.theme_start_over_from, session.baseName), { confirmReset = true }, enabled = session.edits.isNotEmpty())
                TooltipIconButton(Icons.AutoMirrored.Outlined.MenuOpen, stringResource(Res.string.theme_hide_editor_so_map_fills), onHide)
            }
            Box(Modifier.padding(horizontal = 12.dp)) { EditorStatus(session) }
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
                EditorTab.entries.forEachIndexed { index, entry ->
                    SegmentedButton(
                        selected = tab == entry && editor.pick == null,
                        onClick = {
                            tab = entry
                            viewModel.clearPick()
                        },
                        shape = SegmentedButtonDefaults.itemShape(index, EditorTab.entries.size),
                        modifier = Modifier.height(36.dp),
                    ) { Text(stringResource(entry.title), style = MaterialTheme.typography.labelLarge, maxLines = 1) }
                }
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        Box(Modifier.weight(1f).fillMaxWidth()) {
            val picked = editor.pick
            when {
                // A click on the map shows what is there, in place of the tabs, until it is closed.
                picked != null -> PickedTab(picked, theme, palette, viewModel::change, pick, onClose = viewModel::clearPick)
                tab == EditorTab.Colours -> ColoursTab(theme, palette, viewModel::change, pick)
                tab == EditorTab.Labels -> LabelsTab(session, palette, viewModel::change, pick)
                else -> FeaturesTab(theme, palette, viewModel::change, pick)
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Row(
            Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainerLow).padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    if (session.savedAs != null) stringResource(Res.string.theme_saved, session.savedAs.name) else stringResource(Res.string.theme_not_saved_yet),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Muted(stringResource(Res.string.theme_saved_themes_go_library_handhelds))
            }
            PrimaryButton(stringResource(Res.string.theme_save), { naming = true }, enabled = session.edits.isNotEmpty() || session.savedAs == null, icon = Icons.Outlined.Save, busy = editor.isSaving)
        }
    }

    picking?.let { request ->
        // The edits from before the picker opened: the colour being tried replaces whatever was tried
        // last, so using the picker once is one step to undo, and Cancel goes back to exactly these.
        val before = remember(request) { session.edits }
        val tryColor: (String) -> Unit = { color -> viewModel.replaceEdits(before + listOfNotNull(request.edit(color))) }
        ColorPickerDialog(
            title = request.title,
            message = request.message,
            initial = request.initial,
            suggestions = palette,
            onPreview = tryColor,
            onPick = { color ->
                picking = null
                tryColor(color)
            },
            onDismiss = {
                picking = null
                viewModel.replaceEdits(before)
            },
        )
    }

    if (naming) {
        val taken = remember(editor.library, session) {
            editor.library.filter { it.mapName == session.map.themeMapName && it.name != session.savedAs?.name }.map { it.name.lowercase() }.toSet()
        }
        InputDialog(
            title = if (session.savedAs != null) stringResource(Res.string.theme_save_theme) else stringResource(Res.string.theme_save_new_theme),
            label = stringResource(Res.string.theme_theme_name),
            initialValue = session.suggestedName,
            confirmLabel = stringResource(Res.string.theme_save_2),
            icon = Icons.Outlined.Save,
            validate = { name -> ThemeNames.problem(name)?.toUiText() ?: if (name.trim().lowercase() in taken) uiText(Res.string.theme_name_taken, name.trim()) else null },
            onConfirm = { name ->
                naming = false
                viewModel.save(name.trim())
            },
            onDismiss = { naming = false },
        )
    }

    if (confirmLeave) {
        ConfirmDialog(
            title = stringResource(Res.string.theme_leave_without_saving),
            body = stringResource(Res.string.theme_your_will_lost_map_goes, countOf(Res.plurals.count_change, session.edits.size), session.baseName),
            confirmLabel = stringResource(Res.string.theme_discard_changes),
            destructive = true,
            onResult = { discard ->
                confirmLeave = false
                if (discard) viewModel.stopEditing()
            },
        )
    }
    if (confirmReset) {
        ConfirmDialog(
            title = stringResource(Res.string.theme_start_over),
            body = stringResource(Res.string.theme_undoes_all_goes_back, countOf(Res.plurals.count_change, session.edits.size), session.baseName),
            confirmLabel = stringResource(Res.string.theme_start_over_2),
            onResult = { reset ->
                confirmReset = false
                if (reset) viewModel.reset()
            },
        )
    }
}

@Composable
private fun EditorStatus(session: ThemeSession) {
    when {
        session.isApplying -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            CircularProgressIndicator(Modifier.size(14.dp), strokeWidth = 2.dp)
            Text(stringResource(Res.string.theme_redrawing_map), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        session.hasUnsavedChanges -> Pill(stringResource(Res.string.theme_not_saved, countOf(Res.plurals.count_change, session.edits.size)), HHTheme.colors.warning, dot = true)
        session.savedAs != null -> Pill(stringResource(Res.string.theme_all_changes_saved), HHTheme.colors.success, dot = true)
        else -> Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.TouchApp, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(stringResource(Res.string.theme_click_anything_map_find_how), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

// ---- Colours --------------------------------------------------------------------------------------
