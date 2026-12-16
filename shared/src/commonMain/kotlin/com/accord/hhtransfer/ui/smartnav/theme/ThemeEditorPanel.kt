package com.accord.hhtransfer.ui.smartnav.theme

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.MenuOpen
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CropSquare
import androidx.compose.material.icons.outlined.PinDrop
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.Timeline
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.accord.hhtransfer.domain.model.MapHit
import com.accord.hhtransfer.domain.model.MapHitKind
import com.accord.hhtransfer.domain.model.MapTheme
import com.accord.hhtransfer.domain.model.featuresFor
import com.accord.hhtransfer.domain.model.ThemeCategory
import com.accord.hhtransfer.domain.model.ThemeEdit
import com.accord.hhtransfer.domain.model.ThemeFeature
import com.accord.hhtransfer.domain.model.ThemeNames
import com.accord.hhtransfer.domain.model.ThemeNumbers
import com.accord.hhtransfer.domain.model.ThemeProperty
import com.accord.hhtransfer.domain.model.ThemeStyle
import com.accord.hhtransfer.domain.model.themeMapName
import com.accord.hhtransfer.presentation.maps.MapPick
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
import com.accord.hhtransfer.ui.smartnav.plural
import com.accord.hhtransfer.ui.theme.CodeTextStyle
import com.accord.hhtransfer.ui.theme.HHTheme
import com.accord.hhtransfer.ui.theme.cardBorder
import com.accord.hhtransfer.ui.smartnav.map.formatLatitude
import com.accord.hhtransfer.ui.smartnav.map.formatLongitude
import kotlin.math.roundToInt

private enum class EditorTab(val title: String) {
    Colours("Colours"),
    Labels("Labels"),
    Features("Features"),
}

