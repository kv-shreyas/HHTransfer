package com.accord.hhtransfer.ui.smartnav.theme

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CropSquare
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.PinDrop
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material.icons.outlined.Timeline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.accord.hhtransfer.domain.model.MapHit
import com.accord.hhtransfer.domain.model.MapHitKind
import com.accord.hhtransfer.domain.model.MapTheme
import com.accord.hhtransfer.domain.model.ThemeCategory
import com.accord.hhtransfer.domain.model.ThemeEdit
import com.accord.hhtransfer.domain.model.ThemeFeature
import com.accord.hhtransfer.domain.model.ThemeStyle
import com.accord.hhtransfer.domain.model.featuresFor
import com.accord.hhtransfer.presentation.common.labelRes
import com.accord.hhtransfer.presentation.maps.MapPick
import com.accord.hhtransfer.presentation.maps.ThemeSession
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.common_close
import com.accord.hhtransfer.resources.count_style
import com.accord.hhtransfer.resources.count_time
import com.accord.hhtransfer.resources.theme_all
import com.accord.hhtransfer.resources.theme_back_tabs
import com.accord.hhtransfer.resources.theme_background
import com.accord.hhtransfer.resources.theme_change_one_changes_everywhere_theme
import com.accord.hhtransfer.resources.theme_closest_first_changes_show_map
import com.accord.hhtransfer.resources.theme_each_label
import com.accord.hhtransfer.resources.theme_every_colour
import com.accord.hhtransfer.resources.theme_every_label_larger_smaller
import com.accord.hhtransfer.resources.theme_fill_outline_colours_line_widths
import com.accord.hhtransfer.resources.theme_here_map
import com.accord.hhtransfer.resources.theme_how_each_feature_drawn
import com.accord.hhtransfer.resources.theme_looking_whats_here
import com.accord.hhtransfer.resources.theme_map
import com.accord.hhtransfer.resources.theme_map_file_has_nothing_right
import com.accord.hhtransfer.resources.theme_nothing_matches_try_another_word
import com.accord.hhtransfer.resources.theme_open
import com.accord.hhtransfer.resources.theme_outside_map
import com.accord.hhtransfer.resources.theme_pick_change_message
import com.accord.hhtransfer.resources.theme_pick_change_title
import com.accord.hhtransfer.resources.theme_pick_map_background
import com.accord.hhtransfer.resources.theme_pick_outside_message
import com.accord.hhtransfer.resources.theme_pick_outside_title
import com.accord.hhtransfer.resources.theme_search_features_e_g_motorway
import com.accord.hhtransfer.resources.theme_search_labels_e_g_city
import com.accord.hhtransfer.resources.theme_shows_wherever_map_has_nothing
import com.accord.hhtransfer.resources.theme_styles_draw
import com.accord.hhtransfer.resources.theme_text_colour_halo_size_one
import com.accord.hhtransfer.resources.theme_text_size
import com.accord.hhtransfer.resources.theme_theme_doesnt_draw_anything_thats
import com.accord.hhtransfer.resources.theme_used_times
import com.accord.hhtransfer.ui.components.TooltipIconButton
import com.accord.hhtransfer.ui.smartnav.common.Muted
import com.accord.hhtransfer.ui.smartnav.common.Tile
import com.accord.hhtransfer.ui.smartnav.common.countOf
import com.accord.hhtransfer.ui.smartnav.map.formatLatitude
import com.accord.hhtransfer.ui.smartnav.map.formatLongitude
import com.accord.hhtransfer.ui.theme.CodeTextStyle
import com.accord.hhtransfer.ui.theme.HHTheme
import com.accord.hhtransfer.ui.theme.cardBorder
import kotlin.math.roundToInt
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun ColoursTab(theme: MapTheme, palette: List<String>, onEdit: (ThemeEdit) -> Unit, pick: (ColorRequest) -> Unit) {
    LazyColumn(contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { SectionTitle(stringResource(Res.string.theme_background), stringResource(Res.string.theme_shows_wherever_map_has_nothing)) }
        item {
            val title = stringResource(Res.string.theme_pick_map_background)
            ColorField(stringResource(Res.string.theme_map), theme.background) {
                pick(ColorRequest(title, null, theme.background) { ThemeEdit.Background(outside = false, color = it) })
            }
        }
        item {
            val title = stringResource(Res.string.theme_pick_outside_title)
            val message = stringResource(Res.string.theme_pick_outside_message)
            ColorField(stringResource(Res.string.theme_outside_map), theme.outsideBackground) {
                pick(ColorRequest(title, message, theme.outsideBackground) { ThemeEdit.Background(outside = true, color = it) })
            }
        }
        item { Spacer(Modifier.height(6.dp)) }
        item { SectionTitle(stringResource(Res.string.theme_every_colour, palette.size), stringResource(Res.string.theme_change_one_changes_everywhere_theme)) }
        // Rows of swatches, so a theme with hundreds of colours still scrolls smoothly.
        items(theme.colors.chunked(SWATCHES_PER_ROW), key = { row -> row.first().argb }) { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { color ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(36.dp)) {
                        val uses = countOf(Res.plurals.count_time, color.uses)
                        val title = stringResource(Res.string.theme_pick_change_title)
                        val message = stringResource(Res.string.theme_pick_change_message, describeColor(color.argb), uses)
                        ColorSwatch(color.argb, size = 36.dp, description = stringResource(Res.string.theme_used_times, describeColor(color.argb), uses)) {
                            pick(ColorRequest(title, message, color.argb) {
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
internal fun LabelsTab(session: ThemeSession, palette: List<String>, onEdit: (ThemeEdit) -> Unit, pick: (ColorRequest) -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    var expanded by remember { mutableStateOf(setOf<String>()) }
    val categoryNames = categoryNames()
    val features = remember(session.theme, query, categoryNames) { session.theme.features.filter { it.hasLabels && it.matches(query, categoryNames) } }

    LazyColumn(contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { TextScaleCard(session.textScale) { factor -> onEdit(ThemeEdit.ScaleText(factor)) } }
        item { Spacer(Modifier.height(4.dp)) }
        item { SectionTitle(stringResource(Res.string.theme_each_label), stringResource(Res.string.theme_text_colour_halo_size_one)) }
        item { SearchField(query, stringResource(Res.string.theme_search_labels_e_g_city)) { query = it } }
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
                    Text(stringResource(Res.string.theme_text_size), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Muted(stringResource(Res.string.theme_every_label_larger_smaller))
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
internal fun FeaturesTab(theme: MapTheme, palette: List<String>, onEdit: (ThemeEdit) -> Unit, pick: (ColorRequest) -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    var category by remember { mutableStateOf<ThemeCategory?>(null) }
    var expanded by remember { mutableStateOf(setOf<String>()) }
    val shapes = remember(theme) { theme.features.filter { it.hasShapes } }
    val categories = remember(shapes) { shapes.map { it.category }.distinct() }
    val categoryNames = categoryNames()
    val features = remember(shapes, query, category, categoryNames) { shapes.filter { (category == null || it.category == category) && it.matches(query, categoryNames) } }

    LazyColumn(contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { SectionTitle(stringResource(Res.string.theme_how_each_feature_drawn), stringResource(Res.string.theme_fill_outline_colours_line_widths)) }
        item { SearchField(query, stringResource(Res.string.theme_search_features_e_g_motorway)) { query = it } }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                item { FilterChip(category == null, { category = null }, label = { Text(stringResource(Res.string.theme_all)) }) }
                items(categories) { entry -> FilterChip(category == entry, { category = if (category == entry) null else entry }, label = { Text(stringResource(entry.labelRes)) }) }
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
internal fun PickedTab(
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
                    Text(stringResource(Res.string.theme_here_map), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text(
                        "${formatLatitude(picked.point.latitude)}, ${formatLongitude(picked.point.longitude)}",
                        style = CodeTextStyle.copy(fontSize = 11.sp, lineHeight = 15.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                TooltipIconButton(Icons.Outlined.Close, stringResource(Res.string.theme_back_tabs), onClose)
            }
        }
        when {
            picked.isLooking -> item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(Modifier.size(14.dp), strokeWidth = 2.dp)
                    Muted(stringResource(Res.string.theme_looking_whats_here))
                }
            }
            picked.hits.isEmpty() -> item {
                Muted(stringResource(Res.string.theme_map_file_has_nothing_right))
            }
            else -> {
                item {
                    // What the map file has here, so it's clear why these features are listed.
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        picked.hits.forEach { hit -> HitChip(hit) }
                    }
                }
                if (features.isEmpty()) {
                    item { Muted(stringResource(Res.string.theme_theme_doesnt_draw_anything_thats)) }
                } else {
                    item { SectionTitle(stringResource(Res.string.theme_styles_draw), stringResource(Res.string.theme_closest_first_changes_show_map)) }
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

/** What each feature group is called on screen, so a search can find features by their group. */
@Composable
private fun categoryNames(): Map<ThemeCategory, String> = ThemeCategory.entries.associateWith { stringResource(it.labelRes) }

private fun ThemeFeature.matches(query: String, categoryNames: Map<ThemeCategory, String>): Boolean {
    val q = query.trim()
    return q.isEmpty() || title.contains(q, ignoreCase = true) || key.contains(q, ignoreCase = true) ||
        categoryNames[category].orEmpty().contains(q, ignoreCase = true)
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
        item { Muted(stringResource(Res.string.theme_nothing_matches_try_another_word), Modifier.padding(vertical = 12.dp)) }
        return
    }
    features.groupBy { it.category }.forEach { (category, inCategory) ->
        item(key = "header-${category.name}") {
            Text(
                "${stringResource(category.labelRes).uppercase()} · ${inCategory.size}",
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
                        "${feature.key} · ${countOf(Res.plurals.count_style, styles.size)}",
                        style = CodeTextStyle.copy(fontSize = 11.sp, lineHeight = 15.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    preview.forEach { ColorSwatch(it, size = 18.dp, shape = CircleShape) }
                }
                Icon(if (open) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore, contentDescription = if (open) stringResource(Res.string.common_close) else stringResource(Res.string.theme_open), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            AnimatedVisibility(open) {
                Column(Modifier.padding(start = 12.dp, end = 12.dp, bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    styles.forEach { style -> StyleEditor(feature, style, onEdit, pick) }
                }
            }
        }
    }
}
