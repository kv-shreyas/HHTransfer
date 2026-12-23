package com.accord.hhtransfer.ui.smartnav.theme

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.accord.hhtransfer.domain.model.ThemeColors
import com.accord.hhtransfer.ui.components.dialog.DialogAction
import com.accord.hhtransfer.ui.components.dialog.DialogKind
import com.accord.hhtransfer.ui.components.dialog.HHDialog
import com.accord.hhtransfer.ui.theme.CodeTextStyle
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlin.math.roundToLong
import org.jetbrains.compose.resources.stringResource
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.common_cancel
import com.accord.hhtransfer.resources.theme_after
import com.accord.hhtransfer.resources.theme_apply
import com.accord.hhtransfer.resources.theme_before
import com.accord.hhtransfer.resources.theme_colours_theme_uses
import com.accord.hhtransfer.resources.theme_common_map_colours
import com.accord.hhtransfer.resources.theme_hex_rrggbb_aarrggbb
import com.accord.hhtransfer.resources.theme_shown_map_you_choose_cancel
import com.accord.hhtransfer.resources.theme_hue
import com.accord.hhtransfer.resources.theme_no_colour
import com.accord.hhtransfer.resources.theme_see_through
import com.accord.hhtransfer.resources.theme_shade
import com.accord.hhtransfer.ui.components.describedAs

/** A theme colour (`#AARRGGBB`) as a Compose colour. */
internal fun themeColor(argb: String): Color {
    val value = ThemeColors.argb(argb)
    return Color(
        red = ((value shr 16) and 0xFF).toInt() / 255f,
        green = ((value shr 8) and 0xFF).toInt() / 255f,
        blue = (value and 0xFF).toInt() / 255f,
        alpha = ((value shr 24) and 0xFF).toInt() / 255f,
    )
}

/** `#RRGGBB`, with the alpha as a percentage when it isn't opaque: how people read a theme colour. */
internal fun describeColor(argb: String): String {
    val normalized = ThemeColors.normalize(argb) ?: return argb
    val alpha = normalized.substring(1, 3).toInt(16)
    val rgb = "#" + normalized.drop(3)
    return if (alpha == 255) rgb else "$rgb · ${(alpha * 100 / 255.0).roundToInt()}%"
}

/**
 * A colour sample. Transparent colours show over a checkerboard, so a half-clear colour doesn't look
 * like a solid pale one; a missing colour shows as a slashed box.
 */
