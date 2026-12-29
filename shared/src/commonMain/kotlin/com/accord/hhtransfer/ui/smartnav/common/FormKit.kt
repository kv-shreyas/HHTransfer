package com.accord.hhtransfer.ui.smartnav.common

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.accord.hhtransfer.ui.components.describedAs
import com.accord.hhtransfer.ui.theme.HHTheme
import kotlin.math.roundToInt

// The Maps pages' form controls, as the design draws them: white cards with a hairline border, grey
// pill toggles, 38 dp outlined fields with a small label above, and quiet outlined buttons.

/**
 * A numbered card of a form: "1 · OpenStreetMap data" with the number in the accent, a line saying what
 * it is for, then [content]. A [title] that doesn't start with a number shows as it is.
 */
@Composable
internal fun FormSection(
    title: String,
    description: String?,
    modifier: Modifier = Modifier,
    trailing: @Composable RowScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier.fillMaxWidth()
            .background(colors.surfaceContainerLowest, RoundedCornerShape(16.dp))
            .border(1.dp, colors.outlineVariant, RoundedCornerShape(16.dp))
            .padding(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                val number = title.substringBefore(" · ", "").takeIf { it.isNotEmpty() && it.all(Char::isDigit) }
                Text(
                    buildAnnotatedString {
                        if (number != null) {
                            withStyle(SpanStyle(color = colors.primary)) { append("$number · ") }
                            append(title.substringAfter(" · "))
                        } else {
                            append(title)
                        }
                    },
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                description?.let { HelpText(it) }
            }
            trailing()
        }
        content()
    }
}

/** A section heading inside a panel: 14 sp, semibold. */
@Composable
internal fun SectionHeading(text: String, modifier: Modifier = Modifier) {
    Text(text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = modifier)
}

/** A small label in capitals over a list: "RASTER MAPS". */
@Composable
internal fun ListCaption(text: String, modifier: Modifier = Modifier) {
    Text(
        text.uppercase(),
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.06.em,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier,
    )
}

/** A muted line explaining a choice: 12.5 sp. */
@Composable
internal fun HelpText(text: String, modifier: Modifier = Modifier, color: Color = MaterialTheme.colorScheme.onSurfaceVariant) {
    Text(text, fontSize = 12.5.sp, lineHeight = 18.sp, color = color, modifier = modifier)
}

/**
 * The design's segmented choice: a grey track with the chosen option raised in white. [selected] may
 * be null, when none of them describes the state.
 */