/** A colour being picked: what the dialog says, and the change a chosen colour makes (null for none). */
private class ColorRequest(val title: String, val message: String?, val initial: String?, val edit: (String) -> ThemeEdit?)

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
                TooltipIconButton(Icons.AutoMirrored.Outlined.ArrowBack, "Leave the theme editor", { if (session.hasUnsavedChanges) confirmLeave = true else viewModel.stopEditing() })
                Tile(Icons.Outlined.Palette, HHTheme.colors.mapsTile, size = 36.dp)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text("Theme editor", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "${session.map.name} · ${session.baseName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                TooltipIconButton(Icons.AutoMirrored.Outlined.Undo, "Undo the last change", viewModel::undo, enabled = session.edits.isNotEmpty())
                TooltipIconButton(Icons.Outlined.RestartAlt, "Start over from ${session.baseName}", { confirmReset = true }, enabled = session.edits.isNotEmpty())
                TooltipIconButton(Icons.AutoMirrored.Outlined.MenuOpen, "Hide the editor so the map fills the screen", onHide)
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
                    ) { Text(entry.title, style = MaterialTheme.typography.labelLarge, maxLines = 1) }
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
                    if (session.savedAs != null) "Saved as ${session.savedAs.name}" else "Not saved yet",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Muted("Saved themes go to the library. The handhelds change only when you use one on them.")
            }
            PrimaryButton("Save…", { naming = true }, enabled = session.edits.isNotEmpty() || session.savedAs == null, icon = Icons.Outlined.Save, busy = editor.isSaving)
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
            title = if (session.savedAs != null) "Save theme" else "Save as a new theme",
            label = "Theme name",
            initialValue = session.suggestedName,
            confirmLabel = "Save",
            icon = Icons.Outlined.Save,
            validate = { name -> ThemeNames.problem(name) ?: if (name.trim().lowercase() in taken) "${name.trim()} is already saved for this map. Pick another name." else null },
            onConfirm = { name ->
                naming = false
                viewModel.save(name.trim())
            },
            onDismiss = { naming = false },
        )
    }

    if (confirmLeave) {
        ConfirmDialog(
            title = "Leave without saving?",
            body = "Your ${plural(session.edits.size, "change")} to ${session.baseName} will be lost, and the map goes back to how it looked.",
            confirmLabel = "Discard changes",
            destructive = true,
            onResult = { discard ->
                confirmLeave = false
                if (discard) viewModel.stopEditing()
            },
        )
    }
    if (confirmReset) {
        ConfirmDialog(
            title = "Start over?",
            body = "This undoes all ${plural(session.edits.size, "change")} and goes back to ${session.baseName}.",
            confirmLabel = "Start over",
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
            Text("Redrawing the map…", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        session.hasUnsavedChanges -> Pill("${plural(session.edits.size, "change")} not saved", HHTheme.colors.warning, dot = true)
        session.savedAs != null -> Pill("All changes saved", HHTheme.colors.success, dot = true)
        else -> Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.TouchApp, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("Click anything on the map to find how it's drawn.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

// ---- Colours --------------------------------------------------------------------------------------

@Composable
private fun ColoursTab(theme: MapTheme, palette: List<String>, onEdit: (ThemeEdit) -> Unit, pick: (ColorRequest) -> Unit) {
    LazyColumn(contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { SectionTitle("Background", "Shows wherever the map has nothing else to draw.") }
        item {
            ColorField("Map", theme.background) {
                pick(ColorRequest("Map background", null, theme.background) { ThemeEdit.Background(outside = false, color = it) })
            }
        }
        item {
            ColorField("Outside the map", theme.outsideBackground) {
                pick(ColorRequest("Outside the map's area", "Fills the part of the screen the map file doesn't cover.", theme.outsideBackground) { ThemeEdit.Background(outside = true, color = it) })
            }
        }
        item { Spacer(Modifier.height(6.dp)) }
        item { SectionTitle("Every colour · ${palette.size}", "Change one and it changes everywhere the theme uses it. Most used first.") }
        // Rows of swatches, so a theme with hundreds of colours still scrolls smoothly.
        items(theme.colors.chunked(SWATCHES_PER_ROW), key = { row -> row.first().argb }) { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { color ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(36.dp)) {
                        ColorSwatch(color.argb, size = 36.dp, description = "${describeColor(color.argb)}, used ${color.uses} times") {
                            pick(ColorRequest("Change a colour", "${describeColor(color.argb)} is used ${plural(color.uses, "time")} in this theme. Every use changes.", color.argb) {
                                if (it != color.argb) ThemeEdit.ReplaceColor(color.argb, it) else null
                            })
                        }
                        Text("${color.uses}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                    }
                }
            }
        }
    }
}

private const val SWATCHES_PER_ROW = 8

// ---- Labels ---------------------------------------------------------------------------------------

@Composable
private fun LabelsTab(session: ThemeSession, palette: List<String>, onEdit: (ThemeEdit) -> Unit, pick: (ColorRequest) -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    var expanded by remember { mutableStateOf(setOf<String>()) }
    val features = remember(session.theme, query) { session.theme.features.filter { it.hasLabels && it.matches(query) } }

    LazyColumn(contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { TextScaleCard(session.textScale) { factor -> onEdit(ThemeEdit.ScaleText(factor)) } }
        item { Spacer(Modifier.height(4.dp)) }
        item { SectionTitle("Each label", "Text colour, halo and size, for one kind of place or road name at a time.") }
        item { SearchField(query, "Search labels, e.g. city or motorway") { query = it } }
        featureList(features, palette, { it.kind.isText }, expanded, { key -> expanded = expanded.toggle(key) }, onEdit, pick)
    }
}

/** One slider for every label's size: the quickest way to make a map readable on a small screen. */
@Composable
private fun TextScaleCard(current: Double, onScale: (Double) -> Unit) {
    var scale by remember(current) { mutableFloatStateOf(current.toFloat()) }
    Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceContainerLow, border = cardBorder()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(Icons.Outlined.TextFields, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(20.dp))
                Column(Modifier.weight(1f)) {
                    Text("Text size", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Muted("Every label, larger or smaller")
                }
                Text("${(scale * 100).roundToInt()}%", style = CodeTextStyle.copy(fontSize = 15.sp), fontWeight = FontWeight.SemiBold)
            }
            Slider(
                value = scale,
                onValueChange = { scale = it },
                valueRange = 0.5f..2f,
                steps = 29,
                onValueChangeFinished = { if (scale.toDouble() != current) onScale(scale / current) },
            )
            Row {
                Text("50%", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                Text("200%", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

// ---- Features -------------------------------------------------------------------------------------

@Composable
private fun FeaturesTab(theme: MapTheme, palette: List<String>, onEdit: (ThemeEdit) -> Unit, pick: (ColorRequest) -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    var category by remember { mutableStateOf<ThemeCategory?>(null) }
    var expanded by remember { mutableStateOf(setOf<String>()) }
    val shapes = remember(theme) { theme.features.filter { it.hasShapes } }
    val categories = remember(shapes) { shapes.map { it.category }.distinct() }
    val features = remember(shapes, query, category) { shapes.filter { (category == null || it.category == category) && it.matches(query) } }

    LazyColumn(contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { SectionTitle("How each feature is drawn", "Fill and outline colours, and line widths. Open a feature to change it.") }
        item { SearchField(query, "Search features, e.g. motorway or forest") { query = it } }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                item { FilterChip(category == null, { category = null }, label = { Text("All") }) }
                items(categories) { entry -> FilterChip(category == entry, { category = if (category == entry) null else entry }, label = { Text(entry.title) }) }
            }
        }
        featureList(features, palette, { !it.kind.isText }, expanded, { key -> expanded = expanded.toggle(key) }, onEdit, pick)
    }
}

// ---- Picked on the map ----------------------------------------------------------------------------

/**
 * What a click on the map found: the things in the map file at that spot, and the theme's features
 * that draw them, the closest first and already open, labels and shapes together.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PickedTab(
    picked: MapPick,
    theme: MapTheme,
    palette: List<String>,
    onEdit: (ThemeEdit) -> Unit,
    pick: (ColorRequest) -> Unit,
    onClose: () -> Unit,
) {
    val features = remember(theme, picked.hits) { theme.featuresFor(picked.hits) }
    var expanded by remember(picked) { mutableStateOf(setOfNotNull(theme.featuresFor(picked.hits).firstOrNull()?.key)) }

    LazyColumn(contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Tile(Icons.Outlined.PinDrop, HHTheme.colors.info, size = 32.dp)
                Column(Modifier.weight(1f)) {
                    Text("Here on the map", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text(
                        "${formatLatitude(picked.point.latitude)}, ${formatLongitude(picked.point.longitude)}",
                        style = CodeTextStyle.copy(fontSize = 11.sp, lineHeight = 15.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                TooltipIconButton(Icons.Outlined.Close, "Back to the tabs", onClose)
            }
        }
        when {
            picked.isLooking -> item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(Modifier.size(14.dp), strokeWidth = 2.dp)
                    Muted("Looking at what's here…")
                }
            }
            picked.hits.isEmpty() -> item {
                Muted("The map file has nothing right here. Click directly on a road, a label or an icon, or zoom in first.")
            }
            else -> {
                item {
                    // What the map file has here, so it's clear why these features are listed.
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        picked.hits.forEach { hit -> HitChip(hit) }
                    }
                }
                if (features.isEmpty()) {
                    item { Muted("This theme doesn't draw anything that's here, so there's nothing to change.") }
                } else {
                    item { SectionTitle("Styles that draw it", "Closest first. Changes show on the map straight away.") }
                    featureList(features, palette, { true }, expanded, { key -> expanded = expanded.toggle(key) }, onEdit, pick)
                }
            }
        }
    }
}

@Composable
private fun HitChip(hit: MapHit) {
    Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.surfaceContainerLow, border = cardBorder()) {
        Row(Modifier.padding(horizontal = 8.dp, vertical = 5.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(
                when (hit.kind) {
                    MapHitKind.Point -> Icons.Outlined.Place
                    MapHitKind.Line -> Icons.Outlined.Timeline
                    MapHitKind.Area -> Icons.Outlined.CropSquare
                },
                contentDescription = hit.kind.name,
                modifier = Modifier.size(14.dp),
                tint = MaterialTheme.colorScheme.secondary,
            )
            Column {
                hit.name?.let { Text(it, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                hit.mainTag?.let { Text(it, style = CodeTextStyle.copy(fontSize = 11.sp, lineHeight = 14.sp), color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1) }
            }
        }
    }
}

private fun Set<String>.toggle(key: String) = if (key in this) this - key else this + key

private fun ThemeFeature.matches(query: String): Boolean {
    val q = query.trim()
    return q.isEmpty() || title.contains(q, ignoreCase = true) || key.contains(q, ignoreCase = true) || category.title.contains(q, ignoreCase = true)
}

/** Features under their category headings; each opens to edit its text or its shapes. */
private fun LazyListScope.featureList(
    features: List<ThemeFeature>,
    palette: List<String>,
    showStyle: (ThemeStyle) -> Boolean,
    expanded: Set<String>,
    onToggle: (String) -> Unit,
    onEdit: (ThemeEdit) -> Unit,
    pick: (ColorRequest) -> Unit,
) {
    if (features.isEmpty()) {
        item { Muted("Nothing matches. Try another word.", Modifier.padding(vertical = 12.dp)) }
        return
    }
    features.groupBy { it.category }.forEach { (category, inCategory) ->
        item(key = "header-${category.name}") {
            Text(
                "${category.title.uppercase()} · ${inCategory.size}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 10.dp, start = 4.dp),
            )
        }
        items(inCategory, key = { it.key }) { feature ->
            val styles = feature.styles.filter(showStyle)
            FeatureCard(feature, styles, feature.key in expanded, { onToggle(feature.key) }, palette, onEdit, pick)
        }
    }
}

@Composable
private fun FeatureCard(
    feature: ThemeFeature,
    styles: List<ThemeStyle>,
    open: Boolean,
    onToggle: () -> Unit,
    palette: List<String>,
    onEdit: (ThemeEdit) -> Unit,
    pick: (ColorRequest) -> Unit,
) {
    // The colours a feature is drawn in, as a glance at what opening it will show.
    val preview = remember(styles) {
        styles.flatMap { style -> style.kind.properties.filter { it.isColor }.mapNotNull { style.values[it] } }.distinct().take(4)
    }
    Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceContainerLowest, border = cardBorder()) {
        Column {
            Row(
                Modifier.fillMaxWidth().clickable(onClick = onToggle).padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(feature.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        "${feature.key} · ${plural(styles.size, "style")}",
                        style = CodeTextStyle.copy(fontSize = 11.sp, lineHeight = 15.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    preview.forEach { ColorSwatch(it, size = 18.dp, shape = CircleShape) }
                }
                Icon(if (open) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore, contentDescription = if (open) "Close" else "Open", tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            AnimatedVisibility(open) {
                Column(Modifier.padding(start = 12.dp, end = 12.dp, bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    styles.forEach { style -> StyleEditor(feature, style, onEdit, pick) }
                }
            }
        }
    }
}

/** Every property of one style: a swatch for each colour, a stepper for each size. */
@Composable
private fun StyleEditor(feature: ThemeFeature, style: ThemeStyle, onEdit: (ThemeEdit) -> Unit, pick: (ColorRequest) -> Unit) {
    Column(
        Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainerLow, RoundedCornerShape(10.dp)).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(style.kind.title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            style.zoomMin?.let { Pill("Zoom $it+", HHTheme.colors.neutral) }
            if (style.ids.size > 1) Pill("${style.ids.size} rules", HHTheme.colors.info)
        }
        style.kind.properties.forEach { property ->
            val label = style.kind.titleOf(property)
            val value = style.values[property]
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(92.dp))
                if (property.isColor) {
                    ColorValue(value) {
                        pick(ColorRequest("${feature.title}: ${label.lowercase()}", null, value) { ThemeEdit.SetProperty(style.ids, property, it) })
                    }
                } else {
                    NumberField(value, stepOf(property), property.max) { onEdit(ThemeEdit.SetProperty(style.ids, property, it)) }
                }
            }
        }
    }
}

private fun stepOf(property: ThemeProperty) = when (property) {
    ThemeProperty.FontSize -> 1.0
    ThemeProperty.Radius -> 0.5
    else -> 0.25
}

@Composable
private fun ColorValue(argb: String?, onClick: () -> Unit) {
    Row(
        Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick = onClick).padding(end = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ColorSwatch(argb, size = 26.dp)
        Text(argb?.let(::describeColor) ?: "None", style = CodeTextStyle.copy(fontSize = 12.sp, lineHeight = 16.sp))
    }
}

/**
 * A number with − and + either side. Typing takes effect on Enter or on leaving the field, so the map
 * isn't redrawn for every keystroke of "1.25".
 */
@Composable
private fun NumberField(value: String?, step: Double, max: Double, onChange: (String) -> Unit) {
    var text by remember(value) { mutableStateOf(value.orEmpty()) }
    fun commit(number: Double?) {
        val clamped = number?.takeIf { !it.isNaN() }?.coerceIn(0.0, max) ?: return
        val formatted = ThemeNumbers.format(clamped)
        text = formatted
        if (formatted != value) onChange(formatted)
    }
    val current = text.toDoubleOrNull() ?: value?.toDoubleOrNull() ?: 0.0
    Row(verticalAlignment = Alignment.CenterVertically) {
        StepButton(Icons.Outlined.Remove, "Less", enabled = current > 0) { commit(current - step) }
        BasicTextField(
            value = text,
            onValueChange = { typed -> text = typed.filter { it.isDigit() || it == '.' }.take(6) },
            singleLine = true,
            textStyle = CodeTextStyle.copy(fontSize = 13.sp, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurface),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { commit(text.toDoubleOrNull()) }),
            modifier = Modifier.width(64.dp)
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(6.dp))
                .padding(vertical = 6.dp, horizontal = 6.dp)
                .onFocusChanged { if (!it.isFocused && text != value.orEmpty()) commit(text.toDoubleOrNull()) },
        )
        StepButton(Icons.Outlined.Add, "More", enabled = current < max) { commit(current + step) }
    }
}

@Composable
private fun StepButton(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, enabled: Boolean, onClick: () -> Unit) {
    IconButton(onClick, enabled = enabled, modifier = Modifier.size(32.dp)) {
        Icon(icon, contentDescription = label, modifier = Modifier.size(16.dp))
    }
}

// ---- Shared bits ----------------------------------------------------------------------------------

@Composable
private fun SectionTitle(title: String, detail: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun ColorField(label: String, argb: String?, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).border(cardBorder(), RoundedCornerShape(10.dp)).clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ColorSwatch(argb, size = 30.dp)
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Text(argb?.let(::describeColor) ?: "Not set", style = CodeTextStyle.copy(fontSize = 12.sp, lineHeight = 16.sp), color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun SearchField(query: String, placeholder: String, onQuery: (String) -> Unit) {
    OutlinedTextField(
        value = query,
        onValueChange = onQuery,
        placeholder = { Text(placeholder, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
        trailingIcon = if (query.isNotEmpty()) {
            { TooltipIconButton(Icons.Outlined.Close, "Clear the search", { onQuery("") }) }
        } else {
            null
        },
        singleLine = true,
        shape = MaterialTheme.shapes.small,
        modifier = Modifier.fillMaxWidth(),
    )
}