@Composable
internal fun ColorSwatch(
    argb: String?,
    modifier: Modifier = Modifier,
    size: androidx.compose.ui.unit.Dp = 28.dp,
    shape: Shape = RoundedCornerShape(7.dp),
    selected: Boolean = false,
    description: String? = null,
    onClick: (() -> Unit)? = null,
) {
    val outline = MaterialTheme.colorScheme.outlineVariant
    val ring = MaterialTheme.colorScheme.primary
    val color = argb?.let(::themeColor)
    Box(
        modifier
            .size(size)
            .then(if (selected) Modifier.border(2.dp, ring, shape) else Modifier.border(1.dp, outline, shape))
            .clip(shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .describedAs(description ?: argb?.let(::describeColor) ?: stringResource(Res.string.theme_no_colour)),
    ) {
        Canvas(Modifier.fillMaxSize()) {
            if (color == null) {
                drawLine(outline, Offset(0f, this.size.height), Offset(this.size.width, 0f), strokeWidth = 1.5.dp.toPx())
                return@Canvas
            }
            if (color.alpha < 1f) checkerboard()
            drawRect(color)
        }
    }
}

private fun DrawScope.checkerboard(cell: Float = 5.dp.toPx()) {
    drawRect(Color.White)
    val columns = (size.width / cell).toInt() + 1
    val rows = (size.height / cell).toInt() + 1
    for (row in 0 until rows) for (column in 0 until columns) {
        if ((row + column) % 2 == 0) drawRect(Color(0xFFD6D6D6), Offset(column * cell, row * cell), Size(cell, cell))
    }
}

/** Hue (0–360), saturation and value (0–1), and alpha (0–1): the picker's own state. */
private data class Hsva(val hue: Float, val saturation: Float, val value: Float, val alpha: Float) {
    val color: Color get() = Color.hsv(hue.coerceIn(0f, 360f), saturation.coerceIn(0f, 1f), value.coerceIn(0f, 1f), alpha.coerceIn(0f, 1f))

    fun argb(): String {
        val c = color
        fun channel(v: Float) = (v * 255).roundToLong().coerceIn(0, 255)
        return ThemeColors.format((channel(c.alpha) shl 24) or (channel(c.red) shl 16) or (channel(c.green) shl 8) or channel(c.blue))
    }

    companion object {
        fun of(argb: String): Hsva {
            val c = themeColor(argb)
            val max = maxOf(c.red, c.green, c.blue)
            val min = minOf(c.red, c.green, c.blue)
            val delta = max - min
            val hue = when {
                delta == 0f -> 0f
                max == c.red -> 60 * (((c.green - c.blue) / delta).mod(6f))
                max == c.green -> 60 * ((c.blue - c.red) / delta + 2)
                else -> 60 * ((c.red - c.green) / delta + 4)
            }
            return Hsva(hue, if (max == 0f) 0f else delta / max, max, c.alpha)
        }
    }
}

/**
 * Picks a colour: drag in the square for shade, along the bars for hue and see-through, or type a hex
 * code, or take one of the common map colours or the colours the theme already uses ([suggestions]).
 * The old and new colours are shown side by side.
 *
 * With [onPreview], the colour is tried on the map as it is chosen, a moment after the last change,
 * so the result can be judged in place; Apply keeps it and Cancel ([onDismiss]) should put it back.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ColorPickerDialog(
    title: String,
    initial: String?,
    suggestions: List<String>,
    onPick: (String) -> Unit,
    onDismiss: () -> Unit,
    message: String? = null,
    onPreview: ((String) -> Unit)? = null,
) {
    val start = initial ?: "#FF808080"
    var hsva by remember { mutableStateOf(Hsva.of(start)) }
    var hex by remember { mutableStateOf(start.drop(1)) }
    var hexError by remember { mutableStateOf(false) }
    fun set(next: Hsva) {
        hsva = next
        hex = next.argb().drop(1)
        hexError = false
    }
    // Drawing the map takes a moment, so only the colour settled on is tried, not every step of a drag.
    LaunchedEffect(hsva) {
        val chosen = hsva.argb()
        if (onPreview == null || chosen == ThemeColors.normalize(start)) return@LaunchedEffect
        delay(PREVIEW_DELAY_MS)
        onPreview(chosen)
    }

    HHDialog(
        kind = DialogKind.Info,
        title = title,
        message = message,
        icon = Icons.Outlined.Palette,
        onDismissRequest = onDismiss,
        dismissOnClickOutside = false,
        primary = DialogAction(stringResource(Res.string.theme_apply), enabled = !hexError) { onPick(hsva.argb()) },
        dismiss = DialogAction(stringResource(Res.string.common_cancel), onClick = onDismiss),
        maxWidth = 460.dp,
    ) {
        ShadeSquare(hsva) { saturation, value -> set(hsva.copy(saturation = saturation, value = value)) }
        HueBar(hsva.hue) { set(hsva.copy(hue = it)) }
        AlphaBar(hsva) { set(hsva.copy(alpha = it)) }

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            // Before and after, joined, so the difference is easy to judge.
            Row(Modifier.clip(RoundedCornerShape(10.dp))) {
                ColorSwatch(initial, size = 44.dp, shape = RoundedCornerShape(topStart = 10.dp, bottomStart = 10.dp), description = stringResource(Res.string.theme_before))
                ColorSwatch(hsva.argb(), size = 44.dp, shape = RoundedCornerShape(topEnd = 10.dp, bottomEnd = 10.dp), description = stringResource(Res.string.theme_after))
            }
            OutlinedTextField(
                value = hex,
                onValueChange = { typed ->
                    val clean = typed.removePrefix("#").uppercase().filter { it.isLetterOrDigit() }.take(8)
                    hex = clean
                    val parsed = ThemeColors.normalize(clean)
                    hexError = parsed == null
                    if (parsed != null) hsva = Hsva.of(parsed)
                },
                label = { Text(stringResource(Res.string.theme_hex_rrggbb_aarrggbb)) },
                prefix = { Text("#", style = CodeTextStyle) },
                singleLine = true,
                isError = hexError,
                textStyle = CodeTextStyle,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.weight(1f),
            )
        }

        if (onPreview != null) {
            Text(stringResource(Res.string.theme_shown_map_you_choose_cancel), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        Text(stringResource(Res.string.theme_common_map_colours), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            COMMON_COLORS.forEach { color ->
                ColorSwatch(color, size = 24.dp, shape = CircleShape, selected = color == hsva.argb()) { set(Hsva.of(color)) }
            }
        }

        if (suggestions.isNotEmpty()) {
            Text(stringResource(Res.string.theme_colours_theme_uses), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                suggestions.take(MAX_SUGGESTIONS).forEach { color ->
                    ColorSwatch(color, size = 24.dp, shape = CircleShape, selected = color == hsva.argb()) { set(Hsva.of(color)) }
                }
            }
        }
    }
}

private const val MAX_SUGGESTIONS = 24
private const val PREVIEW_DELAY_MS = 300L

/** Colours maps are usually drawn in: water, parks, roads by importance, buildings, text and halos. */
private val COMMON_COLORS = listOf(
    "#FFAAD3DF", "#FF73B3D8", "#FF1E88E5", // water
    "#FFC8FACC", "#FFADD19E", "#FF388E3C", // parks, woods
    "#FFE892A2", "#FFF9B29C", "#FFFCD6A4", "#FFF7FABF", "#FFFFFFFF", // motorway to minor road
    "#FFD9D0C9", "#FFBF360C", "#FF795548", // buildings, accents
    "#FF000000", "#FF424242", "#FF9E9E9E", "#80FFFFFF", // text, halos
)
private val BAR = 12.dp
private val BAR_TOUCH = 20.dp

/** Calls [onPoint] with the position, kept inside the box, for every press and drag. */
private fun Modifier.dragPoints(onPoint: (Offset, androidx.compose.ui.unit.IntSize) -> Unit) = pointerInput(Unit) {
    awaitEachGesture {
        val down = awaitFirstDown()
        onPoint(down.position, size)
        down.consume()
        while (true) {
            val event = awaitPointerEvent()
            val change = event.changes.firstOrNull() ?: break
            if (!change.pressed) break
            onPoint(change.position, size)
            change.consume()
        }
    }
}

@Composable
private fun ShadeSquare(hsva: Hsva, onChange: (Float, Float) -> Unit) {
    val hueColor = Color.hsv(hsva.hue.coerceIn(0f, 360f), 1f, 1f)
    BoxWithConstraints(
        Modifier.fillMaxWidth().height(180.dp).clip(RoundedCornerShape(10.dp))
            .background(Brush.horizontalGradient(listOf(Color.White, hueColor)))
            .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black)))
            .dragPoints { at, size ->
                onChange((at.x / size.width).coerceIn(0f, 1f), 1f - (at.y / size.height).coerceIn(0f, 1f))
            }
            .describedAs(stringResource(Res.string.theme_shade)),
    ) {
        val px = with(LocalDensity.current) { Offset(maxWidth.toPx(), maxHeight.toPx()) }
        Thumb(Offset(hsva.saturation * px.x, (1 - hsva.value) * px.y), hsva.copy(alpha = 1f).color)
    }
}