@Composable
internal fun <T> PillToggle(
    options: List<Pair<T, String>>,
    selected: T?,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    fontSize: TextUnit = 13.sp,
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier.clip(RoundedCornerShape(10.dp)).background(colors.surfaceContainer).padding(3.dp).selectableGroup().alpha(if (enabled) 1f else 0.6f),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        options.forEach { (value, label) ->
            val on = value == selected
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = if (on) colors.surfaceContainerLowest else Color.Transparent,
                shadowElevation = if (on) 1.dp else 0.dp,
                modifier = Modifier.selectable(on, enabled = enabled, role = Role.RadioButton, onClick = { onSelect(value) }),
            ) {
                Box(Modifier.height(30.dp).padding(horizontal = 12.dp), contentAlignment = Alignment.Center) {
                    Text(
                        label,
                        fontSize = fontSize,
                        fontWeight = FontWeight.SemiBold,
                        color = if (on) colors.onSurface else colors.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

/**
 * A text field the design's way: its label above in 12 sp, then a 38 dp outlined box. Numbers and
 * degrees are set in monospace. [suffix] follows the text in the box, like ".map".
 */
@Composable
internal fun FormField(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    mono: Boolean = false,
    numeric: Boolean = false,
    suffix: String? = null,
    enabled: Boolean = true,
    error: String? = null,
) {
    val colors = MaterialTheme.colorScheme
    val textStyle = TextStyle(
        fontSize = if (mono) 12.5.sp else 13.sp,
        fontFamily = if (mono) FontFamily.Monospace else FontFamily.Default,
        color = if (enabled) colors.onSurface else colors.onSurfaceVariant,
    )
    Column(modifier, verticalArrangement = Arrangement.spacedBy(5.dp)) {
        FieldLabel(label)
        BasicTextField(
            value,
            { typed -> onChange(if (numeric) typed.filter { it.isDigit() || it == '.' || it == '-' || it == ',' } else typed) },
            Modifier.fillMaxWidth().semantics { contentDescription = label },
            enabled = enabled,
            singleLine = true,
            textStyle = textStyle,
            cursorBrush = SolidColor(colors.primary),
            keyboardOptions = if (numeric) KeyboardOptions(keyboardType = KeyboardType.Decimal) else KeyboardOptions.Default,
            decorationBox = { field ->
                FieldBox(error != null, enabled) {
                    Box(Modifier.weight(1f)) {
                        if (value.isEmpty() && placeholder != null) Text(placeholder, style = textStyle.copy(color = colors.outline), maxLines = 1)
                        field()
                    }
                    suffix?.let { Text(it, style = textStyle.copy(color = colors.onSurfaceVariant, fontFamily = FontFamily.Monospace, fontSize = 12.5.sp)) }
                }
            },
        )
        error?.let { Text(it, fontSize = 12.sp, color = HHTheme.colors.danger.content) }
    }
}

/**
 * A file to choose, shown as a field: its name, or [placeholder] in grey while none is chosen. A click
 * opens the picker; [onClear] puts the placeholder back.
 */
@Composable
internal fun FileField(label: String, fileName: String?, placeholder: String, onChoose: () -> Unit, onClear: () -> Unit, clearLabel: String, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Column(modifier, verticalArrangement = Arrangement.spacedBy(5.dp)) {
        FieldLabel(label)
        Box(Modifier.clip(RoundedCornerShape(10.dp)).clickable(role = Role.Button, onClick = onChoose).semantics { contentDescription = label }) {
            FieldBox(false) {
                Text(
                    fileName ?: placeholder,
                    fontSize = 13.sp,
                    color = if (fileName != null) colors.onSurface else colors.outline,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (fileName != null) {
                    Text(
                        "×",
                        fontSize = 16.sp,
                        color = colors.onSurfaceVariant,
                        modifier = Modifier.clip(CircleShape).clickable(role = Role.Button, onClick = onClear).semantics { contentDescription = clearLabel }.padding(horizontal = 6.dp),
                    )
                }
            }
        }
    }
}

@Composable
internal fun FieldLabel(text: String) {
    Text(text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.secondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
}

@Composable
private fun FieldBox(error: Boolean, enabled: Boolean = true, content: @Composable RowScope.() -> Unit) {
    val colors = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().height(38.dp)
            .background(if (enabled) colors.surfaceContainerLowest else colors.surfaceContainerLow, RoundedCornerShape(10.dp))
            .border(1.dp, if (error) HHTheme.colors.danger.content else colors.surfaceContainerHighest, RoundedCornerShape(10.dp))
            .padding(horizontal = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

/** How a [FormButton] is drawn. */
internal enum class FormButtonStyle { Outline, Dark, Mint, Primary }

/**
 * The design's buttons: outlined white (the usual), dark ink (Save), mint (Generate on the dark bar) or
 * the accent (Save changes beside the map).
 */
@Composable
internal fun FormButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    busy: Boolean = false,
    style: FormButtonStyle = FormButtonStyle.Outline,
    height: Dp = 32.dp,
) {
    val colors = MaterialTheme.colorScheme
    val (fill, ink) = when (style) {
        FormButtonStyle.Outline -> colors.surfaceContainerLowest to colors.onSurface
        FormButtonStyle.Dark -> HeroColors.Ink to Color.White
        FormButtonStyle.Mint -> HeroColors.Mint to HeroColors.OnMint
        FormButtonStyle.Primary -> colors.primary to colors.onPrimary
    }
    val on = enabled && !busy
    Surface(
        onClick = onClick,
        enabled = on,
        shape = RoundedCornerShape(10.dp),
        color = if (on || style == FormButtonStyle.Outline) fill else colors.surfaceContainerHighest,
        border = if (style == FormButtonStyle.Outline) androidx.compose.foundation.BorderStroke(1.dp, colors.surfaceContainerHighest) else null,
        modifier = modifier.height(height),
    ) {
        val content = if (on || style == FormButtonStyle.Outline) ink else colors.onSurfaceVariant
        Row(
            Modifier.padding(horizontal = if (style == FormButtonStyle.Outline) 14.dp else 22.dp).alpha(if (on || style != FormButtonStyle.Outline) 1f else 0.5f),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (busy) CircularProgressIndicator(Modifier.size(14.dp), color = content, strokeWidth = 2.dp)
            else icon?.let { Icon(it, contentDescription = null, tint = content, modifier = Modifier.size(15.dp)) }
            Text(
                text,
                color = content,
                fontSize = if (style == FormButtonStyle.Mint) 14.sp else 13.sp,
                fontWeight = if (style == FormButtonStyle.Mint) FontWeight.Bold else FontWeight.SemiBold,
                maxLines = 1,
            )
        }
    }
}

/** A 26 dp square button with a hairline border: move up, move down, take out. */
@Composable
internal fun SquareButton(icon: ImageVector, label: String, onClick: () -> Unit, enabled: Boolean = true) {
    val colors = MaterialTheme.colorScheme
    Box(
        Modifier.size(26.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(colors.surfaceContainerLowest)
            .border(1.dp, colors.surfaceContainerHighest, RoundedCornerShape(8.dp))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label }
            .alpha(if (enabled) 1f else 0.4f),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = colors.onSurface, modifier = Modifier.size(14.dp))
    }
}

/** The design's 18 dp tick box: outlined when off, filled in the accent with a white tick when on. */
@Composable
internal fun SmallTickBox(checked: Boolean, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(5.dp)
    Box(
        modifier.size(18.dp)
            .background(if (checked) colors.primary else colors.surfaceContainerLowest, shape)
            .then(if (checked) Modifier else Modifier.border(1.5.dp, colors.outline, shape)),
        contentAlignment = Alignment.Center,
    ) {
        if (checked) Icon(Icons.Outlined.Check, contentDescription = null, tint = colors.onPrimary, modifier = Modifier.size(12.dp))
    }
}

/**
 * An option to tick, as a row under a hairline: the box, a bold title and what it does, and anything
 * that goes with it below ([extra]).
 */
@Composable
internal fun CheckRow(title: String, detail: String, checked: Boolean, onChange: (Boolean) -> Unit, extra: @Composable ColumnScope.() -> Unit = {}) {
    Column {
        Box(Modifier.fillMaxWidth().height(1.dp).background(MaterialTheme.colorScheme.surfaceContainer))
        Row(
            Modifier.fillMaxWidth().toggleable(checked, role = Role.Checkbox, onValueChange = onChange).padding(vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SmallTickBox(checked, Modifier.padding(top = 1.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                HelpText(detail)
                extra()
            }
        }
    }
}

/** A small grey pill: "Raster", "side by side". */
@Composable
internal fun GreyPill(text: String) {
    Text(
        text,
        fontSize = 11.5.sp,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        modifier = Modifier.background(MaterialTheme.colorScheme.surfaceContainer, CircleShape).padding(horizontal = 9.dp, vertical = 2.dp),
    )
}

/** An amber note with a warning sign, as under Routing data. */
@Composable
internal fun WarningNote(text: String, modifier: Modifier = Modifier, trailing: @Composable RowScope.() -> Unit = {}) {
    val tone = HHTheme.colors.warning
    Row(
        modifier.fillMaxWidth().background(tone.container, RoundedCornerShape(8.dp)).padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Outlined.WarningAmber, contentDescription = null, tint = tone.content, modifier = Modifier.size(14.dp))
        Text(text, fontSize = 12.sp, lineHeight = 17.sp, color = tone.content, modifier = Modifier.weight(1f))
        trailing()
    }
}

/** A 6 dp dot and a line in its colour: "Drawn here". */
@Composable
internal fun StatusLine(text: String, color: Color) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(6.dp).background(color, CircleShape))
        Text(text, fontSize = 12.sp, color = color)
    }
}

/**
 * The design's slider: a 4 dp track filled in the accent up to a white, accent-ringed thumb. Dragged or
 * tapped; [onChangeFinished] is told once, on letting go.
 */
@Composable
internal fun FlatSlider(value: Float, onChange: (Float) -> Unit, onChangeFinished: () -> Unit, label: String, modifier: Modifier = Modifier, enabled: Boolean = true, steps: Int = 20) {
    val colors = MaterialTheme.colorScheme
    val accent = colors.primary
    val track = colors.surfaceContainer
    val thumb = colors.surfaceContainerLowest
    val change by rememberUpdatedState(onChange)
    val finish by rememberUpdatedState(onChangeFinished)
    fun snap(x: Float, width: Float) = ((x / width).coerceIn(0f, 1f) * steps).roundToInt() / steps.toFloat()
    Canvas(
        modifier.height(16.dp).describedAs(label).alpha(if (enabled) 1f else 0.5f)
            .then(
                if (!enabled) Modifier else Modifier
                    .pointerInput(steps) { detectTapGestures { change(snap(it.x, size.width.toFloat())); finish() } }
                    .pointerInput(steps) {
                        detectDragGestures(onDragEnd = { finish() }) { input, _ -> input.consume(); change(snap(input.position.x, size.width.toFloat())) }
                    },
            ),
    ) {
        val bar = 4.dp.toPx()
        val r = 8.dp.toPx()
        val y = size.height / 2
        val x = r + (size.width - 2 * r) * value.coerceIn(0f, 1f)
        drawRoundRect(track, Offset(0f, y - bar / 2), Size(size.width, bar), CornerRadius(bar / 2))
        drawRoundRect(accent, Offset(0f, y - bar / 2), Size(x, bar), CornerRadius(bar / 2))
        drawCircle(thumb, r, Offset(x, y))
        drawCircle(accent, r - 1.dp.toPx(), Offset(x, y), style = Stroke(2.dp.toPx()))
    }
}

/**
 * The design's zoom strip, levels 0 to [MAX_ZOOM_STRIP] across: the levels a map [has] faintly (or
 * striped, when they can be filled), the levels it is [used] at in the accent with a handle at each end,
 * and an orange tick at the level being viewed. With [onChange], the handles drag; [onChangeFinished]
 * is told on letting go.
 */
@Composable
internal fun ZoomLevelStrip(
    has: IntRange,
    used: IntRange,
    viewing: Int?,
    label: String,
    modifier: Modifier = Modifier,
    striped: Boolean = false,
    handles: Boolean = true,
    limits: IntRange = has,
    onChange: ((IntRange) -> Unit)? = null,
    onChangeFinished: () -> Unit = {},
    height: Dp = 8.dp,
) {
    val colors = MaterialTheme.colorScheme
    val accent = colors.primary
    val faint = colors.primary.copy(alpha = 0.28f)
    val track = colors.surfaceContainer
    val thumb = colors.surfaceContainerLowest
    val tick = VIEWING_TICK
    val change by rememberUpdatedState(onChange)
    val finish by rememberUpdatedState(onChangeFinished)
    val current by rememberUpdatedState(used)
    val bounds by rememberUpdatedState(limits)
    var dragging by remember { mutableFloatStateOf(-1f) } // 0 the start handle, 1 the end one
    fun levelAt(x: Float, width: Float) = (x / width * MAX_ZOOM_STRIP).roundToInt().coerceIn(bounds.first, bounds.last)
    Canvas(
        modifier.fillMaxWidth().height(height + 8.dp).describedAs(label)
            .then(
                if (onChange == null) Modifier else Modifier.pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = { at ->
                            val w = size.width.toFloat()
                            val start = current.first / MAX_ZOOM_STRIP * w
                            val end = current.last / MAX_ZOOM_STRIP * w
                            dragging = if (kotlin.math.abs(at.x - start) <= kotlin.math.abs(at.x - end)) 0f else 1f
                        },
                        onDragEnd = { dragging = -1f; finish() },
                        onDragCancel = { dragging = -1f },
                    ) { input, _ ->
                        input.consume()
                        val level = levelAt(input.position.x, size.width.toFloat())
                        val range = if (dragging == 0f) level.coerceAtMost(current.last)..current.last else current.first..level.coerceAtLeast(current.first)
                        if (range != current) change?.invoke(range)
                    }
                },
            ),
    ) {
        fun x(level: Int) = size.width * (level / MAX_ZOOM_STRIP).coerceIn(0f, 1f)
        val bar = height.toPx()
        val top = (size.height - bar) / 2
        val radius = CornerRadius(bar / 2)
        drawRoundRect(track, Offset(0f, top), Size(size.width, bar), radius)
        if (striped) {
            // Levels it could fill: dashes across them.
            var at = x(has.first)
            val end = x(has.last)
            val dash = 5.dp.toPx()
            val gap = 3.dp.toPx()
            while (at < end) {
                drawRoundRect(faint, Offset(at, top), Size(minOf(dash, end - at), bar), CornerRadius(1.dp.toPx()))
                at += dash + gap
            }
        } else {
            drawRoundRect(faint, Offset(x(has.first), top), Size((x(has.last) - x(has.first)).coerceAtLeast(bar), bar), radius)
        }
        if (!used.isEmpty()) {
            drawRoundRect(accent, Offset(x(used.first), top), Size((x(used.last) - x(used.first)).coerceAtLeast(bar), bar), radius)
            if (handles) {
                val hw = 12.dp.toPx()
                val hh = bar + 8.dp.toPx()
                listOf(used.first, used.last).forEach { level ->
                    val left = (x(level) - hw / 2).coerceIn(0f, size.width - hw)
                    drawRoundRect(thumb, Offset(left, top - 4.dp.toPx()), Size(hw, hh), CornerRadius(4.dp.toPx()))
                    drawRoundRect(accent, Offset(left, top - 4.dp.toPx()), Size(hw, hh), CornerRadius(4.dp.toPx()), style = Stroke(1.5.dp.toPx()))
                }
            }
        }
        viewing?.let {
            val at = x(it)
            drawLine(tick, Offset(at, 0f), Offset(at, size.height), strokeWidth = 2.dp.toPx())
        }
    }
}

/** The strip runs from level 0 to 20, as the design draws it. */
internal const val MAX_ZOOM_STRIP = 20f

/** The orange of the "viewing this level" tick. */
private val VIEWING_TICK = Color(0xFFC2410C)
