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
import androidx.compose.material.icons.outlined.PinDrop
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.Timeline
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.TextFields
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
import com.accord.hhtransfer.domain.model.featuresFor
import com.accord.hhtransfer.domain.model.ThemeCategory
import com.accord.hhtransfer.domain.model.ThemeEdit
import com.accord.hhtransfer.domain.model.ThemeFeature
import com.accord.hhtransfer.domain.model.ThemeStyle
import com.accord.hhtransfer.presentation.maps.MapPick
import com.accord.hhtransfer.presentation.maps.ThemeSession
import com.accord.hhtransfer.ui.components.TooltipIconButton
import com.accord.hhtransfer.ui.smartnav.Muted
import com.accord.hhtransfer.ui.smartnav.Tile
import com.accord.hhtransfer.ui.smartnav.plural
import com.accord.hhtransfer.ui.theme.CodeTextStyle
import com.accord.hhtransfer.ui.theme.HHTheme
import com.accord.hhtransfer.ui.theme.cardBorder
import com.accord.hhtransfer.ui.smartnav.map.formatLatitude
import com.accord.hhtransfer.ui.smartnav.map.formatLongitude
import kotlin.math.roundToInt

@Composable
internal fun ColoursTab(theme: MapTheme, palette: List<String>, onEdit: (ThemeEdit) -> Unit, pick: (ColorRequest) -> Unit) {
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
internal fun LabelsTab(session: ThemeSession, palette: List<String>, onEdit: (ThemeEdit) -> Unit, pick: (ColorRequest) -> Unit) {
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
internal fun FeaturesTab(theme: MapTheme, palette: List<String>, onEdit: (ThemeEdit) -> Unit, pick: (ColorRequest) -> Unit) {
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