@Composable
private fun HueBar(hue: Float, onChange: (Float) -> Unit) {
    val rainbow = remember { (0..6).map { Color.hsv(it * 60f % 360f, 1f, 1f) } }
    // The thumb is taller than the bar, so only the bar is clipped round.
    BoxWithConstraints(
        Modifier.fillMaxWidth().height(BAR_TOUCH)
            .dragPoints { at, size -> onChange((at.x / size.width).coerceIn(0f, 1f) * 359.9f) }
            .describedAs(stringResource(Res.string.theme_hue)),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(Modifier.fillMaxWidth().height(BAR).clip(CircleShape).background(Brush.horizontalGradient(rainbow)))
        val width = with(LocalDensity.current) { maxWidth.toPx() }
        val half = with(LocalDensity.current) { (BAR_TOUCH / 2).toPx() }
        Thumb(Offset(hue / 360f * width, half), Color.hsv(hue.coerceIn(0f, 360f), 1f, 1f))
    }
}

@Composable
private fun AlphaBar(hsva: Hsva, onChange: (Float) -> Unit) {
    val solid = hsva.copy(alpha = 1f).color
    BoxWithConstraints(
        Modifier.fillMaxWidth().height(BAR_TOUCH)
            .dragPoints { at, size -> onChange((at.x / size.width).coerceIn(0f, 1f)) }
            .describedAs(stringResource(Res.string.theme_see_through)),
        contentAlignment = Alignment.CenterStart,
    ) {
        Canvas(Modifier.fillMaxWidth().height(BAR).clip(CircleShape)) {
            checkerboard(4.dp.toPx())
            drawRect(Brush.horizontalGradient(listOf(solid.copy(alpha = 0f), solid)))
        }
        val width = with(LocalDensity.current) { maxWidth.toPx() }
        val half = with(LocalDensity.current) { (BAR_TOUCH / 2).toPx() }
        Thumb(Offset(hsva.alpha * width, half), hsva.color)
    }
}

/** A ringed dot centred on [center], filled with the colour under it. */
@Composable
private fun Thumb(center: Offset, fill: Color) {
    val radius = 9.dp
    val radiusPx = with(LocalDensity.current) { radius.toPx() }
    Canvas(
        Modifier.size(radius * 2).offset { IntOffset((center.x - radiusPx).roundToInt(), (center.y - radiusPx).roundToInt()) },
    ) {
        drawCircle(Color.Black.copy(alpha = 0.25f), radius = size.minDimension / 2)
        drawCircle(Color.White, radius = size.minDimension / 2 - 1.dp.toPx())
        drawCircle(fill.copy(alpha = 1f), radius = size.minDimension / 2 - 3.dp.toPx())
    }
}
